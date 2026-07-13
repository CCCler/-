package com.hd.lab.face.service;

import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

@Component
public class FaceEmbeddingCipher {
    private final String encodedKey; private final SecureRandom random=new SecureRandom();
    public FaceEmbeddingCipher(@Value("${app.face.embedding-key:}")String encodedKey){this.encodedKey=encodedKey;}
    public String encrypt(String plaintext){
        try{byte[] iv=new byte[12];random.nextBytes(iv);Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE,key(),new GCMParameterSpec(128,iv));byte[] encrypted=cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            byte[] packed=new byte[iv.length+encrypted.length];System.arraycopy(iv,0,packed,0,iv.length);System.arraycopy(encrypted,0,packed,iv.length,encrypted.length);
            return "v1:"+Base64.getEncoder().encodeToString(packed);
        }catch(BusinessException ex){throw ex;}catch(Exception ex){throw unavailable();}
    }
    public String decrypt(String value){
        try{if(value==null||!value.startsWith("v1:"))throw unavailable();byte[] packed=Base64.getDecoder().decode(value.substring(3));
            byte[] iv=java.util.Arrays.copyOfRange(packed,0,12),encrypted=java.util.Arrays.copyOfRange(packed,12,packed.length);
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,iv));
            return new String(cipher.doFinal(encrypted),StandardCharsets.UTF_8);
        }catch(BusinessException ex){throw ex;}catch(Exception ex){throw unavailable();}
    }
    private SecretKeySpec key(){byte[] bytes;try{bytes=Base64.getDecoder().decode(encodedKey);}catch(Exception ex){throw unavailable();}
        if(bytes.length!=32)throw unavailable();return new SecretKeySpec(bytes,"AES");}
    private BusinessException unavailable(){return new BusinessException(ErrorCode.SERVER_ERROR,"人脸特征加密配置不可用");}
}
