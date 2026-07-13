package com.hd.lab.security;

import com.hd.lab.config.AppProperties;
import com.hd.lab.system.entity.SysUser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class JwtFaceVerificationTest {
    private JwtService jwt; private LoginUserService users; private JwtAuthenticationFilter filter;

    @BeforeEach void setUp(){
        AppProperties properties=new AppProperties();properties.getJwt().setSecret("test-jwt-secret-key-at-least-32-bytes-long");
        properties.getJwt().setExpirationSeconds(3600);jwt=new JwtService(properties);users=mock(LoginUserService.class);
        filter=new JwtAuthenticationFilter(jwt,users);SecurityContextHolder.clearContext();
    }
    @AfterEach void clear(){SecurityContextHolder.clearContext();}

    @Test void ordinaryUserTokenStillAuthenticates(){
        LoginUser teacher=user("teacher",List.of("ROLE_TEACHER"));when(users.loadUserByUsername("teacher")).thenReturn(teacher);
        authenticate(jwt.generateToken(teacher));
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
    }

    @Test void administratorWithoutFaceClaimCannotAuthenticateEvenWhenCallingApiDirectly(){
        LoginUser admin=user("admin",List.of("ROLE_ADMIN"));when(users.loadUserByUsername("admin")).thenReturn(admin);
        authenticate(jwt.generateToken(admin));
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test void faceVerifiedAdministratorGetsDedicatedAuthority(){
        LoginUser admin=user("admin",List.of("ROLE_ADMIN"));when(users.loadUserByUsername("admin")).thenReturn(admin);
        String token=jwt.generateFaceVerifiedToken(admin);authenticate(token);
        assertThat(jwt.getRoles(token)).containsExactly("ROLE_ADMIN");assertThat(jwt.isFaceVerified(token)).isTrue();
        assertThat(SecurityContextHolder.getContext().getAuthentication().getAuthorities())
            .extracting("authority").contains("ROLE_ADMIN","FACE_VERIFIED");
    }

    @Test void forgedTokenDoesNotAuthenticate(){
        authenticate("forged.or.expired.token");
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();verifyNoInteractions(users);
    }

    private void authenticate(String token){
        MockHttpServletRequest request=new MockHttpServletRequest("GET","/api/system/users");
        request.addHeader("Authorization","Bearer "+token);
        try{filter.doFilter(request,new MockHttpServletResponse(),new MockFilterChain());}catch(Exception ex){throw new AssertionError(ex);}
    }
    private LoginUser user(String username,List<String> roles){
        SysUser u=new SysUser();u.setId(1L);u.setUsername(username);u.setPassword("encoded");u.setRealName(username);u.setUserType(username);u.setStatus("enabled");
        return new LoginUser(u,roles,List.of("dashboard:view"));
    }
}
