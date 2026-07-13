package com.hd.lab.inspection.service;

import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import com.hd.lab.inspection.dto.InspectionApplicationRequest;
import com.hd.lab.inspection.dto.InspectionReportRequest;
import com.hd.lab.inspection.dto.InspectionTaskAssignRequest;
import com.hd.lab.inspection.dto.SampleRequest;
import com.hd.lab.inspection.mapper.InspectionMapper;
import com.hd.lab.security.LoginUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class InspectionService {

    private static final DateTimeFormatter NO_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final InspectionMapper inspectionMapper;

    public InspectionService(InspectionMapper inspectionMapper) {
        this.inspectionMapper = inspectionMapper;
    }

    public List<Map<String, Object>> samples() {
        return inspectionMapper.selectSamples();
    }

    public Map<String, Object> sampleFullDetail(String sampleNo) {
        Map<String, Object> sample = inspectionMapper.selectSampleByNo(sampleNo);
        if (sample == null) {
            throw badRequest("sample not found");
        }
        sample.put("applications", inspectionMapper.selectApplicationsBySampleNo(sampleNo));
        sample.put("tasks", inspectionMapper.selectTasksBySampleNo(sampleNo));
        sample.put("reports", inspectionMapper.selectReportsBySampleNo(sampleNo));
        return sample;
    }

    @Transactional
    public Map<String, Object> createSample(SampleRequest request, Long ownerId) {
        String sampleNo = nextNo("SMP");
        inspectionMapper.insertSample(sampleNo, ownerId, request.getSampleName(), request.getSampleType(),
                request.getInspectionItem(), request.getDangerLevel(), request.getStorageCondition(),
                request.getExperiment(), request.getExperimentPersonnel(), request.getLabRoom(),
                request.getExperimentDate(), request.getImageUrl());
        return Map.of("sampleNo", sampleNo, "status", "registered");
    }

    public List<Map<String, Object>> applications() {
        return inspectionMapper.selectApplications();
    }

    @Transactional
    public Map<String, Object> createApplication(InspectionApplicationRequest request, Long applicantId) {
        Long sampleId = inspectionMapper.selectSampleIdByNo(request.getSampleNo());
        if (sampleId == null) {
            throw badRequest("sample not found");
        }
        String applicationNo = nextNo("IA");
        inspectionMapper.insertApplication(applicationNo, sampleId, applicantId,
                request.getInspectionItem(), request.getDescription());
        Long applicationId = inspectionMapper.selectApplicationIdByNo(applicationNo);
        String taskNo = applicationNo.replace("IA-", "IT-");
        inspectionMapper.insertTask(applicationNo, applicationId, sampleId, applicantId);
        return Map.of("applicationNo", applicationNo, "taskNo", taskNo, "status", "pending");
    }

    public List<Map<String, Object>> tasks() {
        return inspectionMapper.selectTasks();
    }

    @Transactional
    public Map<String, Object> assignTaskByNo(String taskNo, InspectionTaskAssignRequest request, Long operatorId) {
        Long taskId = inspectionMapper.selectTaskIdByNo(taskNo);
        if (taskId == null) {
            throw badRequest("inspection task not found");
        }
        // 自动获取申请人ID作为分派人员
        Long applicantId = inspectionMapper.selectApplicantIdByTaskId(taskId);
        System.out.println("DEBUG assignTask: taskId=" + taskId + ", applicantId=" + applicantId + ", operatorId=" + operatorId);
        Long assigneeId = applicantId != null ? applicantId : operatorId;
        int rows = inspectionMapper.assignTask(taskId, assigneeId, request.getScheduleDate(), operatorId);
        if (rows == 0) {
            throw badRequest("inspection task not found or already assigned");
        }
        return Map.of("taskNo", taskNo, "assigneeId", assigneeId, "status", "assigned");
    }

    public List<Map<String, Object>> reports() {
        return inspectionMapper.selectReports();
    }

    @Transactional
    public Map<String, Object> createReport(InspectionReportRequest request, LoginUser loginUser) {
        Long operatorId = loginUser.getUserId();
        boolean isAdmin = loginUser.getRoles().contains("ROLE_ADMIN");
        Long taskId = inspectionMapper.selectTaskIdByNo(request.getTaskNo());
        if (taskId == null) {
            throw badRequest("inspection task not found");
        }
        Long assigneeId = inspectionMapper.selectAssigneeIdByTaskId(taskId);
        if (!isAdmin && assigneeId != null && !assigneeId.equals(operatorId)) {
            throw badRequest("只有被分派的检测人员才能归档报告");
        }
        Long applicationId = inspectionMapper.selectApplicationIdByTaskId(taskId);
        String reportNo = nextNo("IR");
        inspectionMapper.insertReport(applicationId, reportNo, request.getConclusion(),
                request.getAttachmentUrl(), request.getFileId(), operatorId);
        inspectionMapper.completeTask(taskId, operatorId);
        return Map.of("reportNo", reportNo, "taskNo", request.getTaskNo(), "status", "archived");
    }

    @Transactional
    public void deleteSample(String sampleNo) {
        inspectionMapper.deleteReportsBySampleNo(sampleNo);
        inspectionMapper.deleteTasksBySampleNo(sampleNo);
        inspectionMapper.deleteApplicationsBySampleNo(sampleNo);
        inspectionMapper.deleteSample(sampleNo);
    }

    private String nextNo(String prefix) {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        return prefix + "-" + LocalDateTime.now().format(NO_TIME_FORMATTER) + "-" + suffix;
    }

    private BusinessException badRequest(String message) {
        return new BusinessException(ErrorCode.BAD_REQUEST, message);
    }
}
