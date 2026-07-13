package com.hd.lab.auth.service;

import com.hd.lab.security.LoginUser;
import com.hd.lab.system.entity.SysUser;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class FaceTicketServiceTest {
    @Test
    void createsRandomSinglePurposeChallengeWithTwoMinuteTtl() {
        FaceChallengeStore store = mock(FaceChallengeStore.class);
        FaceTicketService service = new FaceTicketService(store);
        LoginUser admin = admin();

        FaceTicketService.IssuedChallenge first = service.create(admin);
        FaceTicketService.IssuedChallenge second = service.create(admin);

        assertThat(first.ticket()).hasSize(43).isNotEqualTo(second.ticket());
        assertThat(first.livenessAction()).isIn("BLINK","TURN_LEFT","TURN_RIGHT","OPEN_MOUTH");
        verify(store, times(2)).save(any(String.class), any(FaceChallenge.class), eq(Duration.ofSeconds(120)));
        verify(store).save(eq(first.ticket()), argThat(challenge -> challenge.userId().equals(7L)
            && challenge.username().equals("admin") && challenge.role().equals("ROLE_ADMIN")
            && !challenge.used() && challenge.livenessAction()!=null), eq(Duration.ofSeconds(120)));
    }

    private LoginUser admin() {
        SysUser user = new SysUser();
        user.setId(7L);
        user.setUsername("admin");
        user.setPassword("encoded");
        user.setRealName("管理员");
        user.setUserType("admin");
        user.setStatus("enabled");
        return new LoginUser(user, List.of("ROLE_ADMIN"), List.of("system:view"));
    }
}
