package com.hd.lab.teaching.vo;

public record TeachingSubmissionVO(
    Long id,
    String taskTitle,
    String studentName,
    String content,
    String status,
    String submittedAt
) {
}

