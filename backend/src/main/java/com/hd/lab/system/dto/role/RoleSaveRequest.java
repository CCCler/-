package com.hd.lab.system.dto.role;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RoleSaveRequest(
    @NotBlank @Size(max=64) String roleCode,
    @NotBlank @Size(max=64) String roleName,
    @Size(max=255) String description,
    @NotNull Integer sortOrder,
    @NotBlank String status
) {}
