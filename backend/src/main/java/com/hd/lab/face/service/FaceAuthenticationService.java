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
        if(frames==null||frames.size()<6||frames.size()>12) throw unauthorized("请采集6至12帧活体图像");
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
            throw unauthorized(failureMessage(result.failureReason()));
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
    private String failureMessage(String reason){
        if(reason==null)return "活体验证失败，请重试";
        return switch(reason){
            case "multiple_faces"->"检测到多张人脸，请确保画面中只有本人";
            case "no_face"->"未检测到人脸，请将面部置于引导框内";
            case "face_outside_guide"->"请将面部完整置于引导框内";
            case "image_quality_too_low"->"画面清晰度不足，请改善光线并保持稳定";
            case "face_too_small"->"人脸距离摄像头过远，请靠近一些";
            case "blink_not_detected"->"未检测到眨眼，请在提示出现后自然眨眼";
            case "turn_left_not_detected"->"未检测到向左转头，请在提示出现后缓慢转动";
            case "turn_right_not_detected"->"未检测到向右转头，请在提示出现后缓慢转动";
            case "mouth_open_not_detected"->"未检测到张嘴，请在提示出现后完成动作";
            case "invalid_frame_count"->"活体图像采集不完整，请重新尝试";
            default->"活体验证失败，请重新按照提示完成动作";
        };
    }
    private BusinessException unauthorized(String message){return new BusinessException(ErrorCode.UNAUTHORIZED,message);}
}
