package com.hd.lab.safetytraining.service;

import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import com.hd.lab.safetytraining.dto.SafetyTrainingConfirmRequest;
import com.hd.lab.safetytraining.dto.SafetyTrainingMaterialRequest;
import com.hd.lab.safetytraining.dto.SafetyTrainingProgressRequest;
import com.hd.lab.security.LoginUser;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class SafetyTrainingService {
    private final JdbcTemplate jdbc;

    public SafetyTrainingService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> materials(LoginUser user) {
        return jdbc.queryForList("""
            SELECT m.id, m.training_no AS trainingNo, m.title, m.category, m.risk_level AS riskLevel,
                   m.applicable_scope AS applicableScope, m.content, m.source_url AS sourceUrl,
                   m.source_note AS sourceNote, m.required_minutes AS requiredMinutes,
                   m.valid_days AS validDays, DATE_FORMAT(m.deadline, '%Y-%m-%d') AS deadline,
                   COALESCE(p.studied_minutes, 0) AS studiedMinutes,
                   m.status, DATE_FORMAT(m.published_at, '%Y-%m-%d %H:%i') AS publishedAt,
                   DATE_FORMAT(c.confirmed_at, '%Y-%m-%d %H:%i') AS confirmedAt,
                   DATE_FORMAT(c.expires_at, '%Y-%m-%d') AS expiresAt,
                   CASE
                     WHEN c.id IS NULL THEN 'not_started'
                     WHEN c.expires_at < CURDATE() THEN 'expired'
                     WHEN c.expires_at <= DATE_ADD(CURDATE(), INTERVAL 14 DAY) THEN 'expiring'
                     ELSE 'confirmed'
                   END AS accessStatus
            FROM safety_training_material m
            LEFT JOIN safety_training_commitment c ON c.material_id = m.id AND c.user_id = ? AND c.deleted = 0
            LEFT JOIN safety_training_progress p ON p.material_id = m.id AND p.user_id = ? AND p.deleted = 0
            WHERE m.deleted = 0 AND m.status = 'published'
            ORDER BY m.published_at DESC, m.id DESC
            """, user.getUserId(), user.getUserId());
    }

    public List<Map<String, Object>> records(LoginUser user) {
        if (canReview(user)) {
            return jdbc.queryForList("""
                SELECT u.id AS userId, '安全准入资格' AS title, u.real_name AS userName, u.username,
                       COUNT(m.id) AS requiredCount,
                       COALESCE(SUM(CASE WHEN c.id IS NOT NULL AND c.expires_at >= CURDATE() THEN 1 ELSE 0 END), 0) AS passedCount,
                       COALESCE(SUM(CASE WHEN p.studied_minutes >= m.required_minutes THEN 1 ELSE 0 END), 0) AS studiedCount,
                       CASE
                         WHEN COUNT(m.id) = 0 THEN 'not_started'
                         WHEN SUM(CASE WHEN c.id IS NOT NULL AND c.expires_at >= CURDATE() THEN 1 ELSE 0 END) = COUNT(m.id) THEN 'confirmed'
                         WHEN SUM(CASE WHEN c.id IS NOT NULL AND c.expires_at < CURDATE() THEN 1 ELSE 0 END) > 0 THEN 'expired'
                         ELSE 'not_started'
                       END AS status,
                       DATE_FORMAT(MAX(c.confirmed_at), '%Y-%m-%d %H:%i') AS confirmedAt,
                       DATE_FORMAT(MIN(c.expires_at), '%Y-%m-%d') AS expiresAt
                FROM sys_user u
                LEFT JOIN safety_training_material m ON m.deleted = 0 AND m.status = 'published' AND m.required_minutes > 0
                LEFT JOIN safety_training_commitment c ON c.material_id = m.id AND c.user_id = u.id AND c.deleted = 0
                LEFT JOIN safety_training_progress p ON p.material_id = m.id AND p.user_id = u.id AND p.deleted = 0
                WHERE u.deleted = 0 AND u.status = 'enabled' AND u.user_type = 'student'
                GROUP BY u.id, u.real_name, u.username
                ORDER BY status, u.id
                """);
        }
        return jdbc.queryForList("""
            SELECT c.id, m.training_no AS trainingNo, m.title, c.status,
                   DATE_FORMAT(c.confirmed_at, '%Y-%m-%d %H:%i') AS confirmedAt,
                   DATE_FORMAT(c.expires_at, '%Y-%m-%d') AS expiresAt, c.pledge_text AS pledgeText
            FROM safety_training_commitment c
            JOIN safety_training_material m ON m.id = c.material_id
            WHERE c.deleted = 0 AND c.user_id = ?
            ORDER BY c.confirmed_at DESC, c.id DESC
            """, user.getUserId());
    }

    public Map<String, Object> summary() {
        return jdbc.queryForMap("""
            SELECT
              (SELECT COUNT(*) FROM safety_training_material WHERE deleted = 0 AND status = 'published') AS materialCount,
              (SELECT COUNT(*) FROM safety_training_commitment WHERE deleted = 0 AND status = 'confirmed') AS confirmedCount,
              (SELECT COUNT(*) FROM safety_training_progress p JOIN safety_training_material m ON m.id = p.material_id WHERE p.deleted = 0 AND m.deleted = 0 AND m.required_minutes > 0 AND p.studied_minutes >= m.required_minutes) AS studiedCount,
              (SELECT COUNT(*) FROM safety_training_commitment WHERE deleted = 0 AND expires_at < CURDATE()) AS expiredCount,
              (SELECT COUNT(*) FROM sys_user WHERE deleted = 0 AND user_type = 'student' AND status = 'enabled') AS studentCount
            """);
    }

    public Map<String, Object> qualification(LoginUser user) {
        Map<String, Object> result = jdbc.queryForMap("""
            SELECT
              COUNT(m.id) AS requiredCount,
              COALESCE(SUM(CASE WHEN c.id IS NOT NULL AND c.expires_at >= CURDATE() THEN 1 ELSE 0 END), 0) AS passedCount,
              COALESCE(SUM(CASE WHEN p.studied_minutes >= m.required_minutes THEN 1 ELSE 0 END), 0) AS studiedCount
            FROM safety_training_material m
            LEFT JOIN safety_training_commitment c ON c.material_id = m.id AND c.user_id = ? AND c.deleted = 0
            LEFT JOIN safety_training_progress p ON p.material_id = m.id AND p.user_id = ? AND p.deleted = 0
            WHERE m.deleted = 0 AND m.status = 'published' AND m.required_minutes > 0
            """, user.getUserId(), user.getUserId());
        int required = asInt(result.get("requiredCount"));
        int passed = asInt(result.get("passedCount"));
        int studied = asInt(result.get("studiedCount"));
        return Map.of("qualified", required > 0 && passed >= required, "requiredCount", required, "passedCount", passed, "studiedCount", studied);
    }

    @Transactional
    public Map<String, Object> publish(SafetyTrainingMaterialRequest request, Long operatorId) {
        String no = nextNo();
        jdbc.update("""
            INSERT INTO safety_training_material
              (training_no, title, category, risk_level, applicable_scope, content, source_url, source_note,
               required_minutes, valid_days, deadline, status, published_at, created_by, updated_by)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'published', NOW(), ?, ?)
            """,
                no, request.title(), request.category(), nvl(request.riskLevel(), "general"),
                nvl(request.applicableScope(), "全体学生"), request.content(), request.sourceUrl(),
                request.sourceNote(), request.requiredMinutes() == null ? 360 : request.requiredMinutes(),
                request.validDays() == null ? 180 : request.validDays(), blankToNull(request.deadline()),
                operatorId, operatorId);
        return Map.of("trainingNo", no, "status", "published");
    }

    @Transactional
    public Map<String, Object> confirm(SafetyTrainingConfirmRequest request, LoginUser user) {
        Map<String, Object> material = jdbc.queryForMap("""
            SELECT id, title, required_minutes AS requiredMinutes, valid_days AS validDays
            FROM safety_training_material
            WHERE id = ? AND deleted = 0 AND status = 'published'
            """, request.materialId());
        int requiredMinutes = ((Number) material.getOrDefault("requiredMinutes", 0)).intValue();
        int studiedMinutes = jdbc.queryForObject("""
            SELECT COALESCE(MAX(studied_minutes), 0)
            FROM safety_training_progress
            WHERE material_id = ? AND user_id = ? AND deleted = 0
            """, Integer.class, request.materialId(), user.getUserId());
        if (requiredMinutes > 0 && studiedMinutes < requiredMinutes) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "学习时长未达标，暂不能确认承诺");
        }
        int validDays = ((Number) material.getOrDefault("validDays", 180)).intValue();
        LocalDate expiresAt = LocalDate.now().plusDays(validDays);
        jdbc.update("""
            INSERT INTO safety_training_commitment
              (material_id, user_id, pledge_text, confirmed_at, expires_at, status, created_by, updated_by)
            VALUES (?, ?, ?, NOW(), ?, 'confirmed', ?, ?)
            ON DUPLICATE KEY UPDATE
              pledge_text = VALUES(pledge_text), confirmed_at = VALUES(confirmed_at),
              expires_at = VALUES(expires_at), status = 'confirmed', updated_by = VALUES(updated_by),
              updated_at = NOW(), deleted = 0
            """, request.materialId(), user.getUserId(), request.pledgeText(), expiresAt, user.getUserId(), user.getUserId());
        return Map.of("materialId", request.materialId(), "status", "confirmed", "expiresAt", expiresAt.toString());
    }

    @Transactional
    public Map<String, Object> recordProgress(SafetyTrainingProgressRequest request, LoginUser user) {
        Integer requiredMinutes = jdbc.queryForObject("""
            SELECT required_minutes
            FROM safety_training_material
            WHERE id = ? AND deleted = 0 AND status = 'published'
            """, Integer.class, request.materialId());
        int required = requiredMinutes == null ? 0 : requiredMinutes;
        int minutes = Math.min(request.minutes(), 10);
        jdbc.update("""
            INSERT INTO safety_training_progress
              (material_id, user_id, studied_minutes, last_studied_at, created_by, updated_by)
            VALUES (?, ?, ?, NOW(), ?, ?)
            ON DUPLICATE KEY UPDATE
              studied_minutes = LEAST(studied_minutes + VALUES(studied_minutes), GREATEST(VALUES(studied_minutes), ?)),
              last_studied_at = NOW(), updated_by = VALUES(updated_by), updated_at = NOW(), deleted = 0
            """, request.materialId(), user.getUserId(), minutes, user.getUserId(), user.getUserId(), required);
        Integer studied = jdbc.queryForObject("""
            SELECT studied_minutes
            FROM safety_training_progress
            WHERE material_id = ? AND user_id = ? AND deleted = 0
            """, Integer.class, request.materialId(), user.getUserId());
        int studiedValue = studied == null ? 0 : studied;
        return Map.of("materialId", request.materialId(), "studiedMinutes", studiedValue, "requiredMinutes", required, "completed", required == 0 || studiedValue >= required);
    }

    private String nextNo() {
        return "SAFE-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    private boolean canManage(LoginUser user) {
        return user != null && user.getRoles().stream().anyMatch(role -> role.equals("ROLE_ADMIN") || role.equals("ROLE_LAB_MANAGER") || role.equals("ROLE_SAFETY"));
    }

    private boolean canReview(LoginUser user) {
        return user != null && user.getRoles().stream().anyMatch(role ->
            role.equals("ROLE_ADMIN") || role.equals("ROLE_LAB_MANAGER") || role.equals("ROLE_TEACHER") || role.equals("ROLE_SAFETY"));
    }

    private String nvl(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private int asInt(Object value) {
        return value instanceof Number number ? number.intValue() : 0;
    }

    @SuppressWarnings("unused")
    private BusinessException badRequest(String message) {
        return new BusinessException(ErrorCode.BAD_REQUEST, message);
    }
}
