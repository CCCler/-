package com.hd.lab.teaching.controller;

import com.hd.lab.business.dto.PageResult;
import com.hd.lab.common.ApiResponse;
import com.hd.lab.security.LoginUser;
import com.hd.lab.teaching.dto.TeachingCourseDTO;
import com.hd.lab.teaching.dto.TeachingSubmissionQueryDTO;
import com.hd.lab.teaching.service.TeachingQueryService;
import com.hd.lab.teaching.vo.TeachingClassVO;
import com.hd.lab.teaching.vo.TeachingCourseVO;
import com.hd.lab.teaching.vo.TeachingOptionVO;
import com.hd.lab.teaching.vo.TeachingSubmissionVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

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

    @GetMapping("/courses/{courseId}/classes")
    @PreAuthorize("hasAnyAuthority('teaching:view','teaching:task:view','room:view')")
    public ApiResponse<List<TeachingClassVO>> courseClasses(
        @PathVariable(name = "courseId") Long courseId,
        @AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(service.courseClasses(courseId, user));
    }

    @GetMapping("/classes")
    @PreAuthorize("hasAnyAuthority('teaching:view','teaching:task:view','teaching:task:manage','room:view')")
    public ApiResponse<List<TeachingClassVO>> classes(@AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(service.classes(user));
    }

    @GetMapping("/teachers")
    @PreAuthorize("hasAnyAuthority('teaching:view','teaching:statistics:view')")
    public ApiResponse<List<TeachingOptionVO>> teachers(@AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(service.teachers(user));
    }

    @GetMapping("/rooms")
    @PreAuthorize("hasAnyAuthority('teaching:view','teaching:statistics:view','room:view')")
    public ApiResponse<List<TeachingOptionVO>> rooms(@AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(service.rooms(user));
    }

    @GetMapping("/equipment")
    @PreAuthorize("hasAnyAuthority('teaching:view','teaching:statistics:view','equipment:view')")
    public ApiResponse<List<TeachingOptionVO>> equipment(@AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(service.equipment(user));
    }

    @PutMapping("/courses/{courseId}/classes")
    @PreAuthorize("hasAuthority('teaching:task:manage')")
    public ApiResponse<List<TeachingClassVO>> updateCourseClasses(
        @PathVariable(name = "courseId") Long courseId,
        @RequestBody List<Long> classIds,
        @AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(service.updateCourseClasses(courseId, classIds, user));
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
