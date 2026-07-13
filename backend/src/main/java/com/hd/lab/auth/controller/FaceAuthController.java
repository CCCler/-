package com.hd.lab.auth.controller;

import com.hd.lab.auth.dto.FaceVerifyResponse;
import com.hd.lab.common.ApiResponse;
import com.hd.lab.face.service.FaceAuthenticationService;
import com.hd.lab.face.service.FaceEnrollmentService;
import com.hd.lab.face.service.FaceAttemptGuard;
import com.hd.lab.security.LoginUser;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

@RestController
@RequestMapping("/api/auth/face")
public class FaceAuthController {
    private final FaceAuthenticationService service; private final FaceEnrollmentService enrollment;private final FaceAttemptGuard attempts;
    public FaceAuthController(FaceAuthenticationService service,FaceEnrollmentService enrollment,FaceAttemptGuard attempts){this.service=service;this.enrollment=enrollment;this.attempts=attempts;}
    @PostMapping(value="/verify",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<FaceVerifyResponse> verify(@RequestParam String faceTicket,@RequestParam("frames") List<MultipartFile> frames,
                                                  HttpServletRequest request){
        return ApiResponse.success(service.verify(faceTicket,frames,request));
    }
    @PostMapping(value="/enroll",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN') and hasAuthority('FACE_VERIFIED')")
    public ApiResponse<Void> enroll(@RequestParam String password,@RequestParam MultipartFile image,
                                    @AuthenticationPrincipal LoginUser user){enrollment.enroll(user,password,image);return ApiResponse.success();}
    @PostMapping(value="/enroll/initial",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Void> initialEnroll(@RequestParam String faceTicket,@RequestParam String password,
                                           @RequestParam MultipartFile image,HttpServletRequest request){
        attempts.checkRateLimit(request.getRemoteAddr());enrollment.initialEnroll(faceTicket,password,image);return ApiResponse.success();
    }
}
