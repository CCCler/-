package com.hd.lab.duty.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record DutyCheckinRequest(
        @NotNull Long scheduleId,
        @NotBlank String photoUrl,
        String remark
) { }
