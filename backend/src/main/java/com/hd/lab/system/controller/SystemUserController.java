package com.hd.lab.system.controller;

import com.hd.lab.audit.annotation.OperationAudit;
import com.hd.lab.audit.enums.AuditOperationType;
import com.hd.lab.business.dto.PageResult;
import com.hd.lab.common.ApiResponse;
import com.hd.lab.security.LoginUser;
import com.hd.lab.system.dto.user.UserSaveRequest;
import com.hd.lab.system.dto.user.UserUpdateRequest;
import com.hd.lab.system.service.SystemUserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/system/rbac/users")
public class SystemUserController {
    private final SystemUserService service;
    public SystemUserController(SystemUserService service){this.service=service;}
    @GetMapping @PreAuthorize("hasAuthority('system:user:view')") public ApiResponse<PageResult<Map<String,Object>>> page(@RequestParam(name="page",defaultValue="1")int page,@RequestParam(name="size",defaultValue="10")int size,@RequestParam(name="keyword",required=false)String keyword,@RequestParam(name="status",required=false)String status,@RequestParam(name="roleId",required=false)Long roleId){return ApiResponse.success(service.page(page,size,keyword,status,roleId));}
    @GetMapping("/{id}") @PreAuthorize("hasAuthority('system:user:view')") public ApiResponse<Map<String,Object>> detail(@PathVariable("id") Long id){return ApiResponse.success(service.detail(id));}
    @PostMapping @PreAuthorize("hasAuthority('system:user:create')") @OperationAudit(module="system",action="create_user",operationName="新增用户",type=AuditOperationType.CREATE,bizType="sys_user",recordResponse=true) public ApiResponse<Map<String,Object>> create(@Valid @RequestBody UserSaveRequest request,@AuthenticationPrincipal LoginUser user){return ApiResponse.success(service.create(request,user.getUserId()));}
    @PutMapping("/{id}") @PreAuthorize("hasAuthority('system:user:update')") @OperationAudit(module="system",action="update_user",operationName="修改用户",type=AuditOperationType.UPDATE,bizType="sys_user",bizIdExpression="#id") public ApiResponse<Map<String,Object>> update(@PathVariable("id") Long id,@Valid @RequestBody UserUpdateRequest request,@AuthenticationPrincipal LoginUser user){return ApiResponse.success(service.update(id,request,user.getUserId()));}
    @PutMapping("/{id}/status") @PreAuthorize("hasAuthority('system:user:disable')") @OperationAudit(module="system",action="change_user_status",operationName="修改用户状态",type=AuditOperationType.UPDATE,bizType="sys_user",bizIdExpression="#id") public ApiResponse<Void> status(@PathVariable("id") Long id,@Valid @RequestBody StatusBody body,@AuthenticationPrincipal LoginUser user){service.updateStatus(id,body.status(),user.getUserId());return ApiResponse.success();}
    @DeleteMapping("/{id}") @PreAuthorize("hasAuthority('system:user:delete')") @OperationAudit(module="system",action="delete_user",operationName="删除用户",type=AuditOperationType.DELETE,bizType="sys_user",bizIdExpression="#id") public ApiResponse<Void> delete(@PathVariable("id") Long id,@AuthenticationPrincipal LoginUser user){service.delete(id,user.getUserId());return ApiResponse.success();}
    @PutMapping("/{id}/password") @PreAuthorize("hasAuthority('system:user:reset-password')") public ApiResponse<Void> password(@PathVariable("id") Long id,@Valid @RequestBody PasswordBody body,@AuthenticationPrincipal LoginUser user){service.resetPassword(id,body.password(),user.getUserId());return ApiResponse.success();}
    @GetMapping("/{id}/roles") @PreAuthorize("hasAuthority('system:user:view')") public ApiResponse<List<Map<String,Object>>> roles(@PathVariable("id") Long id){return ApiResponse.success(service.roles(id));}
    @PutMapping("/{id}/roles") @PreAuthorize("hasAuthority('system:user:assign-role')") @OperationAudit(module="system",action="assign_user_roles",operationName="分配用户角色",type=AuditOperationType.UPDATE,bizType="sys_user",bizIdExpression="#id") public ApiResponse<Void> roles(@PathVariable("id") Long id,@Valid @RequestBody RoleIdsBody body,@AuthenticationPrincipal LoginUser user){service.assignRoles(id,body.roleIds(),user.getUserId());return ApiResponse.success();}
    public record StatusBody(@NotBlank String status){}
    public record PasswordBody(@NotBlank String password){}
    public record RoleIdsBody(@NotNull List<Long> roleIds){}
}
