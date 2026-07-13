package com.hd.lab.teaching.vo;

public record PanoramaEquipmentContextVO(
    Long processId,Long equipmentId,String assetNo,String equipmentName,String equipmentType,String equipmentStatus,
    Long equipmentRoomId,Long processRoomId,Boolean allowed,String deniedReason,Long activeUsageId,String usageStatus,
    String usageSource,Boolean canStart,Boolean canEnd
) {}
