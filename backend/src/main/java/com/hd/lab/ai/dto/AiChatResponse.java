package com.hd.lab.ai.dto;

import java.util.List;
import java.util.Map;

public record AiChatResponse(
    String content,
    String model,
    String traceId,
    Usage usage,
    String intent,
    Draft draft,
    List<String> warnings,
    Analysis analysis
) {

    public AiChatResponse(String content, String model, String traceId, Usage usage) {
        this(content, model, traceId, usage, null, null, List.of(), null);
    }

    public AiChatResponse(String content, String model, String traceId, Usage usage, String intent, Draft draft,
                          List<String> warnings) {
        this(content, model, traceId, usage, intent, draft, warnings, null);
    }

    public record Draft(
        String type,
        String content,
        Map<String, Object> fields
    ) {
    }

    public record Usage(
        Integer promptTokens,
        Integer completionTokens,
        Integer totalTokens
    ) {
    }

    public record Analysis(
        String conclusion,
        String timeRange,
        List<Metric> evidence,
        List<String> risks,
        List<String> suggestions,
        List<String> scopes
    ) {
    }

    public record Metric(
        String name,
        Object value,
        String range
    ) {
    }
}
