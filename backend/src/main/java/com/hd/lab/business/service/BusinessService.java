package com.hd.lab.business.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.hd.lab.business.dto.ApprovalRequest;
import com.hd.lab.business.dto.BorrowRequest;
import com.hd.lab.business.dto.EquipmentRepairRequest;
import com.hd.lab.business.dto.MaintenanceOrderRequest;
import com.hd.lab.business.dto.PageResult;
import com.hd.lab.business.dto.ReservationRequest;
import com.hd.lab.business.dto.StatusRequest;
import com.hd.lab.business.mapper.BusinessMapper;
import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import com.hd.lab.notice.NoticeService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class BusinessService {

    private static final Set<String> APPROVAL_STATUSES = Set.of("approved", "rejected");
    private static final Set<String> MANUAL_EQUIPMENT_STATUSES = Set.of("available", "maintenance", "scrapped");
    private static final DateTimeFormatter NO_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final BusinessMapper businessMapper;
    private final RoomAvailabilityGateway roomAvailabilityGateway;
    private final NoticeService noticeService;
    private final String frontendBaseUrl;

    public BusinessService(BusinessMapper businessMapper, RoomAvailabilityGateway roomAvailabilityGateway, NoticeService noticeService,
                           @Value("${app.qrcode.frontend-base-url:http://localhost:5173}") String frontendBaseUrl) {
        this.businessMapper = businessMapper;
        this.roomAvailabilityGateway = roomAvailabilityGateway;
        this.noticeService = noticeService;
        this.frontendBaseUrl = frontendBaseUrl;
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

    @Transactional
    public byte[] generateEquipmentQrcode(Long id) {
        Map<String, Object> detail = equipmentDetail(id);
        String token = stringValue(detail.get("qrToken"));
        if (token == null || token.isBlank()) {
            token = nextToken();
        }
        String qrUrl = buildScanUrl(token);
        String qrImage = "/api/equipment/" + id + "/qrcode";
        businessMapper.updateEquipmentQrcode(id, token, qrUrl, qrImage);
        return createQrcodePng(qrUrl);
    }

    public Map<String, Object> scanEquipment(String token) {
        if (token == null || token.isBlank()) {
            throw badRequest("qr token is required");
        }
        Map<String, Object> equipment = businessMapper.selectEquipmentByQrToken(token);
        if (equipment == null) {
            throw notFound("equipment not found");
        }
        return equipment;
    }

    public List<Map<String, Object>> maintenanceHistory(Long id) {
        ensureEquipmentExists(id);
        return businessMapper.selectMaintenanceHistory(id);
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
        roomAvailabilityGateway.assertAvailableForOrdinary(request.getRoomId(), request.getStartTime(), request.getEndTime());
        String reservationNo = nextNo("RR");
        businessMapper.insertReservation(reservationNo, request, applicantId);
        noticeService.notifyPendingApproval(applicantId, "场地预约", reservationNo, NoticeService.RESERVATION_APPROVAL_PENDING);
        return Map.of("reservationNo", reservationNo, "status", "pending");
    }

    @Transactional
    public Map<String, Object> approveReservation(Long id, ApprovalRequest request, Long approveUserId) {
        String status = normalizeApprovalStatus(request.getStatus());
        Map<String, Object> target = businessMapper.selectReservationNoticeTarget(id);
        int rows = businessMapper.approveReservation(id, status, request.getComment(), approveUserId);
        if (rows == 0) {
            throw badRequest("reservation not found or already approved");
        }
        noticeApproval(target, "场地预约", NoticeService.RESERVATION_APPROVAL_PENDING, status, request.getComment());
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
        noticeService.notifyPendingApproval(applicantId, "设备借用", borrowNo, NoticeService.BORROW_APPROVAL_PENDING);
        return Map.of("borrowNo", borrowNo, "status", "pending");
    }

    @Transactional
    public Map<String, Object> approveBorrow(Long id, ApprovalRequest request, Long approveUserId) {
        String status = normalizeApprovalStatus(request.getStatus());
        Map<String, Object> target = businessMapper.selectBorrowNoticeTarget(id);
        int rows = businessMapper.approveBorrow(id, status, request.getComment(), approveUserId);
        if (rows == 0) {
            throw badRequest("borrow record not found or already approved");
        }
        noticeApproval(target, "设备借用", NoticeService.BORROW_APPROVAL_PENDING, status, request.getComment());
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
        if (!MANUAL_EQUIPMENT_STATUSES.contains(status)) {
            throw badRequest("borrowed status is calculated from approved borrow records and cannot be set manually");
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

    @Transactional
    public Map<String, Object> createEquipmentRepair(Long id, EquipmentRepairRequest request, Long operatorId) {
        MaintenanceOrderRequest maintenanceRequest = new MaintenanceOrderRequest();
        maintenanceRequest.setEquipmentId(id);
        maintenanceRequest.setFaultDesc(request.getFaultDesc());
        maintenanceRequest.setPriority(request.getPriority());
        return createMaintenanceOrder(maintenanceRequest, operatorId);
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

    private void noticeApproval(Map<String, Object> target, String applicationType, String pendingNoticeType,
                                String status, String comment) {
        if (target == null) {
            return;
        }
        Object receiver = target.get("receiverId");
        if (!(receiver instanceof Number number)) {
            return;
        }
        String applicationNo = String.valueOf(target.getOrDefault("applicationNo", "-"));
        String applicationName = String.valueOf(target.getOrDefault("applicationName", ""));
        noticeService.resolvePendingApproval(applicationNo, pendingNoticeType);
        noticeService.notifyApprovalResult(number.longValue(), applicationType, applicationNo + (applicationName.isBlank() ? "" : "：" + applicationName), status, comment);
    }

    private String nextToken() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    private String buildScanUrl(String token) {
        return UriComponentsBuilder.fromUriString(frontendBaseUrl)
            .pathSegment("device", "scan", token)
            .toUriString();
    }

    private byte[] createQrcodePng(String content) {
        try {
            QRCodeWriter writer = new QRCodeWriter();
            Map<EncodeHintType, Object> hints = Map.of(
                EncodeHintType.CHARACTER_SET, "UTF-8",
                EncodeHintType.MARGIN, 2
            );
            BitMatrix matrix = writer.encode(content, BarcodeFormat.QR_CODE, 360, 360, hints);
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", output);
            return output.toByteArray();
        } catch (WriterException | IOException exception) {
            throw badRequest("failed to generate equipment qrcode");
        }
    }

    private String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private BusinessException badRequest(String message) {
        return new BusinessException(ErrorCode.BAD_REQUEST, message);
    }

    private BusinessException notFound(String message) {
        return new BusinessException(ErrorCode.BAD_REQUEST, message);
    }
}
