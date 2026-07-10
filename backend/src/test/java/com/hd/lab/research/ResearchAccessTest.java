package com.hd.lab.research;

import com.hd.lab.research.security.ResearchAccess;
import com.hd.lab.security.LoginUser;
import com.hd.lab.system.entity.SysUser;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ResearchAccessTest {

    private final ResearchAccess researchAccess = new ResearchAccess();

    @Test
    void appliesTheResearchWorkspaceAccessMatrix() {
        assertThat(canAccess("admin", "projects")).isTrue();
        assertThat(canAccess("teacher", "minutes")).isTrue();
        assertThat(canAccess("researcher", "outputs")).isTrue();
        assertThat(canAccess("manager", "activities")).isTrue();
        assertThat(canAccess("manager", "projects")).isFalse();
        assertThat(canAccess("manager", "activity-approval")).isTrue();
        assertThat(canAccess("student", "activities")).isFalse();
        assertThat(canAccess("safety", "outputs")).isFalse();
    }

    private boolean canAccess(String userType, String feature) {
        SysUser user = new SysUser();
        user.setUserType(userType);
        user.setStatus("enabled");
        LoginUser loginUser = new LoginUser(user, List.of(), List.of());
        return researchAccess.canAccess(new TestingAuthenticationToken(loginUser, null), feature);
    }
}
