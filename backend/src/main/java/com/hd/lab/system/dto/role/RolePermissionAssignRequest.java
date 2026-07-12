package com.hd.lab.system.dto.role;

import jakarta.validation.constraints.NotNull;
import java.util.List;

public record RolePermissionAssignRequest(@NotNull List<Long> permissionIds) {
    public RolePermissionAssignRequest {
        permissionIds = permissionIds == null ? List.of() : List.copyOf(permissionIds);
    }
}
