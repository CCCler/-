package com.hd.lab.face.service;

import com.hd.lab.auth.dto.FaceVerifyResponse;
import com.hd.lab.auth.dto.UserProfileResponse;
import com.hd.lab.auth.service.FaceChallenge;
import com.hd.lab.auth.service.FaceChallengeStore;
import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import com.hd.lab.face.entity.AdminFaceProfile;
import com.hd.lab.face.entity.FaceAuthLog;
import com.hd.lab.face.verification.FaceVerificationProvider;
import com.hd.lab.face.verification.FaceVerificationResult;
import com.hd.lab.security.JwtService;
import com.hd.lab.security.LoginUser;
import com.hd.lab.security.LoginUserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;

@Service
public class FaceAuthenticationService {
    private final FaceChallengeStore challenges; private final FaceImageValidator images;
    private final FaceProfileService profiles; private final ObjectProvider<FaceVerificationProvider> providers;
    private final LoginUserService users; private final JwtService jwt; private final FaceAttemptGuard attempts;
    public FaceAuthenticationService(FaceChallengeStore challenges,FaceImageValidator images,FaceProfileService profiles,
        ObjectProvider<FaceVerificationProvider> providers,LoginUserService users,JwtService jwt,FaceAttemptGuard attempts){
        this.challenges=challenges;this.images=images;this.profiles=profiles;this.providers=providers;this.users=users;this.jwt=jwt;
        this.attempts=attempts;
    }

    public FaceVerifyResponse verify(String ticket, List<MultipartFile> frames, HttpServletRequest request){
        attempts.checkRateLimit(request==null?null:request.getRemoteAddr());
        if(ticket==null||ticket.isBlank()||ticket.length()>256){record(null,false,null,false,"ticket_invalid",request);throw unauthorized("人脸验证票据无效或已过期");}
        if(frames==null||frames.size()<3||frames.size()>8) throw unauthorized("请采集3至8帧活体图像");
        frames.forEach(images::validate);
        FaceChallenge challenge=challenges.find(ticket).orElse(null);
        if(challenge==null){record(null,false,null,false,"ticket_expired",request);throw unauthorized("人脸验证票据无效或已过期");}
        if(challenge.used()||!"ROLE_ADMIN".equals(challenge.role())) throw unauthorized("人脸验证票据无效或已过期");
        try{attempts.checkNotLocked(challenge.userId());}catch(BusinessException ex){record(challenge.userId(),false,null,false,"temporarily_locked",request);throw ex;}
        LoginUser user=(LoginUser)users.loadUserByUsername(challenge.username());
        if(!user.getUserId().equals(challenge.userId())||!user.getRoles().contains("ROLE_ADMIN")) throw unauthorized("人脸验证票据无效");
        AdminFaceProfile profile=profiles.enabledProfile(user.getUserId());
        if(profile==null){record(user.getUserId(),false,null,false,"管理员尚未录入人脸",request);throw unauthorized("管理员尚未录入人脸");}
        FaceVerificationProvider provider=providers.getIfAvailable();
        if(provider==null) throw new BusinessException(ErrorCode.SERVER_ERROR,"人脸验证服务未启用");
        FaceVerificationResult result=provider.verify(frames,profile,challenge.livenessAction());
        if(!result.livenessPassed()){
            attempts.recordFailure(user.getUserId());
            record(user.getUserId(),false,result.similarityScore(),false,
                result.failureReason()==null?"liveness_failed":result.failureReason(),request);
            throw unauthorized("活体验证失败");
        }
        if(!result.matched()){
            attempts.recordFailure(user.getUserId());
            record(user.getUserId(),false,result.similarityScore(),result.livenessPassed(),result.failureReason(),request);
            throw unauthorized("人脸验证失败");
        }
        if(!challenges.consume(ticket)){record(user.getUserId(),false,result.similarityScore(),true,"ticket_expired",request);throw unauthorized("人脸验证票据已使用或已过期");}
        attempts.clearFailures(user.getUserId());
        record(user.getUserId(),true,result.similarityScore(),result.livenessPassed(),null,request);
        String token=jwt.generateFaceVerifiedToken(user);
        return new FaceVerifyResponse(token,"Bearer",jwt.getExpirationSeconds(),true,UserProfileResponse.from(user),
            user.getRoles(),user.getPermissions());
    }

    private void record(Long userId,boolean success,Double score,boolean liveness,String reason,HttpServletRequest request){
        FaceAuthLog log=new FaceAuthLog();log.setUserId(userId);log.setSuccess(success);
        log.setSimilarityScore(score==null?null:BigDecimal.valueOf(score));log.setLivenessPassed(liveness);
        log.setFailureReason(reason);log.setIpAddress(request==null?null:request.getRemoteAddr());
        log.setUserAgent(request==null?null:request.getHeader("User-Agent"));profiles.recordAuthentication(log);
    }
    private BusinessException unauthorized(String message){return new BusinessException(ErrorCode.UNAUTHORIZED,message);}
}
