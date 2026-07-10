package com.hd.lab.research.service;

import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import com.hd.lab.research.dto.ResearchRequests;
import com.hd.lab.research.mapper.ResearchMapper;
import com.hd.lab.security.LoginUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class ResearchService {

    private static final Set<String> APPROVAL_STATUSES = Set.of("approved", "rejected");
    private static final DateTimeFormatter NO_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final ResearchMapper researchMapper;

    public ResearchService(ResearchMapper researchMapper) {
        this.researchMapper = researchMapper;
    }

    @Transactional
    public Map<String, Object> createProject(ResearchRequests.ProjectCreateRequest request, LoginUser loginUser) {
        String name = firstText(request.projectName(), request.name());
        if (!hasText(name)) {
            throw badRequest("projectName is required");
        }
        Long operatorId = userId(loginUser);
        Long leaderId = request.leaderId() != null ? request.leaderId() : operatorId;
        if (leaderId == null) {
            throw badRequest("leaderId is required");
        }
        String projectNo = nextNo("RP");
        String status = hasText(request.status()) ? request.status() : "active";
        researchMapper.insertProject(projectNo, name, leaderId, request.startDate(), request.endDate(), status, operatorId);
        return researchMapper.selectProjectByNo(projectNo);
    }

    public List<Map<String, Object>> projects() {
        return researchMapper.selectProjects();
    }

    public List<Map<String, Object>> projectOptions() {
        return researchMapper.selectProjectOptions();
    }

    @Transactional
    public Map<String, Object> createActivity(ResearchRequests.ActivityCreateRequest request, LoginUser loginUser) {
        Long projectId = resolveProjectId(request.projectId(), request.projectNo());
        String title = firstText(request.activityName(), request.title());
        if (!hasText(title)) {
            throw badRequest("activityName is required");
        }
        validateTimeRange(request.startTime(), request.endTime());
        Long operatorId = userId(loginUser);
        String activityNo = nextNo("RA");
        researchMapper.insertActivity(activityNo, projectId, title, request.startTime(), request.endTime(), operatorId);
        for (String resource : safeResources(request.resources())) {
            researchMapper.insertActivityResource(activityNo, resource, inferResourceType(resource), request.startTime(), operatorId);
        }
        return activityWithResources(researchMapper.selectActivityByNo(activityNo));
    }

    public List<Map<String, Object>> activities() {
        return researchMapper.selectActivities().stream().map(this::activityWithResources).toList();
    }

    @Transactional
    public Map<String, Object> approveActivity(Long id, ResearchRequests.ActivityApprovalRequest request, LoginUser loginUser) {
        String status = request.status();
        if (!APPROVAL_STATUSES.contains(status)) {
            throw badRequest("approval status must be approved or rejected");
        }
        Long operatorId = userId(loginUser);
        int rows = researchMapper.approveActivity(id, status, request.comment(), operatorId);
        if (rows == 0) {
            throw badRequest("research activity not found or already approved");
        }
        return activityWithResources(researchMapper.selectActivityById(id));
    }

    @Transactional
    public Map<String, Object> createOutput(ResearchRequests.OutputCreateRequest request, LoginUser loginUser) {
        Long projectId = resolveProjectId(request.projectId(), request.projectNo());
        String outputNo = nextNo("RO");
        String outputType = hasText(request.outputType()) ? request.outputType() : "report";
        String status = hasText(request.status()) ? request.status() : "archived";
        Long operatorId = userId(loginUser);
        researchMapper.insertOutput(outputNo, projectId, request.title(), outputType, request.fileId(), status, operatorId);
        return researchMapper.selectOutputByNo(outputNo);
    }

    public List<Map<String, Object>> outputs() {
        return researchMapper.selectOutputs();
    }

    @Transactional
    public Map<String, Object> createMinutes(ResearchRequests.MinutesCreateRequest request, LoginUser loginUser) {
        String activityStatus = researchMapper.selectActivityStatusById(request.activityId());
        if (!Set.of("approved", "archived").contains(activityStatus)) {
            throw badRequest("minutes require an approved or archived activity");
        }
        if (researchMapper.countMinutesByActivityId(request.activityId()) > 0) {
            throw badRequest("research minutes already exist for this activity");
        }
        researchMapper.insertMinutes(request.activityId(), request.title().trim(), request.content().trim(), request.fileId(), userId(loginUser));
        return researchMapper.selectMinutesByActivityId(request.activityId());
    }

    public List<Map<String, Object>> minutes() {
        return researchMapper.selectMinutes();
    }

    private Long resolveProjectId(Long projectId, String projectNo) {
        if (projectId != null) {
            if (researchMapper.countProjectById(projectId) == 0) {
                throw badRequest("research project not found");
            }
            return projectId;
        }
        if (hasText(projectNo)) {
            Long resolvedId = researchMapper.selectProjectIdByNo(projectNo);
            if (resolvedId == null) {
                throw badRequest("research project not found");
            }
            return resolvedId;
        }
        throw badRequest("projectId or projectNo is required");
    }

    private Map<String, Object> activityWithResources(Map<String, Object> activity) {
        if (activity == null) {
            throw badRequest("research activity not found");
        }
        Object id = activity.get("id");
        if (id instanceof Number number) {
            activity.put("resources", researchMapper.selectResourceNamesByActivityId(number.longValue()));
        } else {
            activity.put("resources", List.of());
        }
        return activity;
    }

    private void validateTimeRange(LocalDateTime startTime, LocalDateTime endTime) {
        if (startTime == null || endTime == null || !startTime.isBefore(endTime)) {
            throw badRequest("startTime must be before endTime");
        }
    }

    private List<String> safeResources(List<String> resources) {
        if (resources == null || resources.isEmpty()) {
            return List.of();
        }
        List<String> result = new ArrayList<>();
        for (String resource : resources) {
            if (hasText(resource)) {
                result.add(resource.trim());
            }
        }
        return result;
    }

    private String inferResourceType(String resource) {
        String normalized = resource.toUpperCase(Locale.ROOT);
        if (normalized.startsWith("LAB-")) {
            return "room";
        }
        if (normalized.contains("STATION") || normalized.contains("WORKSTATION")) {
            return "station";
        }
        if (normalized.startsWith("EQ-")) {
            return "equipment";
        }
        return "other";
    }

    private Long userId(LoginUser loginUser) {
        return loginUser == null ? null : loginUser.getUserId();
    }

    private String nextNo(String prefix) {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase(Locale.ROOT);
        return prefix + "-" + LocalDateTime.now().format(NO_FORMATTER) + "-" + suffix;
    }

    private String firstText(String first, String second) {
        if (hasText(first)) {
            return first.trim();
        }
        return hasText(second) ? second.trim() : null;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private BusinessException badRequest(String message) {
        return new BusinessException(ErrorCode.BAD_REQUEST, message);
    }
}
