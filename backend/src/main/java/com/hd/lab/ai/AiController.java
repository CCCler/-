package com.hd.lab.ai;

import com.hd.lab.ai.dto.AiChatRequest;
import com.hd.lab.ai.dto.AiChatResponse;
import com.hd.lab.ai.dto.AiCapabilityResponse;
import com.hd.lab.ai.dto.AiActionPreviewRequest;
import com.hd.lab.ai.dto.AiSafetyCheckRequest;
import com.hd.lab.ai.dto.AiWorkflowCreateRequest;
import com.hd.lab.ai.dto.AiWorkflowStepRequest;
import com.hd.lab.common.ApiResponse;
import com.hd.lab.security.LoginUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;
import java.util.Map;

@RestController
public class AiController {

    private final AiService aiService;
    private final AiActionService aiActionService;

    public AiController(AiService aiService, AiActionService aiActionService) {
        this.aiService = aiService;
        this.aiActionService = aiActionService;
    }

    @GetMapping("/api/ai/capabilities")
    public ApiResponse<AiCapabilityResponse> capabilities(@AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(aiService.capabilities(loginUser));
    }

    @PostMapping("/api/ai/chat")
    public ApiResponse<AiChatResponse> chat(@Valid @RequestBody AiChatRequest request,
                                            @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(aiService.chat(request, loginUser));
    }

    @PostMapping("/api/ai/actions/preview")
    public ApiResponse<Map<String, Object>> previewAction(@Valid @RequestBody AiActionPreviewRequest request,
                                                           @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(aiActionService.preview(request, loginUser));
    }

    @PostMapping("/api/ai/actions/{id}/confirm")
    public ApiResponse<Map<String, Object>> confirmAction(@PathVariable("id") Long id, @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(aiActionService.confirm(id, loginUser));
    }

    @PostMapping("/api/ai/actions/{id}/cancel")
    public ApiResponse<Map<String, Object>> cancelAction(@PathVariable("id") Long id, @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(aiActionService.cancel(id, loginUser));
    }

    @GetMapping("/api/ai/workflows")
    public ApiResponse<List<Map<String, Object>>> workflows(@AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(aiActionService.myWorkflows(loginUser));
    }

    @GetMapping("/api/ai/actions/audits")
    public ApiResponse<List<Map<String, Object>>> audits(@AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(aiActionService.audits(loginUser));
    }

    @PostMapping("/api/ai/workflows")
    public ApiResponse<Map<String, Object>> createWorkflow(@Valid @RequestBody AiWorkflowCreateRequest request,
                                                            @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(aiActionService.createWorkflow(request, loginUser));
    }

    @GetMapping("/api/ai/workflows/{id}")
    public ApiResponse<Map<String, Object>> workflowDetail(@PathVariable("id") Long id, @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(aiActionService.workflowDetail(id, loginUser));
    }

    @PostMapping("/api/ai/workflows/{id}/steps/{stepKey}")
    public ApiResponse<Map<String, Object>> updateWorkflowStep(@PathVariable("id") Long id, @PathVariable("stepKey") String stepKey,
                                                                @RequestBody AiWorkflowStepRequest request,
                                                                @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(aiActionService.updateWorkflowStep(id, stepKey, request, loginUser));
    }

    @PostMapping("/api/ai/workflows/{id}/safety-check")
    public ApiResponse<Map<String, Object>> confirmSafety(@PathVariable("id") Long id, @Valid @RequestBody AiSafetyCheckRequest request,
                                                           @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(aiActionService.confirmSafety(id, request, loginUser));
    }

    @PostMapping("/api/ai/workflows/{id}/cancel")
    public ApiResponse<Map<String, Object>> cancelWorkflow(@PathVariable("id") Long id, @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(aiActionService.cancelWorkflow(id, loginUser));
    }
}
