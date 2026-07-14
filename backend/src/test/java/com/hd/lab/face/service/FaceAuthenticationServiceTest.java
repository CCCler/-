package com.hd.lab.face.service;

import com.hd.lab.auth.dto.FaceVerifyResponse;
import com.hd.lab.auth.service.FaceChallenge;
import com.hd.lab.auth.service.FaceChallengeStore;
import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import com.hd.lab.face.entity.AdminFaceProfile;
import com.hd.lab.face.verification.FaceVerificationProvider;
import com.hd.lab.face.verification.FaceVerificationResult;
import com.hd.lab.security.JwtService;
import com.hd.lab.security.LoginUser;
import com.hd.lab.security.LoginUserService;
import com.hd.lab.system.entity.SysUser;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class FaceAuthenticationServiceTest {
    private FaceChallengeStore challenges; private FaceProfileService profiles; private FaceVerificationProvider provider;
    private LoginUserService users; private JwtService jwt; private FaceAuthenticationService service; private LoginUser admin;
    private FaceAttemptGuard attempts;

    @BeforeEach void setUp(){
        challenges=mock(FaceChallengeStore.class);profiles=mock(FaceProfileService.class);provider=mock(FaceVerificationProvider.class);
        users=mock(LoginUserService.class);jwt=mock(JwtService.class);attempts=mock(FaceAttemptGuard.class);admin=admin();
        @SuppressWarnings("unchecked") ObjectProvider<FaceVerificationProvider> objectProvider=mock(ObjectProvider.class);
        when(objectProvider.getIfAvailable()).thenReturn(provider);
        service=new FaceAuthenticationService(challenges,new FaceImageValidator(),profiles,objectProvider,users,jwt,attempts);
        when(users.loadUserByUsername("admin")).thenReturn(admin);
        when(profiles.enabledProfile(7L)).thenReturn(profile());
    }

    @Test void successfulVerificationConsumesTicketAndReturnsFaceJwt(){
        when(challenges.find("ticket")).thenReturn(Optional.of(challenge()));when(challenges.consume("ticket")).thenReturn(true);
        when(provider.verify(anyList(),any(),eq("BLINK"))).thenReturn(FaceVerificationResult.matched(.98));
        when(jwt.generateFaceVerifiedToken(admin)).thenReturn("face-jwt");when(jwt.getExpirationSeconds()).thenReturn(86400L);

        FaceVerifyResponse response=service.verify("ticket",frames(),mock(HttpServletRequest.class));

        assertThat(response.token()).isEqualTo("face-jwt");assertThat(response.faceVerified()).isTrue();
        verify(challenges).consume("ticket");verify(profiles).recordAuthentication(argThat(log->Boolean.TRUE.equals(log.getSuccess())));
    }

    @Test void failedMatchDoesNotIssueOrConsumeTicket(){
        when(challenges.find("ticket")).thenReturn(Optional.of(challenge()));
        when(provider.verify(anyList(),any(),eq("BLINK"))).thenReturn(FaceVerificationResult.failed(.21,"not matched"));

        assertThatThrownBy(()->service.verify("ticket",frames(),null)).isInstanceOf(BusinessException.class).hasMessage("人脸验证失败");
        verify(attempts).recordFailure(7L);
        verify(challenges,never()).consume(any());verify(jwt,never()).generateFaceVerifiedToken(any());
    }

    @Test void expiredTicketIsRejected(){
        when(challenges.find("expired")).thenReturn(Optional.empty());
        assertThatThrownBy(()->service.verify("expired",frames(),null)).isInstanceOf(BusinessException.class).hasMessageContaining("已过期");
        verifyNoInteractions(provider,jwt);
    }

    @Test void alreadyConsumedTicketCannotRedeemSecondJwt(){
        when(challenges.find("ticket")).thenReturn(Optional.of(challenge()));when(challenges.consume("ticket")).thenReturn(false);
        when(provider.verify(anyList(),any(),eq("BLINK"))).thenReturn(FaceVerificationResult.matched(.98));
        assertThatThrownBy(()->service.verify("ticket",frames(),null)).isInstanceOf(BusinessException.class).hasMessageContaining("已使用");
        verify(jwt,never()).generateFaceVerifiedToken(any());
    }

    @Test void invalidFileTypeIsRejectedBeforeTicketLookup(){
        MockMultipartFile text=new MockMultipartFile("image","face.txt","text/plain","face".getBytes());
        assertThatThrownBy(()->service.verify("ticket",List.of(text,text,text,text,text,text),null)).isInstanceOf(BusinessException.class).hasMessageContaining("JPEG");
        verify(challenges,never()).find(any());
    }

    @Test void failedLivenessIsLoggedAndCountedBeforeSimilarity(){
        when(challenges.find("ticket")).thenReturn(Optional.of(challenge()));
        when(provider.verify(anyList(),any(),eq("BLINK"))).thenReturn(new FaceVerificationResult(false,0,false,"liveness_action_not_detected"));
        assertThatThrownBy(()->service.verify("ticket",frames(),null)).isInstanceOf(BusinessException.class).hasMessageContaining("按照提示");
        verify(attempts).recordFailure(7L);verify(jwt,never()).generateFaceVerifiedToken(any());
        verify(profiles).recordAuthentication(argThat(log->Boolean.FALSE.equals(log.getLivenessPassed())));
    }

    @Test void administratorWithoutEnrolledFaceIsRejectedAndLogged(){
        when(challenges.find("ticket")).thenReturn(Optional.of(challenge()));when(profiles.enabledProfile(7L)).thenReturn(null);
        assertThatThrownBy(()->service.verify("ticket",frames(),null)).isInstanceOf(BusinessException.class).hasMessageContaining("尚未录入");
        verify(profiles).recordAuthentication(argThat(log->"管理员尚未录入人脸".equals(log.getFailureReason())));verifyNoInteractions(provider);
    }

    @Test void unavailableFaceServiceDoesNotIssueJwt(){
        when(challenges.find("ticket")).thenReturn(Optional.of(challenge()));
        when(provider.verify(anyList(),any(),eq("BLINK"))).thenThrow(new BusinessException(ErrorCode.SERVER_ERROR,"人脸识别服务暂不可用"));
        assertThatThrownBy(()->service.verify("ticket",frames(),null)).isInstanceOf(BusinessException.class).hasMessageContaining("暂不可用");
        verify(jwt,never()).generateFaceVerifiedToken(any());
    }

    @Test void lockedAdministratorIsRejectedBeforeFaceService(){
        when(challenges.find("ticket")).thenReturn(Optional.of(challenge()));
        doThrow(new BusinessException(ErrorCode.UNAUTHORIZED,"人脸验证失败次数过多，请15分钟后再试")).when(attempts).checkNotLocked(7L);
        assertThatThrownBy(()->service.verify("ticket",frames(),null)).isInstanceOf(BusinessException.class).hasMessageContaining("15分钟");
        verifyNoInteractions(provider);
    }

    @Test void oversizedFrameIsRejected(){
        byte[] content=new byte[(int)FaceImageValidator.MAX_BYTES+1];content[0]=(byte)0xff;content[1]=(byte)0xd8;content[2]=(byte)0xff;
        MockMultipartFile large=new MockMultipartFile("frames","large.jpg","image/jpeg",content);
        assertThatThrownBy(()->service.verify("ticket",List.of(large,large,large,large,large,large),null)).isInstanceOf(BusinessException.class).hasMessageContaining("2 MB");
        verify(challenges,never()).find(any());
    }

    private FaceChallenge challenge(){return new FaceChallenge(7L,"admin","ROLE_ADMIN",Instant.now(),false,"BLINK");}
    private AdminFaceProfile profile(){AdminFaceProfile p=new AdminFaceProfile();p.setUserId(7L);p.setFaceEmbedding("encrypted");p.setEnabled(true);return p;}
    private MockMultipartFile jpeg(){return new MockMultipartFile("image","face.jpg","image/jpeg",new byte[]{(byte)0xff,(byte)0xd8,(byte)0xff,1});}
    private List<MultipartFile> frames(){return java.util.stream.IntStream.range(0,10).mapToObj(index->(MultipartFile)jpeg()).toList();}
    private LoginUser admin(){SysUser u=new SysUser();u.setId(7L);u.setUsername("admin");u.setPassword("encoded");u.setRealName("管理员");u.setUserType("admin");u.setStatus("enabled");return new LoginUser(u,List.of("ROLE_ADMIN"),List.of("system:view"));}
}
