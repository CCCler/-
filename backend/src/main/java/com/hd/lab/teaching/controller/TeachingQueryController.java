package com.hd.lab.teaching.controller;

import com.hd.lab.business.dto.PageResult;
import com.hd.lab.common.ApiResponse;
import com.hd.lab.security.LoginUser;
import com.hd.lab.teaching.dto.TeachingCourseDTO;
import com.hd.lab.teaching.dto.TeachingSubmissionQueryDTO;
import com.hd.lab.teaching.service.TeachingQueryService;
import com.hd.lab.teaching.vo.TeachingCourseVO;
import com.hd.lab.teaching.vo.TeachingSubmissionVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/teaching")
public class TeachingQueryController {

    private final TeachingQueryService service;

    public TeachingQueryController(TeachingQueryService service) {
        this.service = service;
    }

    @GetMapping("/courses")
    @PreAuthorize("hasAnyAuthority('teaching:view','room:view')")
    public ApiResponse<PageResult<TeachingCourseVO>> courses(
        @RequestParam(name = "page", defaultValue = "1") int page,
        @RequestParam(name = "size", defaultValue = "20") int size,
        @RequestParam(name = "keyword", required = false) String keyword,
        @RequestParam(name = "semester", required = false) String semester,
        @RequestParam(name = "status", required = false) String status,
        @AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(service.courses(new TeachingCourseDTO(page, size, keyword, semester, status), user));
    }

    @GetMapping("/submissions")
    @PreAuthorize("hasAuthority('teaching:view')")
    public ApiResponse<PageResult<TeachingSubmissionVO>> submissions(
        @RequestParam(name = "page", defaultValue = "1") int page,
        @RequestParam(name = "size", defaultValue = "20") int size,
        @RequestParam(name = "keyword", required = false) String keyword,
        @RequestParam(name = "status", required = false) String status,
        @AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(service.submissions(new TeachingSubmissionQueryDTO(page, size, keyword, status), user));
    }
}
