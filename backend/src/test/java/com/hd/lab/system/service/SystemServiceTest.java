package com.hd.lab.system.service;

import com.hd.lab.system.dto.IdsRequest;
import com.hd.lab.system.dto.UserCreateRequest;
import com.hd.lab.system.mapper.SystemManagementMapper;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SystemServiceTest {

    private final SystemManagementMapper mapper = mock(SystemManagementMapper.class);
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final SystemService service = new SystemService(mapper, passwordEncoder);

    @Test
    void createUserStoresDefaultPasswordAsBCryptHash() {
        UserCreateRequest request = new UserCreateRequest();
        request.setUsername("new_teacher");
        request.setRealName("New Teacher");
        request.setDept("Teaching Center");
        request.setUserType("teacher");

        service.createUser(request, 1L);

        verify(mapper).insertUser(
            eq("new_teacher"),
            org.mockito.ArgumentMatchers.argThat(password -> passwordEncoder.matches("123456", password)),
            eq("New Teacher"),
            eq(null),
            eq(null),
            eq("Teaching Center"),
            eq("teacher"),
            eq("enabled"),
            eq(1L)
        );
    }

    @Test
    void assignUserRolesReplacesExistingRoleRelations() {
        IdsRequest request = new IdsRequest();
        request.setIds(List.of(2L, 3L));
        when(mapper.countUserById(9L)).thenReturn(1);
        when(mapper.countRolesByIds(List.of(2L, 3L))).thenReturn(2);

        service.assignUserRoles(9L, request);

        verify(mapper).deleteUserRoles(9L);
        verify(mapper).insertUserRole(9L, 2L);
        verify(mapper).insertUserRole(9L, 3L);
    }

    @Test
    void createBackupStoresAnAuditableDatabaseRecord() {
        when(mapper.lastInsertId()).thenReturn(12L);

        var result = service.createBackup("mysql", "/backup/lab_management.sql", 1L);

        verify(mapper).insertBackupRecord("mysql", "/backup/lab_management.sql", 1L);
        assertThat(result).containsEntry("id", 12L)
            .containsEntry("backupStatus", "已登记")
            .containsEntry("executionPerformed", false);
    }
}
