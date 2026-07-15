package com.hd.lab.eln.controller;

import com.hd.lab.common.ApiResponse;
import com.hd.lab.eln.dto.ElnEntryRequest;
import com.hd.lab.eln.dto.ElnNotebookRequest;
import com.hd.lab.eln.dto.ElnReviewRequest;
import com.hd.lab.eln.service.ElnService;
import com.hd.lab.security.LoginUser;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/eln")
public class ElnController {

    private final ElnService elnService;

    public ElnController(ElnService elnService) {
        this.elnService = elnService;
    }

    @GetMapping("/notebooks")
    public ApiResponse<List<Map<String, Object>>> notebooks(@AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(elnService.notebooks(loginUser));
    }

    @GetMapping("/notebooks/{notebookNo}")
    public ApiResponse<Map<String, Object>> notebookDetail(@PathVariable("notebookNo") String notebookNo) {
        return ApiResponse.success(elnService.notebookDetail(notebookNo));
    }

    @PostMapping("/notebooks")
    @PreAuthorize("hasAnyRole('ROLE_STUDENT', 'ROLE_RESEARCHER', 'ROLE_ADMIN', 'ROLE_LAB_MANAGER')")
    public ApiResponse<Map<String, Object>> createNotebook(@Valid @RequestBody ElnNotebookRequest request,
                                                            @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(elnService.createNotebook(request, loginUser.getUserId()));
    }

    @GetMapping("/entries")
    public ApiResponse<List<Map<String, Object>>> entries(@AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(elnService.entries(loginUser));
    }

    @PostMapping("/entries")
    @PreAuthorize("hasAnyRole('ROLE_STUDENT', 'ROLE_RESEARCHER', 'ROLE_ADMIN', 'ROLE_LAB_MANAGER')")
    public ApiResponse<Map<String, Object>> createEntry(@Valid @RequestBody ElnEntryRequest request,
                                                         @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(elnService.createEntry(request, loginUser.getUserId()));
    }

    @GetMapping("/entries/{entryNo}/versions")
    public ApiResponse<Map<String, Object>> versions(@PathVariable("entryNo") String entryNo) {
        return ApiResponse.success(elnService.versions(entryNo));
    }

    @PutMapping("/entries/{entryNo}")
    public ApiResponse<Map<String, Object>> updateEntry(@PathVariable("entryNo") String entryNo,
                                                         @RequestBody Map<String, String> body,
                                                         @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(elnService.updateEntry(entryNo,
                body.get("title"), body.get("content"), body.get("attachmentUrl"),
                loginUser.getUserId()));
    }

    @GetMapping("/templates")
    public ApiResponse<List<Map<String, Object>>> templates() {
        return ApiResponse.success(elnService.templates());
    }

    @PostMapping("/templates")
    public ApiResponse<Map<String, Object>> createTemplate(@RequestBody Map<String, String> body,
                                                            @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(elnService.createTemplate(
                body.get("templateName"), body.get("description"), body.get("sections"),
                loginUser.getUserId()));
    }

    @PostMapping("/reviews")
    @PreAuthorize("hasAnyRole('ROLE_TEACHER', 'ROLE_ADMIN', 'ROLE_LAB_MANAGER')")
    public ApiResponse<Map<String, Object>> createReview(@Valid @RequestBody ElnReviewRequest request,
                                                          @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(elnService.createReview(request, loginUser.getUserId()));
    }

    @PostMapping("/files")
    public ApiResponse<Map<String, Object>> uploadFile(@RequestParam("file") MultipartFile file,
                                                        @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(elnService.uploadFile(file, loginUser.getUserId()));
    }

    @GetMapping("/files/**")
    public ResponseEntity<Resource> downloadFile(jakarta.servlet.http.HttpServletRequest request,
                                                  @RequestParam(value = "download", defaultValue = "0") String download) {
        String fileName = URLDecoder.decode(request.getRequestURI().replace("/api/eln/files/", ""), StandardCharsets.UTF_8);
        File file = Paths.get(System.getProperty("user.dir"), "uploads", "eln", fileName).toFile();
        if (!file.exists()) {
            return ResponseEntity.notFound().build();
        }
        Resource resource = new FileSystemResource(file);
        boolean isDownload = "1".equals(download);
        String contentType = isDownload ? "application/octet-stream" : "application/octet-stream";
        if (!isDownload) {
            try { String p = java.nio.file.Files.probeContentType(file.toPath()); if (p != null) contentType = p; } catch (Exception ignored) {}
        }
        String disposition = isDownload ? "attachment" : "inline";
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition + "; filename=\"" + file.getName() + "\"")
                .body(resource);
    }
}
