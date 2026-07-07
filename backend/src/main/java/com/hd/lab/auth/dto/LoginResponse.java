package com.hd.lab.auth.dto;

import java.util.List;

public record LoginResponse(
    String token,
    String tokenType,
    long expiresIn,
    UserProfileResponse user,
    List<String> roles,
    List<String> permissions
) {
}
