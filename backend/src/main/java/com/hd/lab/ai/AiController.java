package com.hd.lab.ai;

import com.hd.lab.ai.dto.AiChatRequest;
import com.hd.lab.ai.dto.AiChatResponse;
import com.hd.lab.common.ApiResponse;
import com.hd.lab.security.LoginUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AiController {

    private final AiService aiService;

    public AiController(AiService aiService) {
        this.aiService = aiService;
    }

    @PostMapping("/api/ai/chat")
    public ApiResponse<AiChatResponse> chat(@Valid @RequestBody AiChatRequest request,
                                            @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(aiService.chat(request, loginUser));
    }
}
