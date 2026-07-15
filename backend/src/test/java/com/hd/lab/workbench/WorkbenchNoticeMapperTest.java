package com.hd.lab.workbench;

import com.hd.lab.workbench.mapper.WorkbenchNoticeMapper;
import org.apache.ibatis.annotations.Select;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class WorkbenchNoticeMapperTest {
    @Test
    void usesTheExistingAlarmEventWorkflowStatuses() throws NoSuchMethodException {
        Select query = WorkbenchNoticeMapper.class
            .getMethod("selectLabManagerNotices", Long.class)
            .getAnnotation(Select.class);
        String sql = String.join(" ", Arrays.asList(query.value()));

        assertThat(sql).contains("a.status IN ('PENDING','CONFIRMED','PROCESSING')");
        assertThat(sql).doesNotContain("a.status IN ('PENDING','ACKNOWLEDGED','PROCESSING')");
    }

    @Test
    void supportsZeroAsTheSystemAdministratorGlobalScope() throws NoSuchMethodException {
        Select query = WorkbenchNoticeMapper.class
            .getMethod("selectLabManagerNotices", Long.class)
            .getAnnotation(Select.class);
        String sql = String.join(" ", Arrays.asList(query.value()));

        assertThat(sql)
            .contains("(#{userId}=0 OR e.manager_id=#{userId})")
            .contains("(#{userId}=0 OR room.manager_id=#{userId})")
            .contains("(#{userId}=0 OR o.handler_id=#{userId}")
            .contains("(#{userId}=0 OR room.manager_id=#{userId})");
    }

    @Test
    void formatsNoticeMinutesInsteadOfRenderingALiteralPercentSign() throws NoSuchMethodException {
        for (String methodName : new String[]{"selectStudentNotices", "selectTeacherNotices", "selectLabManagerNotices"}) {
            Select query = WorkbenchNoticeMapper.class
                .getMethod(methodName, Long.class)
                .getAnnotation(Select.class);
            String sql = String.join(" ", Arrays.asList(query.value()));

            assertThat(sql)
                .contains("%H:%i")
                .doesNotContain("%H:%')");
        }
    }
}
