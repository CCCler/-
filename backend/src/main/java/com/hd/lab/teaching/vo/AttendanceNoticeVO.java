package com.hd.lab.teaching.vo;

import java.time.LocalDateTime;

public record AttendanceNoticeVO(
    Long id,
    Long processId,
    String taskTitle,
    String content,
    String actionUrl,
    LocalDateTime startTime,
    LocalDateTime endTime,
    Boolean read,
    LocalDateTime createdAt
) {
}
