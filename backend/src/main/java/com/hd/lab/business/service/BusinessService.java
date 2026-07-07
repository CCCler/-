package com.hd.lab.business.service;

import com.hd.lab.business.dto.ApprovalRequest;
import com.hd.lab.business.dto.BorrowRequest;
import com.hd.lab.business.dto.MaintenanceOrderRequest;
import com.hd.lab.business.dto.PageResult;
import com.hd.lab.business.dto.ReservationRequest;
import com.hd.lab.business.dto.StatusRequest;
import com.hd.lab.business.mapper.BusinessMapper;
import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class BusinessService {

    private static final Set<String> APPROVAL_STATUSES = Set.of("approved", "rejected");
    private static final Set<String> EQUIPMENT_STATUSES = Set.of("available", "borrowed", "maintenance", "scrapped");
    private static final DateTimeFormatter NO_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final BusinessMapper businessMapper;

    public BusinessService(BusinessMapper businessMapper) {
        this.businessMapper = businessMapper;
    }

    public PageResult<Map<String, Object>> listEquipment(String keyword, String status, long page, long size) {
        long safePage = normalizePage(page);
        long safeSize = normalizeSize(size);
        long total = businessMapper.countEquipment(keyword, status);
        List<Map<String, Object>> records = businessMapper.selectEquipmentPage(keyword, status, offset(safePage, safeSize), safeSize);
        return new PageResult<>(records, total, safePage, safeSize);
    }

    public Map<String, Object> equipmentDetail(Long id) {
        Map<String, Object> detail = businessMapper.selectEquipmentDetail(id);
        if (detail == null) {
            throw notFound("equipment not found");
        }
        return detail;
    }

    public PageResult<Map<String, Object>> listRooms(String keyword, String status, long page, long size) {
        long safePage = normalizePage(page);
        long safeSize = normalizeSize(size);
        long total = businessMapper.countRooms(keyword, status);
        List<Map<String, Object>> records = businessMapper.selectRoomPage(keyword, status, offset(safePage, safeSize), safeSize);
        return new PageResult<>(records, total, safePage, safeSize);
    }

    public Map<String, Object> roomDetail(Long id) {
        Map<String, Object> detail = businessMapper.selectRoomDetail(id);
        if (detail == null) {
            throw notFound("room not found");
        }
        detail.put("stations", businessMapper.selectStationsByRoomId(id));
        detail.put("schedules", businessMapper.selectSchedulesByRoomId(id));
        return detail;
    }

    public List<Map<String, Object>> availableRooms(LocalDateTime startTime, LocalDateTime endTime) {
        if ((startTime == null) != (endTime == null)) {
            throw badRequest("startTime and endTime must be provided together");
        }
        if (startTime != null) {
            validateTimeRange(startTime, endTime);
        }
        return businessMapper.selectAvailableRooms(startTime, endTime);
    }

    public List<Map<String, Object>> roomCalendar(Long roomId) {
        ensureRoomExists(roomId);
        return businessMapper.selectRoomCalendar(roomId);
    }

    public List<Map<String, Object>> pendingReservations(Long roomId) {
        if (roomId != null) {
            ensureRoomExists(roomId);
        }
        return businessMapper.selectPendingReservations(roomId);
    }

    @Transactional
    public Map<String, Object> createReservation(ReservationRequest request, Long applicantId) {
        validateTimeRange(request.getStartTime(), request.getEndTime());
        ensureRoomExists(request.getRoomId());
        if (businessMapper.countReservationConflict(request.getRoomId(), request.getStartTime(), request.getEndTime()) > 0) {
            throw badRequest("room reservation time conflicts with existing records");
        }
        String reservationNo = nextNo("RR");
        businessMapper.insertReservation(reservationNo, request, applicantId);
        return Map.of("reservationNo", reservationNo, "status", "pending");
    }

    @Transactional
    public Map<String, Object> approveReservation(Long id, ApprovalRequest request, Long approveUserId) {
        String status = normalizeApprovalStatus(request.getStatus());
        int rows = businessMapper.approveReservation(id, status, request.getComment(), approveUserId);
        if (rows == 0) {
            throw badRequest("reservation not found or already approved");
        }
        return Map.of("id", id, "status", status);
    }

    @Transactional
    public Map<String, Object> createBorrow(BorrowRequest request, Long applicantId) {
        validateTimeRange(request.getStartTime(), request.getEndTime());
        ensureEquipmentExists(request.getEquipmentId());
        String equipmentStatus = businessMapper.selectEquipmentStatus(request.getEquipmentId());
        if (!"available".equals(equipmentStatus)) {
            throw badRequest("equipment is not available");
        }
        if (businessMapper.countBorrowConflict(request.getEquipmentId(), request.getStartTime(), request.getEndTime()) > 0) {
            throw badRequest("equipment borrow time conflicts with existing records");
        }
        String borrowNo = nextNo("BR");
        businessMapper.insertBorrow(borrowNo, request, applicantId);
        return Map.of("borrowNo", borrowNo, "status", "pending");
    }

    @Transactional
    public Map<String, Object> approveBorrow(Long id, ApprovalRequest request, Long approveUserId) {
        String status = normalizeApprovalStatus(request.getStatus());
        int rows = businessMapper.approveBorrow(id, status, request.getComment(), approveUserId);
        if (rows == 0) {
            throw badRequest("borrow record not found or already approved");
        }
        return Map.of("id", id, "status", status);
    }

    public List<Map<String, Object>> pendingBorrows(Long equipmentId) {
        if (equipmentId != null) {
            ensureEquipmentExists(equipmentId);
        }
        return businessMapper.selectPendingBorrows(equipmentId);
    }

    @Transactional
    public Map<String, Object> updateEquipmentStatus(Long id, StatusRequest request, Long operatorId) {
        String status = request.getStatus();
        if (!EQUIPMENT_STATUSES.contains(status)) {
            throw badRequest("unsupported equipment status");
        }
        int rows = businessMapper.updateEquipmentStatus(id, status, operatorId);
        if (rows == 0) {
            throw notFound("equipment not found");
        }
        return Map.of("id", id, "status", status);
    }

    @Transactional
    public Map<String, Object> createMaintenanceOrder(MaintenanceOrderRequest request, Long operatorId) {
        ensureEquipmentExists(request.getEquipmentId());
        String orderNo = nextNo("MO");
        businessMapper.insertMaintenanceOrder(orderNo, request, operatorId);
        businessMapper.updateEquipmentStatus(request.getEquipmentId(), "maintenance", operatorId);
        return Map.of("orderNo", orderNo, "status", "pending");
    }

    private void ensureRoomExists(Long roomId) {
        if (businessMapper.countRoomById(roomId) == 0) {
            throw notFound("room not found");
        }
    }

    private void ensureEquipmentExists(Long equipmentId) {
        if (businessMapper.countEquipmentById(equipmentId) == 0) {
            throw notFound("equipment not found");
        }
    }

    private void validateTimeRange(LocalDateTime startTime, LocalDateTime endTime) {
        if (startTime == null || endTime == null || !startTime.isBefore(endTime)) {
            throw badRequest("startTime must be before endTime");
        }
    }

    private String normalizeApprovalStatus(String status) {
        if (!APPROVAL_STATUSES.contains(status)) {
            throw badRequest("approval status must be approved or rejected");
        }
        return status;
    }

    private long normalizePage(long page) {
        return Math.max(page, 1);
    }

    private long normalizeSize(long size) {
        if (size < 1) {
            return 10;
        }
        return Math.min(size, 100);
    }

    private long offset(long page, long size) {
        return (page - 1) * size;
    }

    private String nextNo(String prefix) {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        return prefix + "-" + LocalDateTime.now().format(NO_TIME_FORMATTER) + "-" + suffix;
    }

    private BusinessException badRequest(String message) {
        return new BusinessException(ErrorCode.BAD_REQUEST, message);
    }

    private BusinessException notFound(String message) {
        return new BusinessException(ErrorCode.BAD_REQUEST, message);
    }
}
