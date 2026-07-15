package com.hd.lab.notice;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class NoticeService {

    public static final String BORROW_APPROVAL_PENDING = "borrow_approve";
    public static final String RESERVATION_APPROVAL_PENDING = "reservation_approve";
    public static final String MATERIAL_APPROVAL_PENDING = "material_approve";
    private static final String APPROVAL_RESULT = "approval_result";

    private final JdbcTemplate jdbc;

    public NoticeService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void notifyPendingApproval(Long applicantId, String applicationType, String applicationNo,
                                      String noticeType) {
        if (applicantId == null || applicationNo == null || applicationNo.isBlank()) {
            return;
        }
        List<Map<String, Object>> reviewers = jdbc.queryForList("""
            SELECT DISTINCT reviewer.id AS receiverId, applicant.real_name AS applicantName
            FROM sys_user reviewer
            INNER JOIN sys_user_role ur ON ur.user_id = reviewer.id
            INNER JOIN sys_role r ON r.id = ur.role_id
            INNER JOIN sys_user applicant ON applicant.id = ? AND applicant.deleted = 0
            WHERE reviewer.deleted = 0
              AND reviewer.status = 'enabled'
              AND r.deleted = 0
              AND r.status = 'enabled'
              AND (r.role_code IN ('ROLE_ADMIN', 'ROLE_LAB_MANAGER')
                   OR (? = 'material_approve' AND r.role_code = 'ROLE_SAFETY'))
              AND reviewer.id <> ?
            """, applicantId, noticeType, applicantId);
        for (Map<String, Object> reviewer : reviewers) {
            Object receiver = reviewer.get("receiverId");
            if (!(receiver instanceof Number number)) {
                continue;
            }
            String applicantName = String.valueOf(reviewer.getOrDefault("applicantName", "申请人"));
            String title = applicationType + "申请待审核";
            String content = applicantName + "提交了" + applicationType + "申请（" + applicationNo + "），请及时审核。";
            jdbc.update("INSERT INTO message_notice (receiver_id, title, content, notice_type, read_flag, created_at) VALUES (?, ?, ?, ?, 0, NOW())",
                number.longValue(), title, content, noticeType);
        }
    }

    public void resolvePendingApproval(String applicationNo, String noticeType) {
        if (applicationNo == null || applicationNo.isBlank()) {
            return;
        }
        jdbc.update("DELETE FROM message_notice WHERE notice_type = ? AND LOCATE(?, content) > 0",
            noticeType, "（" + applicationNo + "）");
    }

    public void notifyApprovalResult(Long receiverId, String applicationType, String applicationNo,
                                      String status, String comment) {
        if (receiverId == null) {
            return;
        }
        boolean approved = "approved".equals(status);
        String title = applicationType + "申请" + (approved ? "已通过" : "被驳回");
        String content = "你的" + applicationType + "申请（" + applicationNo + "）审核" + (approved ? "通过。" : "未通过。");
        if (comment != null && !comment.isBlank()) {
            content += " 审核意见：" + comment.trim();
        }
        jdbc.update("INSERT INTO message_notice (receiver_id, title, content, notice_type, read_flag, created_at) VALUES (?, ?, ?, ?, 0, NOW())",
            receiverId, title, content, APPROVAL_RESULT);
    }

    public List<Map<String, Object>> list(Long receiverId, int requestedLimit) {
        int limit = Math.min(Math.max(requestedLimit, 1), 50);
        return jdbc.queryForList("""
            SELECT id, title, content, notice_type AS noticeType, read_flag AS readFlag,
                   DATE_FORMAT(created_at, '%Y-%m-%d %H:%i') AS createdAt
            FROM message_notice
            WHERE receiver_id = ?
            ORDER BY read_flag ASC, created_at DESC, id DESC
            LIMIT ?
            """, receiverId, limit);
    }

    public long unreadCount(Long receiverId) {
        Long count = jdbc.queryForObject(
            "SELECT COUNT(*) FROM message_notice WHERE receiver_id = ? AND read_flag = 0", Long.class, receiverId);
        return count == null ? 0 : count;
    }

    public void markRead(Long id, Long receiverId) {
        jdbc.update("UPDATE message_notice SET read_flag = 1 WHERE id = ? AND receiver_id = ?", id, receiverId);
    }

    public void markAllRead(Long receiverId) {
        jdbc.update("UPDATE message_notice SET read_flag = 1 WHERE receiver_id = ? AND read_flag = 0", receiverId);
    }
}
