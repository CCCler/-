package com.hd.lab.auth.service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.data.redis.core.script.DefaultRedisScript;

@Repository
public class RedisFaceChallengeStore implements FaceChallengeStore {
    private final StringRedisTemplate redis;

    public RedisFaceChallengeStore(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public void save(String ticket, FaceChallenge challenge, Duration ttl) {
        String key = FaceRedisKeys.challenge(ticket);
        Map<String, String> values = new LinkedHashMap<>();
        values.put("userId", String.valueOf(challenge.userId()));
        values.put("username", challenge.username());
        values.put("role", challenge.role());
        values.put("createdAt", challenge.createdAt().toString());
        values.put("used", String.valueOf(challenge.used()));
        values.put("livenessAction", challenge.livenessAction());
        redis.opsForHash().putAll(key, values);
        redis.expire(key, ttl);
    }

    @Override
    public Optional<FaceChallenge> find(String ticket) {
        Map<Object,Object> values=redis.opsForHash().entries(FaceRedisKeys.challenge(ticket));
        if(values.isEmpty()) return Optional.empty();
        return Optional.of(new FaceChallenge(Long.valueOf(String.valueOf(values.get("userId"))),
            String.valueOf(values.get("username")),String.valueOf(values.get("role")),
            java.time.Instant.parse(String.valueOf(values.get("createdAt"))),
            Boolean.parseBoolean(String.valueOf(values.get("used"))),
            String.valueOf(values.get("livenessAction"))));
    }

    @Override
    public boolean consume(String ticket) {
        DefaultRedisScript<Long> script=new DefaultRedisScript<>(
            "if redis.call('EXISTS',KEYS[1])==0 then return 0 end " +
            "if redis.call('HGET',KEYS[1],'used')=='true' then return 0 end " +
            "redis.call('DEL',KEYS[1]); return 1",Long.class);
        Long result=redis.execute(script,java.util.List.of(FaceRedisKeys.challenge(ticket)));
        return Long.valueOf(1).equals(result);
    }
}
