package com.hd.lab.face.verification;

import com.hd.lab.face.entity.AdminFaceProfile;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

public interface FaceVerificationProvider {
    FaceVerificationResult verify(List<MultipartFile> frames, AdminFaceProfile profile, String livenessAction);
}
