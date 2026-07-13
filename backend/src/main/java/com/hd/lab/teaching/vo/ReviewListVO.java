package com.hd.lab.teaching.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ReviewListVO(
    Long submissionId,Long taskId,Long studentId,String studentName,Integer submissionVersion,
    String submissionStatus,Long reviewId,String reviewStatus,BigDecimal score,LocalDateTime submittedAt,LocalDateTime reviewTime
) {
}
