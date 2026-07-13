package com.hd.lab.teaching.vo;

import java.time.LocalDateTime;

public record TaskListVO(
    Long id,
    String taskNo,
    Long courseId,
    String courseCode,
    String courseName,
    String title,
    Long roomId,
    String roomName,
    LocalDateTime deadline,
    String status,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
}
