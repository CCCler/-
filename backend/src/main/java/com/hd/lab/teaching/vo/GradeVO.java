package com.hd.lab.teaching.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record GradeVO(
    Long submissionId,Long taskId,String taskTitle,Long courseId,String courseName,Long studentId,String studentName,
    BigDecimal score,BigDecimal totalScore,String comment,Long reviewerId,String reviewerName,LocalDateTime reviewTime
) {
}
