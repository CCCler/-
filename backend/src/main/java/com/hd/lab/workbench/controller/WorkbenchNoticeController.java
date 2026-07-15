package com.hd.lab.workbench.controller;

import com.hd.lab.common.ApiResponse;
import com.hd.lab.security.LoginUser;
import com.hd.lab.workbench.service.WorkbenchNoticeService;
import com.hd.lab.workbench.vo.WorkbenchNoticeResponseVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/workbench")
public class WorkbenchNoticeController {
    private final WorkbenchNoticeService service;

    public WorkbenchNoticeController(WorkbenchNoticeService service) {
        this.service = service;
    }

    @GetMapping("/notices")
    @PreAuthorize("hasAuthority('dashboard:view')")
    public ApiResponse<WorkbenchNoticeResponseVO> notices(
        @RequestParam(name = "limit", defaultValue = "8") int limit,
        @AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(service.notices(user, limit));
    }
}
