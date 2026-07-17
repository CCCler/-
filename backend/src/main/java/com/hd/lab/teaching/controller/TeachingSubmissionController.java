package com.hd.lab.teaching.controller;

import com.hd.lab.audit.annotation.OperationAudit;
import com.hd.lab.audit.enums.AuditOperationType;
import com.hd.lab.business.dto.PageResult;
import com.hd.lab.common.ApiResponse;
import com.hd.lab.security.LoginUser;
import com.hd.lab.teaching.dto.SubmissionCreateDTO;
import com.hd.lab.teaching.dto.SubmissionQueryDTO;
import com.hd.lab.teaching.dto.SubmissionResubmitDTO;
import com.hd.lab.teaching.dto.SubmissionReturnDTO;
import com.hd.lab.teaching.service.TeachingSubmissionService;
import com.hd.lab.teaching.vo.SubmissionDetailVO;
import com.hd.lab.teaching.vo.SubmissionVO;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/teaching")
public class TeachingSubmissionController {

    private final TeachingSubmissionService service;

    public TeachingSubmissionController(TeachingSubmissionService service) {
        this.service = service;
    }

    @PostMapping("/submission-files")
    @PreAuthorize("hasAnyAuthority('teaching:submission:submit','ROLE_STUDENT')")
    @OperationAudit(module = "teaching", action = "upload_submission_file", operationName = "上传实验报告附件", type = AuditOperationType.CREATE, bizType = "file_resource", recordResponse = true)
    public ApiResponse<Map<String,Object>> uploadSubmissionFile(@RequestParam("file") MultipartFile file,
        @AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(service.uploadSubmissionFile(file, user));
    }

    @GetMapping("/submissions/{submissionId}/files/{fileId}/download")
    @PreAuthorize("hasAnyAuthority('teaching:submission:view','teaching:submission:submit','ROLE_STUDENT')")
    public ResponseEntity<Resource> downloadSubmissionFile(@PathVariable(name = "submissionId") Long submissionId,
        @PathVariable(name = "fileId") Long fileId,
        @AuthenticationPrincipal LoginUser user) {
        TeachingSubmissionService.SubmissionFileDownload file = service.downloadFile(submissionId, fileId, user);
        MediaType mediaType;
        try {
            mediaType = file.contentType() == null || file.contentType().isBlank()
                ? MediaType.APPLICATION_OCTET_STREAM : MediaType.parseMediaType(file.contentType());
        } catch (IllegalArgumentException ignored) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }
        String disposition = ContentDisposition.attachment()
            .filename(file.fileName(), StandardCharsets.UTF_8)
            .build().toString();
        return ResponseEntity.ok()
            .contentType(mediaType)
            .contentLength(file.fileSize() == null ? file.path().toFile().length() : file.fileSize())
            .header(HttpHeaders.CONTENT_DISPOSITION, disposition)
            .body(new FileSystemResource(file.path()));
    }

    @PostMapping("/tasks/{taskId}/submissions")
    @PreAuthorize("hasAnyAuthority('teaching:submission:submit','ROLE_STUDENT')")
    @OperationAudit(module = "teaching", action = "submit_report", operationName = "提交实验报告", type = AuditOperationType.CREATE, bizType = "experiment_submission", recordResponse = true)
    public ApiResponse<SubmissionDetailVO> create(@PathVariable(name = "taskId") Long taskId,
        @Valid @RequestBody SubmissionCreateDTO dto, @AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(service.create(taskId, dto, user));
    }

    @GetMapping("/tasks/{taskId}/my-submission")
    @PreAuthorize("hasAnyAuthority('teaching:submission:submit','teaching:submission:view','ROLE_STUDENT')")
    public ApiResponse<SubmissionDetailVO> mine(@PathVariable(name = "taskId") Long taskId, @AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(service.mySubmission(taskId, user));
    }

    @GetMapping("/tasks/{taskId}/submissions")
    @PreAuthorize("hasAuthority('teaching:submission:view')")
    public ApiResponse<PageResult<SubmissionVO>> page(@PathVariable(name = "taskId") Long taskId,
        @RequestParam(name = "page", defaultValue = "1") int page,
        @RequestParam(name = "size", defaultValue = "20") int size,
        @RequestParam(name = "keyword", required = false) String keyword,
        @RequestParam(name = "status", required = false) String status,
        @RequestParam(name = "studentId", required = false) Long studentId,
        @AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(service.pageByTask(taskId, new SubmissionQueryDTO(page, size, keyword, status, studentId), user));
    }

    @GetMapping("/submissions/{id}")
    @PreAuthorize("hasAuthority('teaching:submission:view')")
    public ApiResponse<SubmissionDetailVO> detail(@PathVariable(name = "id") Long id, @AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(service.detail(id, user));
    }

    @PostMapping("/submissions/{id}/resubmit")
    @PreAuthorize("hasAnyAuthority('teaching:submission:submit','ROLE_STUDENT')")
    @OperationAudit(module = "teaching", action = "resubmit_report", operationName = "重新提交实验报告", type = AuditOperationType.UPDATE, bizType = "experiment_submission", bizIdExpression = "#id")
    public ApiResponse<SubmissionDetailVO> resubmit(@PathVariable(name = "id") Long id,
        @Valid @RequestBody SubmissionResubmitDTO dto, @AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(service.resubmit(id, dto, user));
    }

    @PostMapping("/submissions/{id}/return")
    @PreAuthorize("hasAnyAuthority('teaching:submission:return','teaching:review:manage','ROLE_TEACHER','ROLE_ADMIN')")
    @OperationAudit(module = "teaching", action = "return_report", operationName = "退回实验报告", type = AuditOperationType.UPDATE, bizType = "experiment_submission", bizIdExpression = "#id")
    public ApiResponse<SubmissionDetailVO> returnSubmission(@PathVariable(name = "id") Long id,
        @Valid @RequestBody SubmissionReturnDTO dto, @AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(service.returnSubmission(id, dto.comment(), user));
    }
}
