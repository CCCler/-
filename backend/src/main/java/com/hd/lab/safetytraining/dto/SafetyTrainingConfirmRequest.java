package com.hd.lab.safetytraining.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SafetyTrainingConfirmRequest(
        @NotNull Long materialId,
        @NotBlank String pledgeText
) {
}
