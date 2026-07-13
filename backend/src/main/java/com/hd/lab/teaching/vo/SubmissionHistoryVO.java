package com.hd.lab.teaching.vo;

import java.time.LocalDateTime;

public record SubmissionHistoryVO(
    Long id,
    Integer versionNo,
    String content,
    String status,
    Boolean late,
    LocalDateTime submittedAt
) {
}
