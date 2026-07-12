package com.hd.lab.audit.service;

import com.hd.lab.audit.context.AuditEvent;
import com.hd.lab.audit.support.AuditRequestResolver;
import com.hd.lab.security.LoginUser;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class LoginAuditService {
    private static final Logger log = LoggerFactory.getLogger(LoginAuditService.class);
    private final OperationAuditService storage;
    public LoginAuditService(OperationAuditService storage) { this.storage = storage; }

    public void recordSuccess(LoginUser user, HttpServletRequest request) {
        persist(event(user.getUserId(), user.getUsername(), user.getRealName(), String.join(",", user.getRoles()), true, null, request));
    }

    public void recordFailure(String username, String reason, HttpServletRequest request) {
        String safeUsername = username == null ? null : username.replaceAll("(?<=.).(?=.{1})", "*");
        persist(event(null, safeUsername, null, null, false, reason, request));
    }

    private AuditEvent event(Long userId, String username, String realName, String roles, boolean success,
                             String error, HttpServletRequest request) {
        return new AuditEvent("AUD-" + UUID.randomUUID(), "auth", null, "sys_user", "login", "用户登录",
            "LOGIN", userId, username, realName, roles, null, "POST", "/api/auth/login", "AuthService.login",
            null, null, null, AuditRequestResolver.ip(request), AuditRequestResolver.userAgent(request),
            AuditRequestResolver.traceId(request), success, 200, success ? 0 : 40101,
            success ? null : "AuthenticationException", error, null, "LOGIN", "backend-api", LocalDateTime.now());
    }

    private void persist(AuditEvent event) {
        try { storage.save(event); }
        catch (RuntimeException ex) { log.error("Login audit persistence failed: {}", event.auditNo(), ex); }
    }
}
