package com.hd.lab.duty.service;

import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import com.hd.lab.duty.dto.DutyCheckinRequest;
import com.hd.lab.duty.dto.DutyScheduleRequest;
import com.hd.lab.duty.dto.HygieneScoreRequest;
import com.hd.lab.duty.mapper.DutyMapper;
import com.hd.lab.security.LoginUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class DutyService {
    private final DutyMapper mapper;
    public DutyService(DutyMapper mapper) { this.mapper = mapper; }
    public List<Map<String, Object>> areas() { return mapper.selectAreas(); }
    public List<Map<String, Object>> schedules() { return mapper.selectSchedules(); }
    public List<Map<String, Object>> checkins(LoginUser user) { return canInspect(user) ? mapper.selectCheckins() : mapper.selectCheckinsByUserId(user.getUserId()); }
    public List<Map<String, Object>> scores(LoginUser user) { return canInspect(user) ? mapper.selectScores() : List.of(); }
    public List<Map<String, Object>> rectifications(LoginUser user) { return canInspect(user) ? mapper.selectRectifications() : List.of(); }

    public Map<String, Object> uploadPhoto(MultipartFile file, Long userId) {
        if (file.isEmpty() || file.getContentType() == null || !file.getContentType().startsWith("image/")) {
            throw badRequest("请上传图片文件");
        }
        try {
            String original = file.getOriginalFilename() == null ? "photo.jpg" : file.getOriginalFilename();
            String extension = original.contains(".") ? original.substring(original.lastIndexOf('.')) : ".jpg";
            String name = "duty-" + userId + "-" + UUID.randomUUID() + extension;
            Path directory = Paths.get(System.getProperty("user.dir"), "uploads", "duty");
            Files.createDirectories(directory);
            file.transferTo(directory.resolve(name).toFile());
            return Map.of("photoUrl", "/api/duty/photos/" + name, "fileName", original);
        } catch (IOException exception) { throw new BusinessException(ErrorCode.SERVER_ERROR, "照片上传失败"); }
    }

    @Transactional
    public Map<String, Object> schedule(DutyScheduleRequest request, Long operatorId) {
        String no = nextNo("DUTY");
        mapper.insertSchedule(no, request.areaId(), request.userId(), request.dutyDate(), operatorId);
        return Map.of("scheduleNo", no, "status", "scheduled");
    }

    @Transactional
    public Map<String, Object> checkin(DutyCheckinRequest request, Long userId) {
        Long ownerId = mapper.selectScheduleUserId(request.scheduleId());
        if (ownerId == null || !ownerId.equals(userId)) throw badRequest("只能为本人值日任务打卡");
        if (!"scheduled".equals(mapper.selectScheduleStatus(request.scheduleId()))) throw badRequest("该值日任务不能重复打卡");
        mapper.insertCheckin(request.scheduleId(), request.photoUrl(), request.remark(), userId);
        mapper.markCheckedIn(request.scheduleId(), userId);
        return Map.of("scheduleId", request.scheduleId(), "status", "checked_in");
    }

    @Transactional
    public Map<String, Object> score(HygieneScoreRequest request, Long inspectorId) {
        if (mapper.selectScheduleUserId(request.scheduleId()) == null) throw badRequest("值日任务不存在");
        if (mapper.countCheckins(request.scheduleId()) == 0) throw badRequest("请先完成值日打卡后再评分");
        String result = request.score() >= 60 ? "passed" : "rectification_required";
        mapper.insertScore(request.scheduleId(), inspectorId, request.score(), request.comment(), result);
        if (request.score() < 60) {
            Long ownerId = mapper.selectScheduleUserId(request.scheduleId());
            mapper.insertRectification(nextNo("HYG"), request.scheduleId(), ownerId,
                    request.comment() == null || request.comment().isBlank() ? "卫生检查不合格，请完成整改并复核" : request.comment(), inspectorId);
            mapper.updateScheduleStatus(request.scheduleId(), "rectification", inspectorId);
        } else mapper.updateScheduleStatus(request.scheduleId(), "scored", inspectorId);
        return Map.of("scheduleId", request.scheduleId(), "result", result);
    }
    private String nextNo(String prefix) { return prefix + "-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(); }
    private boolean canInspect(LoginUser user) {
        return user != null && user.getRoles().stream().anyMatch(role -> role.equals("ROLE_ADMIN") || role.equals("ROLE_LAB_MANAGER") || role.equals("ROLE_SAFETY"));
    }
    private BusinessException badRequest(String message) { return new BusinessException(ErrorCode.BAD_REQUEST, message); }
}
