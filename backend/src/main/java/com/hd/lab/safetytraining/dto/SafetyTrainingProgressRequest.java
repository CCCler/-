package com.hd.lab.safetytraining.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record SafetyTrainingProgressRequest(
        @NotNull Long materialId,
        @NotNull @Min(1) @Max(10) Integer minutes
) {
}
