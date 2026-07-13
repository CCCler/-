package com.hd.lab.auth.service;

import com.hd.lab.auth.dto.LoginRequest;
import com.hd.lab.auth.dto.LoginResponse;
import com.hd.lab.audit.service.LoginAuditService;
import com.hd.lab.security.JwtService;
import com.hd.lab.security.LoginUser;
import com.hd.lab.system.entity.SysUser;
import com.hd.lab.system.mapper.SysUserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthServiceFaceChallengeTest {
    private AuthenticationManager authenticationManager;
    private JwtService jwtService;
    private FaceTicketService faceTicketService;
    private AuthService service;

    @BeforeEach
    void setUp() {
        authenticationManager = mock(AuthenticationManager.class);
        jwtService = mock(JwtService.class);
        faceTicketService = mock(FaceTicketService.class);
        service = new AuthService(authenticationManager, jwtService, mock(SysUserMapper.class),
            mock(PasswordEncoder.class), mock(LoginAuditService.class), faceTicketService);
    }

    @Test
    void administratorGetsOnlyFaceTicketAfterPasswordAuthentication() {
        LoginUser admin = user("admin", "admin", List.of("ROLE_ADMIN"));
        when(authenticationManager.authenticate(any())).thenReturn(
            new UsernamePasswordAuthenticationToken(admin, null, admin.getAuthorities()));
        when(faceTicketService.create(admin)).thenReturn(new FaceTicketService.IssuedChallenge("secure-ticket","BLINK"));

        LoginResponse response = service.login(request("admin"));

        assertThat(response.requiresFaceVerification()).isTrue();
        assertThat(response.faceTicket()).isEqualTo("secure-ticket");
        assertThat(response.livenessAction()).isEqualTo("BLINK");
        assertThat(response.expiresIn()).isEqualTo(120);
        assertThat(response.token()).isNull();
        verify(jwtService, never()).generateToken(any());
    }

    @Test
    void ordinaryUserKeepsExistingJwtLoginFlow() {
        LoginUser teacher = user("teacher", "teacher", List.of("ROLE_TEACHER"));
        when(authenticationManager.authenticate(any())).thenReturn(
            new UsernamePasswordAuthenticationToken(teacher, null, teacher.getAuthorities()));
        when(jwtService.generateToken(teacher)).thenReturn("jwt-token");
        when(jwtService.getExpirationSeconds()).thenReturn(86400L);

        LoginResponse response = service.login(request("teacher"));

        assertThat(response.requiresFaceVerification()).isFalse();
        assertThat(response.faceTicket()).isNull();
        assertThat(response.token()).isEqualTo("jwt-token");
        assertThat(response.roles()).containsExactly("ROLE_TEACHER");
        verifyNoInteractions(faceTicketService);
    }

    private LoginRequest request(String username) {
        LoginRequest request = new LoginRequest();
        request.setUsername(username);
        request.setPassword("password");
        return request;
    }

    private LoginUser user(String username, String userType, List<String> roles) {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setUsername(username);
        user.setPassword("encoded");
        user.setRealName(username);
        user.setUserType(userType);
        user.setStatus("enabled");
        return new LoginUser(user, roles, List.of("dashboard:view"));
    }
}
