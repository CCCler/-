package com.hd.lab.face.service;

import com.hd.lab.auth.service.FaceRedisKeys;
import com.hd.lab.common.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class FaceAttemptGuardTest {
    @Test void fifthFailureLocksAccountForFifteenMinutes() {
        StringRedisTemplate redis=mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked") ValueOperations<String,String> values=mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(redis.execute(any(),anyList(),any())).thenReturn(5L);
        FaceAttemptGuard guard=new FaceAttemptGuard(redis);

        guard.recordFailure(7L);

        verify(values).set(FaceRedisKeys.lock(7L),"1",Duration.ofMinutes(15));
    }

    @Test void lockedAccountIsRejectedBeforeRecognition() {
        StringRedisTemplate redis=mock(StringRedisTemplate.class);
        when(redis.hasKey(FaceRedisKeys.lock(7L))).thenReturn(true);
        FaceAttemptGuard guard=new FaceAttemptGuard(redis);

        assertThatThrownBy(()->guard.checkNotLocked(7L)).isInstanceOf(BusinessException.class)
            .hasMessageContaining("15分钟");
    }

    @Test void eleventhRequestInOneMinuteIsRateLimited() {
        StringRedisTemplate redis=mock(StringRedisTemplate.class);
        when(redis.execute(any(),anyList(),any())).thenReturn(11L);
        FaceAttemptGuard guard=new FaceAttemptGuard(redis);

        assertThatThrownBy(()->guard.checkRateLimit("127.0.0.1")).isInstanceOf(BusinessException.class)
            .hasMessageContaining("频繁");
    }
}
