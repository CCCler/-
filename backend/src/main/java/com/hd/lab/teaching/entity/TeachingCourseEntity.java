package com.hd.lab.teaching.entity;

import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

@TableName("course")
public record TeachingCourseEntity(
    Long id,
    String courseCode,
    String name,
    Long teacherId,
    String semester,
    String status,
    LocalDateTime createdAt,
    LocalDateTime updatedAt,
    Integer deleted
) {
}

