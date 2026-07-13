package com.hd.lab.inspection.controller;

import com.hd.lab.common.ApiResponse;
import com.hd.lab.inspection.dto.InspectionApplicationRequest;
import com.hd.lab.inspection.dto.InspectionReportRequest;
import com.hd.lab.inspection.dto.InspectionTaskAssignRequest;
import com.hd.lab.inspection.dto.SampleRequest;
import com.hd.lab.inspection.service.InspectionService;
import com.hd.lab.security.LoginUser;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class InspectionController {

    private final InspectionService inspectionService;

    public InspectionController(InspectionService inspectionService) {
        this.inspectionService = inspectionService;
    }

    @GetMapping("/samples")
    public ApiResponse<List<Map<String, Object>>> samples() {
        return ApiResponse.success(inspectionService.samples());
    }

    @GetMapping("/samples/{sampleNo}/full-detail")
    public ApiResponse<Map<String, Object>> sampleFullDetail(@PathVariable String sampleNo) {
        return ApiResponse.success(inspectionService.sampleFullDetail(sampleNo));
    }

    @DeleteMapping("/samples/{sampleNo}")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_LAB_MANAGER')")
    public ApiResponse<Void> deleteSample(@PathVariable String sampleNo) {
        inspectionService.deleteSample(sampleNo);
        return ApiResponse.success();
    }

    @PostMapping("/samples")
    @PreAuthorize("hasAnyRole('ROLE_RESEARCHER', 'ROLE_ADMIN', 'ROLE_LAB_MANAGER', 'ROLE_TEACHER', 'ROLE_STUDENT')")
    public ApiResponse<Map<String, Object>> createSample(@Valid @RequestBody SampleRequest request,
                                                          @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(inspectionService.createSample(request, loginUser.getUserId()));
    }

    @GetMapping("/inspection-applications")
    public ApiResponse<List<Map<String, Object>>> applications() {
        return ApiResponse.success(inspectionService.applications());
    }

    @PostMapping("/inspection-applications")
    @PreAuthorize("hasAnyRole('ROLE_RESEARCHER', 'ROLE_ADMIN', 'ROLE_LAB_MANAGER', 'ROLE_TEACHER', 'ROLE_STUDENT')")
    public ApiResponse<Map<String, Object>> createApplication(@Valid @RequestBody InspectionApplicationRequest request,
                                                               @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(inspectionService.createApplication(request, loginUser.getUserId()));
    }

    @GetMapping("/inspection-tasks")
    public ApiResponse<List<Map<String, Object>>> tasks() {
        return ApiResponse.success(inspectionService.tasks());
    }

    @PutMapping("/inspection-tasks/assign")
    @PreAuthorize("hasAnyRole('ROLE_LAB_MANAGER', 'ROLE_ADMIN')")
    public ApiResponse<Map<String, Object>> assignTask(@Valid @RequestBody InspectionTaskAssignRequest request,
                                                        @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(inspectionService.assignTaskByNo(request.getTaskNo(), request, loginUser.getUserId()));
    }

    @GetMapping("/inspection-reports")
    public ApiResponse<List<Map<String, Object>>> reports() {
        return ApiResponse.success(inspectionService.reports());
    }

    @PostMapping("/inspection-reports")
    public ApiResponse<Map<String, Object>> createReport(@Valid @RequestBody InspectionReportRequest request,
                                                          @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(inspectionService.createReport(request, loginUser));
    }
}
