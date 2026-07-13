package com.hd.lab.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hd.lab.ai.dto.AiActionPreviewRequest;
import com.hd.lab.business.service.BusinessService;
import com.hd.lab.common.BusinessException;
import com.hd.lab.memberc.MemberCService;
import com.hd.lab.security.LoginUser;
import com.hd.lab.system.entity.SysUser;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class AiActionServiceTest {

    private final JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
    private final AiActionService service = new AiActionService(jdbcTemplate, new ObjectMapper(),
        mock(BusinessService.class), mock(MemberCService.class));

    @Test
    void blocksSafetyActionForStudentBeforeAccessingDatabase() {
        assertThatThrownBy(() -> service.preview(new AiActionPreviewRequest("safety_event", Map.of(), null, null), user("student")))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("无权限");

        verifyNoInteractions(jdbcTemplate);
    }

    @Test
    void rejectsUnknownActionBeforeAccessingDatabase() {
        assertThatThrownBy(() -> service.preview(new AiActionPreviewRequest("approve_reservation", Map.of(), null, null), user("admin")))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("无权限");

        verifyNoInteractions(jdbcTemplate);
    }

    @Test
    void rejectsInvalidTimeRangeDuringPreview() {
        Map<String, Object> fields = Map.of(
            "roomId", 2,
            "purpose", "课程实验",
            "startTime", "2026-07-25T18:00:00",
            "endTime", "2026-07-24T20:58:00",
            "participantCount", 6
        );

        assertThatThrownBy(() -> service.preview(new AiActionPreviewRequest("room_reservation", fields, null, null), user("admin")))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("开始时间必须早于结束时间");

        verifyNoInteractions(jdbcTemplate);
    }

    private static LoginUser user(String userType) {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setUsername(userType);
        user.setRealName(userType);
        user.setUserType(userType);
        user.setStatus("enabled");
        return new LoginUser(user, List.of("ROLE_" + userType.toUpperCase()), List.of());
    }
}
