package com.hd.lab.monitor.support;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class AlertFingerprint {
    private AlertFingerprint() {}

    public static String sha256(Long ruleId, String ruleCode, String nodeKey, String metricCode,
                                String dimensionType, String dimensionKey) {
        String[] values = { String.valueOf(ruleId), ruleCode, nodeKey, metricCode, dimensionType, dimensionKey };
        StringBuilder canonical = new StringBuilder();
        for (String value : values) {
            String safe = value == null ? "" : value;
            canonical.append(safe.length()).append(':').append(safe);
        }
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(canonical.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
