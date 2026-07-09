package com.hd.lab.auth.controller;

import com.hd.lab.auth.dto.LoginRequest;
import com.hd.lab.auth.dto.LoginResponse;
import com.hd.lab.auth.dto.RegisterRequest;
import com.hd.lab.auth.dto.RegisterResponse;
import com.hd.lab.auth.dto.UserProfileResponse;
import com.hd.lab.auth.service.AuthService;
import com.hd.lab.common.ApiResponse;
import com.hd.lab.security.LoginUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.success(authService.login(request));
    }

    @PostMapping("/register")
    public ApiResponse<RegisterResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.success(authService.register(request));
    }

    @GetMapping("/me")
    public ApiResponse<Map<String, Object>> me(@AuthenticationPrincipal LoginUser loginUser) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("user", UserProfileResponse.from(loginUser));
        data.put("roles", loginUser.getRoles());
        data.put("permissions", loginUser.getPermissions());
        return ApiResponse.success(data);
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout() {
        return ApiResponse.success();
    }
}
