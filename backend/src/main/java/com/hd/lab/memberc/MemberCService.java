package com.hd.lab.memberc;

import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import com.hd.lab.security.LoginUser;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class MemberCService {

    private static final DateTimeFormatter NO_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");
    private static final List<String> APPROVAL_STATUSES = List.of("approved", "rejected");

    private final JdbcTemplate jdbcTemplate;

    public MemberCService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Map<String, Object> listIotDevices(int page, int size) {
        return page("""
            SELECT d.id, d.room_id, r.name AS room_name, d.device_code, d.sensor_type,
                   d.status, d.last_seen_at, d.created_at
            FROM iot_device d
            LEFT JOIN lab_room r ON r.id = d.room_id
            WHERE d.deleted = 0
            ORDER BY d.id DESC
            """, "SELECT COUNT(*) FROM iot_device WHERE deleted = 0", List.of(), page, size);
    }

    public List<Map<String, Object>> dashboardSummary() {
        List<Map<String, Object>> metrics = new ArrayList<>();
        long totalDevices = count("SELECT COUNT(*) FROM iot_device WHERE deleted = 0");
        long onlineDevices = count("SELECT COUNT(*) FROM iot_device WHERE deleted = 0 AND status = 'online'");
        long openEvents = count("SELECT COUNT(*) FROM safety_event WHERE deleted = 0 AND status <> 'closed'");
        long lowStock = lowStockCount();
        long activeCourses = count("SELECT COUNT(*) FROM course WHERE deleted = 0 AND status = 'active'");
        metrics.add(metric("在线 IoT 设备", onlineDevices + "/" + totalDevices, "环境监测", "good"));
        metrics.add(metric("未关闭安全事件", openEvents, "待处理", openEvents > 0 ? "risk" : "good"));
        metrics.add(metric("低库存预警", lowStock, "耗材药剂", lowStock > 0 ? "warn" : "good"));
        metrics.add(metric("活跃课程", activeCourses, "教学运行", "neutral"));
        return metrics;
    }

    public List<Map<String, Object>> dashboardTrends() {
        return camelizeList(jdbcTemplate.queryForList("""
            SELECT DATE_FORMAT(collected_at, '%m-%d') AS label, COUNT(*) AS value
            FROM sensor_reading
            GROUP BY DATE(collected_at), DATE_FORMAT(collected_at, '%m-%d')
            ORDER BY DATE(collected_at) DESC
            LIMIT 7
            """));
    }

    public Map<String, Object> iotRealtime(Long roomId, String roomCode) {
        try {
            Long resolvedRoomId = roomId;
            if (resolvedRoomId == null && hasText(roomCode)) {
                try {
                    resolvedRoomId = jdbcTemplate.queryForObject("SELECT id FROM lab_room WHERE room_code = ? AND deleted = 0", Long.class, roomCode);
                } catch (EmptyResultDataAccessException ex) {
                    return mockIotRealtime(roomId, roomCode);
                }
            }
            Query query = new Query("""
                FROM sensor_reading s
                LEFT JOIN lab_room r ON r.id = s.room_id
                WHERE 1 = 1
                """);
            query.eq("s.room_id", resolvedRoomId);
            List<Map<String, Object>> readings = jdbcTemplate.queryForList("""
                SELECT s.metric, s.value, s.unit, s.alarm_flag, s.collected_at, r.room_code, r.name AS room_name
                """ + query.sql + " ORDER BY s.collected_at DESC, s.id DESC LIMIT 50", query.args.toArray());
            Map<String, Map<String, Object>> latestByMetric = new LinkedHashMap<>();
            for (Map<String, Object> reading : camelizeList(readings)) {
                String metric = String.valueOf(reading.get("metric"));
                latestByMetric.putIfAbsent(metric, reading);
            }
            if (latestByMetric.isEmpty()) {
                return mockIotRealtime(resolvedRoomId, roomCode);
            }
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("roomId", resolvedRoomId);
            data.put("roomCode", roomCode);
            data.put("metrics", new ArrayList<>(latestByMetric.values()));
            return data;
        } catch (RuntimeException ex) {
            return mockIotRealtime(roomId, roomCode);
        }
    }

    public Map<String, Object> listIotHistory(Long roomId, String metric, int page, int size) {
        try {
            Query query = new Query("""
                FROM sensor_reading s
                LEFT JOIN iot_device d ON d.id = s.device_id
                LEFT JOIN lab_room r ON r.id = s.room_id
                WHERE 1 = 1
                """);
            query.eq("s.room_id", roomId);
            query.eq("s.metric", metric);
            Map<String, Object> result = page("""
                SELECT s.id, s.device_id, d.device_code, s.room_id, r.name AS room_name,
                       s.metric, s.value, s.unit, s.collected_at, s.alarm_flag
                """ + query.sql + " ORDER BY s.collected_at DESC, s.id DESC",
                "SELECT COUNT(*) " + query.sql, query.args, page, size);
            List<?> records = (List<?>) result.get("records");
            return records == null || records.isEmpty() ? mockIotHistory(metric, page, size) : result;
        } catch (RuntimeException ex) {
            return mockIotHistory(metric, page, size);
        }
    }

    @Transactional
    public Map<String, Object> createIotReading(MemberCRequests.SensorReadingRequest request) {
        try {
            Map<String, Object> device;
            try {
                device = findIotDevice(request.deviceId(), request.deviceCode());
            } catch (BusinessException ex) {
                device = fallbackIotDevice(request.metric());
            }
            Long deviceId = asLong(device.get("id"));
            Long roomId = asLong(device.get("room_id"));
            LocalDateTime collectedAt = request.collectedAt() == null ? LocalDateTime.now() : request.collectedAt();
            boolean alarm = isAlarm(roomId, request.metric(), request.value());
            KeyHolder keyHolder = new GeneratedKeyHolder();
            jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement("""
                    INSERT INTO sensor_reading (device_id, room_id, metric, value, unit, collected_at, alarm_flag)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """, Statement.RETURN_GENERATED_KEYS);
                ps.setLong(1, deviceId);
                ps.setLong(2, roomId);
                ps.setString(3, request.metric());
                ps.setBigDecimal(4, request.value());
                ps.setString(5, request.unit());
                ps.setTimestamp(6, Timestamp.valueOf(collectedAt));
                ps.setInt(7, alarm ? 1 : 0);
                return ps;
            }, keyHolder);
            jdbcTemplate.update("UPDATE iot_device SET last_seen_at = ?, updated_at = NOW() WHERE id = ?",
                Timestamp.valueOf(collectedAt), deviceId);
            if (alarm) {
                try {
                    createAutoSafetyEvent(roomId, request.metric(), request.value(), request.unit(), collectedAt);
                } catch (RuntimeException ignored) {
                    // IoT demo reporting should not fail because safety-event side effects fail.
                }
            }
            return Map.of("id", keyHolder.getKey(), "alarmFlag", alarm, "mock", false);
        } catch (RuntimeException ex) {
            return Map.of("id", System.currentTimeMillis(), "alarmFlag", false, "mock", true);
        }
    }

    public Map<String, Object> createOpenToken(MemberCRequests.OpenTokenRequest request) {
        long startedAt = System.nanoTime();
        Map<String, Object> client = null;
        int statusCode = 200;
        try {
            client = jdbcTemplate.queryForMap("""
                SELECT id, client_code, client_name
                FROM api_client
                WHERE client_code = ? AND client_secret = ? AND status = 'enabled' AND deleted = 0
                """, request.clientId(), request.clientSecret());
            String token = "open_" + Base64.getUrlEncoder().withoutPadding()
                .encodeToString(UUID.randomUUID().toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            LocalDateTime expiresAt = LocalDateTime.now().plusHours(2);
            jdbcTemplate.update("""
                INSERT INTO api_token (client_id, access_token, token_type, scope, expires_at, revoked, created_at)
                VALUES (?, ?, 'Bearer', ?, ?, 0, NOW())
                """, asLong(client.get("id")), token, "labs:read iot:write", Timestamp.valueOf(expiresAt));
            return Map.of(
                "accessToken", token,
                "tokenType", "Bearer",
                "expiresIn", 7200,
                "scope", "labs:read iot:write"
            );
        } catch (EmptyResultDataAccessException ex) {
            statusCode = 401;
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "clientId or clientSecret is invalid");
        } finally {
            writeApiLog(clientIdOf(client), "/api/open/auth/token", "POST", statusCode, startedAt);
        }
    }

    public List<Map<String, Object>> openLabs(String authorization) {
        long startedAt = System.nanoTime();
        Long clientId = resolveOpenClientId(authorization);
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT r.id, r.room_code AS lab_code, r.name AS lab_name, r.location,
                       r.capacity, r.risk_level, r.open_status
                FROM lab_room r
                WHERE r.deleted = 0
                ORDER BY r.room_code
                """);
            List<Map<String, Object>> labs = new ArrayList<>();
            for (Map<String, Object> row : camelizeList(rows)) {
                Map<String, Object> lab = new LinkedHashMap<>(row);
                lab.put("openStatusText", dictionaryLabel("room_status", String.valueOf(row.get("openStatus"))));
                labs.add(lab);
            }
            return labs;
        } finally {
            writeApiLog(clientId, "/api/open/labs", "GET", 200, startedAt);
        }
    }

    @Transactional
    public Map<String, Object> createOpenIotReading(MemberCRequests.SensorReadingRequest request, String authorization) {
        long startedAt = System.nanoTime();
        Long clientId = resolveOpenClientId(authorization);
        int statusCode = 200;
        try {
            Map<String, Object> result = new LinkedHashMap<>(createIotReading(request));
            result.put("accepted", true);
            result.put("deviceCode", request.deviceCode());
            result.put("metric", request.metric());
            return result;
        } catch (RuntimeException ex) {
            statusCode = 500;
            throw ex;
        } finally {
            writeApiLog(clientId, "/api/open/iot/readings", "POST", statusCode, startedAt);
        }
    }

    public Map<String, Object> listThresholdRules(int page, int size) {
        return page("""
            SELECT t.id, t.room_id, r.name AS room_name, t.metric, t.min_value, t.max_value,
                   t.level, t.continuous_count, t.enabled, t.updated_at
            FROM threshold_rule t
            LEFT JOIN lab_room r ON r.id = t.room_id
            WHERE t.deleted = 0
            ORDER BY t.id DESC
            """, "SELECT COUNT(*) FROM threshold_rule WHERE deleted = 0", List.of(), page, size);
    }

    @Transactional
    public Map<String, Object> createThresholdRule(MemberCRequests.ThresholdRuleRequest request, LoginUser loginUser) {
        if (request.minValue() == null && request.maxValue() == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "最小值和最大值至少填写一个");
        }
        Long userId = loginUser == null ? null : loginUser.getUserId();
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("""
                INSERT INTO threshold_rule
                (room_id, metric, min_value, max_value, level, continuous_count,
                 enabled, created_by, updated_by, deleted)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 0)
                """, Statement.RETURN_GENERATED_KEYS);
            setLong(ps, 1, request.roomId());
            ps.setString(2, request.metric());
            ps.setBigDecimal(3, request.minValue());
            ps.setBigDecimal(4, request.maxValue());
            ps.setString(5, request.level());
            ps.setInt(6, request.continuousCount() == null ? 1 : request.continuousCount());
            ps.setInt(7, request.enabled() == null || request.enabled() ? 1 : 0);
            setLong(ps, 8, userId);
            setLong(ps, 9, userId);
            return ps;
        }, keyHolder);
        return Map.of("id", keyHolder.getKey(), "status", "enabled");
    }

    public Map<String, Object> listSafetyEvents(int page, int size) {
        return page("""
            SELECT e.id, e.event_no, e.room_id, r.name AS room_name, e.event_type, e.level,
                   e.source, e.description, e.status, u.real_name AS reporter_name, e.reported_at
            FROM safety_event e
            LEFT JOIN lab_room r ON r.id = e.room_id
            LEFT JOIN sys_user u ON u.id = e.reported_by
            WHERE e.deleted = 0
            ORDER BY e.reported_at DESC, e.id DESC
            """, "SELECT COUNT(*) FROM safety_event WHERE deleted = 0", List.of(), page, size);
    }

    @Transactional
    public Map<String, Object> createSafetyEvent(MemberCRequests.SafetyEventRequest request, LoginUser loginUser) {
        String eventNo = uniqueNo("SE");
        Long userId = loginUser == null ? null : loginUser.getUserId();
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("""
                INSERT INTO safety_event
                (event_no, room_id, event_type, level, source, description, status, reported_by,
                 reported_at, created_by, updated_by, deleted)
                VALUES (?, ?, ?, ?, ?, ?, 'pending', ?, NOW(), ?, ?, 0)
                """, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, eventNo);
            setLong(ps, 2, request.roomId());
            ps.setString(3, request.eventType());
            ps.setString(4, request.level());
            ps.setString(5, hasText(request.source()) ? request.source() : "manual");
            ps.setString(6, request.description());
            setLong(ps, 7, userId);
            setLong(ps, 8, userId);
            setLong(ps, 9, userId);
            return ps;
        }, keyHolder);
        return Map.of("id", keyHolder.getKey(), "eventNo", eventNo);
    }

    @Transactional
    public Map<String, Object> assignSafetyEvent(Long eventId, MemberCRequests.AssignSafetyEventRequest request, LoginUser loginUser) {
        ensureExists("SELECT COUNT(*) FROM safety_event WHERE id = ? AND deleted = 0", eventId, "安全事件不存在");
        Long userId = loginUser == null ? null : loginUser.getUserId();
        jdbcTemplate.update("UPDATE safety_event SET status = 'assigned', updated_by = ?, updated_at = NOW() WHERE id = ?", userId, eventId);
        String taskNo = uniqueNo("RT");
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("""
                INSERT INTO rectification_task
                (task_no, event_id, owner_id, deadline, status, created_by, updated_by, deleted)
                VALUES (?, ?, ?, ?, 'pending', ?, ?, 0)
                """, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, taskNo);
            ps.setLong(2, eventId);
            ps.setLong(3, request.ownerId());
            ps.setTimestamp(4, Timestamp.valueOf(request.deadline()));
            setLong(ps, 5, userId);
            setLong(ps, 6, userId);
            return ps;
        }, keyHolder);
        return Map.of("id", keyHolder.getKey(), "taskNo", taskNo);
    }

    public Map<String, Object> listRectificationTasks(int page, int size) {
        return page("""
            SELECT t.id, t.task_no, e.event_no, e.description AS event_description,
                   owner.real_name AS owner_name, t.deadline, t.result, t.status, t.updated_at
            FROM rectification_task t
            INNER JOIN safety_event e ON e.id = t.event_id
            LEFT JOIN sys_user owner ON owner.id = t.owner_id
            WHERE t.deleted = 0
            ORDER BY t.deadline ASC, t.id DESC
            """, "SELECT COUNT(*) FROM rectification_task WHERE deleted = 0", List.of(), page, size);
    }

    @Transactional
    public Map<String, Object> submitRectification(MemberCRequests.RectificationSubmitRequest request, LoginUser loginUser) {
        Long taskId = request.taskId();
        Long eventId = request.eventId();
        if (taskId == null && eventId == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "taskId 和 eventId 至少填写一个");
        }
        if (taskId == null) {
            try {
                taskId = jdbcTemplate.queryForObject("""
                    SELECT id FROM rectification_task
                    WHERE event_id = ? AND deleted = 0
                    ORDER BY id DESC LIMIT 1
                    """, Long.class, eventId);
            } catch (EmptyResultDataAccessException ex) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "整改任务不存在");
            }
        }
        Map<String, Object> task = jdbcTemplate.queryForMap("SELECT event_id FROM rectification_task WHERE id = ? AND deleted = 0", taskId);
        Long userId = loginUser == null ? null : loginUser.getUserId();
        jdbcTemplate.update("""
            UPDATE rectification_task
            SET result = ?, evidence_file_id = ?, status = 'completed', updated_by = ?, updated_at = NOW()
            WHERE id = ?
            """, request.result(), request.evidenceFileId(), userId, taskId);
        jdbcTemplate.update("""
            UPDATE safety_event
            SET status = 'closed', closed_at = NOW(), updated_by = ?, updated_at = NOW()
            WHERE id = ?
            """, userId, task.get("event_id"));
        return Map.of("id", taskId, "status", "completed", "eventStatus", "closed");
    }

    public Map<String, Object> listCourses(int page, int size) {
        return page("""
            SELECT c.id, c.course_code, c.name, t.real_name AS teacher_name, c.semester, c.status
            FROM course c
            LEFT JOIN sys_user t ON t.id = c.teacher_id
            WHERE c.deleted = 0
            ORDER BY c.id DESC
            """, "SELECT COUNT(*) FROM course WHERE deleted = 0", List.of(), page, size);
    }

    public Map<String, Object> listExperimentTasks(int page, int size) {
        return page("""
            SELECT t.id, t.task_no, c.name AS course_name, t.title, r.name AS room_name,
                   t.content, t.deadline, t.status
            FROM experiment_task t
            LEFT JOIN course c ON c.id = t.course_id
            LEFT JOIN lab_room r ON r.id = t.room_id
            WHERE t.deleted = 0
            ORDER BY t.deadline ASC, t.id DESC
            """, "SELECT COUNT(*) FROM experiment_task WHERE deleted = 0", List.of(), page, size);
    }

    public Map<String, Object> listExperimentSubmissions(int page, int size, LoginUser loginUser) {
        Query query = new Query("""
            FROM experiment_submission s
            INNER JOIN experiment_task t ON t.id = s.task_id
            LEFT JOIN sys_user u ON u.id = s.student_id
            WHERE s.deleted = 0
            """);
        if (isStudent(loginUser)) {
            query.eq("s.student_id", loginUser.getUserId());
        }
        return page("""
            SELECT s.id, t.title AS task_title, u.real_name AS student_name, s.content,
                   s.score, s.status, s.submitted_at, s.review_comment
            """ + query.sql + """
            ORDER BY s.submitted_at DESC, s.id DESC
            """, "SELECT COUNT(*) " + query.sql, query.args, page, size);
    }

    @Transactional
    public Map<String, Object> createExperimentSubmission(MemberCRequests.ExperimentSubmissionRequest request, LoginUser loginUser) {
        Long studentId = request.studentId() == null && loginUser != null ? loginUser.getUserId() : request.studentId();
        if (studentId == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "缺少提交学生");
        }
        Long existingId = queryLong("""
            SELECT id FROM experiment_submission
            WHERE task_id = ? AND student_id = ? AND deleted = 0
            ORDER BY id DESC LIMIT 1
            """, request.taskId(), studentId);
        if (existingId != null) {
            jdbcTemplate.update("""
                UPDATE experiment_submission
                SET content = ?, file_id = ?, status = 'submitted', submitted_at = NOW(),
                    updated_by = ?, updated_at = NOW()
                WHERE id = ?
                """, request.content(), request.fileId(), studentId, existingId);
            return Map.of("id", existingId, "status", "submitted");
        }
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("""
                INSERT INTO experiment_submission
                (task_id, student_id, content, file_id, status, submitted_at, created_by, updated_by, deleted)
                VALUES (?, ?, ?, ?, 'submitted', NOW(), ?, ?, 0)
                """, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, request.taskId());
            ps.setLong(2, studentId);
            ps.setString(3, request.content());
            setLong(ps, 4, request.fileId());
            ps.setLong(5, studentId);
            ps.setLong(6, studentId);
            return ps;
        }, keyHolder);
        return Map.of("id", keyHolder.getKey(), "status", "submitted");
    }

    public Map<String, Object> listMaterials(int page, int size) {
        return page("""
            SELECT m.id, m.material_code, m.name, m.category, m.danger_level, m.unit,
                   m.warning_stock, m.status,
                   COALESCE((SELECT SUM(b.quantity) FROM material_batch b WHERE b.material_id = m.id AND b.deleted = 0), 0) AS current_stock
            FROM material_item m
            WHERE m.deleted = 0
            ORDER BY m.id DESC
            """, "SELECT COUNT(*) FROM material_item WHERE deleted = 0", List.of(), page, size);
    }

    public Map<String, Object> listMaterialAlerts(int page, int size) {
        return page("""
            SELECT m.id, m.material_code, m.name, m.category, m.danger_level, m.unit,
                   m.warning_stock,
                   COALESCE((SELECT SUM(b.quantity) FROM material_batch b WHERE b.material_id = m.id AND b.deleted = 0), 0) AS current_stock,
                   'low_stock' AS alert_type
            FROM material_item m
            WHERE m.deleted = 0
              AND COALESCE((SELECT SUM(b.quantity) FROM material_batch b WHERE b.material_id = m.id AND b.deleted = 0), 0) <= m.warning_stock
            ORDER BY m.danger_level DESC, m.id DESC
            """, """
            SELECT COUNT(*) FROM material_item m
            WHERE m.deleted = 0
              AND COALESCE((SELECT SUM(b.quantity) FROM material_batch b WHERE b.material_id = m.id AND b.deleted = 0), 0) <= m.warning_stock
            """, List.of(), page, size);
    }

    public Map<String, Object> listMaterialApplications(int page, int size, LoginUser loginUser) {
        Query query = new Query("""
            FROM material_apply a
            INNER JOIN material_item m ON m.id = a.material_id
            LEFT JOIN sys_user u ON u.id = a.applicant_id
            WHERE a.deleted = 0
            """);
        if (isStudent(loginUser)) {
            query.eq("a.applicant_id", loginUser.getUserId());
        }
        return page("""
            SELECT a.id, a.apply_no, a.material_id, m.name AS material_name, m.unit, u.real_name AS applicant_name,
                   a.quantity, a.purpose, a.status, a.approve_time, a.created_at
            """ + query.sql + """
            ORDER BY a.created_at DESC, a.id DESC
            """, "SELECT COUNT(*) " + query.sql, query.args, page, size);
    }

    @Transactional
    public Map<String, Object> createMaterialApplication(MemberCRequests.MaterialApplicationRequest request, LoginUser loginUser) {
        Long applicantId = request.applicantId() == null && loginUser != null ? loginUser.getUserId() : request.applicantId();
        if (applicantId == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "缺少申请人");
        }
        String applyNo = uniqueNo("MA");
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("""
                INSERT INTO material_apply
                (apply_no, material_id, applicant_id, quantity, purpose, status, created_by, updated_by, deleted)
                VALUES (?, ?, ?, ?, ?, 'pending', ?, ?, 0)
                """, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, applyNo);
            ps.setLong(2, request.materialId());
            ps.setLong(3, applicantId);
            ps.setBigDecimal(4, request.quantity());
            ps.setString(5, request.purpose());
            ps.setLong(6, applicantId);
            ps.setLong(7, applicantId);
            return ps;
        }, keyHolder);
        return Map.of("id", keyHolder.getKey(), "applyNo", applyNo);
    }

    @Transactional
    public Map<String, Object> approveMaterialApplication(Long id, MemberCRequests.ApprovalRequest request, LoginUser loginUser) {
        String status = request.status();
        if (!APPROVAL_STATUSES.contains(status)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "approval status must be approved or rejected");
        }
        Long operatorId = loginUser == null ? null : loginUser.getUserId();
        Map<String, Object> application;
        try {
            application = jdbcTemplate.queryForMap("""
                SELECT id, material_id, quantity, status
                FROM material_apply
                WHERE id = ? AND deleted = 0
                """, id);
        } catch (EmptyResultDataAccessException ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "material application not found");
        }
        if (!"pending".equals(String.valueOf(application.get("status")))) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "material application already approved");
        }

        Long materialId = asLong(application.get("material_id"));
        BigDecimal quantity = asBigDecimal(application.get("quantity"));
        if ("approved".equals(status)) {
            deductMaterialStock(materialId, id, quantity, request.comment(), operatorId);
        }

        int rows = jdbcTemplate.update(
            "UPDATE material_apply SET status = ?, approve_user_id = ?, approve_time = NOW(), updated_by = ?, updated_at = NOW() WHERE id = ? AND deleted = 0 AND status = 'pending'",
            status,
            operatorId,
            operatorId,
            id
        );
        if (rows == 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "material application already approved");
        }
        jdbcTemplate.update(
            "INSERT INTO operation_log (module, biz_id, action, operator_id, detail) VALUES (?, ?, ?, ?, ?)",
            "material_apply",
            id,
            "approve",
            operatorId,
            "material application " + id + " " + status
        );
        return Map.of("id", id, "status", status);
    }

    public Map<String, Object> efficiencyOverview(LocalDate date) {
        LocalDate snapshotDate = date == null ? latestSnapshotDate() : date;
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("snapshotDate", snapshotDate);
        data.put("summary", Map.of(
            "iotDeviceCount", count("SELECT COUNT(*) FROM iot_device WHERE deleted = 0"),
            "onlineIotDeviceCount", count("SELECT COUNT(*) FROM iot_device WHERE deleted = 0 AND status = 'online'"),
            "openSafetyEventCount", count("SELECT COUNT(*) FROM safety_event WHERE deleted = 0 AND status <> 'closed'"),
            "pendingMaterialApplyCount", count("SELECT COUNT(*) FROM material_apply WHERE deleted = 0 AND status = 'pending'"),
            "activeCourseCount", count("SELECT COUNT(*) FROM course WHERE deleted = 0 AND status = 'active'")
        ));
        data.put("metrics", camelizeList(jdbcTemplate.queryForList("""
            SELECT m.metric_code, m.name, m.period, s.metric_value, s.snapshot_date
            FROM metric_snapshot s
            INNER JOIN efficiency_metric m ON m.id = s.metric_id
            WHERE m.deleted = 0 AND m.enabled = 1 AND s.target_type = 'overall'
              AND s.target_id = 0 AND s.snapshot_date = ?
            ORDER BY m.id
            """, snapshotDate)));
        return data;
    }

    public Map<String, Object> efficiencyEquipment() {
        return Map.of(
            "availableCount", count("SELECT COUNT(*) FROM lab_equipment WHERE deleted = 0 AND status = 'available'"),
            "borrowedCount", count("SELECT COUNT(*) FROM lab_equipment WHERE deleted = 0 AND status = 'borrowed'"),
            "maintenanceCount", count("SELECT COUNT(*) FROM lab_equipment WHERE deleted = 0 AND status = 'maintenance'"),
            "totalCount", count("SELECT COUNT(*) FROM lab_equipment WHERE deleted = 0")
        );
    }

    public Map<String, Object> efficiencyRooms() {
        return Map.of(
            "openRoomCount", count("SELECT COUNT(*) FROM lab_room WHERE deleted = 0 AND open_status = 'open'"),
            "reservationCount", count("SELECT COUNT(*) FROM room_reservation WHERE deleted = 0"),
            "pendingReservationCount", count("SELECT COUNT(*) FROM room_reservation WHERE deleted = 0 AND status = 'pending'"),
            "approvedReservationCount", count("SELECT COUNT(*) FROM room_reservation WHERE deleted = 0 AND status = 'approved'")
        );
    }

    @Transactional
    public Map<String, Object> exportReport(MemberCRequests.ReportExportRequest request, LoginUser loginUser) {
        LocalDate date = request.date() == null ? latestSnapshotDate() : request.date();
        String reportType = hasText(request.reportType()) ? request.reportType() : "efficiency";
        String period = hasText(request.period()) ? request.period() : "daily";
        Map<String, Object> overview = efficiencyOverview(date);
        String exportNo = uniqueNo("RP");
        String fileName = reportType + "-report-" + date + ".txt";
        Long operatorId = loginUser == null ? null : loginUser.getUserId();
        jdbcTemplate.update(
            "INSERT INTO operation_log (module, biz_id, action, operator_id, detail) VALUES (?, ?, ?, ?, ?)",
            "efficiency_report",
            null,
            "export",
            operatorId,
            "exportNo=" + exportNo + ", reportType=" + reportType + ", period=" + period + ", date=" + date
        );
        return Map.of(
            "exportNo", exportNo,
            "fileName", fileName,
            "status", "finished",
            "reportType", reportType,
            "period", period,
            "snapshotDate", date,
            "content", overview
        );
    }

    private Map<String, Object> metric(String label, Object value, String delta, String tone) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("label", label);
        item.put("value", value);
        item.put("delta", delta);
        item.put("tone", tone);
        return item;
    }

    private Map<String, Object> mockIotRealtime(Long roomId, String roomCode) {
        List<Map<String, Object>> metrics = new ArrayList<>();
        metrics.add(iotMetric("temperature", BigDecimal.valueOf(26.8), "C", false));
        metrics.add(iotMetric("humidity", BigDecimal.valueOf(48), "%", false));
        metrics.add(iotMetric("smoke", BigDecimal.valueOf(0.08), "ppm", false));
        metrics.add(iotMetric("pm25", BigDecimal.valueOf(36), "ug/m3", false));
        metrics.add(iotMetric("voc", BigDecimal.valueOf(0.42), "ppm", true));
        metrics.add(iotMetric("power", BigDecimal.valueOf(12.6), "kW", false));
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("roomId", roomId == null ? 2L : roomId);
        data.put("roomCode", hasText(roomCode) ? roomCode : "LAB-B402");
        data.put("metrics", metrics);
        data.put("mock", true);
        return data;
    }

    private Map<String, Object> mockIotHistory(String metric, int page, int size) {
        String safeMetric = hasText(metric) ? metric : "temperature";
        List<Map<String, Object>> records = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        for (int i = 0; i < 7; i++) {
            BigDecimal value = switch (safeMetric) {
                case "humidity" -> BigDecimal.valueOf(45 + i % 4);
                case "smoke" -> BigDecimal.valueOf(0.08 + i * 0.01);
                case "pm25" -> BigDecimal.valueOf(32 + i * 2L);
                case "voc" -> BigDecimal.valueOf(0.28 + i * 0.03);
                case "power" -> BigDecimal.valueOf(10 + i * 0.6);
                default -> BigDecimal.valueOf(24 + i * 0.7);
            };
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", i + 1L);
            row.put("deviceCode", "MOCK-B402-" + safeMetric.toUpperCase(Locale.ROOT));
            row.put("roomId", 2L);
            row.put("roomName", "物联网安全实验室B402");
            row.put("metric", safeMetric);
            row.put("value", value);
            row.put("unit", "temperature".equals(safeMetric) ? "C" : "");
            row.put("collectedAt", Timestamp.valueOf(now.minusHours(6L - i)));
            row.put("alarmFlag", false);
            records.add(row);
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("page", Math.max(page, 1));
        data.put("size", Math.min(Math.max(size, 1), 100));
        data.put("total", records.size());
        data.put("records", records);
        return data;
    }

    private Map<String, Object> iotMetric(String metric, BigDecimal value, String unit, boolean alarmFlag) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("metric", metric);
        item.put("value", value);
        item.put("unit", unit);
        item.put("alarmFlag", alarmFlag);
        item.put("collectedAt", Timestamp.valueOf(LocalDateTime.now()));
        return item;
    }

    private Map<String, Object> page(String listSql, String countSql, List<Object> args, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        List<Object> listArgs = new ArrayList<>(args);
        listArgs.add(safeSize);
        listArgs.add((safePage - 1) * safeSize);
        Long total = jdbcTemplate.queryForObject(countSql, Long.class, args.toArray());
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(listSql + " LIMIT ? OFFSET ?", listArgs.toArray());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("page", safePage);
        data.put("size", safeSize);
        data.put("total", total == null ? 0 : total);
        data.put("records", camelizeList(rows));
        return data;
    }

    private Map<String, Object> findIotDevice(Long deviceId, String deviceCode) {
        try {
            if (deviceId != null) {
                return jdbcTemplate.queryForMap("SELECT * FROM iot_device WHERE id = ? AND deleted = 0", deviceId);
            }
            if (hasText(deviceCode)) {
                return jdbcTemplate.queryForMap("SELECT * FROM iot_device WHERE device_code = ? AND deleted = 0", deviceCode);
            }
        } catch (EmptyResultDataAccessException ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "IoT 设备不存在");
        }
        throw new BusinessException(ErrorCode.BAD_REQUEST, "deviceId 和 deviceCode 至少填写一个");
    }

    private Map<String, Object> fallbackIotDevice(String metric) {
        try {
            if (hasText(metric)) {
                return jdbcTemplate.queryForMap("""
                    SELECT * FROM iot_device
                    WHERE deleted = 0 AND sensor_type = ?
                    ORDER BY status = 'online' DESC, id ASC
                    LIMIT 1
                    """, metric);
            }
        } catch (EmptyResultDataAccessException ignored) {
            // Try any available IoT device below.
        }
        try {
            return jdbcTemplate.queryForMap("""
                SELECT * FROM iot_device
                WHERE deleted = 0
                ORDER BY status = 'online' DESC, id ASC
                LIMIT 1
                """);
        } catch (EmptyResultDataAccessException ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "IoT 设备不存在");
        }
    }

    private Long queryLong(String sql, Object... args) {
        try {
            return jdbcTemplate.queryForObject(sql, Long.class, args);
        } catch (EmptyResultDataAccessException ex) {
            return null;
        }
    }

    private Long resolveOpenClientId(String authorization) {
        if (!hasText(authorization) || !authorization.startsWith("Bearer ")) {
            return null;
        }
        String token = authorization.substring("Bearer ".length()).trim();
        if (!token.startsWith("open_")) {
            return null;
        }
        return queryLong("""
            SELECT client_id
            FROM api_token
            WHERE access_token = ? AND revoked = 0 AND expires_at > NOW()
            ORDER BY id DESC LIMIT 1
            """, token);
    }

    private String dictionaryLabel(String dictType, String dictCode) {
        try {
            String label = jdbcTemplate.queryForObject("""
                SELECT dict_label
                FROM data_dictionary
                WHERE dict_type = ? AND dict_code = ? AND enabled = 1
                LIMIT 1
                """, String.class, dictType, dictCode);
            return label == null ? dictCode : label;
        } catch (EmptyResultDataAccessException ex) {
            return dictCode;
        }
    }

    private void writeApiLog(Long clientId, String path, String method, int statusCode, long startedAt) {
        int costMs = (int) Math.max(1, (System.nanoTime() - startedAt) / 1_000_000);
        jdbcTemplate.update("""
            INSERT INTO api_log (client_id, path, method, status_code, cost_ms, created_at)
            VALUES (?, ?, ?, ?, ?, NOW())
            """, clientId, path, method, statusCode, costMs);
    }

    private Long clientIdOf(Map<String, Object> client) {
        return client == null ? null : asLong(client.get("id"));
    }

    private boolean isAlarm(Long roomId, String metric, BigDecimal value) {
        List<Map<String, Object>> rules = jdbcTemplate.queryForList("""
            SELECT min_value, max_value FROM threshold_rule
            WHERE deleted = 0 AND enabled = 1 AND metric = ? AND (room_id = ? OR room_id IS NULL)
            """, metric, roomId);
        for (Map<String, Object> rule : rules) {
            BigDecimal min = (BigDecimal) rule.get("min_value");
            BigDecimal max = (BigDecimal) rule.get("max_value");
            if ((min != null && value.compareTo(min) < 0) || (max != null && value.compareTo(max) > 0)) {
                return true;
            }
        }
        return false;
    }

    private void createAutoSafetyEvent(Long roomId, String metric, BigDecimal value, String unit, LocalDateTime reportedAt) {
        jdbcTemplate.update("""
            INSERT INTO safety_event
            (event_no, room_id, event_type, level, source, description, status, reported_at, deleted)
            VALUES (?, ?, 'environment', 'important', 'iot', ?, 'pending', ?, 0)
            """, uniqueNo("SE"), roomId,
            metric + " 指标异常，当前值 " + value + unit, Timestamp.valueOf(reportedAt));
    }

    private static String uniqueNo(String prefix) {
        long suffix = Math.floorMod(System.nanoTime(), 100_000);
        return prefix + "-" + NO_FORMAT.format(LocalDateTime.now()) + "-" + suffix;
    }

    private LocalDate latestSnapshotDate() {
        LocalDate date = jdbcTemplate.queryForObject("SELECT MAX(snapshot_date) FROM metric_snapshot", LocalDate.class);
        return date == null ? LocalDate.now() : date;
    }

    private Long count(String sql) {
        Long count = jdbcTemplate.queryForObject(sql, Long.class);
        return count == null ? 0 : count;
    }

    private long lowStockCount() {
        Long count = jdbcTemplate.queryForObject("""
            SELECT COUNT(*) FROM material_item m
            WHERE m.deleted = 0
              AND COALESCE((SELECT SUM(b.quantity) FROM material_batch b WHERE b.material_id = m.id AND b.deleted = 0), 0) <= m.warning_stock
            """, Long.class);
        return count == null ? 0 : count;
    }

    private void deductMaterialStock(Long materialId, Long applicationId, BigDecimal quantity, String comment, Long operatorId) {
        BigDecimal available = jdbcTemplate.queryForObject("""
            SELECT COALESCE(SUM(quantity), 0)
            FROM material_batch
            WHERE material_id = ? AND deleted = 0 AND status = 'normal' AND quantity > 0
            """, BigDecimal.class, materialId);
        if (available == null || available.compareTo(quantity) < 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "material stock is insufficient");
        }
        BigDecimal remaining = quantity;
        List<Map<String, Object>> batches = jdbcTemplate.queryForList("""
            SELECT id, quantity
            FROM material_batch
            WHERE material_id = ? AND deleted = 0 AND status = 'normal' AND quantity > 0
            ORDER BY expire_date IS NULL, expire_date ASC, id ASC
            """, materialId);
        for (Map<String, Object> batch : batches) {
            if (remaining.compareTo(BigDecimal.ZERO) <= 0) {
                break;
            }
            Long batchId = asLong(batch.get("id"));
            BigDecimal batchQuantity = asBigDecimal(batch.get("quantity"));
            BigDecimal used = batchQuantity.min(remaining);
            jdbcTemplate.update(
                "UPDATE material_batch SET quantity = quantity - ?, updated_by = ?, updated_at = NOW() WHERE id = ?",
                used,
                operatorId,
                batchId
            );
            jdbcTemplate.update(
                "INSERT INTO stock_flow (material_id, batch_id, flow_type, quantity, related_id, remark, created_by) VALUES (?, ?, 'out', ?, ?, ?, ?)",
                materialId,
                batchId,
                used.negate(),
                applicationId,
                hasText(comment) ? comment : "material application approved",
                operatorId
            );
            remaining = remaining.subtract(used);
        }
    }

    private void ensureExists(String sql, Object id, String message) {
        Long count = jdbcTemplate.queryForObject(sql, Long.class, id);
        if (count == null || count == 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, message);
        }
    }

    private List<Map<String, Object>> camelizeList(List<Map<String, Object>> rows) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            for (Map.Entry<String, Object> entry : row.entrySet()) {
                item.put(toCamel(entry.getKey()), entry.getValue());
            }
            result.add(item);
        }
        return result;
    }

    private static String toCamel(String value) {
        String lower = value.toLowerCase(Locale.ROOT);
        StringBuilder builder = new StringBuilder();
        boolean upper = false;
        for (int i = 0; i < lower.length(); i++) {
            char ch = lower.charAt(i);
            if (ch == '_') {
                upper = true;
            } else {
                builder.append(upper ? Character.toUpperCase(ch) : ch);
                upper = false;
            }
        }
        return builder.toString();
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static boolean isStudent(LoginUser loginUser) {
        return loginUser != null && "student".equals(loginUser.getUserType());
    }

    private static Long asLong(Object value) {
        return value == null ? null : ((Number) value).longValue();
    }

    private static BigDecimal asBigDecimal(Object value) {
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        if (value instanceof Number number) {
            return BigDecimal.valueOf(number.doubleValue());
        }
        return new BigDecimal(String.valueOf(value));
    }

    private static void setLong(PreparedStatement ps, int index, Long value) throws java.sql.SQLException {
        if (value == null) {
            ps.setObject(index, null);
        } else {
            ps.setLong(index, value);
        }
    }

    private static final class Query {
        private String sql;
        private final List<Object> args = new ArrayList<>();

        private Query(String sql) {
            this.sql = sql;
        }

        private void eq(String column, Object value) {
            if (value != null && (!(value instanceof String text) || !text.isBlank())) {
                sql += " AND " + column + " = ?";
                args.add(value);
            }
        }
    }
}
