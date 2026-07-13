package com.hd.lab.teaching.vo;

public record EquipmentScanContextVO(
    Long processId,Long equipmentId,String assetNo,String equipmentName,String equipmentType,String equipmentStatus,
    Long roomId,String roomName,boolean allowed,String deniedReason,Long activeUsageId,String usageStatus
) {}
