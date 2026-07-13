package com.hd.lab.teaching.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ReviewDetailVO(
    Long reviewId,
    Long submissionId,
    Long taskId,
    String taskTitle,
    Long studentId,
    String studentName,
    Long reviewerId,
    String reviewerName,
    Integer reviewedSubmissionVersion,
    String submissionStatus,
    String reviewStatus,
    BigDecimal totalScore,
    BigDecimal score,
    String comment,
    LocalDateTime reviewTime,
    List<ReviewItemVO> items
) {
}
