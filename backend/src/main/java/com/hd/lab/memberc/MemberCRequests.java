package com.hd.lab.memberc;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class MemberCRequests {

    private MemberCRequests() {
    }

    public record SensorReadingRequest(
        Long deviceId,
        String deviceCode,
        @NotBlank String metric,
        @NotNull BigDecimal value,
        @NotBlank String unit,
        LocalDateTime collectedAt
    ) {
    }

    public record OpenTokenRequest(
        @NotBlank String clientId,
        @NotBlank String clientSecret
    ) {
    }

    public record SafetyEventRequest(
        Long roomId,
        @NotBlank String eventType,
        @NotBlank String level,
        String source,
        @NotBlank String description
    ) {
    }

    public record AssignSafetyEventRequest(
        @NotNull Long ownerId,
        @NotNull @FutureOrPresent LocalDateTime deadline
    ) {
    }

    public record ThresholdRuleRequest(
        Long roomId,
        @NotBlank String metric,
        BigDecimal minValue,
        BigDecimal maxValue,
        @NotBlank String level,
        Integer continuousCount,
        Boolean enabled
    ) {
    }

    public record RectificationSubmitRequest(
        Long taskId,
        Long eventId,
        @NotBlank String result,
        Long evidenceFileId
    ) {
    }

    public record ExperimentSubmissionRequest(
        @NotNull Long taskId,
        Long studentId,
        String content,
        Long fileId
    ) {
    }

    public record MaterialApplicationRequest(
        @NotNull Long materialId,
        Long applicantId,
        @NotNull @DecimalMin("0.01") BigDecimal quantity,
        @NotBlank String purpose
    ) {
    }

    public record ApprovalRequest(
        @NotBlank String status,
        String comment
    ) {
    }

    public record ReportExportRequest(
        String reportType,
        String period,
        LocalDate date
    ) {
    }
}
