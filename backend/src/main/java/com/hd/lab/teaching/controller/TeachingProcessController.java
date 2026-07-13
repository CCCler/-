package com.hd.lab.teaching.controller;

import com.hd.lab.audit.annotation.OperationAudit;
import com.hd.lab.audit.enums.AuditOperationType;
import com.hd.lab.business.dto.PageResult;
import com.hd.lab.common.ApiResponse;
import com.hd.lab.security.LoginUser;
import com.hd.lab.teaching.dto.ProcessEquipmentDTO;
import com.hd.lab.teaching.dto.ProcessQueryDTO;
import com.hd.lab.teaching.dto.ProcessStartDTO;
import com.hd.lab.teaching.dto.EquipmentQrScanDTO;
import com.hd.lab.teaching.service.TeachingProcessService;
import com.hd.lab.teaching.vo.ProcessDetailVO;
import com.hd.lab.teaching.vo.ProcessVO;
import com.hd.lab.teaching.vo.EquipmentScanContextVO;
import com.hd.lab.teaching.vo.PanoramaEquipmentContextVO;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/teaching/process")
public class TeachingProcessController {
    private final TeachingProcessService service;
    public TeachingProcessController(TeachingProcessService service){this.service=service;}

    @PostMapping("/start")
    @PreAuthorize("hasAuthority('teaching:process:start')")
    @OperationAudit(module="teaching",action="start_process",operationName="开始个人实验",type=AuditOperationType.CREATE,bizType="experiment_process",recordResponse=true)
    public ApiResponse<ProcessDetailVO> start(@Valid @RequestBody ProcessStartDTO dto,@AuthenticationPrincipal LoginUser user){return ApiResponse.success(service.start(dto,user));}

    @GetMapping("/my")
    @PreAuthorize("hasAuthority('teaching:process:view')")
    public ApiResponse<PageResult<ProcessVO>> mine(@RequestParam(name="page",defaultValue="1") int page,
        @RequestParam(name="size",defaultValue="20") int size,@RequestParam(name="status",required=false) String status,
        @AuthenticationPrincipal LoginUser user){return ApiResponse.success(service.mine(new ProcessQueryDTO(page,size,status),user));}

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('teaching:process:view')")
    public ApiResponse<ProcessDetailVO> detail(@PathVariable(name="id") Long id,@AuthenticationPrincipal LoginUser user){return ApiResponse.success(service.detail(id,user));}

    @PostMapping("/{id}/attendance")
    @PreAuthorize("hasAuthority('teaching:process:start')")
    @OperationAudit(module="teaching",action="process_attendance",operationName="实验过程签到",type=AuditOperationType.CREATE,bizType="experiment_attendance",bizIdExpression="#id")
    public ApiResponse<ProcessDetailVO> attendance(@PathVariable(name="id") Long id,@AuthenticationPrincipal LoginUser user){return ApiResponse.success(service.attendance(id,user));}

    @PostMapping("/{id}/finish")
    @PreAuthorize("hasAnyAuthority('teaching:process:start','teaching:process:manage')")
    @OperationAudit(module="teaching",action="finish_process",operationName="结束实验过程",type=AuditOperationType.UPDATE,bizType="experiment_process",bizIdExpression="#id")
    public ApiResponse<ProcessDetailVO> finish(@PathVariable(name="id") Long id,@AuthenticationPrincipal LoginUser user){return ApiResponse.success(service.finish(id,user));}

    @PostMapping("/{id}/equipment/start")
    @PreAuthorize("hasAnyAuthority('teaching:process:start','teaching:process:manage')")
    @OperationAudit(module="teaching",action="start_process_equipment",operationName="开始使用实验设备",type=AuditOperationType.CREATE,bizType="experiment_process_equipment",bizIdExpression="#id")
    public ApiResponse<ProcessDetailVO> startEquipment(@PathVariable(name="id") Long id,@Valid @RequestBody ProcessEquipmentDTO dto,@AuthenticationPrincipal LoginUser user){return ApiResponse.success(service.startEquipment(id,dto,user));}

    @PostMapping("/{id}/equipment/end")
    @PreAuthorize("hasAnyAuthority('teaching:process:start','teaching:process:manage')")
    @OperationAudit(module="teaching",action="end_process_equipment",operationName="结束使用实验设备",type=AuditOperationType.UPDATE,bizType="experiment_process_equipment",bizIdExpression="#id")
    public ApiResponse<ProcessDetailVO> endEquipment(@PathVariable(name="id") Long id,@Valid @RequestBody ProcessEquipmentDTO dto,@AuthenticationPrincipal LoginUser user){return ApiResponse.success(service.endEquipment(id,dto,user));}

