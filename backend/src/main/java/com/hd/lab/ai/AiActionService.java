package com.hd.lab.ai;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hd.lab.ai.dto.AiActionPreviewRequest;
import com.hd.lab.ai.dto.AiSafetyCheckRequest;
import com.hd.lab.ai.dto.AiWorkflowCreateRequest;
import com.hd.lab.ai.dto.AiWorkflowStepRequest;
import com.hd.lab.business.dto.BorrowRequest;
import com.hd.lab.business.dto.MaintenanceOrderRequest;
import com.hd.lab.business.dto.ReservationRequest;
import com.hd.lab.business.service.BusinessService;
import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import com.hd.lab.memberc.MemberCRequests;
import com.hd.lab.memberc.MemberCService;
import com.hd.lab.security.LoginUser;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class AiActionService {

    private static final List<String> WORKFLOW_STEPS = List.of("room_reservation", "equipment_borrow", "material_application", "safety_check");
    private static final Map<String, String> STEP_ACTIONS = Map.of(
        "room_reservation", "room_reservation",
        "equipment_borrow", "equipment_borrow",
        "material_application", "material_application"
    );
    private static final int PREVIEW_MINUTES = 10;

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;
    private final BusinessService businessService;
    private final MemberCService memberCService;

    public AiActionService(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper, BusinessService businessService,
                           MemberCService memberCService) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
        this.businessService = businessService;
        this.memberCService = memberCService;
    }

    public Map<String, Object> preview(AiActionPreviewRequest request, LoginUser loginUser) {
        String actionType = normalize(request.actionType());
        Map<String, Object> fields = request.fields() == null ? Map.of() : request.fields();
        requireAllowed(actionType, loginUser);
        validateFields(actionType, fields);

        Long workflowStepId = null;
        if (request.workflowId() != null) {
            workflowStepId = requireCurrentWorkflowStep(request.workflowId(), request.stepKey(), actionType, loginUser);
            jdbcTemplate.update("UPDATE ai_workflow_step SET draft_json = CAST(? AS JSON), error_message = NULL WHERE id = ?", json(fields), workflowStepId);
        }
        String actionNo = "AIA-" + System.currentTimeMillis();
        String summary = summary(actionType, fields);
        jdbcTemplate.update("""
            INSERT INTO ai_action_audit
            (action_no, user_id, action_type, workflow_id, workflow_step_id, request_json, summary, status, expires_at)
            VALUES (?, ?, ?, ?, ?, CAST(? AS JSON), ?, 'pending_confirmation', DATE_ADD(NOW(), INTERVAL 10 MINUTE))
            """, actionNo, loginUser.getUserId(), actionType, request.workflowId(), workflowStepId, json(fields), summary);
        Long id = jdbcTemplate.queryForObject("SELECT id FROM ai_action_audit WHERE action_no = ?", Long.class, actionNo);
        if (workflowStepId != null) {
            jdbcTemplate.update("UPDATE ai_workflow_step SET action_audit_id = ?, status = 'awaiting_confirmation' WHERE id = ?", id, workflowStepId);
        }
        return actionView(id, actionNo, actionType, fields, summary, "pending_confirmation", null, null);
    }

    public Map<String, Object> confirm(Long actionId, LoginUser loginUser) {
        Map<String, Object> action = ownedAction(actionId, loginUser);
        if (!"pending_confirmation".equals(action.get("status"))) {
            throw badRequest("该 AI 动作不能重复确认");
        }
        if (dateTimeValue(action.get("expires_at")).isBefore(LocalDateTime.now())) {
            jdbcTemplate.update("UPDATE ai_action_audit SET status = 'expired' WHERE id = ?", actionId);
            throw badRequest("预览已过期，请重新生成执行预览");
        }
        String actionType = String.valueOf(action.get("action_type"));
        Map<String, Object> fields = readMap(action.get("request_json"));
        try {
            requireAllowed(actionType, loginUser);
            validateFields(actionType, fields);
            Map<String, Object> result = execute(actionType, fields, loginUser);
            String businessRef = businessRef(result);
            jdbcTemplate.update("""
                UPDATE ai_action_audit SET status = 'completed', confirmed_at = NOW(), executed_at = NOW(),
                result_json = CAST(? AS JSON), failure_reason = NULL WHERE id = ?
                """, json(result), actionId);
            completeWorkflowStep(asLong(action.get("workflow_id")), asLong(action.get("workflow_step_id")), actionId, businessRef, result);
            return actionView(actionId, String.valueOf(action.get("action_no")), actionType, fields,
                String.valueOf(action.get("summary")), "completed", result, businessRef);
        } catch (BusinessException exception) {
            jdbcTemplate.update("UPDATE ai_action_audit SET status = 'failed', confirmed_at = NOW(), failure_reason = ? WHERE id = ?",
                limit(exception.getMessage(), 500), actionId);
            failWorkflowStep(asLong(action.get("workflow_step_id")), exception.getMessage());
            throw exception;
        }
    }

    public Map<String, Object> cancel(Long actionId, LoginUser loginUser) {
        Map<String, Object> action = ownedAction(actionId, loginUser);
        if (!"pending_confirmation".equals(action.get("status"))) {
            throw badRequest("该 AI 动作不能取消");
        }
        jdbcTemplate.update("UPDATE ai_action_audit SET status = 'cancelled' WHERE id = ?", actionId);
        Long stepId = asLong(action.get("workflow_step_id"));
        if (stepId != null) {
            jdbcTemplate.update("UPDATE ai_workflow_step SET status = 'in_progress', action_audit_id = NULL WHERE id = ?", stepId);
        }
        return Map.of("id", actionId, "status", "cancelled");
    }

    public Map<String, Object> createWorkflow(AiWorkflowCreateRequest request, LoginUser loginUser) {
        String workflowNo = "AIW-" + System.currentTimeMillis();
        jdbcTemplate.update("""
            INSERT INTO ai_workflow_instance (workflow_no, title, owner_id, status, current_step, input_json)
            VALUES (?, ?, ?, 'in_progress', 'room_reservation', CAST(? AS JSON))
            """, workflowNo, request.title().trim(), loginUser.getUserId(), json(request.input() == null ? Map.of() : request.input()));
        Long id = jdbcTemplate.queryForObject("SELECT id FROM ai_workflow_instance WHERE workflow_no = ?", Long.class, workflowNo);
        for (int index = 0; index < WORKFLOW_STEPS.size(); index++) {
            String status = index == 0 ? "in_progress" : "locked";
            jdbcTemplate.update("INSERT INTO ai_workflow_step (workflow_id, step_key, step_order, status) VALUES (?, ?, ?, ?)",
                id, WORKFLOW_STEPS.get(index), index + 1, status);
        }
        return workflowDetail(id, loginUser);
    }

    public List<Map<String, Object>> myWorkflows(LoginUser loginUser) {
        return jdbcTemplate.queryForList("""
            SELECT id, workflow_no AS workflowNo, title, status, current_step AS currentStep, created_at AS createdAt, updated_at AS updatedAt
            FROM ai_workflow_instance WHERE owner_id = ? AND status = 'in_progress' ORDER BY updated_at DESC
            """, loginUser.getUserId());
    }

    public List<Map<String, Object>> audits(LoginUser loginUser) {
        if (!List.of("admin", "manager").contains(loginUser.getUserType())) {
            throw forbidden("当前账号无权限查看或操作");
        }
        return jdbcTemplate.queryForList("""
            SELECT id, action_no AS actionNo, user_id AS userId, action_type AS actionType, summary, status,
                   expires_at AS expiresAt, confirmed_at AS confirmedAt, executed_at AS executedAt,
                   failure_reason AS failureReason, created_at AS createdAt
            FROM ai_action_audit ORDER BY created_at DESC LIMIT 100
            """);
    }

    public Map<String, Object> workflowDetail(Long workflowId, LoginUser loginUser) {
        Map<String, Object> workflow = ownedWorkflow(workflowId, loginUser);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", workflow.get("id"));
        result.put("workflowNo", workflow.get("workflow_no"));
        result.put("title", workflow.get("title"));
        result.put("status", workflow.get("status"));
        result.put("currentStep", workflow.get("current_step"));
        result.put("input", readMap(workflow.get("input_json")));
        List<Map<String, Object>> steps = jdbcTemplate.queryForList("""
            SELECT id, step_key AS stepKey, step_order AS stepOrder, status, draft_json, action_audit_id AS actionAuditId,
                   business_ref AS businessRef, result_json, error_message AS errorMessage
            FROM ai_workflow_step WHERE workflow_id = ? ORDER BY step_order
            """, workflowId);
        steps.forEach(step -> {
            step.put("draft", readMap(step.remove("draft_json")));
            step.put("result", readMap(step.remove("result_json")));
        });
        result.put("steps", steps);
        return result;
    }

    public Map<String, Object> updateWorkflowStep(Long workflowId, String stepKey, AiWorkflowStepRequest request, LoginUser loginUser) {
        Long stepId = requireCurrentWorkflowStep(workflowId, stepKey, STEP_ACTIONS.get(stepKey), loginUser);
        Map<String, Object> fields = request.fields() == null ? Map.of() : request.fields();
        jdbcTemplate.update("UPDATE ai_workflow_step SET draft_json = CAST(? AS JSON), error_message = NULL WHERE id = ?", json(fields), stepId);
        return workflowDetail(workflowId, loginUser);
    }

    public Map<String, Object> confirmSafety(Long workflowId, AiSafetyCheckRequest request, LoginUser loginUser) {
        requireCurrentWorkflowStep(workflowId, "safety_check", null, loginUser);
        if (!Boolean.TRUE.equals(request.confirmedSafe())) {
            throw badRequest("请完成全部安全检查项");
        }
        jdbcTemplate.update("UPDATE ai_workflow_step SET status = 'completed', result_json = CAST(? AS JSON) WHERE workflow_id = ? AND step_key = 'safety_check'",
            json(Map.of("confirmedSafe", true)), workflowId);
        jdbcTemplate.update("UPDATE ai_workflow_instance SET status = 'completed', current_step = 'completed' WHERE id = ?", workflowId);
        return workflowDetail(workflowId, loginUser);
    }

    public Map<String, Object> cancelWorkflow(Long workflowId, LoginUser loginUser) {
        Map<String, Object> workflow = ownedWorkflow(workflowId, loginUser);
        if (!"in_progress".equals(workflow.get("status"))) {
            throw badRequest("已完成流程不能取消");
        }
        jdbcTemplate.update("UPDATE ai_workflow_instance SET status = 'cancelled' WHERE id = ?", workflowId);
        jdbcTemplate.update("UPDATE ai_workflow_step SET status = 'cancelled' WHERE workflow_id = ? AND status IN ('locked', 'in_progress', 'awaiting_confirmation')", workflowId);
        return Map.of("id", workflowId, "status", "cancelled");
    }

    private Map<String, Object> execute(String actionType, Map<String, Object> fields, LoginUser loginUser) {
        return switch (actionType) {
            case "room_reservation" -> businessService.createReservation(reservation(fields), loginUser.getUserId());
            case "equipment_borrow" -> businessService.createBorrow(borrow(fields), loginUser.getUserId());
            case "equipment_repair" -> businessService.createMaintenanceOrder(maintenance(fields), loginUser.getUserId());
            case "material_application" -> memberCService.createMaterialApplication(material(fields), loginUser);
            case "safety_event" -> memberCService.createSafetyEvent(safety(fields), loginUser);
            default -> throw forbidden("该 AI 动作不在允许范围内");
        };
    }

    private Long requireCurrentWorkflowStep(Long workflowId, String stepKey, String actionType, LoginUser loginUser) {
        if (workflowId == null || stepKey == null || !WORKFLOW_STEPS.contains(stepKey)) throw badRequest("工作流步骤不正确");
        Map<String, Object> workflow = ownedWorkflow(workflowId, loginUser);
        if (!"in_progress".equals(workflow.get("status")) || !stepKey.equals(workflow.get("current_step"))) throw badRequest("请按流程顺序处理当前步骤");
        String expected = STEP_ACTIONS.get(stepKey);
        if (expected != null && !expected.equals(actionType)) throw badRequest("当前步骤动作类型不匹配");
        Long stepId = jdbcTemplate.queryForObject("SELECT id FROM ai_workflow_step WHERE workflow_id = ? AND step_key = ? AND status IN ('in_progress', 'awaiting_confirmation')", Long.class, workflowId, stepKey);
        if (stepId == null) throw badRequest("当前流程步骤不可执行");
        return stepId;
    }

    private void completeWorkflowStep(Long workflowId, Long stepId, Long actionId, String businessRef, Map<String, Object> result) {
        if (workflowId == null || stepId == null) return;
        Map<String, Object> step = jdbcTemplate.queryForMap("SELECT step_order FROM ai_workflow_step WHERE id = ?", stepId);
        int nextOrder = ((Number) step.get("step_order")).intValue() + 1;
        jdbcTemplate.update("UPDATE ai_workflow_step SET status = 'completed', action_audit_id = ?, business_ref = ?, result_json = CAST(? AS JSON), error_message = NULL WHERE id = ?",
            actionId, businessRef, json(result), stepId);
        List<Map<String, Object>> next = jdbcTemplate.queryForList("SELECT id, step_key FROM ai_workflow_step WHERE workflow_id = ? AND step_order = ?", workflowId, nextOrder);
        if (next.isEmpty()) return;
        jdbcTemplate.update("UPDATE ai_workflow_step SET status = 'in_progress' WHERE id = ?", next.get(0).get("id"));
        jdbcTemplate.update("UPDATE ai_workflow_instance SET current_step = ? WHERE id = ?", next.get(0).get("step_key"), workflowId);
    }

    private void failWorkflowStep(Long stepId, String message) {
        if (stepId != null) jdbcTemplate.update("UPDATE ai_workflow_step SET status = 'in_progress', error_message = ? WHERE id = ?", limit(message, 500), stepId);
    }

    private void requireAllowed(String actionType, LoginUser loginUser) {
        String userType = loginUser.getUserType();
        boolean requester = List.of("admin", "manager", "teacher", "student", "researcher").contains(userType);
        boolean safety = List.of("admin", "manager", "safety").contains(userType);
        if ((List.of("room_reservation", "equipment_borrow", "equipment_repair", "material_application").contains(actionType) && requester)
            || ("safety_event".equals(actionType) && safety)) return;
        throw forbidden("当前账号无权限查看或操作");
    }

    private void validateFields(String actionType, Map<String, Object> fields) {
        switch (actionType) {
            case "room_reservation" -> { required(fields, "roomId", "purpose", "startTime", "endTime", "participantCount"); validateTimeRange(fields); reservation(fields); }
            case "equipment_borrow" -> { required(fields, "equipmentId", "purpose", "startTime", "endTime"); validateTimeRange(fields); borrow(fields); }
            case "equipment_repair" -> { required(fields, "equipmentId", "faultDesc"); maintenance(fields); }
            case "material_application" -> { required(fields, "materialId", "quantity", "purpose"); material(fields); }
            case "safety_event" -> { required(fields, "eventType", "level", "description"); safety(fields); }
            default -> throw forbidden("该 AI 动作不在允许范围内");
        }
    }

    private ReservationRequest reservation(Map<String, Object> fields) {
        ReservationRequest request = new ReservationRequest();
        request.setRoomId(longValue(fields, "roomId")); request.setPurpose(text(fields, "purpose"));
        request.setStartTime(dateTime(fields, "startTime")); request.setEndTime(dateTime(fields, "endTime"));
        request.setParticipantCount(intValue(fields, "participantCount")); return request;
    }
    private BorrowRequest borrow(Map<String, Object> fields) {
        BorrowRequest request = new BorrowRequest(); request.setEquipmentId(longValue(fields, "equipmentId")); request.setPurpose(text(fields, "purpose"));
        request.setStartTime(dateTime(fields, "startTime")); request.setEndTime(dateTime(fields, "endTime")); return request;
    }
    private MaintenanceOrderRequest maintenance(Map<String, Object> fields) {
        MaintenanceOrderRequest request = new MaintenanceOrderRequest(); request.setEquipmentId(longValue(fields, "equipmentId"));
        request.setFaultDesc(text(fields, "faultDesc")); request.setPriority(String.valueOf(fields.getOrDefault("priority", "normal"))); return request;
    }
    private MemberCRequests.MaterialApplicationRequest material(Map<String, Object> fields) {
        return new MemberCRequests.MaterialApplicationRequest(longValue(fields, "materialId"), null, new BigDecimal(String.valueOf(fields.get("quantity"))), text(fields, "purpose"));
    }
    private MemberCRequests.SafetyEventRequest safety(Map<String, Object> fields) {
        return new MemberCRequests.SafetyEventRequest(optionalLong(fields, "roomId"), text(fields, "eventType"), text(fields, "level"),
            String.valueOf(fields.getOrDefault("source", "manual")), text(fields, "description"));
    }

    private Map<String, Object> ownedAction(Long actionId, LoginUser loginUser) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("SELECT * FROM ai_action_audit WHERE id = ? AND user_id = ?", actionId, loginUser.getUserId());
        if (rows.isEmpty()) throw forbidden("当前账号无权限查看或操作"); return rows.get(0);
    }
    private Map<String, Object> ownedWorkflow(Long workflowId, LoginUser loginUser) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("SELECT * FROM ai_workflow_instance WHERE id = ? AND owner_id = ?", workflowId, loginUser.getUserId());
        if (rows.isEmpty()) throw forbidden("当前账号无权限查看或操作"); return rows.get(0);
    }
    private Map<String, Object> actionView(Long id, String actionNo, String type, Map<String, Object> fields, String summary, String status, Map<String, Object> result, String businessRef) {
        Map<String, Object> data = new LinkedHashMap<>(); data.put("id", id); data.put("actionNo", actionNo); data.put("actionType", type); data.put("fields", fields);
        data.put("summary", summary); data.put("status", status); data.put("warnings", List.of("确认后将提交业务申请，系统会再次校验资源和权限。"));
        data.put("result", result); data.put("businessRef", businessRef); return data;
    }
    private String summary(String actionType, Map<String, Object> fields) { return switch (actionType) {
        case "room_reservation" -> "提交场地预约：实验室 " + fields.get("roomId") + "，" + fields.get("startTime") + " 至 " + fields.get("endTime");
        case "equipment_borrow" -> "提交设备借用：设备 " + fields.get("equipmentId") + "，" + fields.get("startTime") + " 至 " + fields.get("endTime");
        case "equipment_repair" -> "提交设备报修：设备 " + fields.get("equipmentId");
        case "material_application" -> "提交耗材申请：耗材 " + fields.get("materialId") + "，数量 " + fields.get("quantity");
        case "safety_event" -> "提交安全事件：" + fields.get("eventType") + " / " + fields.get("level");
        default -> "AI 动作"; };
    }
    private Map<String, Object> readMap(Object value) {
        try {
            if (value == null) return Map.of();
            String source = value instanceof byte[] bytes ? new String(bytes, java.nio.charset.StandardCharsets.UTF_8) : String.valueOf(value);
            return objectMapper.readValue(source, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            return Map.of();
        }
    }
    private String json(Object value) { try { return objectMapper.writeValueAsString(value); } catch (JsonProcessingException e) { throw new IllegalStateException("AI 数据无法序列化", e); } }
    private static void required(Map<String, Object> fields, String... keys) { for (String key : keys) if (fields.get(key) == null || String.valueOf(fields.get(key)).isBlank()) throw badRequest("缺少字段：" + key); }
    private static Long longValue(Map<String, Object> fields, String key) { return Long.valueOf(String.valueOf(fields.get(key))); }
    private static Long optionalLong(Map<String, Object> fields, String key) { return fields.get(key) == null ? null : longValue(fields, key); }
    private static Integer intValue(Map<String, Object> fields, String key) { return Integer.valueOf(String.valueOf(fields.get(key))); }
    private static LocalDateTime dateTime(Map<String, Object> fields, String key) { return LocalDateTime.parse(String.valueOf(fields.get(key))); }
    private static void validateTimeRange(Map<String, Object> fields) {
        if (!dateTime(fields, "startTime").isBefore(dateTime(fields, "endTime"))) {
            throw badRequest("开始时间必须早于结束时间");
        }
    }
    private static LocalDateTime dateTimeValue(Object value) {
        if (value instanceof LocalDateTime dateTime) return dateTime;
        if (value instanceof java.sql.Timestamp timestamp) return timestamp.toLocalDateTime();
        if (value instanceof java.util.Date date) return new java.sql.Timestamp(date.getTime()).toLocalDateTime();
        return LocalDateTime.parse(String.valueOf(value));
    }
    private static String text(Map<String, Object> fields, String key) { return String.valueOf(fields.get(key)).trim(); }
    private static String businessRef(Map<String, Object> result) { for (String key : List.of("reservationNo", "borrowNo", "orderNo", "applyNo", "eventNo")) if (result.get(key) != null) return String.valueOf(result.get(key)); return null; }
    private static Long asLong(Object value) { return value instanceof Number number ? number.longValue() : value == null ? null : Long.valueOf(String.valueOf(value)); }
    private static String normalize(String value) { return value == null ? "" : value.trim().toLowerCase(Locale.ROOT); }
    private static String limit(String value, int max) { return value == null ? "" : value.substring(0, Math.min(value.length(), max)); }
    private static BusinessException badRequest(String message) { return new BusinessException(ErrorCode.BAD_REQUEST, message); }
    private static BusinessException forbidden(String message) { return new BusinessException(ErrorCode.FORBIDDEN, message); }
}
