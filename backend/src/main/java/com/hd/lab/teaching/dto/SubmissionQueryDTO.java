package com.hd.lab.teaching.dto;

public record SubmissionQueryDTO(
    int page,
    int size,
    String keyword,
    String status,
    Long studentId
) {
}
