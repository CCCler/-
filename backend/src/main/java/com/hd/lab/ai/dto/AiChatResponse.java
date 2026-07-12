package com.hd.lab.ai.dto;

public record AiChatResponse(
    String content,
    String model,
    String traceId,
    Usage usage
) {

    public record Usage(
        Integer promptTokens,
        Integer completionTokens,
        Integer totalTokens
    ) {
    }
}
