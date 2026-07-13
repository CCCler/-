package com.hd.lab.teaching.vo;

import java.time.LocalDateTime;

public record ProcessEquipmentVO(Long id,Long equipmentId,String assetNo,String equipmentName,Long userId,String userName,Integer quantity,String status,LocalDateTime startTime,LocalDateTime endTime,String remark) {
}
