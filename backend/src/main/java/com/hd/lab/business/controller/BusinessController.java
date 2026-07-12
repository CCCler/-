package com.hd.lab.business.controller;

import com.hd.lab.audit.annotation.OperationAudit;
import com.hd.lab.audit.enums.AuditOperationType;
import com.hd.lab.business.dto.ApprovalRequest;
import com.hd.lab.business.dto.BorrowRequest;
import com.hd.lab.business.dto.EquipmentRepairRequest;
import com.hd.lab.business.dto.MaintenanceOrderRequest;
import com.hd.lab.business.dto.PageResult;
import com.hd.lab.business.dto.ReservationRequest;
import com.hd.lab.business.dto.StatusRequest;
import com.hd.lab.business.service.BusinessService;
import com.hd.lab.common.ApiResponse;
import com.hd.lab.security.LoginUser;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class BusinessController {

    private final BusinessService businessService;

    public BusinessController(BusinessService businessService) {
        this.businessService = businessService;
    }

    @GetMapping("/equipment")
    public ApiResponse<PageResult<Map<String, Object>>> listEquipment(
        @RequestParam(name = "keyword", required = false) String keyword,
        @RequestParam(name = "status", required = false) String status,
        @RequestParam(name = "page", defaultValue = "1") long page,
        @RequestParam(name = "size", defaultValue = "10") long size) {
        return ApiResponse.success(businessService.listEquipment(keyword, status, page, size));
    }

    @GetMapping("/equipment/{id}")
    public ApiResponse<Map<String, Object>> equipmentDetail(@PathVariable("id") Long id) {
        return ApiResponse.success(businessService.equipmentDetail(id));
    }

    @GetMapping(value = "/equipment/{id}/qrcode", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> equipmentQrcode(@PathVariable("id") Long id) {
        return ResponseEntity.ok()
            .cacheControl(CacheControl.noCache())
            .contentType(MediaType.IMAGE_PNG)
            .body(businessService.generateEquipmentQrcode(id));
    }

    @GetMapping("/equipment/scan/{token}")
    public ApiResponse<Map<String, Object>> scanEquipment(@PathVariable("token") String token) {
        return ApiResponse.success(businessService.scanEquipment(token));
    }

    @GetMapping("/equipment/{id}/maintenance-history")
    public ApiResponse<List<Map<String, Object>>> maintenanceHistory(@PathVariable("id") Long id) {
        return ApiResponse.success(businessService.maintenanceHistory(id));
    }

    @PostMapping("/equipment/{id}/repair")
    public ApiResponse<Map<String, Object>> createEquipmentRepair(@PathVariable("id") Long id,
                                                                  @Valid @RequestBody EquipmentRepairRequest request,
                                                                  @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(businessService.createEquipmentRepair(id, request, loginUser.getUserId()));
    }

    @PostMapping("/equipment/borrow")
    public ApiResponse<Map<String, Object>> createBorrow(@Valid @RequestBody BorrowRequest request,
                                                         @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(businessService.createBorrow(request, loginUser.getUserId()));
    }

    @PutMapping("/equipment/borrow/{id}/approve")
    @OperationAudit(module="equipment",action="approve_borrow",operationName="设备借用审批",type=AuditOperationType.APPROVE,bizType="equipment_borrow",bizIdExpression="#id")
    public ApiResponse<Map<String, Object>> approveBorrow(@PathVariable("id") Long id,
                                                          @Valid @RequestBody ApprovalRequest request,
                                                          @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(businessService.approveBorrow(id, request, loginUser.getUserId()));
    }

    @GetMapping("/equipment/borrow/pending")
    public ApiResponse<List<Map<String, Object>>> pendingBorrows(
        @RequestParam(name = "equipmentId", required = false) Long equipmentId) {
        return ApiResponse.success(businessService.pendingBorrows(equipmentId));
    }

    @PutMapping("/equipment/{id}/status")
    public ApiResponse<Map<String, Object>> updateEquipmentStatus(@PathVariable("id") Long id,
                                                                  @Valid @RequestBody StatusRequest request,
                                                                  @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(businessService.updateEquipmentStatus(id, request, loginUser.getUserId()));
    }

    @PostMapping("/maintenance-orders")
    public ApiResponse<Map<String, Object>> createMaintenanceOrder(@Valid @RequestBody MaintenanceOrderRequest request,
                                                                   @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(businessService.createMaintenanceOrder(request, loginUser.getUserId()));
    }

    @GetMapping("/rooms")
    public ApiResponse<PageResult<Map<String, Object>>> listRooms(
        @RequestParam(name = "keyword", required = false) String keyword,
        @RequestParam(name = "status", required = false) String status,
        @RequestParam(name = "page", defaultValue = "1") long page,
        @RequestParam(name = "size", defaultValue = "10") long size) {
        return ApiResponse.success(businessService.listRooms(keyword, status, page, size));
    }

    @GetMapping("/rooms/available")
    public ApiResponse<List<Map<String, Object>>> availableRooms(
        @RequestParam(name = "startTime", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
        @RequestParam(name = "endTime", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime) {
        return ApiResponse.success(businessService.availableRooms(startTime, endTime));
    }

    @GetMapping("/rooms/{id}")
    public ApiResponse<Map<String, Object>> roomDetail(@PathVariable("id") Long id) {
        return ApiResponse.success(businessService.roomDetail(id));
    }

    @GetMapping("/rooms/{id}/calendar")
    public ApiResponse<List<Map<String, Object>>> roomCalendar(@PathVariable("id") Long id) {
        return ApiResponse.success(businessService.roomCalendar(id));
    }

    @GetMapping("/reservations/pending")
    public ApiResponse<List<Map<String, Object>>> pendingReservations(
        @RequestParam(name = "roomId", required = false) Long roomId) {
        return ApiResponse.success(businessService.pendingReservations(roomId));
    }

    @PostMapping("/reservations")
    public ApiResponse<Map<String, Object>> createReservation(@Valid @RequestBody ReservationRequest request,
                                                              @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(businessService.createReservation(request, loginUser.getUserId()));
    }

    @PutMapping("/reservations/{id}/approve")
    @OperationAudit(module="room",action="approve_reservation",operationName="实验室预约审批",type=AuditOperationType.APPROVE,bizType="room_reservation",bizIdExpression="#id")
    public ApiResponse<Map<String, Object>> approveReservation(@PathVariable("id") Long id,
                                                               @Valid @RequestBody ApprovalRequest request,
                                                               @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(businessService.approveReservation(id, request, loginUser.getUserId()));
    }
}
