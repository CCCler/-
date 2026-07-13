package com.hd.lab.face.verification;

import com.hd.lab.face.entity.AdminFaceProfile;
import com.hd.lab.face.service.FaceEmbeddingCipher;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

@Component
@Profile("!dev")
public class RemoteFaceVerificationProvider implements FaceVerificationProvider {
    private final FaceServiceClient client;private final FaceEmbeddingCipher cipher;
    public RemoteFaceVerificationProvider(FaceServiceClient client,FaceEmbeddingCipher cipher){this.client=client;this.cipher=cipher;}
    @Override public FaceVerificationResult verify(List<MultipartFile> frames,AdminFaceProfile profile,String livenessAction){
        FaceServiceResult result=client.verifyLiveness(frames,cipher.decrypt(profile.getFaceEmbedding()),livenessAction);
        return new FaceVerificationResult(result.matched(),result.similarityScore()==null?0:result.similarityScore(),
            result.livenessPassed(),result.failureReason());
    }
}
