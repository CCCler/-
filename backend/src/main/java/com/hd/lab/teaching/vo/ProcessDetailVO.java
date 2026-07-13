package com.hd.lab.teaching.vo;

import java.time.LocalDateTime;
import java.util.List;

public record ProcessDetailVO(Long id,String processNo,Long taskId,String taskTitle,Long studentId,String studentName,
    Long classId,String className,Long roomId,String roomName,Long roomManagerId,Long reservationId,String status,
    LocalDateTime startTime,LocalDateTime endTime,LocalDateTime actualStartTime,LocalDateTime actualEndTime,
    String remark,Integer version,ProcessAttendanceVO attendance,List<ProcessEquipmentVO> equipments,List<ProcessLogVO> logs) {}
