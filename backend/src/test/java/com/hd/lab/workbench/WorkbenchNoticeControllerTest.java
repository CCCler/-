package com.hd.lab.workbench;

import com.hd.lab.security.LoginUser;
import com.hd.lab.system.entity.SysUser;
import com.hd.lab.workbench.controller.WorkbenchNoticeController;
import com.hd.lab.workbench.service.WorkbenchNoticeService;
import com.hd.lab.workbench.vo.WorkbenchNoticeResponseVO;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class WorkbenchNoticeControllerTest {
    private final WorkbenchNoticeService service = mock(WorkbenchNoticeService.class);
    private final WorkbenchNoticeController controller = new WorkbenchNoticeController(service);

    @Test
    void returnsNoticesForAuthenticatedPrincipalWithoutAcceptingUserId() throws Exception {
        LoginUser user = user(23L);
        var payload = new WorkbenchNoticeResponseVO(LocalDateTime.now(), 0, Map.of(
            "critical", 0L, "warning", 0L, "info", 0L), List.of());
        when(service.notices(user, 5)).thenReturn(payload);

        var response = controller.notices(5, user);

        assertThat(response.getCode()).isZero();
        assertThat(response.getData()).isSameAs(payload);
        verify(service).notices(user, 5);
    }

    @Test
    void endpointUsesDashboardPermissionAndExplicitLimitParameterName() throws Exception {
        assertThat(WorkbenchNoticeController.class.getAnnotation(RequestMapping.class).value())
            .containsExactly("/api/workbench");
        Method method = WorkbenchNoticeController.class.getDeclaredMethod("notices", int.class, LoginUser.class);
        assertThat(method.getAnnotation(GetMapping.class).value()).containsExactly("/notices");
        assertThat(method.getAnnotation(PreAuthorize.class).value()).isEqualTo("hasAuthority('dashboard:view')");
        RequestParam requestParam = method.getParameters()[0].getAnnotation(RequestParam.class);
        assertThat(requestParam.name()).isEqualTo("limit");
        assertThat(requestParam.defaultValue()).isEqualTo("8");
    }

    private LoginUser user(long id) {
        SysUser value = new SysUser();
        value.setId(id);
        value.setUsername("student" + id);
        value.setPassword("unused");
        value.setRealName("student");
        value.setUserType("student");
        value.setStatus("enabled");
        return new LoginUser(value, List.of("ROLE_STUDENT"), List.of("dashboard:view"));
    }
}
