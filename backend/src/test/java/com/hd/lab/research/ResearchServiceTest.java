package com.hd.lab.research;

import com.hd.lab.common.BusinessException;
import com.hd.lab.research.dto.ResearchRequests;
import com.hd.lab.research.mapper.ResearchMapper;
import com.hd.lab.research.service.ResearchService;
import com.hd.lab.security.LoginUser;
import com.hd.lab.system.entity.SysUser;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ResearchServiceTest {

    private final ResearchMapper mapper = mock(ResearchMapper.class);
    private final ResearchService service = new ResearchService(mapper);

    @Test
    void createProjectGeneratesProjectNoAndPersistsProject() {
        when(mapper.selectProjectByNo(anyString())).thenAnswer(invocation -> Map.of(
            "id", 1L,
            "projectNo", invocation.getArgument(0),
            "projectName", "环境感知研究",
            "leader", "Tester",
            "period", "2026.07-2026.12",
            "status", "active"
        ));

        Map<String, Object> result = service.createProject(
            new ResearchRequests.ProjectCreateRequest(
                "环境感知研究",
                null,
                null,
                LocalDate.of(2026, 7, 1),
                LocalDate.of(2026, 12, 31),
                null
            ),
            loginUser(7L)
        );

        assertThat(result.get("projectNo")).asString().startsWith("RP-");
        verify(mapper).insertProject(
            anyString(),
            eq("环境感知研究"),
            eq(7L),
            eq(LocalDate.of(2026, 7, 1)),
            eq(LocalDate.of(2026, 12, 31)),
            eq("active"),
            eq(7L)
        );
    }

    @Test
    void createActivityValidatesProjectTimeAndWritesResources() {
        LocalDateTime startTime = LocalDateTime.of(2026, 7, 12, 14, 0);
        LocalDateTime endTime = LocalDateTime.of(2026, 7, 12, 16, 0);
        when(mapper.selectProjectIdByNo("RP-2026-001")).thenReturn(10L);
        when(mapper.selectActivityByNo(anyString())).thenAnswer(invocation -> {
            Map<String, Object> activity = new LinkedHashMap<>();
            activity.put("id", 20L);
            activity.put("activityNo", invocation.getArgument(0));
            activity.put("projectNo", "RP-2026-001");
            activity.put("activityName", "阶段研讨");
            activity.put("status", "pending");
            activity.put("scheduledAt", "2026-07-12 14:00");
            return activity;
        });
        when(mapper.selectResourceNamesByActivityId(20L)).thenReturn(List.of("LAB-A302", "AI 工作站"));

        Map<String, Object> result = service.createActivity(
            new ResearchRequests.ActivityCreateRequest(
                null,
                "RP-2026-001",
                "阶段研讨",
                null,
                startTime,
                endTime,
                List.of("LAB-A302", "AI 工作站")
            ),
            loginUser(7L)
        );

        assertThat(result.get("activityNo")).asString().startsWith("RA-");
        assertThat(result.get("resources")).isEqualTo(List.of("LAB-A302", "AI 工作站"));
        verify(mapper).insertActivity(anyString(), eq(10L), eq("阶段研讨"), eq(startTime), eq(endTime), eq(7L));
        verify(mapper).insertActivityResource(anyString(), eq("LAB-A302"), eq("room"), eq(startTime), eq(7L));
        verify(mapper).insertActivityResource(anyString(), eq("AI 工作站"), eq("other"), eq(startTime), eq(7L));
    }

    @Test
    void approveActivityAllowsOnlySupportedStatusesAndPendingRows() {
        Map<String, Object> activity = new LinkedHashMap<>();
        activity.put("id", 9L);
        activity.put("activityNo", "RA-2026-001");
        activity.put("projectNo", "RP-2026-001");
        activity.put("activityName", "阶段研讨");
        activity.put("status", "approved");
        activity.put("scheduledAt", "2026-07-12 14:00");

        when(mapper.approveActivity(9L, "approved", "ok", 2L)).thenReturn(1);
        when(mapper.selectActivityById(9L)).thenReturn(activity);
        when(mapper.selectResourceNamesByActivityId(9L)).thenReturn(List.of("LAB-A302"));

        Map<String, Object> result = service.approveActivity(
            9L,
            new ResearchRequests.ActivityApprovalRequest("approved", "ok"),
            loginUser(2L)
        );

        assertThat(result).containsEntry("status", "approved");
        assertThat(result.get("resources")).isEqualTo(List.of("LAB-A302"));

        assertThatThrownBy(() -> service.approveActivity(
            9L,
            new ResearchRequests.ActivityApprovalRequest("archived", null),
            loginUser(2L)
        )).isInstanceOf(BusinessException.class);

        when(mapper.approveActivity(10L, "approved", null, 2L)).thenReturn(0);
        assertThatThrownBy(() -> service.approveActivity(
            10L,
            new ResearchRequests.ActivityApprovalRequest("approved", null),
            loginUser(2L)
        )).isInstanceOf(BusinessException.class);
    }

    @Test
    void createOutputValidatesProjectAndGeneratesOutputNo() {
        when(mapper.selectProjectIdByNo("RP-2026-001")).thenReturn(10L);
        when(mapper.selectOutputByNo(anyString())).thenAnswer(invocation -> Map.of(
            "id", 3L,
            "outputNo", invocation.getArgument(0),
            "projectNo", "RP-2026-001",
            "title", "阶段报告",
            "outputType", "report",
            "status", "archived"
        ));

        Map<String, Object> result = service.createOutput(
            new ResearchRequests.OutputCreateRequest(null, "RP-2026-001", "阶段报告", null, 8L, null),
            loginUser(7L)
        );

        assertThat(result.get("outputNo")).asString().startsWith("RO-");
        verify(mapper).insertOutput(anyString(), eq(10L), eq("阶段报告"), eq("report"), eq(8L), eq("archived"), eq(7L));
    }

    @Test
    void createMinutesRequiresApprovedActivityAndOnlyAllowsOneRecord() {
        when(mapper.selectActivityStatusById(3L)).thenReturn("approved");
        when(mapper.countMinutesByActivityId(3L)).thenReturn(0L);
        when(mapper.selectMinutesByActivityId(3L)).thenReturn(Map.of(
            "id", 1L,
            "activityNo", "RA-2026-003",
            "title", "复盘结论"
        ));

        Map<String, Object> result = service.createMinutes(
            new ResearchRequests.MinutesCreateRequest(3L, "复盘结论", "确认后续验证安排", 9L),
            loginUser(7L)
        );

        assertThat(result).containsEntry("activityNo", "RA-2026-003");
        verify(mapper).insertMinutes(3L, "复盘结论", "确认后续验证安排", 9L, 7L);

        when(mapper.selectActivityStatusById(4L)).thenReturn("pending");
        assertThatThrownBy(() -> service.createMinutes(
            new ResearchRequests.MinutesCreateRequest(4L, "待审批活动", "不应记录", null), loginUser(7L)
        )).isInstanceOf(BusinessException.class);

        when(mapper.countMinutesByActivityId(3L)).thenReturn(1L);
        assertThatThrownBy(() -> service.createMinutes(
            new ResearchRequests.MinutesCreateRequest(3L, "重复纪要", "不应重复", null), loginUser(7L)
        )).isInstanceOf(BusinessException.class);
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
}
