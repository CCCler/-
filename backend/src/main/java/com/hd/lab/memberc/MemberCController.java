package com.hd.lab.memberc;

import com.hd.lab.audit.annotation.OperationAudit;
import com.hd.lab.audit.enums.AuditOperationType;
import com.hd.lab.common.ApiResponse;
import com.hd.lab.security.LoginUser;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class MemberCController {

    private final MemberCService service;

    public MemberCController(MemberCService service) {
        this.service = service;
    }

    @GetMapping("/dashboard/summary")
    public ApiResponse<List<Map<String, Object>>> dashboardSummary() {
        return ApiResponse.success(service.dashboardSummary());
    }

    @GetMapping("/dashboard/trends")
    public ApiResponse<Object> dashboardTrends() {
        return ApiResponse.success(service.dashboardTrends());
    }

    @GetMapping("/iot/devices")
    public ApiResponse<Map<String, Object>> iotDevices(@RequestParam(name = "page", defaultValue = "1") int page,
                                                       @RequestParam(name = "size", defaultValue = "20") int size) {
        return ApiResponse.success(service.listIotDevices(page, size));
    }

    @GetMapping("/iot/history")
    public ApiResponse<Map<String, Object>> iotHistory(@RequestParam(name = "roomId", required = false) Long roomId,
                                                       @RequestParam(name = "metric", required = false) String metric,
                                                       @RequestParam(name = "page", defaultValue = "1") int page,
                                                       @RequestParam(name = "size", defaultValue = "20") int size) {
        return ApiResponse.success(service.listIotHistory(roomId, metric, page, size));
    }

    @GetMapping("/iot/realtime")
    public ApiResponse<Map<String, Object>> iotRealtime(@RequestParam(name = "roomId", required = false) Long roomId,
                                                       @RequestParam(name = "roomCode", required = false) String roomCode) {
        return ApiResponse.success(service.iotRealtime(roomId, roomCode));
    }

    @PostMapping("/iot/readings")
    public ApiResponse<Map<String, Object>> createReading(@Valid @RequestBody MemberCRequests.SensorReadingRequest request) {
        return ApiResponse.success(service.createIotReading(request));
    }

    @PostMapping("/open/auth/token")
    public ApiResponse<Map<String, Object>> openAuthToken(@Valid @RequestBody MemberCRequests.OpenTokenRequest request) {
        return ApiResponse.success(service.createOpenToken(request));
    }

    @GetMapping("/open/labs")
    public ApiResponse<List<Map<String, Object>>> openLabs(
        @RequestHeader(name = "Authorization", required = false) String authorization) {
        return ApiResponse.success(service.openLabs(authorization));
    }

    @PostMapping("/open/iot/readings")
    public ApiResponse<Map<String, Object>> openIotReading(
        @Valid @RequestBody MemberCRequests.SensorReadingRequest request,
        @RequestHeader(name = "Authorization", required = false) String authorization) {
        return ApiResponse.success(service.createOpenIotReading(request, authorization));
    }

    @GetMapping("/iot/threshold-rules")
    public ApiResponse<Map<String, Object>> thresholdRules(@RequestParam(name = "page", defaultValue = "1") int page,
                                                          @RequestParam(name = "size", defaultValue = "20") int size) {
        return ApiResponse.success(service.listThresholdRules(page, size));
    }

    @PostMapping("/iot/rules")
    public ApiResponse<Map<String, Object>> createIotRule(@Valid @RequestBody MemberCRequests.ThresholdRuleRequest request,
                                                         @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(service.createThresholdRule(request, loginUser));
    }

    @GetMapping("/safety/events")
    public ApiResponse<Map<String, Object>> safetyEvents(@RequestParam(name = "page", defaultValue = "1") int page,
                                                        @RequestParam(name = "size", defaultValue = "20") int size) {
        return ApiResponse.success(service.listSafetyEvents(page, size));
    }

    @PostMapping("/safety/events")
    public ApiResponse<Map<String, Object>> createSafetyEvent(@Valid @RequestBody MemberCRequests.SafetyEventRequest request,
                                                             @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(service.createSafetyEvent(request, loginUser));
    }

    @PutMapping("/safety/events/{id}/assign")
    public ApiResponse<Map<String, Object>> assignSafetyEvent(@PathVariable("id") Long id,
                                                             @Valid @RequestBody MemberCRequests.AssignSafetyEventRequest request,
                                                             @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(service.assignSafetyEvent(id, request, loginUser));
    }

    @GetMapping("/safety/rectification-tasks")
    public ApiResponse<Map<String, Object>> rectificationTasks(@RequestParam(name = "page", defaultValue = "1") int page,
                                                              @RequestParam(name = "size", defaultValue = "20") int size) {
        return ApiResponse.success(service.listRectificationTasks(page, size));
    }

    @PostMapping("/safety/rectifications")
    public ApiResponse<Map<String, Object>> submitRectification(
        @Valid @RequestBody MemberCRequests.RectificationSubmitRequest request,
        @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(service.submitRectification(request, loginUser));
    }

    @GetMapping("/courses")
    public ApiResponse<Map<String, Object>> courses(@RequestParam(name = "page", defaultValue = "1") int page,
                                                   @RequestParam(name = "size", defaultValue = "20") int size) {
        return ApiResponse.success(service.listCourses(page, size));
    }

    @GetMapping("/experiment-tasks")
    public ApiResponse<Map<String, Object>> experimentTasks(@RequestParam(name = "page", defaultValue = "1") int page,
                                                           @RequestParam(name = "size", defaultValue = "20") int size) {
        return ApiResponse.success(service.listExperimentTasks(page, size));
    }

    @GetMapping("/experiment-submissions")
    public ApiResponse<Map<String, Object>> experimentSubmissions(@RequestParam(name = "page", defaultValue = "1") int page,
                                                                 @RequestParam(name = "size", defaultValue = "20") int size,
                                                                 @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(service.listExperimentSubmissions(page, size, loginUser));
    }

    @PostMapping("/experiment-submissions")
    public ApiResponse<Map<String, Object>> createExperimentSubmission(
        @Valid @RequestBody MemberCRequests.ExperimentSubmissionRequest request,
        @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(service.createExperimentSubmission(request, loginUser));
    }

    @GetMapping("/materials")
    public ApiResponse<Map<String, Object>> materials(@RequestParam(name = "page", defaultValue = "1") int page,
                                                     @RequestParam(name = "size", defaultValue = "20") int size) {
        return ApiResponse.success(service.listMaterials(page, size));
    }

    @GetMapping("/materials/alerts")
    public ApiResponse<Map<String, Object>> materialAlerts(@RequestParam(name = "page", defaultValue = "1") int page,
                                                          @RequestParam(name = "size", defaultValue = "20") int size) {
        return ApiResponse.success(service.listMaterialAlerts(page, size));
    }

    @GetMapping("/material-applications")
    public ApiResponse<Map<String, Object>> materialApplications(@RequestParam(name = "page", defaultValue = "1") int page,
                                                                @RequestParam(name = "size", defaultValue = "20") int size,
                                                                @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(service.listMaterialApplications(page, size, loginUser));
    }

    @PostMapping("/material-applications")
    public ApiResponse<Map<String, Object>> createMaterialApplication(
        @Valid @RequestBody MemberCRequests.MaterialApplicationRequest request,
        @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(service.createMaterialApplication(request, loginUser));
    }

    @PutMapping("/material-applications/{id}/approve")
    @OperationAudit(module="material",action="approve_material",operationName="耗材审批",type=AuditOperationType.APPROVE,bizType="material_apply",bizIdExpression="#id")
    public ApiResponse<Map<String, Object>> approveMaterialApplication(
        @PathVariable("id") Long id,
        @Valid @RequestBody MemberCRequests.ApprovalRequest request,
        @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(service.approveMaterialApplication(id, request, loginUser));
    }

    @GetMapping("/efficiency/overview")
    public ApiResponse<Map<String, Object>> efficiencyOverview(
        @RequestParam(name = "date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ApiResponse.success(service.efficiencyOverview(date));
    }

    @GetMapping("/efficiency/equipment")
    public ApiResponse<Map<String, Object>> efficiencyEquipment() {
        return ApiResponse.success(service.efficiencyEquipment());
    }

    @GetMapping("/efficiency/rooms")
    public ApiResponse<Map<String, Object>> efficiencyRooms() {
        return ApiResponse.success(service.efficiencyRooms());
    }

    @PostMapping("/reports/export")
    @OperationAudit(module="efficiency",action="export_report",operationName="报告导出",type=AuditOperationType.EXPORT,bizType="efficiency_report",recordResponse=true)
    public ApiResponse<Map<String, Object>> exportReport(
        @RequestBody MemberCRequests.ReportExportRequest request,
        @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(service.exportReport(request, loginUser));
    }
}
