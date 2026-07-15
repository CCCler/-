package com.hd.lab.workbench.vo;

import java.time.LocalDateTime;

public record WorkbenchNoticeVO(
    String key,
    String category,
    String type,
    String level,
    String title,
    String content,
    String sourceType,
    Long sourceId,
    LocalDateTime occurredAt,
    LocalDateTime dueAt,
    String route,
    String actionLabel,
    String requiredPermission,
    boolean overdue,
    boolean actionRequired
) {}
