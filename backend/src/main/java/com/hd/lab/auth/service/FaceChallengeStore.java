package com.hd.lab.auth.service;

import java.time.Duration;
import java.util.Optional;

public interface FaceChallengeStore {
    void save(String ticket, FaceChallenge challenge, Duration ttl);
    Optional<FaceChallenge> find(String ticket);
    boolean consume(String ticket);
}
