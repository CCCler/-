package com.hd.lab.safetytraining.controller;

import com.hd.lab.common.ApiResponse;
import com.hd.lab.safetytraining.dto.SafetyTrainingConfirmRequest;
import com.hd.lab.safetytraining.dto.SafetyTrainingMaterialRequest;
import com.hd.lab.safetytraining.dto.SafetyTrainingProgressRequest;
import com.hd.lab.safetytraining.service.SafetyTrainingService;
import com.hd.lab.security.LoginUser;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/safety-training")
public class SafetyTrainingController {
    private final SafetyTrainingService service;

    public SafetyTrainingController(SafetyTrainingService service) {
        this.service = service;
    }

    @GetMapping("/materials")
    public ApiResponse<List<Map<String, Object>>> materials(@AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(service.materials(user));
    }

    @GetMapping("/records")
    public ApiResponse<List<Map<String, Object>>> records(@AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(service.records(user));
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_LAB_MANAGER','ROLE_TEACHER','ROLE_SAFETY')")
    public ApiResponse<Map<String, Object>> summary() {
        return ApiResponse.success(service.summary());
    }

    @GetMapping("/qualification")
    public ApiResponse<Map<String, Object>> qualification(@AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(service.qualification(user));
    }

    @PostMapping("/materials")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_LAB_MANAGER','ROLE_SAFETY')")
    public ApiResponse<Map<String, Object>> publish(@Valid @RequestBody SafetyTrainingMaterialRequest request,
                                                    @AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(service.publish(request, user.getUserId()));
    }

    @PostMapping("/confirm")
    public ApiResponse<Map<String, Object>> confirm(@Valid @RequestBody SafetyTrainingConfirmRequest request,
                                                    @AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(service.confirm(request, user));
    }

    @PostMapping("/progress")
    public ApiResponse<Map<String, Object>> progress(@Valid @RequestBody SafetyTrainingProgressRequest request,
                                                     @AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(service.recordProgress(request, user));
    }
}
