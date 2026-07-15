package com.hd.lab.workbench;

import com.hd.lab.security.LoginUser;
import com.hd.lab.safetytraining.service.SafetyTrainingService;
import com.hd.lab.system.entity.SysUser;
import com.hd.lab.workbench.mapper.WorkbenchNoticeMapper;
import com.hd.lab.workbench.service.WorkbenchNoticeService;
import com.hd.lab.workbench.vo.WorkbenchNoticeVO;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class WorkbenchNoticeServiceTest {
    private final WorkbenchNoticeMapper mapper = mock(WorkbenchNoticeMapper.class);
    private final SafetyTrainingService safetyTrainingService = mock(SafetyTrainingService.class);
    private final WorkbenchNoticeService service = new WorkbenchNoticeService(mapper, safetyTrainingService);

    @Test
    void studentOnlyLoadsOwnScopedNoticesAndFiltersMissingPermissions() {
        LoginUser student = user(23L, "student", "ROLE_STUDENT",
            "dashboard:view", "teaching:submission:submit");
        when(safetyTrainingService.qualification(student)).thenReturn(Map.of("qualified", true));
        when(mapper.selectStudentNotices(23L)).thenReturn(List.of(
            notice("REPORT_MISSING", "warning", "teaching:submission:submit", false, true, 3),
            notice("BORROW_RESULT", "info", "equipment:view", false, false, 2)
        ));

        var result = service.notices(student, 8);

        assertThat(result.items()).extracting(WorkbenchNoticeVO::type)
            .containsExactly("REPORT_MISSING");
        assertThat(result.total()).isEqualTo(1);
        verify(mapper).selectStudentNotices(23L);
        verifyNoMoreInteractions(mapper);
    }

    @Test
    void studentReceivesSafetyAccessNoticeFromExistingQualificationService() {
        LoginUser student = user(23L, "student", "ROLE_STUDENT",
            "dashboard:view", "teaching:safety-access:view");
        when(mapper.selectStudentNotices(23L)).thenReturn(List.of());
        when(safetyTrainingService.qualification(student)).thenReturn(Map.of("qualified", false));

        var result = service.notices(student, 8);

        assertThat(result.items()).extracting(WorkbenchNoticeVO::type)
            .containsExactly("SAFETY_ACCESS_INCOMPLETE");
        assertThat(result.items().get(0).route()).isEqualTo("/teaching/safety-access");
    }

    @Test
    void teacherOnlyLoadsNoticesForTheirCourseScope() {
        LoginUser teacher = user(7L, "teacher", "ROLE_TEACHER",
            "dashboard:view", "teaching:review:view", "teaching:reservation:view");
        when(mapper.selectTeacherNotices(7L)).thenReturn(List.of(
            notice("REPORT_SUBMITTED", "warning", "teaching:review:view", false, true, 2),
            notice("TEACHING_RESERVATION_RESULT", "info", "teaching:reservation:view", false, false, 1)
        ));

        var result = service.notices(teacher, 8);

        assertThat(result.items()).extracting(WorkbenchNoticeVO::type)
            .containsExactly("REPORT_SUBMITTED", "TEACHING_RESERVATION_RESULT");
        verify(mapper).selectTeacherNotices(7L);
        verifyNoMoreInteractions(mapper);
    }

    @Test
    void laboratoryManagerUsesResponsibilityScopedQueryAndCannotSeeUnauthorizedAlerts() {
        LoginUser manager = user(9L, "manager", "ROLE_LAB_MANAGER",
            "dashboard:view", "equipment:approve", "room:approve", "material:view");
        when(mapper.selectLabManagerNotices(9L)).thenReturn(List.of(
            notice("BORROW_APPROVAL", "warning", "equipment:approve", false, true, 2),
            notice("ROOM_RESERVATION_APPROVAL", "warning", "room:approve", false, true, 1),
            notice("ALARM_ACTIVE", "critical", "monitor:alarm:view", false, true, 4)
        ));

        var result = service.notices(manager, 8);

        assertThat(result.items()).extracting(WorkbenchNoticeVO::type)
            .containsExactlyInAnyOrder("BORROW_APPROVAL", "ROOM_RESERVATION_APPROVAL");
        verify(mapper).selectLabManagerNotices(9L);
        verifyNoMoreInteractions(mapper);
    }

    @Test
    void systemAdministratorLoadsTheLaboratoryManagerNoticeSetWithGlobalScope() {
        LoginUser admin = user(1L, "admin", "ROLE_ADMIN",
            "dashboard:view", "equipment:approve", "room:approve", "monitor:alarm:view", "material:view");
        when(mapper.selectLabManagerNotices(0L)).thenReturn(List.of(
            notice("BORROW_APPROVAL", "warning", "equipment:approve", false, true, 2),
            notice("ALARM_ACTIVE", "critical", "monitor:alarm:view", false, true, 1)
        ));

        var result = service.notices(admin, 8);

        assertThat(result.items()).extracting(WorkbenchNoticeVO::type)
            .containsExactly("ALARM_ACTIVE", "BORROW_APPROVAL");
        verify(mapper).selectLabManagerNotices(0L);
        verifyNoMoreInteractions(mapper);
    }

    @Test
    void sortsCriticalThenOverdueThenDueSoonThenActionsAndCapsAtEight() {
        LoginUser manager = user(9L, "manager", "ROLE_LAB_MANAGER", "dashboard:view", "material:view");
        when(mapper.selectLabManagerNotices(9L)).thenReturn(List.of(
            notice("RECENT", "info", "material:view", false, false, 72),
            notice("ACTION", "warning", "material:view", false, true, 48),
            notice("DUE_SOON", "warning", "material:view", false, true, 3),
            notice("OVERDUE", "warning", "material:view", true, true, -1),
            notice("CRITICAL", "critical", "material:view", false, true, 4),
            notice("EXTRA_1", "info", "material:view", false, false, 73),
            notice("EXTRA_2", "info", "material:view", false, false, 74),
            notice("EXTRA_3", "info", "material:view", false, false, 75),
            notice("EXTRA_4", "info", "material:view", false, false, 76)
        ));

        var result = service.notices(manager, 99);

        assertThat(result.total()).isEqualTo(9);
        assertThat(result.items()).hasSize(8);
        assertThat(result.items()).extracting(WorkbenchNoticeVO::type)
            .startsWith("CRITICAL", "OVERDUE", "DUE_SOON", "ACTION");
        assertThat(result.summary()).containsEntry("critical", 1L)
            .containsEntry("warning", 3L).containsEntry("info", 5L);
    }

    @Test
    void unrecognizedRoleReceivesNoBusinessNotices() {
        var result = service.notices(user(30L, "researcher", "ROLE_RESEARCHER", "dashboard:view"), 8);

        assertThat(result.total()).isZero();
        assertThat(result.items()).isEmpty();
        verifyNoInteractions(mapper);
    }

    @Test
    void combinesNoticesWhenRbacAssignsMultipleBusinessRoles() {
        LoginUser user = user(12L, "hybrid", List.of("ROLE_TEACHER", "ROLE_LAB_MANAGER"),
            "dashboard:view", "teaching:review:view", "equipment:approve");
        when(mapper.selectTeacherNotices(12L)).thenReturn(List.of(
            notice("REPORT_SUBMITTED", "warning", "teaching:review:view", false, true, 2)
        ));
        when(mapper.selectLabManagerNotices(12L)).thenReturn(List.of(
            notice("BORROW_APPROVAL", "warning", "equipment:approve", false, true, 3)
        ));

        var result = service.notices(user, 8);

        assertThat(result.items()).extracting(WorkbenchNoticeVO::type)
            .containsExactlyInAnyOrder("REPORT_SUBMITTED", "BORROW_APPROVAL");
        verify(mapper).selectTeacherNotices(12L);
        verify(mapper).selectLabManagerNotices(12L);
    }

    private WorkbenchNoticeVO notice(String type, String level, String permission,
                                     boolean overdue, boolean actionRequired, int dueHours) {
        LocalDateTime now = LocalDateTime.now();
        return new WorkbenchNoticeVO(
            type + ":1", "workbench", type, level, type, type + " content",
            "source", 1L, now.minusMinutes(5), now.plusHours(dueHours),
            "/dashboard", "查看", permission, overdue, actionRequired
        );
    }

    private LoginUser user(long id, String type, String role, String... permissions) {
        return user(id, type, List.of(role), permissions);
    }

    private LoginUser user(long id, String type, List<String> roles, String... permissions) {
        SysUser value = new SysUser();
        value.setId(id);
        value.setUsername(type + id);
        value.setPassword("unused");
        value.setRealName(type);
        value.setUserType(type);
        value.setStatus("enabled");
        return new LoginUser(value, roles, List.of(permissions));
    }
}
