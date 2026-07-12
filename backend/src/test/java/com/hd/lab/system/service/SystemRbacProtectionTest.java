package com.hd.lab.system.service;

import com.hd.lab.common.BusinessException;
import com.hd.lab.system.dto.role.RolePermissionAssignRequest;
import com.hd.lab.system.mapper.SystemPermissionManagementMapper;
import com.hd.lab.system.mapper.SystemRoleManagementMapper;
import com.hd.lab.system.mapper.SystemUserManagementMapper;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class SystemRbacProtectionTest {

    @Test
    void refusesToDisableCurrentAdministrator() {
        SystemUserManagementMapper mapper = mock(SystemUserManagementMapper.class);
        when(mapper.selectUser(7L)).thenReturn(Map.of("id", 7L));
        SystemUserService service = new SystemUserService(mapper, new BCryptPasswordEncoder());

        assertThatThrownBy(() -> service.updateStatus(7L, "disabled", 7L))
            .isInstanceOf(BusinessException.class).hasMessage("管理员不能禁用自己");
        verify(mapper, never()).updateStatus(anyLong(), anyString(), anyLong());
    }

    @Test
    void refusesToRemoveRoleFromLastAdministrator() {
        SystemUserManagementMapper mapper = mock(SystemUserManagementMapper.class);
        when(mapper.selectUser(7L)).thenReturn(Map.of("id", 7L));
        when(mapper.hasRole(7L, "ROLE_ADMIN")).thenReturn(true);
        when(mapper.countEnabledUsersByRole("ROLE_ADMIN")).thenReturn(1);
        SystemUserService service = new SystemUserService(mapper, new BCryptPasswordEncoder());

        assertThatThrownBy(() -> service.assignRoles(7L, List.of(2L), 8L))
            .isInstanceOf(BusinessException.class).hasMessage("必须保留至少一个有效管理员");
    }

    @Test
    void allowsLastAdministratorToKeepAdministratorRole() {
        SystemUserManagementMapper mapper = mock(SystemUserManagementMapper.class);
        when(mapper.selectUser(7L)).thenReturn(Map.of("id", 7L));
        when(mapper.hasRole(7L, "ROLE_ADMIN")).thenReturn(true);
        when(mapper.countEnabledUsersByRole("ROLE_ADMIN")).thenReturn(1);
        when(mapper.countRoleCodeInIds(List.of(1L), "ROLE_ADMIN")).thenReturn(1);
        SystemUserService service = new SystemUserService(mapper, new BCryptPasswordEncoder());

        service.assignRoles(7L, List.of(1L), 8L);

        verify(mapper).insertUserRole(7L, 1L, 8L);
    }

    @Test
    void refusesToDeleteSystemRole() {
        SystemRoleManagementMapper mapper = mock(SystemRoleManagementMapper.class);
        when(mapper.selectRole(1L)).thenReturn(Map.of("id", 1L, "roleCode", "ROLE_ADMIN", "isSystem", true));
        SystemRoleService service = new SystemRoleService(mapper);

        assertThatThrownBy(() -> service.delete(1L, 7L))
            .isInstanceOf(BusinessException.class).hasMessage("系统内置角色不可删除");
    }

    @Test
    void refusesToRemoveAdministratorCorePermissions() {
        SystemPermissionManagementMapper mapper = mock(SystemPermissionManagementMapper.class);
        when(mapper.selectRoleCode(1L)).thenReturn("ROLE_ADMIN");
        when(mapper.selectEnabledPermissionCodes(List.of(11L))).thenReturn(List.of("system:view"));
        SystemPermissionService service = new SystemPermissionService(mapper);

        assertThatThrownBy(() -> service.assignRolePermissions(1L, new RolePermissionAssignRequest(List.of(11L)), 7L))
            .isInstanceOf(BusinessException.class).hasMessage("管理员角色必须保留核心系统权限");
        verify(mapper, never()).deleteRolePermissions(anyLong());
    }
}
