package com.hd.lab.teaching.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProcessStartDTO(@NotNull Long taskId,Long reservationId,@Size(max=1000) String remark) {
}
