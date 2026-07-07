package com.hd.lab.security;

import com.hd.lab.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
public class JwtService {

    private final AppProperties appProperties;

    public JwtService(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    public String generateToken(LoginUser loginUser) {
        Date now = new Date();
        Date expiresAt = new Date(now.getTime() + appProperties.getJwt().getExpirationSeconds() * 1000);
        return Jwts.builder()
            .subject(loginUser.getUsername())
            .claim("userId", loginUser.getUserId())
            .issuedAt(now)
            .expiration(expiresAt)
            .signWith(secretKey())
            .compact();
    }

    public String getUsername(String token) {
        return parseClaims(token).getSubject();
    }

    public boolean isValid(String token) {
        parseClaims(token);
        return true;
    }

    public long getExpirationSeconds() {
        return appProperties.getJwt().getExpirationSeconds();
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
            .verifyWith(secretKey())
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }

    private SecretKey secretKey() {
        return Keys.hmacShaKeyFor(appProperties.getJwt().getSecret().getBytes(StandardCharsets.UTF_8));
    }
}
