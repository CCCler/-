package com.hd.lab.face.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hd.lab.face.verification.FaceServiceClient;
import com.hd.lab.face.verification.FaceServiceResult;
import com.hd.lab.security.LoginUser;
import com.hd.lab.security.LoginUserService;
import com.hd.lab.auth.service.FaceChallenge;
import com.hd.lab.auth.service.FaceChallengeStore;
import com.hd.lab.system.entity.SysUser;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.List;
import java.util.Optional;
import java.time.Instant;
import static org.mockito.Mockito.*;

class FaceEnrollmentServiceTest {
    @Test void rechecksPasswordEncryptsEmbeddingAndDoesNotStoreImage(){
        FaceServiceClient client=mock(FaceServiceClient.class);FaceEmbeddingCipher cipher=mock(FaceEmbeddingCipher.class);
        FaceProfileService profiles=mock(FaceProfileService.class);PasswordEncoder passwords=mock(PasswordEncoder.class);
        MockMultipartFile image=new MockMultipartFile("image","face.jpg","image/jpeg",new byte[]{(byte)0xff,(byte)0xd8,(byte)0xff});
        when(passwords.matches("secret","encoded")).thenReturn(true);
        when(client.extract(image)).thenReturn(new FaceServiceResult(1,true,null,false,false,null,List.of(.1,.2),"SFace","2021dec"));
        when(cipher.encrypt("[0.1,0.2]")).thenReturn("encrypted");
        FaceEnrollmentService service=new FaceEnrollmentService(new FaceImageValidator(),client,cipher,profiles,passwords,new ObjectMapper(),mock(FaceChallengeStore.class),mock(LoginUserService.class));
        service.enroll(admin(),"secret",image);
        verify(profiles).saveOrUpdateEncryptedEmbedding(7L,"encrypted","SFace","2021dec");
    }
    @Test void unregisteredPasswordAuthenticatedAdminCanPerformOneTimeInitialEnrollment(){
        FaceServiceClient client=mock(FaceServiceClient.class);FaceEmbeddingCipher cipher=mock(FaceEmbeddingCipher.class);
        FaceProfileService profiles=mock(FaceProfileService.class);PasswordEncoder passwords=mock(PasswordEncoder.class);
        FaceChallengeStore challenges=mock(FaceChallengeStore.class);LoginUserService users=mock(LoginUserService.class);
        LoginUser admin=admin();MockMultipartFile image=new MockMultipartFile("image","face.jpg","image/jpeg",new byte[]{(byte)0xff,(byte)0xd8,(byte)0xff});
        when(challenges.find("ticket")).thenReturn(Optional.of(new FaceChallenge(7L,"admin","ROLE_ADMIN",Instant.now(),false,"BLINK")));
        when(challenges.consume("ticket")).thenReturn(true);when(users.loadUserByUsername("admin")).thenReturn(admin);
        when(passwords.matches("secret","encoded")).thenReturn(true);
        when(client.extract(image)).thenReturn(new FaceServiceResult(1,true,null,false,false,null,List.of(.1,.2),"SFace","2021dec"));
        when(cipher.encrypt("[0.1,0.2]")).thenReturn("encrypted");
        FaceEnrollmentService service=new FaceEnrollmentService(new FaceImageValidator(),client,cipher,profiles,passwords,new ObjectMapper(),challenges,users);

        service.initialEnroll("ticket","secret",image);

        verify(challenges).consume("ticket");verify(profiles).saveOrUpdateEncryptedEmbedding(7L,"encrypted","SFace","2021dec");
    }
    private LoginUser admin(){SysUser u=new SysUser();u.setId(7L);u.setUsername("admin");u.setPassword("encoded");u.setRealName("admin");u.setStatus("enabled");u.setUserType("admin");return new LoginUser(u,List.of("ROLE_ADMIN"),List.of());}
}
