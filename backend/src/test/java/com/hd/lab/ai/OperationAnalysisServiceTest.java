package com.hd.lab.ai;

import com.hd.lab.ai.dto.AiChatResponse;
import com.hd.lab.security.LoginUser;
import com.hd.lab.system.entity.SysUser;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class OperationAnalysisServiceTest {

    private final JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
    private final OperationAnalysisService service = new OperationAnalysisService(jdbcTemplate);

    @Test
    void aggregatesFourCategoriesForGlobalOperator() {
        when(jdbcTemplate.queryForObject(any(String.class), eq(Long.class), any(Object[].class))).thenReturn(2L);
        when(jdbcTemplate.queryForObject("SELECT MAX(snapshot_date) FROM metric_snapshot", LocalDate.class))
            .thenReturn(LocalDate.of(2026, 7, 13));

        AiChatResponse.Analysis result = service.analyze(loginUser("admin", List.of()));

        assertThat(result.scopes()).containsExactly("设备", "场地", "耗材", "安全事件", "效能");
        assertThat(result.evidence()).extracting(AiChatResponse.Metric::name)
            .contains("可用设备数", "开放场地数", "低库存耗材数", "待处理安全事件", "最新效能快照指标数");
        assertThat(result.timeRange()).contains("当前时点实时状态").contains("最近7天");
        assertThat(result.risks()).isNotEmpty();
        assertThat(result.suggestions()).isNotEmpty();
    }

    @Test
    void filtersCategoriesByPermissionsAndKeepsPersonalPendingScope() {
        when(jdbcTemplate.queryForObject(any(String.class), eq(Long.class), any(Object[].class))).thenReturn(0L);

        AiChatResponse.Analysis result = service.analyze(loginUser("student", List.of("material:view")));

        assertThat(result.scopes()).containsExactly("耗材");
        assertThat(result.evidence()).extracting(AiChatResponse.Metric::name)
            .contains("本人待处理耗材申请")
            .doesNotContain("待处理安全事件", "可用设备数");
        assertThat(result.timeRange()).contains("本人申请范围");
    }

    @Test
    void focusesTheAnalysisOnTheCurrentModule() {
        when(jdbcTemplate.queryForObject(any(String.class), eq(Long.class), any(Object[].class))).thenReturn(1L);

        AiChatResponse.Analysis result = service.analyze(loginUser("admin", List.of()), "materials");

        assertThat(result.scopes()).containsExactly("耗材");
        assertThat(result.evidence()).extracting(AiChatResponse.Metric::name)
            .contains("待审批耗材申请", "低库存耗材数")
            .doesNotContain("可用设备数", "开放场地数", "待处理安全事件");
        assertThat(result.timeRange()).contains("当前页面聚焦“耗材”模块");
    }

    @Test
    void returnsNoDataMessageWithoutModulePermission() {
        AiChatResponse.Analysis result = service.analyze(loginUser("student", List.of()));

        assertThat(result.evidence()).isEmpty();
        assertThat(result.conclusion()).contains("没有可用于运营模块分析");
        verifyNoInteractions(jdbcTemplate);
    }

    private static LoginUser loginUser(String userType, List<String> permissions) {
        SysUser user = new SysUser();
        user.setId(9L);
        user.setUsername("tester");
        user.setRealName("测试用户");
        user.setUserType(userType);
        user.setStatus("enabled");
        return new LoginUser(user, List.of("ROLE_" + userType.toUpperCase()), permissions);
    }
}
