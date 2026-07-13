package com.hd.lab.teaching.vo;

import java.time.LocalDateTime;
import java.util.List;

public record ReservationDetailVO(
    Long id,String reservationNo,Long taskId,String taskTitle,Long teacherId,String teacherName,
    Long classId,String className,Long roomId,String roomName,String roomLocation,Long roomReservationId,String roomReservationStatus,
    LocalDateTime startTime,LocalDateTime endTime,Integer studentCount,
    String status,String applyReason,Long approveUserId,String approveUserName,LocalDateTime approveTime,
    String approveComment,Integer version,LocalDateTime createdAt,LocalDateTime updatedAt,List<ReservationEquipmentVO> equipments
) {
}
