package com.hd.lab.teaching.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ReviewItemDTO(
    @NotBlank @Size(max=128) String itemName,
    @NotNull @DecimalMin(value="0.01") BigDecimal maxScore,
    @NotNull @DecimalMin(value="0.00") BigDecimal score,
    @Size(max=500) String comment
) {
}
