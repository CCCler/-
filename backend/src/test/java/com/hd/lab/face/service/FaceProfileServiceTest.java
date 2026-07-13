package com.hd.lab.face.service;

import com.hd.lab.face.entity.FaceAuthLog;
import com.hd.lab.face.mapper.AdminFaceProfileMapper;
import com.hd.lab.face.mapper.FaceAuthLogMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class FaceProfileServiceTest {
    @Test
    void queriesAndUpsertsEncryptedProfileWithoutRawImage() {
        AdminFaceProfileMapper profiles=mock(AdminFaceProfileMapper.class);
        FaceAuthLogMapper logs=mock(FaceAuthLogMapper.class);
        FaceProfileService service=new FaceProfileService(profiles,logs);
        when(profiles.existsEnabledByUserId(9L)).thenReturn(true);

        assertThat(service.hasEnabledProfile(9L)).isTrue();
        service.saveOrUpdateEncryptedEmbedding(9L,"encrypted-vector","mock-model","1");

        verify(profiles).upsert(9L,"encrypted-vector","mock-model","1");
    }

    @Test
    void persistsAuthenticationLog() {
        AdminFaceProfileMapper profiles=mock(AdminFaceProfileMapper.class);
        FaceAuthLogMapper logs=mock(FaceAuthLogMapper.class);
        FaceProfileService service=new FaceProfileService(profiles,logs);
        FaceAuthLog log=new FaceAuthLog(); log.setUserId(9L); log.setSuccess(false); log.setFailureReason("not matched");

        service.recordAuthentication(log);

        verify(logs).insert(log);
    }
}
