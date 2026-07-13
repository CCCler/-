package com.hd.lab.teaching.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record TaskEquipmentDTO(
    Long equipmentId,
    @Size(max = 64) String equipmentType,
    @Min(1) int requiredQuantity,
    @Size(max = 500) String remark
) {
}
