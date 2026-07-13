package com.hd.lab.ai.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;

public record AiChatRequest(
    @NotBlank
    @Size(max = 2000)
    String message,
    String intent,
    @Valid
    List<ChatMessage> history,
    PageContext pageContext
) {

    public AiChatRequest(String message, List<ChatMessage> history, PageContext pageContext) {
        this(message, null, history, pageContext);
    }

    public record ChatMessage(
        String role,
        @Size(max = 1000)
        String content
    ) {
    }

    public record PageContext(
        String route,
        String title,
        String module,
        Map<String, Object> recordSummary
    ) {
    }
}
