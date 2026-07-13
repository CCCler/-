package com.hd.lab.teaching.service;

import com.hd.lab.business.dto.PageResult;
import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import com.hd.lab.security.LoginUser;
import com.hd.lab.teaching.dto.CreateTaskDTO;
import com.hd.lab.teaching.dto.TaskEquipmentDTO;
import com.hd.lab.teaching.dto.TaskQueryDTO;
import com.hd.lab.teaching.dto.UpdateTaskDTO;
import com.hd.lab.teaching.enums.TaskStatus;
import com.hd.lab.teaching.mapper.TeachingTaskMapper;
import com.hd.lab.teaching.vo.TaskAttachmentVO;
import com.hd.lab.teaching.vo.TaskDetailVO;
import com.hd.lab.teaching.vo.TaskEquipmentVO;
import com.hd.lab.teaching.vo.TaskListVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
public class TeachingTaskService {

    private final TeachingTaskMapper mapper;

    public TeachingTaskService(TeachingTaskMapper mapper) {
        this.mapper = mapper;
    }

    public PageResult<TaskListVO> page(TaskQueryDTO query, LoginUser user) {
        int page = Math.max(query.page(), 1);
        int size = Math.min(Math.max(query.size(), 1), 100);
        validateStatusFilter(query.status());
        String scope = scope(user);
        long total = mapper.count(trim(query.keyword()), query.courseId(), trim(query.status()), user.getUserId(), scope);
        List<TaskListVO> records = mapper.page(trim(query.keyword()), query.courseId(), trim(query.status()),
            user.getUserId(), scope, (long) (page - 1) * size, size).stream().map(this::toListVO).toList();
        return new PageResult<>(records, total, page, size);
    }

    public TaskDetailVO detail(Long id, LoginUser user) {
        Map<String, Object> row = requireTask(id);
        requireViewScope(row, user);
        return toDetailVO(row);
    }

    @Transactional
    public TaskDetailVO create(CreateTaskDTO dto, LoginUser user) {
        requireManager(user);
        requireCourseManageScope(dto.courseId(), user);
        validateRoom(dto.roomId());
        String taskNo = "TASK-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
            + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        mapper.insert(taskNo, dto.courseId(), dto.title().trim(), dto.roomId(), trim(dto.content()), dto.deadline(), user.getUserId());
        Long id = mapper.idByTaskNo(taskNo);
        replaceAttachments(id, dto.safeAttachmentIds(), user);
        replaceEquipment(id, dto.safeEquipmentRequirements(), user);
        return toDetailVO(requireTask(id));
    }

    @Transactional
    public TaskDetailVO update(Long id, UpdateTaskDTO dto, LoginUser user) {
        requireManager(user);
        Map<String, Object> current = requireTask(id);
        requireManageScope(current, user);
        String status = string(current, "status");
        if (TaskStatus.ARCHIVED.getCode().equals(status) || TaskStatus.CLOSED.getCode().equals(status)
            || TaskStatus.IN_PROGRESS.getCode().equals(status)) {
            throw invalidState("当前任务状态禁止修改");
        }
        validateRoom(dto.roomId());
        if (TaskStatus.DRAFT.getCode().equals(status)) {
            mapper.updateDraft(id, dto.title().trim(), dto.roomId(), trim(dto.content()), dto.deadline(), user.getUserId());
            replaceAttachments(id, dto.safeAttachmentIds(), user);
            replaceEquipment(id, dto.safeEquipmentRequirements(), user);
        } else if (TaskStatus.PUBLISHED.getCode().equals(status)) {
            if (!Objects.equals(dto.title().trim(), string(current, "title"))
                || !Objects.equals(dto.roomId(), number(current, "roomId"))
                || !Objects.equals(dto.deadline(), dateTime(current, "deadline"))
                || dto.equipmentRequirements() != null) {
                throw invalidState("任务发布后禁止修改标题、截止时间、实验室或设备需求");
            }
            mapper.updatePublishedContent(id, trim(dto.content()), user.getUserId());
            if (dto.attachmentIds() != null) replaceAttachments(id, dto.safeAttachmentIds(), user);
        } else {
            throw invalidState("当前任务状态禁止修改");
        }
        return toDetailVO(requireTask(id));
    }

