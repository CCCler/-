package com.hd.lab.teaching.vo;

import java.time.LocalDateTime;

public record AttendanceStatusVO(
    Long taskId,
    Long processId,
    Long studentId,
    String studentName,
    Long classId,
    String className,
    String status,
    LocalDateTime checkInAt,
    String source,
    LocalDateTime noticeStartTime,
    LocalDateTime noticeEndTime,
    Boolean noticeRead
) {}
