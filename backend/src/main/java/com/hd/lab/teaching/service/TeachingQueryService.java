package com.hd.lab.teaching.service;

import com.hd.lab.business.dto.PageResult;
import com.hd.lab.security.LoginUser;
import com.hd.lab.teaching.dto.TeachingCourseDTO;
import com.hd.lab.teaching.dto.TeachingSubmissionQueryDTO;
import com.hd.lab.teaching.dto.TeachingTaskQueryDTO;
import com.hd.lab.teaching.mapper.TeachingQueryScopeMapper;
import com.hd.lab.teaching.vo.TeachingCourseVO;
import com.hd.lab.teaching.vo.TeachingSubmissionVO;
import com.hd.lab.teaching.vo.TeachingTaskVO;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class TeachingQueryService {

    private final LegacyTeachingQueryGateway gateway;
    private final TeachingQueryScopeMapper scopeMapper;

    public TeachingQueryService(LegacyTeachingQueryGateway gateway, TeachingQueryScopeMapper scopeMapper) {
        this.gateway = gateway;
        this.scopeMapper = scopeMapper;
    }

    public PageResult<TeachingCourseVO> courses(TeachingCourseDTO query, LoginUser user) {
        Set<Long> visibleIds = courseScope(user);
        List<TeachingCourseVO> records = gateway.courses().stream()
            .map(this::course)
            .filter(item -> visibleIds == null || visibleIds.contains(item.id()))
            .filter(item -> contains(item.courseCode(), query.keyword()) || contains(item.name(), query.keyword()))
            .filter(item -> equalsIfPresent(item.semester(), query.semester()))
            .filter(item -> equalsIfPresent(item.status(), query.status()))
            .toList();
        return page(records, query.page(), query.size());
    }

    public PageResult<TeachingTaskVO> tasks(TeachingTaskQueryDTO query, LoginUser user) {
        Set<Long> visibleIds = taskScope(user);
        List<TeachingTaskVO> records = gateway.tasks().stream()
            .map(this::task)
            .filter(item -> visibleIds == null || visibleIds.contains(item.id()))
            .filter(item -> contains(item.taskNo(), query.keyword()) || contains(item.title(), query.keyword())
                || contains(item.courseName(), query.keyword()))
            .filter(item -> equalsIfPresent(item.status(), query.status()))
            .toList();
        return page(records, query.page(), query.size());
    }

    public PageResult<TeachingSubmissionVO> submissions(TeachingSubmissionQueryDTO query, LoginUser user) {
        Set<Long> visibleIds = submissionScope(user);
        List<TeachingSubmissionVO> records = gateway.submissions().stream()
            .map(this::submission)
            .filter(item -> visibleIds == null || visibleIds.contains(item.id()))
            .filter(item -> contains(item.taskTitle(), query.keyword()) || contains(item.studentName(), query.keyword()))
            .filter(item -> equalsIfPresent(item.status(), query.status()))
            .toList();
        return page(records, query.page(), query.size());
    }

    private Set<Long> courseScope(LoginUser user) {
        if (isAdmin(user) || isLabManager(user)) return null;
        if (isTeacher(user)) return set(scopeMapper.selectCourseIdsByTeacher(user.getUserId()));
        if (isStudent(user)) return set(scopeMapper.selectCourseIdsVisibleToStudent(user.getUserId()));
        return Set.of();
    }

    private Set<Long> taskScope(LoginUser user) {
        if (isAdmin(user) || isLabManager(user)) return null;
        if (isTeacher(user)) return set(scopeMapper.selectTaskIdsByTeacher(user.getUserId()));
        if (isStudent(user)) return set(scopeMapper.selectTaskIdsVisibleToStudent(user.getUserId()));
        return Set.of();
    }

    private Set<Long> submissionScope(LoginUser user) {
        if (isAdmin(user)) return null;
        if (isTeacher(user)) return set(scopeMapper.selectSubmissionIdsByTeacher(user.getUserId()));
        if (isStudent(user)) return set(scopeMapper.selectSubmissionIdsByStudent(user.getUserId()));
        return Set.of();
    }

    private TeachingCourseVO course(Map<String, Object> row) {
        return new TeachingCourseVO(id(row), text(row, "courseCode"), text(row, "name"),
            text(row, "teacherName"), text(row, "semester"), text(row, "status"));
    }

    private TeachingTaskVO task(Map<String, Object> row) {
        return new TeachingTaskVO(id(row), text(row, "taskNo"), text(row, "courseName"),
            text(row, "title"), text(row, "roomName"), text(row, "content"),
            text(row, "deadline"), text(row, "status"));
    }

    private TeachingSubmissionVO submission(Map<String, Object> row) {
        return new TeachingSubmissionVO(id(row), text(row, "taskTitle"), text(row, "studentName"),
            text(row, "content"), text(row, "status"), text(row, "submittedAt"));
    }

    private Long id(Map<String, Object> row) {
        Object value = row.get("id");
        return value instanceof Number number ? number.longValue() : null;
    }

    private String text(Map<String, Object> row, String key) {
        Object value = row.get(key);
        return value == null ? null : String.valueOf(value);
    }

    private <T> PageResult<T> page(List<T> records, int requestedPage, int requestedSize) {
        int page = Math.max(requestedPage, 1);
        int size = Math.min(Math.max(requestedSize, 1), 100);
        int from = Math.min((page - 1) * size, records.size());
        int to = Math.min(from + size, records.size());
        return new PageResult<>(records.subList(from, to), records.size(), page, size);
    }

    private Set<Long> set(List<Long> values) {
        return values == null ? Set.of() : values.stream().collect(Collectors.toUnmodifiableSet());
    }

    private boolean contains(String value, String keyword) {
        return !hasText(keyword) || (value != null && value.toLowerCase().contains(keyword.trim().toLowerCase()));
    }

    private boolean equalsIfPresent(String value, String expected) {
        return !hasText(expected) || expected.trim().equals(value);
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private boolean isAdmin(LoginUser user) {
        return hasRole(user, "ROLE_ADMIN") || "admin".equals(user.getUserType());
    }

    private boolean isTeacher(LoginUser user) {
        return hasRole(user, "ROLE_TEACHER") || "teacher".equals(user.getUserType());
    }

    private boolean isStudent(LoginUser user) {
        return hasRole(user, "ROLE_STUDENT") || "student".equals(user.getUserType());
    }

    private boolean isLabManager(LoginUser user) {
        return hasRole(user, "ROLE_LAB_MANAGER") || "manager".equals(user.getUserType());
    }

    private boolean hasRole(LoginUser user, String role) {
        return user != null && user.getRoles().contains(role);
    }
}
