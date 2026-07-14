package com.hd.lab.safetytraining.dto;

import jakarta.validation.constraints.NotBlank;

public record SafetyTrainingMaterialRequest(
        @NotBlank String title,
        @NotBlank String category,
        String riskLevel,
        String applicableScope,
        @NotBlank String content,
        String sourceUrl,
        String sourceNote,
        Integer requiredMinutes,
        Integer validDays,
        String deadline
) {
}
