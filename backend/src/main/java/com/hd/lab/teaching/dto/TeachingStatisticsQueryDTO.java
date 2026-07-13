package com.hd.lab.teaching.dto;

import java.time.LocalDateTime;

public record TeachingStatisticsQueryDTO(
    Long courseId, Long classId, Long taskId, Long teacherId, Long roomId, Long equipmentId,
    LocalDateTime startTime, LocalDateTime endTime
) {}
