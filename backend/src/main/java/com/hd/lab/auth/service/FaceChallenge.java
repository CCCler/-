package com.hd.lab.auth.service;

import java.time.Instant;

public record FaceChallenge(Long userId, String username, String role, Instant createdAt, boolean used,
                            String livenessAction) {
}
