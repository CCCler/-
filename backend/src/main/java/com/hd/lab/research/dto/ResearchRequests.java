package com.hd.lab.research.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class ResearchRequests {

    private ResearchRequests() {
    }

    public record ProjectCreateRequest(
        String projectName,
        String name,
        Long leaderId,
        LocalDate startDate,
        LocalDate endDate,
        String status
    ) {
    }

    public record ActivityCreateRequest(
        Long projectId,
        String projectNo,
        String activityName,
        String title,
        LocalDateTime startTime,
        LocalDateTime endTime,
        List<String> resources
    ) {
    }

    public record ActivityApprovalRequest(
        @NotBlank String status,
        String comment
    ) {
    }

    public record OutputCreateRequest(
        Long projectId,
        String projectNo,
        @NotBlank String title,
        String outputType,
        Long fileId,
        String status
    ) {
    }

    public record MinutesCreateRequest(
        @NotNull Long activityId,
        @NotBlank String title,
        @NotBlank String content,
        Long fileId
    ) {
    }
}
