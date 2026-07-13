package com.hd.lab.teaching.controller;

import com.hd.lab.audit.annotation.OperationAudit;
import com.hd.lab.audit.enums.AuditOperationType;
import com.hd.lab.business.dto.PageResult;
import com.hd.lab.common.ApiResponse;
import com.hd.lab.security.LoginUser;
import com.hd.lab.teaching.dto.GradeQueryDTO;
import com.hd.lab.teaching.dto.ReviewCompleteDTO;
import com.hd.lab.teaching.dto.ReviewStartDTO;
import com.hd.lab.teaching.service.TeachingReviewService;
import com.hd.lab.teaching.vo.GradeVO;
import com.hd.lab.teaching.vo.ReviewDetailVO;
import com.hd.lab.teaching.vo.ReviewListVO;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/teaching")
public class TeachingReviewController {
    private final TeachingReviewService service;
    public TeachingReviewController(TeachingReviewService service){this.service=service;}

    @GetMapping("/reviews/tasks/{taskId}")
    @PreAuthorize("hasAuthority('teaching:review:view')")
    public ApiResponse<PageResult<ReviewListVO>> reviews(@PathVariable(name="taskId") Long taskId,
        @RequestParam(name="page",defaultValue="1") int page,@RequestParam(name="size",defaultValue="20") int size,
        @AuthenticationPrincipal LoginUser user){return ApiResponse.success(service.reviews(taskId,page,size,user));}

    @GetMapping("/reviews/{submissionId}")
    @PreAuthorize("hasAuthority('teaching:review:view')")
    public ApiResponse<ReviewDetailVO> detail(@PathVariable(name="submissionId") Long submissionId,
        @AuthenticationPrincipal LoginUser user){return ApiResponse.success(service.detail(submissionId,user));}

    @PostMapping("/reviews/{submissionId}/start")
    @PreAuthorize("hasAuthority('teaching:review:manage')")
    @OperationAudit(module="teaching",action="start_review",operationName="开始批阅实验报告",type=AuditOperationType.UPDATE,bizType="experiment_submission",bizIdExpression="#submissionId")
    public ApiResponse<ReviewDetailVO> start(@PathVariable(name="submissionId") Long submissionId,
        @Valid @RequestBody ReviewStartDTO dto,@AuthenticationPrincipal LoginUser user){return ApiResponse.success(service.start(submissionId,dto,user));}

    @PostMapping("/reviews/{submissionId}/complete")
    @PreAuthorize("hasAuthority('teaching:review:manage')")
    @OperationAudit(module="teaching",action="complete_review",operationName="完成实验报告批阅",type=AuditOperationType.UPDATE,bizType="experiment_submission",bizIdExpression="#submissionId")
    public ApiResponse<ReviewDetailVO> complete(@PathVariable(name="submissionId") Long submissionId,
        @Valid @RequestBody ReviewCompleteDTO dto,@AuthenticationPrincipal LoginUser user){return ApiResponse.success(service.complete(submissionId,dto,user));}

    @GetMapping("/grades")
    @PreAuthorize("hasAuthority('teaching:grade:view')")
    public ApiResponse<PageResult<GradeVO>> grades(@RequestParam(name="page",defaultValue="1") int page,
        @RequestParam(name="size",defaultValue="20") int size,@RequestParam(name="courseId",required=false) Long courseId,
        @RequestParam(name="taskId",required=false) Long taskId,@RequestParam(name="studentId",required=false) Long studentId,
        @AuthenticationPrincipal LoginUser user){return ApiResponse.success(service.grades(new GradeQueryDTO(page,size,courseId,taskId,studentId),user));}
}
