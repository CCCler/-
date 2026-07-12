package com.hd.lab.system.controller;

import com.hd.lab.common.ApiResponse;
import com.hd.lab.system.service.SystemPermissionService;
import com.hd.lab.system.vo.PermissionTreeNodeVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/system/rbac/permissions")
public class SystemPermissionController {
    private final SystemPermissionService service;
    public SystemPermissionController(SystemPermissionService service){this.service=service;}
    @GetMapping("/tree") @PreAuthorize("hasAuthority('system:permission:tree')") public ApiResponse<List<PermissionTreeNodeVO>> tree(){return ApiResponse.success(service.tree(null));}
}
