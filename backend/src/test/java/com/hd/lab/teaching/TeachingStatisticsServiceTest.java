package com.hd.lab.teaching;

import com.hd.lab.security.LoginUser;
import com.hd.lab.system.entity.SysUser;
import com.hd.lab.teaching.dto.TeachingStatisticsQueryDTO;
import com.hd.lab.teaching.mapper.TeachingStatisticsMapper;
import com.hd.lab.teaching.service.TeachingStatisticsService;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class TeachingStatisticsServiceTest {
    private final TeachingStatisticsMapper mapper = mock(TeachingStatisticsMapper.class);
    private final TeachingStatisticsService service = new TeachingStatisticsService(mapper);

    @Test
    void teacherScopeAndFiltersArePassedToTheMapper() {
        LocalDateTime from = LocalDateTime.of(2026,7,1,0,0), to = LocalDateTime.of(2026,8,1,0,0);
        var query = new TeachingStatisticsQueryDTO(11L,12L,13L,14L,15L,16L,from,to);
        when(mapper.tasks(anyString(),anyLong(),any(),any(),any(),any(),any(),any(),any())).thenReturn(List.of());
        assertEquals("teacher", service.tasks(query,user(7,"teacher","ROLE_TEACHER")).scope());
        verify(mapper).tasks("teacher",7L,11L,12L,13L,14L,15L,from,to);
    }

    @Test
    void studentAndLaboratoryManagerReceiveRoleSpecificScopes() {
        when(mapper.scores(anyString(),anyLong(),any(),any(),any(),any(),any())).thenReturn(List.of());
        var empty = new TeachingStatisticsQueryDTO(null,null,null,null,null,null,null,null);
        assertEquals("student",service.scores(empty,user(8,"student","ROLE_STUDENT")).scope());
        assertEquals("manager",service.scores(empty,user(9,"manager","ROLE_LAB_MANAGER")).scope());
        assertEquals(0,service.scores(empty,user(9,"manager","ROLE_LAB_MANAGER")).series().size());
    }

    @Test
    void emptyDatasetProducesStableZeroOverview() {
        when(mapper.tasks(anyString(),anyLong(),any(),any(),any(),any(),any(),any(),any())).thenReturn(List.of());
        when(mapper.submissions(anyString(),anyLong(),any(),any(),any(),any(),any(),any(),any())).thenReturn(List.of());
        when(mapper.scores(anyString(),anyLong(),any(),any(),any(),any(),any())).thenReturn(List.of());
        when(mapper.processes(anyString(),anyLong(),any(),any(),any(),any(),any(),any(),any())).thenReturn(List.of());
        when(mapper.resources(anyString(),anyLong(),any(),any(),any(),any(),any(),any(),any())).thenReturn(List.of());
        var result=service.overview(new TeachingStatisticsQueryDTO(null,null,null,null,null,null,null,null),user(1,"admin","ROLE_ADMIN"));
        assertEquals(0L,result.metrics().get("taskCount"));
        assertEquals(0d,result.metrics().get("averageScore"));
    }

    private LoginUser user(long id,String type,String role){SysUser value=new SysUser();value.setId(id);value.setUsername(type+id);value.setPassword("unused");value.setRealName(type);value.setUserType(type);value.setStatus("enabled");return new LoginUser(value,List.of(role),List.of("teaching:statistics:view"));}
}