    @Transactional
    public TaskDetailVO publish(Long id, LoginUser user) {
        requirePublisher(user);
        Map<String, Object> task = requireTask(id);
        requireManageScope(task, user);
        requireStatus(task, TaskStatus.DRAFT);
        if (!dateTime(task, "deadline").isAfter(LocalDateTime.now())) badRequest("任务截止时间必须晚于当前时间");
        if (mapper.activeClassCount(number(task, "courseId")) == 0) badRequest("任务发布前课程必须关联至少一个有效班级");
        if (mapper.publish(id, user.getUserId()) != 1) throw invalidState("任务状态已变化，无法发布");
        return toDetailVO(requireTask(id));
    }

    @Transactional
    public TaskDetailVO close(Long id, LoginUser user) {
        requireManager(user);
        Map<String, Object> task = requireTask(id);
        requireManageScope(task, user);
        String status = string(task, "status");
        if (!TaskStatus.PUBLISHED.getCode().equals(status) && !TaskStatus.IN_PROGRESS.getCode().equals(status)) {
            throw invalidState("仅已发布或进行中的任务可以关闭");
        }
        if (mapper.activeProcessCount(id) > 0) badRequest("存在未结束的实验过程，任务不能关闭");
        if (mapper.close(id, user.getUserId()) != 1) throw invalidState("任务状态已变化，无法关闭");
        return toDetailVO(requireTask(id));
    }

    @Transactional
    public TaskDetailVO archive(Long id, LoginUser user) {
        requireManager(user);
        Map<String, Object> task = requireTask(id);
        requireManageScope(task, user);
        requireStatus(task, TaskStatus.CLOSED);
        if (mapper.unreviewedSubmissionCount(id) > 0) badRequest("存在未批阅提交，任务不能归档");
        if (mapper.archive(id, user.getUserId()) != 1) throw invalidState("任务状态已变化，无法归档");
        return toDetailVO(requireTask(id));
    }

    private void requireCourseManageScope(Long courseId, LoginUser user) {
        Map<String, Object> course = mapper.course(courseId);
        if (course == null || !"active".equals(string(course, "status"))) badRequest("课程不存在或未启用");
        if (!isAdmin(user) && !Objects.equals(number(course, "teacherId"), user.getUserId())) forbidden("只能管理自己负责课程的任务");
    }

    private void requireManageScope(Map<String, Object> task, LoginUser user) {
        if (!isAdmin(user) && (!isTeacher(user) || !Objects.equals(number(task, "teacherId"), user.getUserId()))) {
            forbidden("只能管理自己负责的实验任务");
        }
    }

    private void requireViewScope(Map<String, Object> task, LoginUser user) {
        if (isAdmin(user) || isLabManager(user)) return;
        if (isTeacher(user) && Objects.equals(number(task, "teacherId"), user.getUserId())) return;
        if (isStudent(user) && mapper.studentCanView(number(task, "id"), user.getUserId()) > 0) return;
        forbidden("无权查看该实验任务");
    }

    private void replaceAttachments(Long taskId, List<Long> fileIds, LoginUser user) {
        Set<Long> unique = new HashSet<>(fileIds);
        if (unique.size() != fileIds.size()) badRequest("附件不能重复关联");
        for (Long fileId : fileIds) {
            Map<String, Object> file = mapper.file(fileId);
            if (file == null) badRequest("附件不存在: " + fileId);
            if (!isAdmin(user) && !Objects.equals(number(file, "uploaderId"), user.getUserId())) forbidden("不能关联其他用户上传的附件");
        }
        mapper.clearAttachments(taskId, user.getUserId());
        for (int i = 0; i < fileIds.size(); i++) mapper.addAttachment(taskId, fileIds.get(i), i, user.getUserId());
    }

    private void replaceEquipment(Long taskId, List<TaskEquipmentDTO> requirements, LoginUser user) {
        for (TaskEquipmentDTO item : requirements) {
            if (item.equipmentId() == null && (item.equipmentType() == null || item.equipmentType().isBlank())) {
                badRequest("设备ID和设备类型至少填写一项");
            }
            if (item.requiredQuantity() < 1) badRequest("设备需求数量必须大于0");
            if (item.equipmentId() != null && mapper.equipmentExists(item.equipmentId()) == 0) badRequest("设备不存在: " + item.equipmentId());
        }
        mapper.clearEquipment(taskId, user.getUserId());
        for (TaskEquipmentDTO item : requirements) {
            mapper.addEquipment(taskId, item.equipmentId(), trim(item.equipmentType()), item.requiredQuantity(), trim(item.remark()), user.getUserId());
        }
    }

    private TaskListVO toListVO(Map<String, Object> row) {
        return new TaskListVO(number(row,"id"),string(row,"taskNo"),number(row,"courseId"),string(row,"courseCode"),
            string(row,"courseName"),string(row,"title"),number(row,"roomId"),string(row,"roomName"),
            dateTime(row,"deadline"),string(row,"status"),dateTime(row,"createdAt"),dateTime(row,"updatedAt"));
    }

