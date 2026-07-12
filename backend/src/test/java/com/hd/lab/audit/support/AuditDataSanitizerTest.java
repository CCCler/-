package com.hd.lab.audit.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuditDataSanitizerTest {

    private final AuditDataSanitizer sanitizer = new AuditDataSanitizer(new ObjectMapper(), 160);

    @Test
    void removesSecretsRecursivelyAndTruncatesDetails() {
        Map<String, Object> nested = new LinkedHashMap<>();
        nested.put("token", "ey-secret-jwt");
        nested.put("note", "x".repeat(300));
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("username", "admin");
        payload.put("password", "plain-password");
        payload.put("nested", nested);

        String result = sanitizer.sanitize(payload);

        assertTrue(result.contains("admin"));
        assertTrue(result.contains("***"));
        assertTrue(result.endsWith("...[truncated]"));
        assertFalse(result.contains("plain-password"));
        assertFalse(result.contains("ey-secret-jwt"));
    }
}