    @GetMapping("/{id}/equipment/scan-context")
    @PreAuthorize("hasAuthority('teaching:process:view')")
    public ApiResponse<EquipmentScanContextVO> equipmentScanContext(@PathVariable(name="id") Long id,
        @RequestParam(name="qrToken") String qrToken,@AuthenticationPrincipal LoginUser user){return ApiResponse.success(service.scanContext(id,qrToken,user));}

    @PostMapping("/{id}/equipment/scan/start")
    @PreAuthorize("hasAnyAuthority('teaching:process:start','teaching:process:manage')")
    @OperationAudit(module="teaching",action="qr_equipment_start",operationName="扫码开始使用实验设备",type=AuditOperationType.CREATE,bizType="experiment_process_equipment",bizIdExpression="#id",recordRequest=false)
    public ApiResponse<EquipmentScanContextVO> scanStartEquipment(@PathVariable(name="id") Long id,
        @Valid @RequestBody EquipmentQrScanDTO dto,@AuthenticationPrincipal LoginUser user){return ApiResponse.success(service.scanStart(id,dto.qrToken(),user));}

    @PostMapping("/{id}/equipment/scan/end")
    @PreAuthorize("hasAnyAuthority('teaching:process:start','teaching:process:manage')")
    @OperationAudit(module="teaching",action="qr_equipment_end",operationName="扫码结束使用实验设备",type=AuditOperationType.UPDATE,bizType="experiment_process_equipment",bizIdExpression="#id",recordRequest=false)
    public ApiResponse<EquipmentScanContextVO> scanEndEquipment(@PathVariable(name="id") Long id,
        @Valid @RequestBody EquipmentQrScanDTO dto,@AuthenticationPrincipal LoginUser user){return ApiResponse.success(service.scanEnd(id,dto.qrToken(),user));}

    @GetMapping("/{processId}/equipment/{equipmentId}/context")
    @PreAuthorize("hasAuthority('teaching:process:view')")
    public ApiResponse<PanoramaEquipmentContextVO> panoramaEquipmentContext(
        @PathVariable(name="processId") Long processId,@PathVariable(name="equipmentId") Long equipmentId,
        @RequestParam(name="sceneId") Long sceneId,@AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(service.panoramaContext(processId,equipmentId,sceneId,user));
    }

    @PostMapping("/{processId}/equipment/{equipmentId}/panorama/start")
    @PreAuthorize("hasAnyAuthority('teaching:process:start','teaching:process:manage')")
    @OperationAudit(module="teaching",action="panorama_equipment_start",operationName="全景热点开始使用实验设备",type=AuditOperationType.CREATE,bizType="experiment_process_equipment",bizIdExpression="#processId")
    public ApiResponse<PanoramaEquipmentContextVO> panoramaStartEquipment(
        @PathVariable(name="processId") Long processId,@PathVariable(name="equipmentId") Long equipmentId,
        @RequestParam(name="sceneId") Long sceneId,@AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(service.panoramaStart(processId,equipmentId,sceneId,user));
    }

    @PostMapping("/{processId}/equipment/{equipmentId}/panorama/end")
    @PreAuthorize("hasAnyAuthority('teaching:process:start','teaching:process:manage')")
    @OperationAudit(module="teaching",action="panorama_equipment_end",operationName="全景热点结束使用实验设备",type=AuditOperationType.UPDATE,bizType="experiment_process_equipment",bizIdExpression="#processId")
    public ApiResponse<PanoramaEquipmentContextVO> panoramaEndEquipment(
        @PathVariable(name="processId") Long processId,@PathVariable(name="equipmentId") Long equipmentId,
        @RequestParam(name="sceneId") Long sceneId,@AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(service.panoramaEnd(processId,equipmentId,sceneId,user));
    }

    @GetMapping("/tasks/{taskId}")
    @PreAuthorize("hasAuthority('teaching:process:view')")
    public ApiResponse<PageResult<ProcessVO>> taskProcesses(@PathVariable(name="taskId") Long taskId,
        @RequestParam(name="page",defaultValue="1") int page,@RequestParam(name="size",defaultValue="20") int size,
        @RequestParam(name="status",required=false) String status,@AuthenticationPrincipal LoginUser user){return ApiResponse.success(service.taskProcesses(taskId,new ProcessQueryDTO(page,size,status),user));}
}