    private TaskDetailVO toDetailVO(Map<String, Object> row) {
        Long id = number(row, "id");
        List<TaskAttachmentVO> attachments = mapper.attachments(id).stream().map(value -> new TaskAttachmentVO(
            number(value,"id"),number(value,"fileId"),string(value,"fileName"),string(value,"fileType"),longValue(value,"fileSize"))).toList();
        List<TaskEquipmentVO> equipment = mapper.equipmentRequirements(id).stream().map(value -> new TaskEquipmentVO(
            number(value,"id"),number(value,"equipmentId"),string(value,"equipmentName"),string(value,"equipmentType"),
            integer(value,"requiredQuantity"),string(value,"remark"))).toList();
        return new TaskDetailVO(id,string(row,"taskNo"),number(row,"courseId"),string(row,"courseCode"),string(row,"courseName"),
            number(row,"teacherId"),string(row,"title"),number(row,"roomId"),string(row,"roomName"),string(row,"content"),
            dateTime(row,"deadline"),string(row,"status"),dateTime(row,"publishedAt"),dateTime(row,"closedAt"),
            dateTime(row,"archivedAt"),integer(row,"version"),dateTime(row,"createdAt"),dateTime(row,"updatedAt"),attachments,equipment);
    }

    private Map<String, Object> requireTask(Long id) {
        Map<String, Object> task = mapper.detail(id);
        if (task == null) throw new BusinessException(ErrorCode.BAD_REQUEST, "实验任务不存在");
        return task;
    }

    private void requireStatus(Map<String, Object> task, TaskStatus expected) {
        if (!expected.getCode().equals(string(task, "status"))) throw invalidState("非法状态转换: 当前状态为 " + string(task,"status"));
    }

    private void validateStatusFilter(String status) {
        if (status == null || status.isBlank()) return;
        for (TaskStatus value : TaskStatus.values()) if (value.getCode().equals(status)) return;
        badRequest("未知任务状态: " + status);
    }

    private void validateRoom(Long roomId) {
        if (roomId != null && mapper.roomExists(roomId) == 0) badRequest("推荐实验室不存在");
    }

    private String scope(LoginUser user) {
        if (isAdmin(user) || isLabManager(user)) return "all";
        if (isTeacher(user)) return "teacher";
        if (isStudent(user)) return "student";
        return "none";
    }

    private void requireManager(LoginUser user) {
        if (!isAdmin(user) && !isTeacher(user)) forbidden("仅教师或管理员可以管理实验任务");
    }

    private void requirePublisher(LoginUser user) {
        requireManager(user);
    }

    private boolean isAdmin(LoginUser user) { return hasRole(user,"ROLE_ADMIN") || "admin".equals(user.getUserType()); }
    private boolean isTeacher(LoginUser user) { return hasRole(user,"ROLE_TEACHER") || "teacher".equals(user.getUserType()); }
    private boolean isStudent(LoginUser user) { return hasRole(user,"ROLE_STUDENT") || "student".equals(user.getUserType()); }
    private boolean isLabManager(LoginUser user) { return hasRole(user,"ROLE_LAB_MANAGER") || "manager".equals(user.getUserType()); }
    private boolean hasRole(LoginUser user, String role) { return user.getRoles().contains(role); }

    private void badRequest(String message) { throw new BusinessException(ErrorCode.BAD_REQUEST, message); }
    private void forbidden(String message) { throw new BusinessException(ErrorCode.FORBIDDEN, message); }
    private BusinessException invalidState(String message) { return new BusinessException(ErrorCode.BAD_REQUEST, message); }
    private String trim(String value) { return value == null ? null : value.trim(); }
    private String string(Map<String,Object> row,String key) { Object value=row.get(key); return value==null?null:value.toString(); }
    private Long number(Map<String,Object> row,String key) { Object value=row.get(key); return value instanceof Number n?n.longValue():null; }
    private Long longValue(Map<String,Object> row,String key) { return number(row,key); }
    private Integer integer(Map<String,Object> row,String key) { Object value=row.get(key); return value instanceof Number n?n.intValue():null; }
    private LocalDateTime dateTime(Map<String,Object> row,String key) {
        Object value=row.get(key);
        if (value instanceof LocalDateTime dateTime) return dateTime;
        if (value instanceof java.sql.Timestamp timestamp) return timestamp.toLocalDateTime();
        return null;
    }
}
