package com.hd.lab.teaching.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("experiment_reservation")
public record TeachingReservationEntity(
    Long id,String reservationNo,Long taskId,Long teacherId,Long classId,Long roomId,Long roomReservationId,LocalDateTime startTime,
    LocalDateTime endTime,Integer studentCount,String status,String applyReason,Long approveUserId,
    LocalDateTime approveTime,String approveComment,Integer version,LocalDateTime createdAt,
    LocalDateTime updatedAt,Long createdBy,Long updatedBy,Integer deleted
) {}
