package com.hd.lab.teaching.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProcessEquipmentDTO(@NotNull Long equipmentId,@Min(1) int quantity,@Size(max=500) String remark) {
}
