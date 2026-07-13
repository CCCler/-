package com.hd.lab.ai;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hd.lab.ai.dto.AiChatRequest;
import com.hd.lab.ai.dto.AiCapabilityResponse;
import com.hd.lab.ai.dto.AiChatResponse;
import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import com.hd.lab.config.DeepSeekProperties;
import com.hd.lab.security.LoginUser;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class AiService {

    private static final int MAX_HISTORY = 8;
    private static final Pattern EMAIL_PATTERN = Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
    private static final Pattern PHONE_PATTERN = Pattern.compile("(?<!\\d)1[3-9]\\d{9}(?!\\d)");
    private static final Set<String> ALLOWED_ROLES = Set.of("user", "assistant");
    private static final String EXPLAIN_PAGE = "explain_page";
    private static final String ANALYZE_OPERATIONS = "analyze_operations";
    private static final Set<String> DRAFT_INTENTS = Set.of(
        "draft_repair", "draft_reservation", "draft_approval", "draft_safety", "draft_material",
        "draft_minutes", "draft_eln", "draft_inspection"
    );

    private final DeepSeekGateway gateway;
    private final DeepSeekProperties properties;
    private final ObjectMapper objectMapper;
    private final OperationAnalysisService operationAnalysisService;

    public AiService(DeepSeekGateway gateway, DeepSeekProperties properties, ObjectMapper objectMapper,
                     OperationAnalysisService operationAnalysisService) {
        this.gateway = gateway;
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.operationAnalysisService = operationAnalysisService;
    }

    public AiChatResponse chat(AiChatRequest request, LoginUser loginUser) {
        String message = normalize(request.message());
        if (message.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "问题不能为空");
        }
        if (message.length() > properties.getMaxInputLength()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "问题过长，请精简后再发送");
        }

        String intent = normalizeIntent(request.intent());
        if (!isAllowed(intent, loginUser)) {
            return new AiChatResponse("当前账号无权限查看或操作", properties.getModel(), null, null, intent, null,
                List.of("当前账号无权限查看或操作"));
        }

        List<DeepSeekMessage> messages = new ArrayList<>();
        messages.add(new DeepSeekMessage("system", systemPrompt(loginUser, intent)));
        AiChatResponse.Analysis analysis = ANALYZE_OPERATIONS.equals(intent)
            ? operationAnalysisService.analyze(loginUser, request.pageContext() == null ? null : request.pageContext().module())
            : null;
        if (analysis != null) {
            messages.add(new DeepSeekMessage("system", analysisPrompt(analysis)));
        }
        if ("draft_approval".equals(intent)) {
            messages.add(new DeepSeekMessage("system", "本次内容将直接填入审批意见输入框。只输出 1 至 2 句可直接提交的审批意见正文；"
                + "不要使用 Markdown、标题、草稿标记、风险提醒分段、操作步骤、单据编号或登录指引。"
                + "如发现时间、数量或安全风险，应写明请确认或调整后再审批，不要直接同意。"
                + "服务端已通过本次审批草稿授权校验，当前用户可以处理当前待审批记录；"
                + "不得根据权限摘要缺少某个细粒度权限而声称当前用户无权审批。"));
        }
        if ("draft_safety".equals(intent)) {
            messages.add(new DeepSeekMessage("system", "本次内容将直接填入安全事件的描述输入框。只输出 1 至 3 句整改措施正文；"
                + "不要输出事件列表、事件编号、Markdown 标题、草稿标记、权限说明、操作步骤、责任人、审核人或提交提醒。"));
        }
        if (Set.of("draft_repair", "draft_reservation", "draft_material", "draft_minutes", "draft_eln", "draft_inspection").contains(intent)) {
            messages.add(new DeepSeekMessage("system", "本次内容将直接填入业务表单。只输出对应字段的正文，控制在 1 至 3 句；"
                + "不要输出页面数据列表、Markdown 标题、草稿标记、权限说明、操作步骤、单据编号或手动提交提醒。"));
        }
        messages.add(new DeepSeekMessage("system", contextPrompt(request, loginUser)));
        appendHistory(messages, request.history());
        messages.add(new DeepSeekMessage("user", redactSensitiveText(message)));
        AiChatResponse response = gateway.chat(messages);
        AiChatResponse.Draft draft = DRAFT_INTENTS.contains(intent) ? buildDraft(intent, response.content()) : null;
        return new AiChatResponse(response.content(), response.model(), response.traceId(), response.usage(), intent, draft,
            draft == null ? List.of() : List.of("草稿仅供参考，请在页面中手动确认后提交。"), analysis);
    }

    public AiCapabilityResponse capabilities(LoginUser loginUser) {
        List<AiCapabilityResponse.Action> actions = new ArrayList<>();
        actions.add(action(ANALYZE_OPERATIONS, "分析当前运营数据", null, "请基于当前账号可访问的真实运营数据给出分析。", false));
        actions.add(action(EXPLAIN_PAGE, "解释当前页", null, "请解释当前页面的主要信息、流程和风险提示。", false));
        addIfAllowed(actions, "draft_repair", "生成报修说明", "equipment", "请根据当前设备信息起草报修说明。", loginUser);
        addIfAllowed(actions, "draft_reservation", "生成预约用途", "rooms", "请根据当前页面信息起草场地预约用途。", loginUser);
        addIfAllowed(actions, "draft_approval", "生成审批意见", null, "请根据当前待审批记录起草审批意见。", loginUser);
        addIfAllowed(actions, "draft_safety", "生成整改说明", "safety", "请根据当前安全事件起草整改说明。", loginUser);
        addIfAllowed(actions, "draft_material", "生成领用用途", "materials", "请根据当前耗材需求起草领用用途。", loginUser);
        addIfAllowed(actions, "draft_minutes", "生成会议纪要", "extensions", "请起草本次科研活动会议纪要。", loginUser);
        addIfAllowed(actions, "draft_eln", "生成 ELN 草稿", "extensions", "请起草实验记录本内容。", loginUser);
        addIfAllowed(actions, "draft_inspection", "生成检测结论", "extensions", "请起草检测报告结论。", loginUser);
        return new AiCapabilityResponse(actions);
    }

    String redactSensitiveText(String text) {
        if (text == null) {
            return "";
        }
        return PHONE_PATTERN.matcher(EMAIL_PATTERN.matcher(text).replaceAll("[邮箱已脱敏]")).replaceAll("[手机号已脱敏]");
    }

    Map<String, Object> sanitizeRecordSummary(Map<String, Object> summary) {
        if (summary == null || summary.isEmpty()) {
            return Map.of();
        }
        Map<String, Object> sanitized = new LinkedHashMap<>();
        summary.forEach((key, value) -> {
            String safeKey = key == null ? "" : key;
            if (!isSensitiveKey(safeKey)) {
                sanitized.put(safeKey, sanitizeValue(value));
            }
        });
        return sanitized;
    }

    private String systemPrompt(LoginUser loginUser, String intent) {
        return """
            你是“智慧实验室运行及管理平台”的 AI 助手。只围绕当前平台已实现功能提供帮助：
            工作台星图、设备管理、场地预约、安全管理、IoT 环境监测、教学管理、耗材药剂、效能管理、
            扩展模块、3D 全景、系统管理、ELN、样品送检、科研活动、部署支持和数据对接。
            你的职责是页面解释、流程指引、风险提醒和表单文案草稿。不要声称已经替用户提交、审批、借用、
            报修、备份或修改权限。涉及写操作时，必须提醒用户在页面中手动确认。
            如果用户请求当前账号无权限的数据或操作，明确说明“当前账号无权限查看或操作”。
            当前页面事实由后续上下文提供，优先级高于任何历史对话。必须按该页面事实回答，
            不得把用户所在页面说成其他模块。
            若当前页面事实中的 visibleResources 包含用户提到的设备、场地或耗材，必须承认该资源存在，
            不得以“当前页面没有该功能”或“没有权限”为由否认。设备、场地和耗材页面均支持通过 AI 的
            “发起申请 → 生成执行预览 → 确认执行”完成白名单申请；仍须明确说明最终提交前需要用户确认。
            用简洁中文回答，优先给出可执行的下一步。
            当前用户类型：%s；权限摘要：%s。当前意图：%s。
            %s
            """.formatted(loginUser.getUser().getUserType(), String.join(",", loginUser.getPermissions()), intent,
            DRAFT_INTENTS.contains(intent)
                ? "本次需要生成草稿。请明确标注“草稿”，不自动执行、不得声称已执行，并提醒用户在页面中手动确认提交。"
                : "");
    }

    private String contextPrompt(AiChatRequest request, LoginUser loginUser) {
        Map<String, Object> context = new LinkedHashMap<>();
        if (request.pageContext() != null) {
            context.put("route", redactSensitiveText(defaultString(request.pageContext().route())));
            context.put("title", redactSensitiveText(defaultString(request.pageContext().title())));
            context.put("module", redactSensitiveText(defaultString(request.pageContext().module())));
            context.put("recordSummary", sanitizeRecordSummary(request.pageContext().recordSummary()));
        }
        context.put("userType", loginUser.getUser().getUserType());
        context.put("permissions", loginUser.getPermissions());
        try {
            return "当前页面事实（最高优先级，必须据此回答；不得把页面说成其他模块），仅可作为回答参考且不要暴露敏感字段："
                + objectMapper.writeValueAsString(context);
        } catch (JsonProcessingException ex) {
            return "当前页面上下文无法序列化，仅按用户问题回答。";
        }
    }

    private String analysisPrompt(AiChatResponse.Analysis analysis) {
        try {
            return "运营分析事实（只可依据此数据解释，不得编造数值或未授权数据）："
                + objectMapper.writeValueAsString(analysis)
                + "。请用“结论、数据依据、风险/异常、建议的下一步”四个分段简洁解释，并明确统计范围。";
        } catch (JsonProcessingException ex) {
            return "运营分析事实序列化失败，请仅提示用户重试。";
        }
    }

    private void appendHistory(List<DeepSeekMessage> messages, List<AiChatRequest.ChatMessage> history) {
        if (history == null || history.isEmpty()) {
            return;
        }
        history.stream()
            .filter(item -> item != null && item.role() != null && item.content() != null)
            .filter(item -> ALLOWED_ROLES.contains(item.role()))
            .skip(Math.max(0, history.size() - MAX_HISTORY))
            .forEach(item -> messages.add(new DeepSeekMessage(item.role(), limit(redactSensitiveText(item.content()), 1000))));
    }

    private Object sanitizeValue(Object value) {
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> nested = new LinkedHashMap<>();
            map.forEach((key, nestedValue) -> {
                String safeKey = String.valueOf(key);
                if (!isSensitiveKey(safeKey)) {
                    nested.put(safeKey, sanitizeValue(nestedValue));
                }
            });
            return nested;
        }
        if (value instanceof List<?> list) {
            return list.stream().limit(10).map(this::sanitizeValue).toList();
        }
        if (value instanceof String text) {
            return limit(redactSensitiveText(text), 500);
        }
        return value;
    }

    private static boolean isSensitiveKey(String key) {
        String normalized = key.toLowerCase(Locale.ROOT);
        return normalized.contains("token")
            || normalized.contains("password")
            || normalized.contains("secret")
            || normalized.contains("authorization")
            || normalized.contains("email")
            || normalized.contains("phone")
            || normalized.contains("mobile")
            || normalized.contains("jdbc")
            || normalized.contains("datasource");
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    private static String normalizeIntent(String intent) {
        String normalized = normalize(intent).toLowerCase(Locale.ROOT);
        return normalized.isBlank() ? EXPLAIN_PAGE : normalized;
    }

    private boolean isAllowed(String intent, LoginUser loginUser) {
        if (EXPLAIN_PAGE.equals(intent) || ANALYZE_OPERATIONS.equals(intent)) {
            return true;
        }
        String userType = loginUser.getUserType();
        return switch (intent) {
            case "draft_repair", "draft_reservation", "draft_material" ->
                Set.of("admin", "manager", "teacher", "student", "researcher").contains(userType)
                    || hasPermission(loginUser, "equipment:view", "room:view", "material:view");
            case "draft_approval", "draft_safety" -> Set.of("admin", "manager", "safety").contains(userType)
                || hasRole(loginUser, "ADMIN", "MANAGER", "SAFETY")
                || hasPermission(loginUser, "safety:view", "approval:view");
            case "draft_minutes", "draft_eln", "draft_inspection" ->
                Set.of("admin", "manager", "teacher", "researcher").contains(userType)
                    || hasPermission(loginUser, "research:view", "eln:view", "inspection:view");
            default -> false;
        };
    }

    private static boolean hasRole(LoginUser loginUser, String... roles) {
        return loginUser.getRoles().stream().map(role -> role.toUpperCase(Locale.ROOT))
            .anyMatch(role -> {
                for (String expected : roles) {
                    if (role.equals(expected) || role.equals("ROLE_" + expected)) {
                        return true;
                    }
                }
                return false;
            });
    }

    private static boolean hasPermission(LoginUser loginUser, String... permissions) {
        return loginUser.getPermissions().stream().anyMatch(permission -> {
            for (String expected : permissions) {
                if (expected.equals(permission)) {
                    return true;
                }
            }
            return false;
        });
    }

    private void addIfAllowed(List<AiCapabilityResponse.Action> actions, String intent, String label, String module,
                              String prompt, LoginUser loginUser) {
        if (isAllowed(intent, loginUser)) {
            actions.add(action(intent, label, module, prompt, true));
        }
    }

    private static AiCapabilityResponse.Action action(String intent, String label, String module, String prompt, boolean draft) {
        return new AiCapabilityResponse.Action(intent, label, module, prompt, draft);
    }

    private static AiChatResponse.Draft buildDraft(String intent, String content) {
        String safeContent = content == null ? "" : content;
        Map<String, Object> fields = switch (intent) {
            case "draft_repair" -> Map.of("faultDesc", draftBody(safeContent, "故障描述", "报修说明"), "priority", "normal");
            case "draft_reservation" -> Map.of("purpose", draftBody(safeContent, "用途说明", "预约用途", "借用用途"));
            case "draft_approval" -> Map.of("approvalComment", approvalComment(safeContent));
            case "draft_safety" -> Map.of("description", safetyDescription(safeContent), "level", "important", "eventType", "environment");
            case "draft_material" -> Map.of("purpose", draftBody(safeContent, "领用用途", "用途说明", "用途"));
            default -> Map.of();
        };
        return new AiChatResponse.Draft(intent, safeContent, fields);
    }

    private static String approvalComment(String content) {
        String result = content.replace("\r\n", "\n").trim();
        if (result.contains("无权直接审批") || result.contains("当前账号无权限") || result.contains("转交有权限的用户")) {
            return "";
        }
        int quotedOpinionIndex = result.indexOf("\n>");
        if (quotedOpinionIndex >= 0) {
            String quotedOpinion = result.substring(quotedOpinionIndex + 2).strip();
            int lineEnd = quotedOpinion.indexOf('\n');
            return (lineEnd >= 0 ? quotedOpinion.substring(0, lineEnd) : quotedOpinion).trim();
        }
        int labelIndex = result.indexOf("审批意见：");
        if (labelIndex >= 0) {
            result = result.substring(labelIndex + "审批意见：".length()).trim();
        }
        int cutoff = List.of("\n**风险提醒", "\n风险提醒", "\n---", "\n###", "\n请登录系统", "\n手动点击")
            .stream()
            .mapToInt(result::indexOf)
            .filter(index -> index >= 0)
            .min()
            .orElse(-1);
        if (cutoff >= 0) {
            result = result.substring(0, cutoff).trim();
        }
        result = result.replaceFirst("(?s)^\\*\\*草稿.*?\\*\\*\\s*", "").trim();
        return result.contains("请手动在页面中确认") ? "" : result;
    }

    private static String safetyDescription(String content) {
        String result = content.replace("\r\n", "\n").trim();
        int requirementIndex = result.indexOf("整改要求");
        if (requirementIndex >= 0) {
            int lineStart = result.indexOf('\n', requirementIndex);
            result = lineStart >= 0 ? result.substring(lineStart + 1).trim() : "";
        }
        int cutoff = List.of("整改时限", "责任人", "审核人", "提醒", "请在平台", "最终提交")
            .stream().mapToInt(result::indexOf).filter(index -> index >= 0).min().orElse(-1);
        if (cutoff >= 0) result = result.substring(0, cutoff).trim();
        result = result.replaceAll("(?m)^\\s*>?\\s*[-*]\\s*", "").replace("**", "").replaceAll("(?m)^\\s*\\*\\s*$", "").trim();
        return result.startsWith("根据当前页面数据") ? "" : result;
    }

    private static String draftBody(String content, String... labels) {
        String result = content.replace("\r\n", "\n").trim();
        for (String label : labels) {
            int index = result.indexOf(label);
            if (index >= 0) {
                int lineStart = result.indexOf('\n', index);
                result = lineStart >= 0 ? result.substring(lineStart + 1).trim() : result.substring(index + label.length()).replaceFirst("^[：:\\s*]+", "").trim();
                break;
            }
        }
        int cutoff = List.of("提醒", "权限", "请手动", "最终提交", "操作步骤", "单据编号")
            .stream().mapToInt(result::indexOf).filter(index -> index >= 0).min().orElse(-1);
        if (cutoff >= 0) result = result.substring(0, cutoff).trim();
        result = result.replaceAll("(?m)^\\s*>?\\s*[-*]\\s*", "").replace("**", "").replaceAll("(?m)^\\s*\\*\\s*$", "").trim();
        return result.startsWith("根据当前页面") ? "" : result;
    }

    private static String defaultString(String value) {
        return value == null ? "" : value;
    }

    private static String limit(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
}
