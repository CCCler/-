package com.hd.lab.workbench.service;

import com.hd.lab.safetytraining.service.SafetyTrainingService;
import com.hd.lab.security.LoginUser;
import com.hd.lab.workbench.mapper.WorkbenchNoticeMapper;
import com.hd.lab.workbench.vo.WorkbenchNoticeResponseVO;
import com.hd.lab.workbench.vo.WorkbenchNoticeVO;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class WorkbenchNoticeService {
    private static final int DEFAULT_LIMIT = 8;
    private static final int MAX_LIMIT = 8;

    private final WorkbenchNoticeMapper mapper;
    private final SafetyTrainingService safetyTrainingService;

    public WorkbenchNoticeService(WorkbenchNoticeMapper mapper, SafetyTrainingService safetyTrainingService) {
        this.mapper = mapper;
        this.safetyTrainingService = safetyTrainingService;
    }

    public WorkbenchNoticeResponseVO notices(LoginUser user, int requestedLimit) {
        LocalDateTime now = LocalDateTime.now();
        List<WorkbenchNoticeVO> values = new ArrayList<>();

        if (hasRole(user, "ROLE_STUDENT")) {
            values.addAll(mapper.selectStudentNotices(user.getUserId()));
            addSafetyNotice(values, user, now);
        }
        if (hasRole(user, "ROLE_TEACHER")) {
            values.addAll(mapper.selectTeacherNotices(user.getUserId()));
        }
        if (hasRole(user, "ROLE_ADMIN")) {
            values.addAll(mapper.selectLabManagerNotices(0L));
        } else if (hasRole(user, "ROLE_LAB_MANAGER")) {
            values.addAll(mapper.selectLabManagerNotices(user.getUserId()));
        }

        List<WorkbenchNoticeVO> permitted = values.stream()
            .filter(item -> hasPermission(user, item.requiredPermission()))
            .sorted(comparator(now))
            .toList();

        int limit = requestedLimit <= 0 ? DEFAULT_LIMIT : Math.min(requestedLimit, MAX_LIMIT);
        List<WorkbenchNoticeVO> items = permitted.stream().limit(limit).toList();
        Map<String, Long> summary = new LinkedHashMap<>();
        summary.put("critical", countLevel(permitted, "critical"));
        summary.put("warning", countLevel(permitted, "warning"));
        summary.put("info", countLevel(permitted, "info"));
        return new WorkbenchNoticeResponseVO(now, permitted.size(), summary, items);
    }

    private void addSafetyNotice(List<WorkbenchNoticeVO> notices, LoginUser user, LocalDateTime now) {
        if (!hasPermission(user, "teaching:safety-access:view")) return;
        Map<String, Object> qualification = safetyTrainingService.qualification(user);
        if (Boolean.TRUE.equals(qualification.get("qualified"))) return;
        notices.add(new WorkbenchNoticeVO(
            "SAFETY_ACCESS_INCOMPLETE:" + user.getUserId(), "safety", "SAFETY_ACCESS_INCOMPLETE", "warning",
            "安全准入尚未完成", "完成必要的安全学习与承诺后，方可进入其他实验业务。",
            "safety_training", user.getUserId(), now, null, "/teaching/safety-access", "去完成",
            "teaching:safety-access:view", false, true
        ));
    }

    private Comparator<WorkbenchNoticeVO> comparator(LocalDateTime now) {
        return Comparator
            .comparingInt((WorkbenchNoticeVO item) -> "critical".equals(item.level()) ? 0 : 1)
            .thenComparingInt(item -> item.overdue() ? 0 : 1)
            .thenComparingInt(item -> dueSoon(item, now) ? 0 : 1)
            .thenComparingInt(item -> item.actionRequired() ? 0 : 1)
            .thenComparing(WorkbenchNoticeVO::occurredAt,
                Comparator.nullsLast(Comparator.reverseOrder()));
    }

    private boolean dueSoon(WorkbenchNoticeVO item, LocalDateTime now) {
        return item.dueAt() != null && !item.dueAt().isBefore(now) && !item.dueAt().isAfter(now.plusHours(24));
    }

    private boolean hasRole(LoginUser user, String role) {
        return user.getRoles().contains(role);
    }

    private boolean hasPermission(LoginUser user, String permission) {
        return permission == null || permission.isBlank() || user.getPermissions().contains(permission);
    }

    private long countLevel(List<WorkbenchNoticeVO> notices, String level) {
        return notices.stream().filter(item -> level.equals(item.level())).count();
    }
}
