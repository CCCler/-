package com.hd.lab.memberc;

import com.hd.lab.security.LoginUser;
import com.hd.lab.notice.NoticeService;
import com.hd.lab.system.entity.SysUser;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.PreparedStatementCreator;
import org.springframework.jdbc.support.KeyHolder;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MemberCServiceTest {

    private final JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
    private final NoticeService noticeService = mock(NoticeService.class);
    private final MemberCService service = new MemberCService(jdbcTemplate, noticeService);

    @Test
    void studentMaterialApplicationQueryKeepsFilterSeparatedFromOrderBy() {
        when(jdbcTemplate.queryForObject(anyString(), eq(Long.class), any(Object[].class))).thenReturn(0L);
        when(jdbcTemplate.queryForList(anyString(), any(Object[].class))).thenReturn(List.of());

        service.listMaterialApplications(1, 10, studentLoginUser(4L));

        var sql = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(jdbcTemplate).queryForList(sql.capture(), any(Object[].class));
        assertThat(sql.getValue()).contains("a.applicant_id = ? ORDER BY");
    }

    @Test
    void creatingMaterialApplicationNotifiesReviewers() {
        doAnswer(invocation -> {
            KeyHolder keyHolder = invocation.getArgument(1);
            keyHolder.getKeyList().add(Map.of("GENERATED_KEY", 5L));
            return 1;
        }).when(jdbcTemplate).update(any(PreparedStatementCreator.class), any(KeyHolder.class));

        Map<String, Object> result = service.createMaterialApplication(
            new MemberCRequests.MaterialApplicationRequest(9L, null, new BigDecimal("2.00"), "课程实验"),
            studentLoginUser(4L)
        );

        assertThat(result).containsEntry("id", 5L);
        verify(noticeService).notifyPendingApproval(
            eq(4L), eq("耗材领用"), org.mockito.ArgumentMatchers.startsWith("MA-"),
            eq(NoticeService.MATERIAL_APPROVAL_PENDING));
    }

    @Test
    void approvingMaterialApplicationDeductsBatchStockAndWritesStockFlow() {
        Map<String, Object> application = new LinkedHashMap<>();
        application.put("id", 5L);
        application.put("material_id", 9L);
        application.put("quantity", new BigDecimal("3.00"));
        application.put("status", "pending");
        application.put("applicant_id", 4L);
        application.put("apply_no", "MA-20260715-001");
        application.put("material_name", "一次性手套");

        Map<String, Object> batch = new LinkedHashMap<>();
        batch.put("id", 20L);
        batch.put("quantity", new BigDecimal("10.00"));

        when(jdbcTemplate.queryForMap(any(String.class), eq(5L))).thenReturn(application);
        when(jdbcTemplate.queryForObject(any(String.class), eq(BigDecimal.class), eq(9L))).thenReturn(new BigDecimal("10.00"));
        when(jdbcTemplate.queryForList(any(String.class), eq(9L))).thenReturn(List.of(batch));
        when(jdbcTemplate.update(any(String.class), any(Object[].class))).thenReturn(1);

        Map<String, Object> result = service.approveMaterialApplication(
            5L,
            new MemberCRequests.ApprovalRequest("approved", "ok"),
            loginUser(2L)
        );

        assertThat(result).containsEntry("id", 5L).containsEntry("status", "approved");
        verify(jdbcTemplate).update(
            "UPDATE material_batch SET quantity = quantity - ?, updated_by = ?, updated_at = NOW() WHERE id = ?",
            new BigDecimal("3.00"),
            2L,
            20L
        );
        verify(jdbcTemplate).update(
            "INSERT INTO stock_flow (material_id, batch_id, flow_type, quantity, related_id, remark, created_by) VALUES (?, ?, 'out', ?, ?, ?, ?)",
            9L,
            20L,
            new BigDecimal("-3.00"),
            5L,
            "ok",
            2L
        );
        verify(jdbcTemplate).update(
            "UPDATE material_apply SET status = ?, approve_user_id = ?, approve_time = NOW(), updated_by = ?, updated_at = NOW() WHERE id = ? AND deleted = 0 AND status = 'pending'",
            "approved",
            2L,
            2L,
            5L
        );
        verify(noticeService).resolvePendingApproval("MA-20260715-001", NoticeService.MATERIAL_APPROVAL_PENDING);
        verify(noticeService).notifyApprovalResult(4L, "耗材领用", "MA-20260715-001：一次性手套", "approved", "ok");
    }

    @Test
    void exportingEfficiencyReportRecordsOperationLog() {
        when(jdbcTemplate.queryForObject("SELECT MAX(snapshot_date) FROM metric_snapshot", java.time.LocalDate.class))
            .thenReturn(java.time.LocalDate.of(2026, 7, 9));
        when(jdbcTemplate.queryForObject(any(String.class), eq(Long.class))).thenReturn(0L);
        when(jdbcTemplate.queryForList(any(String.class), any(Object.class))).thenReturn(List.of());

        Map<String, Object> result = service.exportReport(
            new MemberCRequests.ReportExportRequest("efficiency", "daily", java.time.LocalDate.of(2026, 7, 9)),
            loginUser(3L)
        );

        assertThat(result).containsEntry("status", "finished");
        assertThat(result.get("fileName")).asString().contains("efficiency-report-2026-07-09");
        verify(jdbcTemplate).update(
            eq("INSERT INTO operation_log (module, biz_id, action, operator_id, detail) VALUES (?, ?, ?, ?, ?)"),
            eq("efficiency_report"),
            eq(null),
            eq("export"),
            eq(3L),
            any(String.class)
        );
    }

    @Test
    void creatingOpenTokenStoresTokenAndWritesApiLog() {
        Map<String, Object> client = new LinkedHashMap<>();
        client.put("id", 1L);
        client.put("client_code", "iot-simulator");
        client.put("client_name", "IoT模拟器");

        when(jdbcTemplate.queryForMap(anyString(), eq("iot-simulator"), eq("open-api-demo-secret"))).thenReturn(client);
        when(jdbcTemplate.update(anyString(), any(Object[].class))).thenReturn(1);

        Map<String, Object> result = service.createOpenToken(
            new MemberCRequests.OpenTokenRequest("iot-simulator", "open-api-demo-secret")
        );

        assertThat(result).containsEntry("tokenType", "Bearer")
            .containsEntry("expiresIn", 7200)
            .containsEntry("scope", "labs:read iot:write");
        assertThat(result.get("accessToken")).asString().startsWith("open_");
        verify(jdbcTemplate).update(
            anyString(),
            eq(1L),
            any(String.class),
            eq("labs:read iot:write"),
            any(Timestamp.class)
        );
        verify(jdbcTemplate).update(
            anyString(),
            eq(1L),
            eq("/api/open/auth/token"),
            eq("POST"),
            eq(200),
            any(Integer.class)
        );
    }

    @Test
    void openLabsReturnsLabRowsAndWritesApiLog() {
        Map<String, Object> room = new LinkedHashMap<>();
        room.put("id", 2L);
        room.put("lab_code", "LAB-A302");
        room.put("lab_name", "软件工程实验室 A302");
        room.put("location", "A栋3楼");
        room.put("capacity", 48);
        room.put("risk_level", "normal");
        room.put("open_status", "open");

        when(jdbcTemplate.queryForList(anyString())).thenReturn(List.of(room));
        when(jdbcTemplate.queryForObject(anyString(), eq(String.class), eq("room_status"), eq("open"))).thenReturn("开放");
        when(jdbcTemplate.update(anyString(), any(Object[].class))).thenReturn(1);

        List<Map<String, Object>> result = service.openLabs(null);

        assertThat(result).hasSize(1);
        assertThat(result.get(0)).containsEntry("labCode", "LAB-A302")
            .containsEntry("labName", "软件工程实验室 A302")
            .containsEntry("openStatusText", "开放");
        verify(jdbcTemplate).update(
            anyString(),
            eq(null),
            eq("/api/open/labs"),
            eq("GET"),
            eq(200),
            any(Integer.class)
        );
    }

    private static LoginUser loginUser(Long userId) {
        SysUser user = new SysUser();
        user.setId(userId);
        user.setUsername("tester");
        user.setRealName("Tester");
        user.setUserType("admin");
        user.setStatus("enabled");
        return new LoginUser(user, List.of(), List.of());
    }

    private static LoginUser studentLoginUser(Long userId) {
        SysUser user = new SysUser();
        user.setId(userId);
        user.setUsername("student");
        user.setRealName("Student");
        user.setUserType("student");
        user.setStatus("enabled");
        return new LoginUser(user, List.of("ROLE_STUDENT"), List.of("material:view"));
    }
}
