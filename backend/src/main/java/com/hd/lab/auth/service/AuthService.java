package com.hd.lab.auth.service;

import com.hd.lab.auth.dto.LoginRequest;
import com.hd.lab.auth.dto.LoginResponse;
import com.hd.lab.auth.dto.RegisterRequest;
import com.hd.lab.auth.dto.RegisterResponse;
import com.hd.lab.auth.dto.UserProfileResponse;
import com.hd.lab.audit.service.LoginAuditService;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;

@Service
public class AuthService {

    private static final String DEFAULT_REGISTER_ROLE = "student";
    private static final String DEFAULT_REGISTER_STATUS = "enabled";

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final LoginAuditService loginAuditService;
    private final FaceTicketService faceTicketService;

    public AuthService(AuthenticationManager authenticationManager, JwtService jwtService, SysUserMapper userMapper,
                       PasswordEncoder passwordEncoder, LoginAuditService loginAuditService,
                       FaceTicketService faceTicketService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.loginAuditService = loginAuditService;
        this.faceTicketService = faceTicketService;
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));
        } catch (DisabledException ex) {
            loginAuditService.recordFailure(request.getUsername(), "account disabled", currentRequest());
            throw new BusinessException(ErrorCode.ACCOUNT_DISABLED, "账号不可用");
        } catch (BadCredentialsException ex) {
            loginAuditService.recordFailure(request.getUsername(), "bad credentials", currentRequest());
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

        loginAuditService.recordSuccess(loginUser, currentRequest());
        if (loginUser.getRoles().contains("ROLE_ADMIN")) {
            FaceTicketService.IssuedChallenge challenge = faceTicketService.create(loginUser);
            return LoginResponse.faceChallenge(challenge.ticket(), challenge.livenessAction(), FaceTicketService.TTL_SECONDS);
        }
        String token = jwtService.generateToken(loginUser);
        return LoginResponse.authenticated(token, jwtService.getExpirationSeconds(), UserProfileResponse.from(loginUser),
            loginUser.getRoles(), loginUser.getPermissions());
    }

    private jakarta.servlet.http.HttpServletRequest currentRequest() {
        var attributes = RequestContextHolder.getRequestAttributes();
        return attributes instanceof ServletRequestAttributes servlet ? servlet.getRequest() : null;
    }

    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        String username = trim(request.getUsername());
        String realName = trim(request.getRealName());
        String password = request.getPassword();
        String confirmPassword = request.getConfirmPassword();
        String phone = trimToNull(request.getPhone());
        String email = trimToNull(request.getEmail());

        if (!StringUtils.hasText(username)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "username is required");
        }
        if (!StringUtils.hasText(realName)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "realName is required");
        }
        if (!StringUtils.hasText(password)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "password is required");
        }
        if (!StringUtils.hasText(confirmPassword)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "confirmPassword is required");
        }
        if (password.length() < 6) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "password length must be at least 6");
        }
        if (!password.equals(confirmPassword)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "confirmPassword does not match password");
        }
        if (userMapper.countByUsername(username) > 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "username already exists");
        }
        if (phone != null && userMapper.countByPhone(phone) > 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "phone already exists");
        }
        if (email != null && userMapper.countByEmail(email) > 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "email already exists");
        }

        LocalDateTime now = LocalDateTime.now();
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setRealName(realName);
        user.setPhone(phone);
        user.setEmail(email);
        user.setDept(null);
        user.setUserType(DEFAULT_REGISTER_ROLE);
        user.setStatus(DEFAULT_REGISTER_STATUS);
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        user.setDeleted(0);
        userMapper.insert(user);

        Long studentRoleId = userMapper.selectStudentRoleId();
        if (studentRoleId != null) {
            userMapper.insertUserRole(user.getId(), studentRoleId);
        }

        return new RegisterResponse(
            user.getId(),
            user.getUsername(),
            user.getRealName(),
            DEFAULT_REGISTER_ROLE,
            user.getStatus()
        );
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }

    private String trimToNull(String value) {
        String trimmed = trim(value);
        return StringUtils.hasText(trimmed) ? trimmed : null;
    }
}
