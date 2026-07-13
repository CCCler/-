package com.hd.lab.teaching.vo;

import java.time.LocalDateTime;
import java.util.List;

public record TaskDetailVO(
    Long id,
    String taskNo,
    Long courseId,
    String courseCode,
    String courseName,
    Long teacherId,
    String title,
    Long roomId,
    String roomName,
    String content,
    LocalDateTime deadline,
    String status,
    LocalDateTime publishedAt,
    LocalDateTime closedAt,
    LocalDateTime archivedAt,
    Integer version,
    LocalDateTime createdAt,
    LocalDateTime updatedAt,
    List<TaskAttachmentVO> attachments,
    List<TaskEquipmentVO> equipmentRequirements
) {
}
