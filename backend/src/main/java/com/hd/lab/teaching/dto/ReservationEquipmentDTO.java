package com.hd.lab.teaching.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ReservationEquipmentDTO(@NotNull Long equipmentId,@Min(1) int quantity) {
}
