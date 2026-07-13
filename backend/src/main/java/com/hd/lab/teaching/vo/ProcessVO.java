package com.hd.lab.teaching.vo;

import java.time.LocalDateTime;

public record ProcessVO(Long id,String processNo,Long taskId,String taskTitle,Long studentId,String studentName,Long classId,String className,Long roomId,String roomName,Long reservationId,String status,LocalDateTime actualStartTime,LocalDateTime actualEndTime) {
}
