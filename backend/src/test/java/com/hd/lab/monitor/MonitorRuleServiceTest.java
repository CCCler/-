package com.hd.lab.monitor;

import com.hd.lab.monitor.service.MonitorRuleService;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MonitorRuleServiceTest {
    @Test
    void listReturnsCamelCaseFieldsAndBooleanEnabledState() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.queryForList(anyString())).thenReturn(List.of(Map.of(
            "id", 1L, "rule_code", "database-down", "rule_name", "数据库探测失败",
            "metric_code", "database.ping.success", "enabled", 1, "version", 2
        )));

        Map<String, Object> rule = new MonitorRuleService(jdbc).list().get(0);

        assertThat(rule).containsEntry("ruleCode", "database-down")
            .containsEntry("ruleName", "数据库探测失败")
            .containsEntry("metricCode", "database.ping.success")
            .containsEntry("enabled", true);
    }
}
