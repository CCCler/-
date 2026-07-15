package com.hd.lab.teaching.dto;

import java.math.BigDecimal;

public record ProcessAttendanceDTO(
    BigDecimal latitude,
    BigDecimal longitude,
    BigDecimal accuracy,
    String address
) {
}
