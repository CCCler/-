package com.hd.lab.audit.context;

import java.time.LocalDateTime;

public record AuditEvent(
    String auditNo, String module, Long bizId, String bizType, String action, String operationName,
    String operationType, Long operatorId, String operatorUsername, String operatorRealName,
    String operatorRoles, String detail, String requestMethod, String requestUri, String controllerMethod,
    String requestParams, String responseSummary, String changeSummary, String clientIp, String userAgent,
    String traceId, Boolean success, Integer httpStatus, Integer businessCode, String errorType,
    String errorMessage, Integer costMs, String source, String serviceName, LocalDateTime createdAt
) { }
