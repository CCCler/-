package com.hd.lab.ai.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.Map;

public record AiActionPreviewRequest(
    @NotBlank String actionType,
    Map<String, Object> fields,
    Long workflowId,
    String stepKey
) {
}
