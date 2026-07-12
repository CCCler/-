package com.hd.lab.system.controller;

import com.hd.lab.audit.annotation.OperationAudit;
import com.hd.lab.audit.enums.AuditOperationType;
import com.hd.lab.common.ApiResponse;
import com.hd.lab.security.LoginUser;
import com.hd.lab.system.dto.IdsRequest;
import com.hd.lab.system.dto.BackupCreateRequest;
import com.hd.lab.system.dto.StatusUpdateRequest;
import com.hd.lab.system.dto.UserCreateRequest;
import com.hd.lab.system.dto.UserUpdateRequest;
import com.hd.lab.system.service.SystemService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
public class SystemController {

    private final SystemService systemService;

    public SystemController(SystemService systemService) {
        this.systemService = systemService;
    }

    @GetMapping("/api/users")
    @PreAuthorize("hasAuthority('system:user:view')")
    public ApiResponse<List<Map<String, Object>>> users(
        @RequestParam(name = "keyword", required = false) String keyword,
        @RequestParam(name = "status", required = false) String status) {
        return ApiResponse.success(systemService.users(keyword, status));
    }

    @PostMapping("/api/users")
    @PreAuthorize("hasAuthority('system:user:create')")
    public ApiResponse<Map<String, Object>> createUser(@Valid @RequestBody UserCreateRequest request,
                                                       @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(systemService.createUser(request, operatorId(loginUser)));
    }

    @PutMapping("/api/users/{id}")
    @PreAuthorize("hasAuthority('system:user:update')")
    public ApiResponse<Map<String, Object>> updateUser(@PathVariable("id") Long id,
                                                       @Valid @RequestBody UserUpdateRequest request,
                                                       @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(systemService.updateUser(id, request, operatorId(loginUser)));
    }

    @PutMapping("/api/users/{id}/status")
    @PreAuthorize("hasAuthority('system:user:disable')")
    public ApiResponse<Map<String, Object>> updateUserStatus(@PathVariable("id") Long id,
                                                             @Valid @RequestBody StatusUpdateRequest request,
                                                             @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(systemService.updateUserStatus(id, request, operatorId(loginUser)));
    }

    @GetMapping("/api/roles")
    @PreAuthorize("hasAuthority('system:role:view')")
    public ApiResponse<List<Map<String, Object>>> roles() {
        return ApiResponse.success(systemService.roles());
    }

    @GetMapping("/api/permissions")
    @PreAuthorize("hasAuthority('system:permission:view')")
    public ApiResponse<List<Map<String, Object>>> permissions() {
        return ApiResponse.success(systemService.permissions());
    }

    @PutMapping("/api/users/{id}/roles")
    @PreAuthorize("hasAuthority('system:user:assign-role')")
    public ApiResponse<Map<String, Object>> assignUserRoles(@PathVariable("id") Long id,
                                                            @Valid @RequestBody IdsRequest request) {
        return ApiResponse.success(systemService.assignUserRoles(id, request));
    }

    @PutMapping("/api/roles/{id}/permissions")
    @PreAuthorize("hasAuthority('system:role:assign-permission')")
    public ApiResponse<Map<String, Object>> assignRolePermissions(@PathVariable("id") Long id,
                                                                  @Valid @RequestBody IdsRequest request) {
        return ApiResponse.success(systemService.assignRolePermissions(id, request));
    }

    @GetMapping("/api/api-logs")
    public ApiResponse<List<Map<String, Object>>> apiLogs() {
        return ApiResponse.success(systemService.apiLogs());
    }

    @GetMapping("/api/api-clients")
    public ApiResponse<List<Map<String, Object>>> apiClients() {
        return ApiResponse.success(systemService.apiClients());
    }

    @GetMapping("/api/data-dictionaries")
    public ApiResponse<List<Map<String, Object>>> dataDictionaries() {
        return ApiResponse.success(systemService.dataDictionaries());
    }

    @GetMapping("/api/system/health")
    @PreAuthorize("hasAuthority('system:monitor:view')")
    public ApiResponse<Map<String, Object>> systemHealth() {
        return ApiResponse.success(systemService.health());
    }

    @GetMapping("/api/system/logs")
    @PreAuthorize("hasAuthority('system:monitor:log:view')")
    public ApiResponse<List<Map<String, Object>>> systemLogs() {
        return ApiResponse.success(systemService.systemLogs());
    }

    @GetMapping("/api/system/nodes")
    @PreAuthorize("hasAuthority('system:monitor:view')")
    public ApiResponse<List<Map<String, Object>>> systemNodes() {
        return ApiResponse.success(systemService.systemNodes());
    }

    @GetMapping("/api/system/backups")
    @PreAuthorize("hasAuthority('system:monitor:backup:record')")
    public ApiResponse<List<Map<String, Object>>> backups() {
        return ApiResponse.success(systemService.backups());
    }

    @PostMapping("/api/system/backups")
    @PreAuthorize("hasAuthority('system:monitor:backup:record')")
    @OperationAudit(module="system",action="record_backup",operationName="登记备份记录",type=AuditOperationType.CREATE,bizType="backup_record",recordResponse=true)
    public ApiResponse<Map<String, Object>> createBackup(@Valid @RequestBody BackupCreateRequest request,
                                                           @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(systemService.createBackup(request.getBackupType(), request.getFilePath(), operatorId(loginUser)));
    }

    private Long operatorId(LoginUser loginUser) {
        return loginUser == null ? null : loginUser.getUserId();
    }
}
