package com.hd.lab.teaching.vo;

public record TeachingClassVO(
    Long id,
    String classCode,
    String className,
    String grade,
    String major,
    String status
) {
}
