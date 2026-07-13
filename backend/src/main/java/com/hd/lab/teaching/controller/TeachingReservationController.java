package com.hd.lab.teaching.controller;

import com.hd.lab.audit.annotation.OperationAudit;
import com.hd.lab.audit.enums.AuditOperationType;
import com.hd.lab.business.dto.PageResult;
import com.hd.lab.common.ApiResponse;
import com.hd.lab.security.LoginUser;
import com.hd.lab.teaching.dto.ReservationApproveDTO;
import com.hd.lab.teaching.dto.ReservationCreateDTO;
import com.hd.lab.teaching.dto.ReservationQueryDTO;
import com.hd.lab.teaching.service.TeachingReservationService;
import com.hd.lab.teaching.vo.ReservationDetailVO;
import com.hd.lab.teaching.vo.ReservationVO;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/teaching/reservations")
public class TeachingReservationController {
    private final TeachingReservationService service;
    public TeachingReservationController(TeachingReservationService service){this.service=service;}

    @PostMapping
    @PreAuthorize("hasAuthority('teaching:reservation:create')")
    @OperationAudit(module="teaching",action="create_reservation",operationName="创建教学实验预约",type=AuditOperationType.CREATE,bizType="experiment_reservation",recordResponse=true)
    public ApiResponse<ReservationDetailVO> create(@Valid @RequestBody ReservationCreateDTO dto,@AuthenticationPrincipal LoginUser user){return ApiResponse.success(service.create(dto,user));}

    @GetMapping("/my")
    @PreAuthorize("hasAuthority('teaching:reservation:view')")
    public ApiResponse<PageResult<ReservationVO>> mine(@RequestParam(name="page",defaultValue="1") int page,
        @RequestParam(name="size",defaultValue="20") int size,@RequestParam(name="status",required=false) String status,
        @RequestParam(name="startFrom",required=false) LocalDateTime startFrom,@RequestParam(name="startTo",required=false) LocalDateTime startTo,
        @AuthenticationPrincipal LoginUser user){return ApiResponse.success(service.mine(new ReservationQueryDTO(page,size,status,startFrom,startTo),user));}

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('teaching:reservation:view')")
    public ApiResponse<ReservationDetailVO> detail(@PathVariable(name="id") Long id,@AuthenticationPrincipal LoginUser user){return ApiResponse.success(service.detail(id,user));}

    @GetMapping("/pending")
    @PreAuthorize("hasAuthority('teaching:reservation:approve')")
    public ApiResponse<PageResult<ReservationVO>> pending(@RequestParam(name="page",defaultValue="1") int page,
        @RequestParam(name="size",defaultValue="20") int size,@AuthenticationPrincipal LoginUser user){return ApiResponse.success(service.pending(page,size,user));}

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('teaching:reservation:approve')")
    @OperationAudit(module="teaching",action="approve_reservation",operationName="审批通过教学预约",type=AuditOperationType.APPROVE,bizType="experiment_reservation",bizIdExpression="#id")
    public ApiResponse<ReservationDetailVO> approve(@PathVariable(name="id") Long id,@Valid @RequestBody ReservationApproveDTO dto,@AuthenticationPrincipal LoginUser user){return ApiResponse.success(service.approve(id,dto,user));}

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('teaching:reservation:approve')")
    @OperationAudit(module="teaching",action="reject_reservation",operationName="驳回教学预约",type=AuditOperationType.APPROVE,bizType="experiment_reservation",bizIdExpression="#id")
    public ApiResponse<ReservationDetailVO> reject(@PathVariable(name="id") Long id,@Valid @RequestBody ReservationApproveDTO dto,@AuthenticationPrincipal LoginUser user){return ApiResponse.success(service.reject(id,dto,user));}

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyAuthority('teaching:reservation:create','teaching:reservation:approve')")
    @OperationAudit(module="teaching",action="cancel_reservation",operationName="取消教学预约",type=AuditOperationType.UPDATE,bizType="experiment_reservation",bizIdExpression="#id")
    public ApiResponse<ReservationDetailVO> cancel(@PathVariable(name="id") Long id,@Valid @RequestBody ReservationApproveDTO dto,@AuthenticationPrincipal LoginUser user){return ApiResponse.success(service.cancel(id,dto,user));}
}
