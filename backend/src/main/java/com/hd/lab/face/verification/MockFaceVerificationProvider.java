package com.hd.lab.face.verification;

import com.hd.lab.face.entity.AdminFaceProfile;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

@Component
@Profile("dev")
public class MockFaceVerificationProvider implements FaceVerificationProvider {
    private final boolean success; private final double score;
    public MockFaceVerificationProvider(@Value("${app.face.mock.success:true}")boolean success,
                                        @Value("${app.face.mock.similarity-score:0.99}")double score){this.success=success;this.score=score;}
    @Override public FaceVerificationResult verify(List<MultipartFile> frames,AdminFaceProfile profile,String livenessAction){
        return success?FaceVerificationResult.matched(score):FaceVerificationResult.failed(score,"人脸验证未通过");
    }
}
