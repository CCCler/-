package com.hd.lab.teaching.vo;

import java.time.LocalDateTime;

public record SubmissionVO(
    Long id,
    Long taskId,
    String taskTitle,
    Long studentId,
    String studentName,
    String status,
    Integer currentVersion,
    Boolean late,
    LocalDateTime submittedAt,
    LocalDateTime updatedAt
) {
}
