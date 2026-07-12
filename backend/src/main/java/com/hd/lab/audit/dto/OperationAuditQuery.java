package com.hd.lab.audit.dto;

import java.time.LocalDateTime;

public record OperationAuditQuery(int page, int size, LocalDateTime startTime, LocalDateTime endTime,
    Long operatorId, String username, String module, String operationType, String action, Boolean success,
    String method, String uri, String traceId, String keyword) {
    public int safePage() { return Math.max(page, 1); }
    public int safeSize() { return Math.min(Math.max(size, 1), 10); }
}
