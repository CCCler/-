package com.hd.lab.face.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("face_auth_log")
public class FaceAuthLog {
    private Long id; private Long userId; private Boolean success; private BigDecimal similarityScore;
    private Boolean livenessPassed; private String failureReason; private String ipAddress; private String userAgent;
    private LocalDateTime createdAt;
    public Long getId(){return id;} public void setId(Long id){this.id=id;}
    public Long getUserId(){return userId;} public void setUserId(Long userId){this.userId=userId;}
    public Boolean getSuccess(){return success;} public void setSuccess(Boolean success){this.success=success;}
    public BigDecimal getSimilarityScore(){return similarityScore;} public void setSimilarityScore(BigDecimal similarityScore){this.similarityScore=similarityScore;}
    public Boolean getLivenessPassed(){return livenessPassed;} public void setLivenessPassed(Boolean livenessPassed){this.livenessPassed=livenessPassed;}
    public String getFailureReason(){return failureReason;} public void setFailureReason(String failureReason){this.failureReason=failureReason;}
    public String getIpAddress(){return ipAddress;} public void setIpAddress(String ipAddress){this.ipAddress=ipAddress;}
    public String getUserAgent(){return userAgent;} public void setUserAgent(String userAgent){this.userAgent=userAgent;}
    public LocalDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(LocalDateTime createdAt){this.createdAt=createdAt;}
}
