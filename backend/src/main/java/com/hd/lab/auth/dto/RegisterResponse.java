package com.hd.lab.auth.dto;

public record RegisterResponse(
    Long id,
    String username,
    String realName,
    String role,
    String status
) {
}
