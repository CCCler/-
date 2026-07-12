package com.hd.lab.audit.service;

import com.hd.lab.audit.context.AuditEvent;
import com.hd.lab.security.LoginUser;
import com.hd.lab.system.entity.SysUser;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LoginAuditServiceTest {

    @Test
    void auditStorageFailureNeverBreaksSuccessfulLogin() {
        OperationAuditService storage = event -> { throw new IllegalStateException("database unavailable"); };
        LoginAuditService service = new LoginAuditService(storage);
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");
        when(request.getHeader("User-Agent")).thenReturn("test-agent");
        SysUser user = new SysUser();
        user.setId(7L);
        user.setUsername("admin");
        user.setRealName("Administrator");
        user.setStatus("enabled");
        LoginUser loginUser = new LoginUser(user, List.of("ROLE_ADMIN"), List.of("system:audit:view"));

        assertDoesNotThrow(() -> service.recordSuccess(loginUser, request));
    }
}
