package com.hd.lab.auth.service;

public final class FaceRedisKeys {
    public static final String CHALLENGE_PREFIX = "face:challenge:";
    public static final String FAILURE_PREFIX = "face:failures:";
    public static final String LOCK_PREFIX = "face:lock:";
    public static final String RATE_PREFIX = "face:rate:";

    private FaceRedisKeys() {
    }

    public static String challenge(String ticket) {
        return CHALLENGE_PREFIX + ticket;
    }

    public static String failures(Long userId) { return FAILURE_PREFIX + userId; }
    public static String lock(Long userId) { return LOCK_PREFIX + userId; }
    public static String rate(String client) { return RATE_PREFIX + client; }
}
