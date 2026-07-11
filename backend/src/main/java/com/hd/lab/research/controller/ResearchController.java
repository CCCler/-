package com.hd.lab.research.controller;

import com.hd.lab.common.ApiResponse;
import com.hd.lab.research.dto.ResearchRequests;
import com.hd.lab.research.service.ResearchService;
import com.hd.lab.security.LoginUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/research")
public class ResearchController {

    private final ResearchService researchService;

    public ResearchController(ResearchService researchService) {
        this.researchService = researchService;
    }

    @GetMapping("/projects")
    @PreAuthorize("@researchAccess.canAccess(authentication, 'projects')")
    public ApiResponse<java.util.List<Map<String, Object>>> projects() {
        return ApiResponse.success(researchService.projects());
    }

    @PostMapping("/projects")
    @PreAuthorize("@researchAccess.canAccess(authentication, 'projects')")
    public ApiResponse<Map<String, Object>> createProject(
        @Valid @RequestBody ResearchRequests.ProjectCreateRequest request,
        @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(researchService.createProject(request, loginUser));
    }

    @GetMapping("/project-options")
    @PreAuthorize("@researchAccess.canAccess(authentication, 'activity-project-options')")
    public ApiResponse<java.util.List<Map<String, Object>>> projectOptions() {
        return ApiResponse.success(researchService.projectOptions());
    }

    @PostMapping("/activities")
    @PreAuthorize("@researchAccess.canAccess(authentication, 'activities')")
    public ApiResponse<Map<String, Object>> createActivity(
        @Valid @RequestBody ResearchRequests.ActivityCreateRequest request,
        @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(researchService.createActivity(request, loginUser));
    }

    @GetMapping("/activities")
    @PreAuthorize("@researchAccess.canAccess(authentication, 'activities')")
    public ApiResponse<java.util.List<Map<String, Object>>> activities() {
        return ApiResponse.success(researchService.activities());
    }

    @PutMapping("/activities/{id}/approve")
    @PreAuthorize("@researchAccess.canAccess(authentication, 'activity-approval')")
    public ApiResponse<Map<String, Object>> approveActivity(
        @PathVariable("id") Long id,
        @Valid @RequestBody ResearchRequests.ActivityApprovalRequest request,
        @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(researchService.approveActivity(id, request, loginUser));
    }

    @PostMapping("/outputs")
    @PreAuthorize("@researchAccess.canAccess(authentication, 'outputs')")
    public ApiResponse<Map<String, Object>> createOutput(
        @Valid @RequestBody ResearchRequests.OutputCreateRequest request,
        @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(researchService.createOutput(request, loginUser));
    }

    @GetMapping("/outputs")
    @PreAuthorize("@researchAccess.canAccess(authentication, 'outputs')")
    public ApiResponse<java.util.List<Map<String, Object>>> outputs() {
        return ApiResponse.success(researchService.outputs());
    }

    @PostMapping("/minutes")
    @PreAuthorize("@researchAccess.canAccess(authentication, 'minutes')")
    public ApiResponse<Map<String, Object>> createMinutes(
        @Valid @RequestBody ResearchRequests.MinutesCreateRequest request,
        @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(researchService.createMinutes(request, loginUser));
    }

    @GetMapping("/minutes")
    @PreAuthorize("@researchAccess.canAccess(authentication, 'minutes')")
    public ApiResponse<java.util.List<Map<String, Object>>> minutes() {
        return ApiResponse.success(researchService.minutes());
    }
}
