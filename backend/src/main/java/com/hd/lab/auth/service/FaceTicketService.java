package com.hd.lab.auth.service;

import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import com.hd.lab.security.LoginUser;
import org.springframework.dao.DataAccessException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

@Service
public class FaceTicketService {
    public static final long TTL_SECONDS = 120;
    private static final int TICKET_BYTES = 32;
    private static final String[] LIVENESS_ACTIONS = {"BLINK", "TURN_LEFT", "TURN_RIGHT", "OPEN_MOUTH"};

    public record IssuedChallenge(String ticket, String livenessAction) {}

    private final FaceChallengeStore store;
    private final SecureRandom secureRandom;

    @Autowired
    public FaceTicketService(FaceChallengeStore store) {
        this(store, new SecureRandom());
    }

    FaceTicketService(FaceChallengeStore store, SecureRandom secureRandom) {
        this.store = store;
        this.secureRandom = secureRandom;
    }

    public IssuedChallenge create(LoginUser user) {
        byte[] bytes = new byte[TICKET_BYTES];
        secureRandom.nextBytes(bytes);
        String ticket = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        String livenessAction = LIVENESS_ACTIONS[secureRandom.nextInt(LIVENESS_ACTIONS.length)];
        FaceChallenge challenge = new FaceChallenge(user.getUserId(), user.getUsername(), "ROLE_ADMIN", Instant.now(), false,
            livenessAction);
        try {
            store.save(ticket, challenge, Duration.ofSeconds(TTL_SECONDS));
        } catch (DataAccessException ex) {
            throw new BusinessException(ErrorCode.SERVER_ERROR, "人脸验证服务暂不可用");
        }
        return new IssuedChallenge(ticket, livenessAction);
    }
}
