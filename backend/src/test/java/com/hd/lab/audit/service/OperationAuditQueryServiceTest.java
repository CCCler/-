package com.hd.lab.audit.service;

import com.hd.lab.audit.dto.OperationAuditQuery;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OperationAuditQueryServiceTest {
    @Test
    void todayCountUsesTheSameModuleFilterAsTheOtherStatistics() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.queryForMap(anyString(), any(Object[].class))).thenReturn(Map.of(
            "totalCount", 17L, "successCount", 16L, "failureCount", 1L, "averageCostMs", 8.5
        ));
        when(jdbc.queryForObject(anyString(), eq(Long.class), any(Object[].class))).thenReturn(3L);
        OperationAuditQueryService service = new OperationAuditQueryService(jdbc);
        OperationAuditQuery query = new OperationAuditQuery(
            1, 10, null, null, null, null, "system", null, null, null, null, null, null, null
        );

        Map<String, Object> result = service.statistics(query);

        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Object[]> args = ArgumentCaptor.forClass(Object[].class);
        verify(jdbc).queryForObject(sql.capture(), eq(Long.class), args.capture());
        assertThat(sql.getValue()).contains("created_at>=CURRENT_DATE").contains("module=?");
        assertThat(args.getValue()).containsExactly("system");
        assertThat(result).containsEntry("todayCount", 3L);
    }
}
