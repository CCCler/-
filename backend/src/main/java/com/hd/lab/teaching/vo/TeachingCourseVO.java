package com.hd.lab.teaching.vo;

public record TeachingCourseVO(
    Long id,
    String courseCode,
    String name,
    String teacherName,
    String semester,
    String status
) {
}

