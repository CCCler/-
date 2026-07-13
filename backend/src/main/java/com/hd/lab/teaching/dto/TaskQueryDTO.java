package com.hd.lab.teaching.dto;

public record TaskQueryDTO(
    int page,
    int size,
    String keyword,
    Long courseId,
    String status
) {
}
