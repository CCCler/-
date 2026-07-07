package com.hd.lab.auth.dto;

import com.hd.lab.security.LoginUser;

public record UserProfileResponse(
    Long id,
    String username,
    String realName,
    String userType
) {
    public static UserProfileResponse from(LoginUser loginUser) {
        return new UserProfileResponse(
            loginUser.getUserId(),
            loginUser.getUsername(),
            loginUser.getRealName(),
            loginUser.getUserType()
        );
    }
}
