package com.hd.lab.auth.dto;

import java.util.List;

public record LoginResponse(
    String token,
    String tokenType,
    long expiresIn,
    UserProfileResponse user,
    List<String> roles,
    List<String> permissions,
    boolean requiresFaceVerification,
    String faceTicket,
    String livenessAction
) {
    public static LoginResponse authenticated(String token, long expiresIn, UserProfileResponse user,
                                              List<String> roles, List<String> permissions) {
        return new LoginResponse(token, "Bearer", expiresIn, user, roles, permissions, false, null, null);
    }

    public static LoginResponse faceChallenge(String faceTicket, String livenessAction, long expiresIn) {
        return new LoginResponse(null, null, expiresIn, null, List.of(), List.of(), true, faceTicket, livenessAction);
    }
}
