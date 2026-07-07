package com.hd.lab.auth.service;

import com.hd.lab.auth.dto.LoginRequest;
import com.hd.lab.auth.dto.LoginResponse;
import com.hd.lab.auth.dto.UserProfileResponse;
import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import com.hd.lab.security.JwtService;
import com.hd.lab.security.LoginUser;
import com.hd.lab.system.entity.SysUser;
import com.hd.lab.system.mapper.SysUserMapper;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final SysUserMapper userMapper;

    public AuthService(AuthenticationManager authenticationManager, JwtService jwtService, SysUserMapper userMapper) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userMapper = userMapper;
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));
        } catch (DisabledException ex) {
            throw new BusinessException(ErrorCode.ACCOUNT_DISABLED, "账号不可用");
        } catch (BadCredentialsException ex) {
            throw new BusinessException(ErrorCode.LOGIN_FAILED, "账号或密码错误");
        }
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        if (!loginUser.isEnabled()) {
            throw new BusinessException(ErrorCode.ACCOUNT_DISABLED, "账号不可用");
        }

        SysUser update = new SysUser();
        update.setId(loginUser.getUserId());
        update.setLastLoginAt(LocalDateTime.now());
        userMapper.updateById(update);

        String token = jwtService.generateToken(loginUser);
        return new LoginResponse(
            token,
            "Bearer",
            jwtService.getExpirationSeconds(),
            UserProfileResponse.from(loginUser),
            loginUser.getRoles(),
            loginUser.getPermissions()
        );
    }
}
