package com.hd.lab.notice;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NoticeServiceTest {

    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final NoticeService service = new NoticeService(jdbc);

    @Test
    void pendingBorrowApplicationNotifiesEveryReviewer() {
        when(jdbc.queryForList(anyString(), eq(4L), eq(NoticeService.BORROW_APPROVAL_PENDING), eq(4L)))
            .thenReturn(List.of(
                Map.of("receiverId", 1L, "applicantName", "学生张三"),
                Map.of("receiverId", 2L, "applicantName", "学生张三")
            ));

        service.notifyPendingApproval(4L, "设备借用", "BR-20260715-001", NoticeService.BORROW_APPROVAL_PENDING);

        verify(jdbc).update(
            "INSERT INTO message_notice (receiver_id, title, content, notice_type, read_flag, created_at) VALUES (?, ?, ?, ?, 0, NOW())",
            1L,
            "设备借用申请待审核",
            "学生张三提交了设备借用申请（BR-20260715-001），请及时审核。",
            NoticeService.BORROW_APPROVAL_PENDING
        );
        verify(jdbc).update(
            "INSERT INTO message_notice (receiver_id, title, content, notice_type, read_flag, created_at) VALUES (?, ?, ?, ?, 0, NOW())",
            2L,
            "设备借用申请待审核",
            "学生张三提交了设备借用申请（BR-20260715-001），请及时审核。",
            NoticeService.BORROW_APPROVAL_PENDING
        );
    }

    @Test
    void resolvingApplicationRemovesItsPendingReviewerNotices() {
        service.resolvePendingApproval("RR-20260715-001", NoticeService.RESERVATION_APPROVAL_PENDING);

        verify(jdbc).update(
            "DELETE FROM message_notice WHERE notice_type = ? AND LOCATE(?, content) > 0",
            NoticeService.RESERVATION_APPROVAL_PENDING,
            "（RR-20260715-001）"
        );
    }
}
