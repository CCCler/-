package com.hd.lab.teaching;

import com.hd.lab.security.LoginUser;
import com.hd.lab.system.entity.SysUser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.monitor.scheduling-enabled=false")
@AutoConfigureMockMvc
class TeachingStatisticsControllerTest {
    @Autowired MockMvc mockMvc;

    @Test
    void exposesAllSixScopedStatisticsEndpoints() throws Exception {
        for (String endpoint : List.of("overview", "tasks", "submissions", "scores", "processes", "resources")) {
            mockMvc.perform(get("/api/teaching/statistics/" + endpoint)
                    .with(authentication(admin())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.scope").value("all"));
        }
    }

    @Test
    void rejectsStatisticsWithoutPermission() throws Exception {
        SysUser value = user(2L, "teacher");
        LoginUser principal = new LoginUser(value, List.of("ROLE_TEACHER"), List.of("teaching:task:view"));
        mockMvc.perform(get("/api/teaching/statistics/overview")
                .with(authentication(new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()))))
            .andExpect(status().isForbidden());
    }

    private UsernamePasswordAuthenticationToken admin() {
        LoginUser principal = new LoginUser(user(1L, "admin"), List.of("ROLE_ADMIN"), List.of("teaching:statistics:view"));
        return new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
    }

    private SysUser user(long id, String type) {
        SysUser value = new SysUser(); value.setId(id); value.setUsername(type + id); value.setPassword("unused");
        value.setRealName(type); value.setUserType(type); value.setStatus("enabled"); return value;
    }
}
