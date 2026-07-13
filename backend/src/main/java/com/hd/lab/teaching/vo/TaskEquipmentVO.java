package com.hd.lab.teaching.vo;

public record TaskEquipmentVO(
    Long id,
    Long equipmentId,
    String equipmentName,
    String equipmentType,
    Integer requiredQuantity,
    String remark
) {
}
