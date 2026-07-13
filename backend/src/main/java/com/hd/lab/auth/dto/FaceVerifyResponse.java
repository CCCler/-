package com.hd.lab.auth.dto;

import java.util.List;

public record FaceVerifyResponse(String token,String tokenType,long expiresIn,boolean faceVerified,
                                 UserProfileResponse user,List<String> roles,List<String> permissions) {
}
