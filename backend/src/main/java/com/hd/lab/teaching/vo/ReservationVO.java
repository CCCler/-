package com.hd.lab.teaching.vo;

import java.time.LocalDateTime;

public record ReservationVO(
    Long id,String reservationNo,Long taskId,String taskTitle,Long teacherId,String teacherName,
    Long classId,String className,Long roomId,String roomName,Long roomReservationId,LocalDateTime startTime,LocalDateTime endTime,Integer studentCount,
    String status,String applyReason,LocalDateTime createdAt
) {
}
