package com.hd.lab.teaching.vo;

public record TeachingTaskVO(
    Long id,
    String taskNo,
    String courseName,
    String title,
    String roomName,
    String content,
    String deadline,
    String status
) {
}

