package com.hd.lab.face.service;

import com.hd.lab.auth.service.FaceRedisKeys;
import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class FaceAttemptGuard {
    private final StringRedisTemplate redis;
    private final int maxFailures; private final int lockSeconds; private final int rateLimit; private final int rateWindowSeconds;

    @Autowired
    public FaceAttemptGuard(StringRedisTemplate redis,
                            @Value("${app.face.max-failures:5}") int maxFailures,
                            @Value("${app.face.lock-seconds:900}") int lockSeconds,
                            @Value("${app.face.rate-limit:10}") int rateLimit,
                            @Value("${app.face.rate-window-seconds:60}") int rateWindowSeconds) {
        this.redis=redis;this.maxFailures=maxFailures;this.lockSeconds=lockSeconds;
        this.rateLimit=rateLimit;this.rateWindowSeconds=rateWindowSeconds;
    }

    FaceAttemptGuard(StringRedisTemplate redis) { this(redis,5,900,10,60); }

    public void checkRateLimit(String client) {
        String key = FaceRedisKeys.rate(client == null || client.isBlank() ? "unknown" : client);
        long count = incrementWithTtl(key, rateWindowSeconds);
        if (count > rateLimit) throw unauthorized("人脸验证请求过于频繁，请稍后再试");
    }

    public void checkNotLocked(Long userId) {
        if (Boolean.TRUE.equals(redis.hasKey(FaceRedisKeys.lock(userId)))) {
            throw unauthorized("人脸验证失败次数过多，请15分钟后再试");
        }
    }

    public void recordFailure(Long userId) {
        long count = incrementWithTtl(FaceRedisKeys.failures(userId), lockSeconds);
        if (count >= maxFailures) {
            redis.opsForValue().set(FaceRedisKeys.lock(userId), "1", java.time.Duration.ofSeconds(lockSeconds));
        }
    }

    public void clearFailures(Long userId) {
        redis.delete(List.of(FaceRedisKeys.failures(userId), FaceRedisKeys.lock(userId)));
    }

    private long incrementWithTtl(String key, int ttlSeconds) {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>(
            "local n=redis.call('INCR',KEYS[1]); if n==1 then redis.call('EXPIRE',KEYS[1],ARGV[1]) end; return n",
            Long.class);
        Long result = redis.execute(script, List.of(key), String.valueOf(ttlSeconds));
        if (result == null) throw new BusinessException(ErrorCode.SERVER_ERROR, "人脸验证服务暂不可用");
        return result;
    }

    private BusinessException unauthorized(String message) {
        return new BusinessException(ErrorCode.UNAUTHORIZED, message);
    }
}
