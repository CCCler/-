package com.hd.lab.face.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import com.hd.lab.face.verification.FaceServiceClient;
import com.hd.lab.face.verification.FaceServiceResult;
import com.hd.lab.security.LoginUser;
import com.hd.lab.security.LoginUserService;
import com.hd.lab.auth.service.FaceChallenge;
import com.hd.lab.auth.service.FaceChallengeStore;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FaceEnrollmentService {
    private final FaceImageValidator validator;private final FaceServiceClient client;private final FaceEmbeddingCipher cipher;
    private final FaceProfileService profiles;private final PasswordEncoder passwords;private final ObjectMapper mapper;
    private final FaceChallengeStore challenges;private final LoginUserService users;
    public FaceEnrollmentService(FaceImageValidator validator,FaceServiceClient client,FaceEmbeddingCipher cipher,
        FaceProfileService profiles,PasswordEncoder passwords,ObjectMapper mapper,FaceChallengeStore challenges,LoginUserService users){this.validator=validator;this.client=client;this.cipher=cipher;this.profiles=profiles;this.passwords=passwords;this.mapper=mapper;this.challenges=challenges;this.users=users;}
    public void enroll(LoginUser user,String password,MultipartFile image){
        if(user==null||!user.getRoles().contains("ROLE_ADMIN"))throw new BusinessException(ErrorCode.FORBIDDEN,"仅管理员可录入人脸");
        if(password==null||!passwords.matches(password,user.getPassword()))throw new BusinessException(ErrorCode.UNAUTHORIZED,"密码验证失败");
        validator.validate(image);FaceServiceResult result=client.extract(image);
        if(result.detectedFaceCount()!=1||!result.qualityPassed()||result.embedding()==null)throw new BusinessException(ErrorCode.BAD_REQUEST,"人脸图片不符合录入要求");
        save(user,result);
    }

    public void initialEnroll(String ticket,String password,MultipartFile image){
        if(ticket==null||ticket.isBlank())throw new BusinessException(ErrorCode.UNAUTHORIZED,"人脸验证票据无效或已过期");
        FaceChallenge challenge=challenges.find(ticket).orElseThrow(()->new BusinessException(ErrorCode.UNAUTHORIZED,"人脸验证票据无效或已过期"));
        LoginUser user=(LoginUser)users.loadUserByUsername(challenge.username());
        if(!"ROLE_ADMIN".equals(challenge.role())||!user.getUserId().equals(challenge.userId())||profiles.hasEnabledProfile(user.getUserId()))
            throw new BusinessException(ErrorCode.FORBIDDEN,"初始人脸录入不适用");
        if(password==null||!passwords.matches(password,user.getPassword()))throw new BusinessException(ErrorCode.UNAUTHORIZED,"密码验证失败");
        validator.validate(image);FaceServiceResult result=client.extract(image);
        if(result.detectedFaceCount()!=1||!result.qualityPassed()||result.embedding()==null)throw new BusinessException(ErrorCode.BAD_REQUEST,"人脸图片不符合录入要求");
        if(!challenges.consume(ticket))throw new BusinessException(ErrorCode.UNAUTHORIZED,"人脸验证票据已使用或已过期");
        save(user,result);
    }

    private void save(LoginUser user,FaceServiceResult result){
        try{String serialized=mapper.writeValueAsString(result.embedding());profiles.saveOrUpdateEncryptedEmbedding(user.getUserId(),cipher.encrypt(serialized),result.modelName(),result.modelVersion());}
        catch(JsonProcessingException ex){throw new BusinessException(ErrorCode.SERVER_ERROR,"人脸特征处理失败");}
    }
}
