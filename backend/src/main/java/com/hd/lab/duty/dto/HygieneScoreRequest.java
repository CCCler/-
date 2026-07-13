package com.hd.lab.duty.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record HygieneScoreRequest(
        @NotNull Long scheduleId,
        @NotNull @Min(0) @Max(100) Integer score,
        String comment
) { }
