package com.hd.lab.duty.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record DutyScheduleRequest(
        @NotNull Long areaId,
        @NotNull Long userId,
        @NotBlank String dutyDate
) { }
