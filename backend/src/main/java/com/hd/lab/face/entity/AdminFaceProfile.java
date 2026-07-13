package com.hd.lab.face.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("admin_face_profile")
public class AdminFaceProfile {
    private Long id; private Long userId; private String faceEmbedding; private String modelName;
    private String modelVersion; private Boolean enabled; private LocalDateTime createdAt; private LocalDateTime updatedAt;
    public Long getId(){return id;} public void setId(Long id){this.id=id;}
    public Long getUserId(){return userId;} public void setUserId(Long userId){this.userId=userId;}
    public String getFaceEmbedding(){return faceEmbedding;} public void setFaceEmbedding(String faceEmbedding){this.faceEmbedding=faceEmbedding;}
    public String getModelName(){return modelName;} public void setModelName(String modelName){this.modelName=modelName;}
    public String getModelVersion(){return modelVersion;} public void setModelVersion(String modelVersion){this.modelVersion=modelVersion;}
    public Boolean getEnabled(){return enabled;} public void setEnabled(Boolean enabled){this.enabled=enabled;}
    public LocalDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(LocalDateTime createdAt){this.createdAt=createdAt;}
    public LocalDateTime getUpdatedAt(){return updatedAt;} public void setUpdatedAt(LocalDateTime updatedAt){this.updatedAt=updatedAt;}
}
