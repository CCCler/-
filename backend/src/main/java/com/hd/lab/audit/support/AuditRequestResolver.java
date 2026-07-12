package com.hd.lab.audit.support;

import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;

public final class AuditRequestResolver {
    private AuditRequestResolver() { }
    public static String ip(HttpServletRequest request) { return request == null ? null : request.getRemoteAddr(); }
    public static String userAgent(HttpServletRequest request) { return request == null ? null : request.getHeader("User-Agent"); }
    public static String traceId(HttpServletRequest request) {
        if (request != null) {
            String value = request.getHeader("X-Trace-Id");
            if (value != null && !value.isBlank()) return value.substring(0, Math.min(64, value.length()));
        }
        return UUID.randomUUID().toString();
    }
}
