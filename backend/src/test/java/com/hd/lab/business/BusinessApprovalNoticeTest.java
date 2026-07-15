package com.hd.lab.business;

import com.hd.lab.business.dto.ApprovalRequest;
import com.hd.lab.business.dto.BorrowRequest;
import com.hd.lab.business.dto.ReservationRequest;
import com.hd.lab.business.mapper.BusinessMapper;
import com.hd.lab.business.service.BusinessService;
import com.hd.lab.business.service.RoomAvailabilityGateway;
import com.hd.lab.notice.NoticeService;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BusinessApprovalNoticeTest {

    private final BusinessMapper mapper = mock(BusinessMapper.class);
    private final RoomAvailabilityGateway roomAvailabilityGateway = mock(RoomAvailabilityGateway.class);
    private final NoticeService noticeService = mock(NoticeService.class);
    private final BusinessService service = new BusinessService(mapper, roomAvailabilityGateway, noticeService, "http://localhost:5173");

    @Test
    void creatingEquipmentBorrowNotifiesReviewers() {
        when(mapper.countEquipmentById(6L)).thenReturn(1L);
        when(mapper.selectEquipmentStatus(6L)).thenReturn("available");
        when(mapper.countBorrowConflict(eq(6L), eq(time(1)), eq(time(2)))).thenReturn(0L);

        service.createBorrow(borrowRequest(), 4L);

        verify(noticeService).notifyPendingApproval(
            eq(4L), eq("设备借用"), startsWith("BR-"), eq(NoticeService.BORROW_APPROVAL_PENDING));
    }

    @Test
    void creatingRoomReservationNotifiesReviewers() {
        when(mapper.countRoomById(3L)).thenReturn(1L);

        service.createReservation(reservationRequest(), 4L);

        verify(noticeService).notifyPendingApproval(
            eq(4L), eq("场地预约"), startsWith("RR-"), eq(NoticeService.RESERVATION_APPROVAL_PENDING));
    }

    @Test
    void approvedEquipmentBorrowNotifiesTheApplicant() {
        when(mapper.selectBorrowNoticeTarget(8L)).thenReturn(Map.of(
            "receiverId", 4L,
            "applicationNo", "BR-20260715-001",
            "applicationName", "示波器"
        ));
        when(mapper.approveBorrow(8L, "approved", "可以领取", 1L)).thenReturn(1);

        Map<String, Object> result = service.approveBorrow(8L, approval("approved", "可以领取"), 1L);

        assertThat(result).containsEntry("id", 8L).containsEntry("status", "approved");
        verify(noticeService).resolvePendingApproval("BR-20260715-001", NoticeService.BORROW_APPROVAL_PENDING);
        verify(noticeService).notifyApprovalResult(4L, "设备借用", "BR-20260715-001：示波器", "approved", "可以领取");
    }

    @Test
    void rejectedRoomReservationNotifiesTheApplicant() {
        when(mapper.selectReservationNoticeTarget(9L)).thenReturn(Map.of(
            "receiverId", 4L,
            "applicationNo", "RR-20260715-001",
            "applicationName", "软件工程实验室 A302"
        ));
        when(mapper.approveReservation(9L, "rejected", "时间冲突", 1L)).thenReturn(1);

        service.approveReservation(9L, approval("rejected", "时间冲突"), 1L);

        verify(noticeService).resolvePendingApproval("RR-20260715-001", NoticeService.RESERVATION_APPROVAL_PENDING);
        verify(noticeService).notifyApprovalResult(4L, "场地预约", "RR-20260715-001：软件工程实验室 A302", "rejected", "时间冲突");
    }

    private static BorrowRequest borrowRequest() {
        BorrowRequest request = new BorrowRequest();
        request.setEquipmentId(6L);
        request.setStartTime(time(1));
        request.setEndTime(time(2));
        request.setPurpose("课程实验");
        return request;
    }

    private static ReservationRequest reservationRequest() {
        ReservationRequest request = new ReservationRequest();
        request.setRoomId(3L);
        request.setStartTime(time(1));
        request.setEndTime(time(2));
        request.setPurpose("课程实验");
        return request;
    }

    private static LocalDateTime time(int hour) {
        return LocalDateTime.of(2026, 7, 16, hour, 0);
    }

    private static ApprovalRequest approval(String status, String comment) {
        ApprovalRequest request = new ApprovalRequest();
        request.setStatus(status);
        request.setComment(comment);
        return request;
    }
}
