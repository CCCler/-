package com.hd.lab.face.service;

import com.hd.lab.face.entity.AdminFaceProfile;
import com.hd.lab.face.entity.FaceAuthLog;
import com.hd.lab.face.mapper.AdminFaceProfileMapper;
import com.hd.lab.face.mapper.FaceAuthLogMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FaceProfileService {
    private final AdminFaceProfileMapper profiles;
    private final FaceAuthLogMapper logs;

    public FaceProfileService(AdminFaceProfileMapper profiles, FaceAuthLogMapper logs) {
        this.profiles=profiles; this.logs=logs;
    }

    public boolean hasEnabledProfile(Long userId) { return profiles.existsEnabledByUserId(userId); }
    public AdminFaceProfile enabledProfile(Long userId) { return profiles.selectEnabledByUserId(userId); }

    @Transactional
    public void saveOrUpdateEncryptedEmbedding(Long userId,String encryptedEmbedding,String modelName,String modelVersion) {
        profiles.upsert(userId,encryptedEmbedding,modelName,modelVersion);
    }

    public void recordAuthentication(FaceAuthLog log) { logs.insert(log); }
}
