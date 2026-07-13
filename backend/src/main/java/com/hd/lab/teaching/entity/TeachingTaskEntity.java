package com.hd.lab.teaching.entity;

import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;
import java.math.BigDecimal;

@TableName("experiment_task")
public record TeachingTaskEntity(
    Long id,
    String taskNo,
    Long courseId,
    String title,
    Long roomId,
    String content,
    LocalDateTime deadline,
    BigDecimal totalScore,
    String status,
    LocalDateTime publishedAt,
    LocalDateTime closedAt,
    LocalDateTime archivedAt,
    Integer version,
    LocalDateTime createdAt,
    LocalDateTime updatedAt,
    Long createdBy,
    Long updatedBy,
    Integer deleted
) {
}
