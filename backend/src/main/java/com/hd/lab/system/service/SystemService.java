package com.hd.lab.system.service;

import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import com.hd.lab.system.dto.IdsRequest;
import com.hd.lab.system.dto.StatusUpdateRequest;
import com.hd.lab.system.dto.UserCreateRequest;
import com.hd.lab.system.dto.UserUpdateRequest;
import com.hd.lab.system.mapper.SystemManagementMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class SystemService {

    private static final String DEFAULT_PASSWORD = "123456";
    private static final Set<String> USER_STATUSES = Set.of("enabled", "disabled");

    private final SystemManagementMapper mapper;
    private final PasswordEncoder passwordEncoder;

    public SystemService(SystemManagementMapper mapper, PasswordEncoder passwordEncoder) {
        this.mapper = mapper;
        this.passwordEncoder = passwordEncoder;
    }

    public List<Map<String, Object>> users(String keyword, String status) {
        return mapper.selectUsers(keyword, status);
    }

    @Transactional
    public Map<String, Object> createUser(UserCreateRequest request, Long operatorId) {
        if (mapper.countUserByUsername(request.getUsername()) > 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "username already exists");
        }
        String encodedPassword = passwordEncoder.encode(DEFAULT_PASSWORD);
        mapper.insertUser(
            request.getUsername(),
            encodedPassword,
            request.getRealName(),
            request.getPhone(),
            request.getEmail(),
            request.getDept(),
            request.getUserType(),
            "enabled",
            operatorId
        );
        return Map.of("username", request.getUsername(), "status", "enabled", "defaultPassword", DEFAULT_PASSWORD);
    }

    @Transactional
    public Map<String, Object> updateUser(Long id, UserUpdateRequest request, Long operatorId) {
        int rows = mapper.updateUser(
            id,
            request.getRealName(),
            request.getPhone(),
            request.getEmail(),
            request.getDept(),
            request.getUserType(),
            operatorId
        );
        if (rows == 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "user not found");
        }
        return Map.of("id", id);
    }

    @Transactional
    public Map<String, Object> updateUserStatus(Long id, StatusUpdateRequest request, Long operatorId) {
        if (!USER_STATUSES.contains(request.getStatus())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "unsupported user status");
        }
        int rows = mapper.updateUserStatus(id, request.getStatus(), operatorId);
        if (rows == 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "user not found");
        }
        return Map.of("id", id, "status", request.getStatus());
    }

    public List<Map<String, Object>> roles() {
        return mapper.selectRoles();
    }

    public List<Map<String, Object>> permissions() {
        return mapper.selectPermissions();
    }

    @Transactional
    public Map<String, Object> assignUserRoles(Long userId, IdsRequest request) {
        ensureUserExists(userId);
        ensureAllRolesExist(request.getIds());
        mapper.deleteUserRoles(userId);
        for (Long roleId : request.getIds()) {
            mapper.insertUserRole(userId, roleId);
        }
        return Map.of("userId", userId, "roleIds", request.getIds());
    }

    @Transactional
    public Map<String, Object> assignRolePermissions(Long roleId, IdsRequest request) {
        ensureRoleExists(roleId);
        ensureAllPermissionsExist(request.getIds());
        mapper.deleteRolePermissions(roleId);
        for (Long permissionId : request.getIds()) {
            mapper.insertRolePermission(roleId, permissionId);
        }
        return Map.of("roleId", roleId, "permissionIds", request.getIds());
    }

    public List<Map<String, Object>> apiLogs() {
        return mapper.selectApiLogs();
    }

    public List<Map<String, Object>> apiClients() {
        return mapper.selectApiClients();
    }

    public List<Map<String, Object>> dataDictionaries() {
        return mapper.selectDataDictionaries();
    }

    public Map<String, Object> health() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", "UP");
        data.put("database", mapper.pingDatabase() != null ? "UP" : "DOWN");
        data.put("redis", "NOT_CONFIGURED");
        data.put("version", "0.1.0");
        return data;
    }

    public List<Map<String, Object>> systemLogs() {
        return mapper.selectSystemLogs();
    }

    public List<Map<String, Object>> systemNodes() {
        return mapper.selectServerNodes();
    }

    public List<Map<String, Object>> backups() {
        return mapper.selectBackupRecords();
    }

    @Transactional
    public Map<String, Object> createBackup(String backupType, String filePath, Long operatorId) {
        mapper.insertBackupRecord(backupType, filePath, operatorId);
        Long id = mapper.lastInsertId();
        return Map.of(
            "id", id,
            "backupNo", "BK-" + id,
            "backupType", backupType,
            "target", filePath,
            "backupStatus", "已登记",
            "executionPerformed", false
        );
    }

    private void ensureUserExists(Long userId) {
        if (mapper.countUserById(userId) == 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "user not found");
        }
    }

    private void ensureRoleExists(Long roleId) {
        if (mapper.countRoleById(roleId) == 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "role not found");
        }
    }

    private void ensureAllRolesExist(List<Long> roleIds) {
        if (roleIds.isEmpty()) {
            return;
        }
        if (mapper.countRolesByIds(roleIds) != roleIds.size()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "role not found");
        }
    }

    private void ensureAllPermissionsExist(List<Long> permissionIds) {
        if (permissionIds.isEmpty()) {
            return;
        }
        if (mapper.countPermissionsByIds(permissionIds) != permissionIds.size()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "permission not found");
        }
    }
}
