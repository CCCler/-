package com.hd.lab.teaching.vo;

import java.time.LocalDateTime;
import java.util.List;

public record SubmissionDetailVO(
    Long id,
    Long taskId,
    String taskTitle,
    Long studentId,
    String studentName,
    String content,
    String status,
    Integer currentVersion,
    Boolean late,
    LocalDateTime submittedAt,
    LocalDateTime returnedAt,
    Long returnedBy,
    String returnComment,
    LocalDateTime createdAt,
    LocalDateTime updatedAt,
    List<SubmissionFileVO> files,
    List<SubmissionHistoryVO> history
) {
}
