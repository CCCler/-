package com.hd.lab.business.dto;

public record EquipmentQrReference(
    Long equipmentId,String assetNo,String equipmentName,String equipmentType,String equipmentStatus,
    Long roomId,String roomName
) {}
