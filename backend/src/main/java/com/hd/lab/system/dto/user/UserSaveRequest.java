package com.hd.lab.system.dto.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public record UserSaveRequest(
    @NotBlank @Size(max=64) String username,
    @NotBlank @Size(max=64) String realName,
    @Size(max=32) String phone,
    @Size(max=128) String email,
    @Size(max=128) String dept,
    @NotBlank @Size(max=32) String userType,
    @Size(min=6, max=72) String password,
    List<Long> roleIds
) {
    public UserSaveRequest { roleIds = roleIds == null ? List.of() : List.copyOf(roleIds); }
}
