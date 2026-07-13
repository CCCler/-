package com.hd.lab.teaching.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EquipmentQrScanDTO(@NotBlank @Size(max=64) String qrToken) {}
