package com.hd.lab.system.controller;

import com.hd.lab.audit.annotation.OperationAudit;
import com.hd.lab.audit.enums.AuditOperationType;
import com.hd.lab.business.dto.PageResult;
import com.hd.lab.common.ApiResponse;
import com.hd.lab.security.LoginUser;
import com.hd.lab.system.dto.role.RolePermissionAssignRequest;
import com.hd.lab.system.dto.role.RoleSaveRequest;
import com.hd.lab.system.service.SystemPermissionService;
import com.hd.lab.system.service.SystemRoleService;
import com.hd.lab.system.vo.PermissionTreeNodeVO;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController @RequestMapping("/api/system/rbac/roles")
public class SystemRoleController {
    private final SystemRoleService roles; private final SystemPermissionService permissions;
    public SystemRoleController(SystemRoleService roles,SystemPermissionService permissions){this.roles=roles;this.permissions=permissions;}
    @GetMapping @PreAuthorize("hasAuthority('system:role:view')") public ApiResponse<PageResult<Map<String,Object>>> page(@RequestParam(name="page",defaultValue="1")int page,@RequestParam(name="size",defaultValue="10")int size,@RequestParam(name="keyword",required=false)String keyword,@RequestParam(name="status",required=false)String status){return ApiResponse.success(roles.page(page,size,keyword,status));}
    @GetMapping("/{id}") @PreAuthorize("hasAuthority('system:role:view')") public ApiResponse<Map<String,Object>> detail(@PathVariable("id") Long id){return ApiResponse.success(roles.detail(id));}
    @PostMapping @PreAuthorize("hasAuthority('system:role:create')") @OperationAudit(module="system",action="create_role",operationName="创建角色",type=AuditOperationType.CREATE,bizType="sys_role",recordResponse=true) public ApiResponse<Map<String,Object>> create(@Valid @RequestBody RoleSaveRequest request,@AuthenticationPrincipal LoginUser user){return ApiResponse.success(roles.create(request,user.getUserId()));}
    @PutMapping("/{id}") @PreAuthorize("hasAuthority('system:role:update')") @OperationAudit(module="system",action="update_role",operationName="修改角色",type=AuditOperationType.UPDATE,bizType="sys_role",bizIdExpression="#id") public ApiResponse<Map<String,Object>> update(@PathVariable("id") Long id,@Valid @RequestBody RoleSaveRequest request,@AuthenticationPrincipal LoginUser user){return ApiResponse.success(roles.update(id,request,user.getUserId()));}
    @PutMapping("/{id}/status") @PreAuthorize("hasAuthority('system:role:disable')") @OperationAudit(module="system",action="change_role_status",operationName="修改角色状态",type=AuditOperationType.UPDATE,bizType="sys_role",bizIdExpression="#id") public ApiResponse<Void> status(@PathVariable("id") Long id,@Valid @RequestBody SystemUserController.StatusBody body,@AuthenticationPrincipal LoginUser user){roles.status(id,body.status(),user.getUserId());return ApiResponse.success();}
    @DeleteMapping("/{id}") @PreAuthorize("hasAuthority('system:role:delete')") @OperationAudit(module="system",action="delete_role",operationName="删除角色",type=AuditOperationType.DELETE,bizType="sys_role",bizIdExpression="#id") public ApiResponse<Void> delete(@PathVariable("id") Long id,@AuthenticationPrincipal LoginUser user){roles.delete(id,user.getUserId());return ApiResponse.success();}
    @GetMapping("/{id}/permissions") @PreAuthorize("hasAuthority('system:permission:view')") public ApiResponse<List<Long>> permissionIds(@PathVariable("id") Long id){return ApiResponse.success(permissions.rolePermissionIds(id));}
    @GetMapping("/{id}/permission-tree") @PreAuthorize("hasAuthority('system:permission:tree')") public ApiResponse<List<PermissionTreeNodeVO>> permissionTree(@PathVariable("id") Long id){return ApiResponse.success(permissions.tree(id));}
    @PutMapping("/{id}/permissions") @PreAuthorize("hasAuthority('system:role:assign-permission')") @OperationAudit(module="system",action="assign_role_permissions",operationName="修改角色权限",type=AuditOperationType.UPDATE,bizType="sys_role",bizIdExpression="#id") public ApiResponse<Void> permissions(@PathVariable("id") Long id,@Valid @RequestBody RolePermissionAssignRequest request,@AuthenticationPrincipal LoginUser user){permissions.assignRolePermissions(id,request,user.getUserId());return ApiResponse.success();}
}
