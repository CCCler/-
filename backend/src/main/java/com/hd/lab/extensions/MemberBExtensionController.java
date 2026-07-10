package com.hd.lab.extensions;

import com.hd.lab.common.ApiResponse;
import com.hd.lab.security.LoginUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class MemberBExtensionController {

    private final MemberBExtensionService service;

    public MemberBExtensionController(MemberBExtensionService service) {
        this.service = service;
    }

    @GetMapping("/panoramas")
    public ApiResponse<List<Map<String, Object>>> panoramas(
        @RequestParam(name = "visibility", required = false) String visibility,
        @RequestParam(name = "roomId", required = false) Long roomId) {
        return ApiResponse.success(service.panoramas(visibility, roomId));
    }

    @PostMapping("/panoramas/{id}/hotspots")
    public ApiResponse<Map<String, Object>> createPanoramaHotspot(
        @PathVariable("id") Long id,
        @Valid @RequestBody MemberBExtensionRequests.PanoramaHotspotRequest request,
        @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(service.createPanoramaHotspot(id, request, loginUser.getUserId()));
    }

    @GetMapping("/panoramas/{id}/scene")
    public ApiResponse<Map<String, Object>> panoramaScene(@PathVariable("id") Long id) {
        return ApiResponse.success(service.panoramaScene(id));
    }

    @PostMapping("/visit-logs")
    public ApiResponse<Map<String, Object>> createVisitLog(
        @Valid @RequestBody MemberBExtensionRequests.VisitLogRequest request,
        @AuthenticationPrincipal LoginUser loginUser) {
        Long operatorId = loginUser == null ? null : loginUser.getUserId();
        return ApiResponse.success(service.createVisitLog(request, operatorId));
    }
}
