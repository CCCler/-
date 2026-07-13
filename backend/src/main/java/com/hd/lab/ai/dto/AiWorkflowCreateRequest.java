package com.hd.lab.ai.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.Map;

public record AiWorkflowCreateRequest(
    @NotBlank String title,
    Map<String, Object> input
) {
}
