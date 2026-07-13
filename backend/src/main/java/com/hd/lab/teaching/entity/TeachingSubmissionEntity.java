package com.hd.lab.teaching.entity;

import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

@TableName("experiment_submission")
public record TeachingSubmissionEntity(
    Long id,
    Long taskId,
    Long studentId,
    String content,
    Long fileId,
    String status,
    LocalDateTime submittedAt,
    Integer currentVersion,
    Integer isLate,
    LocalDateTime returnedAt,
    Long returnedBy,
    String returnComment,
    LocalDateTime createdAt,
    LocalDateTime updatedAt,
    Long createdBy,
    Long updatedBy,
    Integer deleted
) {
}
