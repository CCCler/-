package com.hd.lab.system.dto.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserUpdateRequest(
    @NotBlank @Size(max=64) String realName,
    @Size(max=32) String phone,
    @Size(max=128) String email,
    @Size(max=128) String dept,
    @NotBlank @Size(max=32) String userType
) {}
