package com.hd.lab.face.service;

import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Set;

@Component
public class FaceImageValidator {
    public static final long MAX_BYTES=2L*1024*1024;
    private static final Set<String> TYPES=Set.of("image/jpeg","image/png");

    public void validate(MultipartFile image){
        if(image==null||image.isEmpty()) throw bad("请选择人脸图片");
        if(image.getSize()>MAX_BYTES) throw bad("人脸图片不能超过 2 MB");
        if(!TYPES.contains(image.getContentType())) throw bad("仅支持 JPEG 或 PNG 图片");
        try{
            byte[] bytes=image.getBytes();
            boolean jpeg=bytes.length>=3&&(bytes[0]&255)==0xff&&(bytes[1]&255)==0xd8&&(bytes[2]&255)==0xff;
            boolean png=bytes.length>=8&&(bytes[0]&255)==0x89&&bytes[1]==0x50&&bytes[2]==0x4e&&bytes[3]==0x47;
            if(!jpeg&&!png) throw bad("图片内容不是有效的 JPEG 或 PNG");
        }catch(IOException ex){throw bad("无法读取人脸图片");}
    }
    private BusinessException bad(String message){return new BusinessException(ErrorCode.BAD_REQUEST,message);}
}
