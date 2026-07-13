package com.hd.lab.duty.controller;

import com.hd.lab.common.ApiResponse;
import com.hd.lab.duty.dto.DutyCheckinRequest;
import com.hd.lab.duty.dto.DutyScheduleRequest;
import com.hd.lab.duty.dto.HygieneScoreRequest;
import com.hd.lab.duty.service.DutyService;
import com.hd.lab.security.LoginUser;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class DutyController {
    private final DutyService service;
    public DutyController(DutyService service) { this.service = service; }
    @GetMapping("/duty/areas") public ApiResponse<List<Map<String, Object>>> areas() { return ApiResponse.success(service.areas()); }
    @GetMapping("/duty/schedules") public ApiResponse<List<Map<String, Object>>> schedules() { return ApiResponse.success(service.schedules()); }
    @GetMapping("/duty/checkins") public ApiResponse<List<Map<String, Object>>> checkins(@AuthenticationPrincipal LoginUser user) { return ApiResponse.success(service.checkins(user)); }
    @GetMapping("/hygiene/scores") public ApiResponse<List<Map<String, Object>>> scores(@AuthenticationPrincipal LoginUser user) { return ApiResponse.success(service.scores(user)); }
    @GetMapping("/hygiene/rectifications") public ApiResponse<List<Map<String, Object>>> rectifications(@AuthenticationPrincipal LoginUser user) { return ApiResponse.success(service.rectifications(user)); }
    @PostMapping("/duty/schedules") @PreAuthorize("hasAnyRole('ROLE_ADMIN','ROLE_LAB_MANAGER','ROLE_SAFETY')")
    public ApiResponse<Map<String, Object>> schedule(@Valid @RequestBody DutyScheduleRequest request, @AuthenticationPrincipal LoginUser user) { return ApiResponse.success(service.schedule(request, user.getUserId())); }
    @PostMapping("/duty/checkins")
    public ApiResponse<Map<String, Object>> checkin(@Valid @RequestBody DutyCheckinRequest request, @AuthenticationPrincipal LoginUser user) { return ApiResponse.success(service.checkin(request, user.getUserId())); }
    @PostMapping("/duty/photos")
    public ApiResponse<Map<String, Object>> uploadPhoto(@RequestParam("file") MultipartFile file, @AuthenticationPrincipal LoginUser user) { return ApiResponse.success(service.uploadPhoto(file, user.getUserId())); }
    @GetMapping("/duty/photos/{fileName:.+}")
    public ResponseEntity<Resource> photo(@PathVariable String fileName) {
        Path directory = Paths.get(System.getProperty("user.dir"), "uploads", "duty").toAbsolutePath().normalize();
        Path file = directory.resolve(Paths.get(fileName).getFileName()).normalize();
        Resource photo = new FileSystemResource(file);
        if (!file.startsWith(directory) || !photo.exists()) return ResponseEntity.notFound().build();
        try {
            String contentType = Files.probeContentType(file);
            if (contentType == null || !contentType.startsWith("image/")) contentType = contentTypeFromName(file.getFileName().toString());
            MediaType mediaType = contentType == null ? MediaType.APPLICATION_OCTET_STREAM : MediaType.parseMediaType(contentType);
            return ResponseEntity.ok().contentType(mediaType).body(photo);
        } catch (Exception ignored) {
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM).body(photo);
        }
    }
    @PostMapping("/hygiene/scores") @PreAuthorize("hasAnyRole('ROLE_ADMIN','ROLE_LAB_MANAGER','ROLE_SAFETY')")
    public ApiResponse<Map<String, Object>> score(@Valid @RequestBody HygieneScoreRequest request, @AuthenticationPrincipal LoginUser user) { return ApiResponse.success(service.score(request, user.getUserId())); }

    private String contentTypeFromName(String fileName) {
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return MediaType.IMAGE_JPEG_VALUE;
        if (lower.endsWith(".png")) return MediaType.IMAGE_PNG_VALUE;
        if (lower.endsWith(".gif")) return MediaType.IMAGE_GIF_VALUE;
        if (lower.endsWith(".webp")) return "image/webp";
        if (lower.endsWith(".bmp")) return "image/bmp";
        return null;
    }
}
