package com.hd.lab.teaching.service;

import com.hd.lab.business.dto.PageResult;
import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import com.hd.lab.security.LoginUser;
import com.hd.lab.teaching.dto.SubmissionCreateDTO;
import com.hd.lab.teaching.dto.SubmissionQueryDTO;
import com.hd.lab.teaching.dto.SubmissionResubmitDTO;
import com.hd.lab.teaching.enums.SubmissionStatus;
import com.hd.lab.teaching.mapper.TeachingSubmissionMapper;
import com.hd.lab.teaching.vo.SubmissionDetailVO;
import com.hd.lab.teaching.vo.SubmissionFileVO;
import com.hd.lab.teaching.vo.SubmissionHistoryVO;
import com.hd.lab.teaching.vo.SubmissionVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
public class TeachingSubmissionService {

    private static final long MAX_SUBMISSION_FILE_SIZE = 20L * 1024 * 1024;

    private final TeachingSubmissionMapper mapper;

    public TeachingSubmissionService(TeachingSubmissionMapper mapper) {
        this.mapper = mapper;
    }

    public Map<String,Object> uploadSubmissionFile(MultipartFile file, LoginUser user) {
        requireStudent(user);
        if (file == null || file.isEmpty()) badRequest("附件不能为空");
        if (file.getSize() > MAX_SUBMISSION_FILE_SIZE) badRequest("单个附件不能超过 20MB");
        try {
            String originalName = sanitizeFileName(file.getOriginalFilename());
            String extension = extensionOf(originalName);
            String savedName = UUID.randomUUID() + extension;
            Path directory = Paths.get(System.getProperty("user.dir"), "uploads", "teaching", "submissions").toAbsolutePath().normalize();
            Files.createDirectories(directory);
            Path target = directory.resolve(savedName).normalize();
            if (!target.startsWith(directory)) badRequest("非法附件名称");
            file.transferTo(target.toFile());

            Map<String,Object> record = new HashMap<>();
            record.put("fileName", originalName);
            record.put("fileType", contentType(file, originalName));
            record.put("fileSize", file.getSize());
            record.put("filePath", "uploads/teaching/submissions/" + savedName);
            record.put("uploaderId", user.getUserId());
            mapper.insertFileResource(record);

            Map<String,Object> result = new HashMap<>();
            result.put("fileId", record.get("id"));
            result.put("fileName", originalName);
            result.put("fileType", record.get("fileType"));
            result.put("fileSize", file.getSize());
            return result;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            badRequest("附件上传失败");
            return Map.of();
        }
    }

    @Transactional
    public SubmissionDetailVO create(Long taskId, SubmissionCreateDTO dto, LoginUser user) {
        requireStudent(user);
        Map<String,Object> task = requireTask(taskId);
        if (mapper.studentCanSubmit(taskId,user.getUserId()) == 0) forbidden("只能提交本人班级可见的实验任务");
        validatePayload(dto.content(),dto.safeFileIds());
        if (mapper.findByTaskAndStudent(taskId,user.getUserId()) != null) badRequest("该任务已提交，退回后请使用重新提交接口");
        validateFiles(dto.safeFileIds(),user);
        boolean late = isLate(task);
        mapper.insert(taskId,user.getUserId(),trim(dto.content()),late);
        Long id = mapper.findByTaskAndStudent(taskId,user.getUserId());
        mapper.addHistory(id,1,trim(dto.content()),SubmissionStatus.SUBMITTED.getCode(),late,user.getUserId());
        addFiles(id,1,dto.safeFileIds(),user.getUserId());
        return buildDetail(requireSubmission(id));
    }

    public SubmissionDetailVO mySubmission(Long taskId, LoginUser user) {
        requireStudent(user);
        Map<String,Object> task = requireTask(taskId);
        if (mapper.studentCanSubmit(taskId,user.getUserId()) == 0) forbidden("该任务不在当前学生可见范围");
        Long id = mapper.findByTaskAndStudent(taskId,user.getUserId());
        if (id != null) return buildDetail(requireSubmission(id));
        return new SubmissionDetailVO(null,taskId,string(task,"taskTitle"),user.getUserId(),user.getRealName(),null,
            SubmissionStatus.NOT_SUBMITTED.getCode(),0,false,null,null,null,null,null,null,List.of(),List.of());
    }

    public PageResult<SubmissionVO> pageByTask(Long taskId, SubmissionQueryDTO query, LoginUser user) {
        Map<String,Object> task = requireTask(taskId);
        requireTeacherTaskScope(task,user);
        validateStatus(query.status());
        int page=Math.max(query.page(),1);
        int size=Math.min(Math.max(query.size(),1),100);
        long total=mapper.countByTask(taskId,trim(query.keyword()),trim(query.status()),query.studentId());
        List<SubmissionVO> records=mapper.pageByTask(taskId,trim(query.keyword()),trim(query.status()),query.studentId(),
            (long)(page-1)*size,size).stream().map(this::toVO).toList();
        return new PageResult<>(records,total,page,size);
    }

    public SubmissionDetailVO detail(Long id, LoginUser user) {
        Map<String,Object> submission=requireSubmission(id);
        requireViewScope(submission,user);
        return buildDetail(submission);
    }

    public SubmissionFileDownload downloadFile(Long submissionId, Long fileId, LoginUser user) {
        Map<String,Object> file = mapper.downloadableFile(submissionId, fileId);
        if (file == null) badRequest("附件不存在或尚未关联实验报告");
        requireViewScope(file, user);

        Path uploadRoot = Paths.get(System.getProperty("user.dir"), "uploads").toAbsolutePath().normalize();
        Path target = Paths.get(string(file, "filePath")).toAbsolutePath().normalize();
        if (!target.startsWith(uploadRoot)) badRequest("附件路径非法");
        if (!Files.isRegularFile(target)) badRequest("附件文件不存在");
        return new SubmissionFileDownload(target, string(file, "fileName"), string(file, "fileType"), number(file, "fileSize"));
    }

    @Transactional
    public SubmissionDetailVO resubmit(Long id, SubmissionResubmitDTO dto, LoginUser user) {
        requireStudent(user);
        Map<String,Object> submission=requireSubmission(id);
        if (!Objects.equals(number(submission,"studentId"),user.getUserId())) forbidden("只能重新提交自己的实验报告");
        if (!SubmissionStatus.RETURNED.getCode().equals(string(submission,"status"))) badRequest("只有已退回的报告可以重新提交");
        int current=integer(submission,"currentVersion");
        if (current != dto.expectedVersion()) badRequest("提交版本已变化，请刷新后重试");
        validatePayload(dto.content(),dto.safeFileIds());
        validateFiles(dto.safeFileIds(),user);
        boolean late=LocalDateTime.now().isAfter(dateTime(submission,"deadline"));
        int next=current+1;
        if (mapper.resubmit(id,user.getUserId(),trim(dto.content()),current,next,late) != 1) badRequest("提交状态或版本已变化");
        mapper.addHistory(id,next,trim(dto.content()),SubmissionStatus.RESUBMITTED.getCode(),late,user.getUserId());
        addFiles(id,next,dto.safeFileIds(),user.getUserId());
        return buildDetail(requireSubmission(id));
    }

    @Transactional
    public SubmissionDetailVO returnSubmission(Long id, String comment, LoginUser user) {
        Map<String,Object> submission=requireSubmission(id);
        requireTeacherTaskScope(submission,user);
        String status=string(submission,"status");
        if (!SubmissionStatus.SUBMITTED.getCode().equals(status)
            && !SubmissionStatus.RESUBMITTED.getCode().equals(status)
            && !SubmissionStatus.LATE_SUBMITTED.getCode().equals(status)
            && !SubmissionStatus.REVIEWING.getCode().equals(status)) {
            badRequest("当前提交状态不允许退回");
        }
        if (comment == null || comment.isBlank()) badRequest("退回意见不能为空");
        if (mapper.markReturned(id,user.getUserId(),comment.trim()) != 1) badRequest("提交状态已变化，无法退回");
        return buildDetail(requireSubmission(id));
    }

    private void requireTeacherTaskScope(Map<String,Object> row,LoginUser user) {
        if (isLabManager(user) || isStudent(user)) forbidden("无权查看任务提交内容");
        if (isAdmin(user)) return;
        if (isTeacher(user) && Objects.equals(number(row,"teacherId"),user.getUserId())) return;
        forbidden("只能查看或管理自己负责任务的提交");
    }

    private void requireViewScope(Map<String,Object> row,LoginUser user) {
        if (isLabManager(user)) forbidden("实验室管理员不可查看实验提交内容");
        if (isAdmin(user)) return;
        if (isStudent(user) && Objects.equals(number(row,"studentId"),user.getUserId())) return;
        if (isTeacher(user) && Objects.equals(number(row,"teacherId"),user.getUserId())) return;
        forbidden("无权查看该实验提交");
    }

    private void validatePayload(String content,List<Long> fileIds) {
        if ((content == null || content.isBlank()) && fileIds.isEmpty()) badRequest("报告内容和附件不能同时为空");
    }

    private void validateFiles(List<Long> fileIds,LoginUser user) {
        Set<Long> unique=new HashSet<>(fileIds);
        if (unique.size()!=fileIds.size()) badRequest("同一版本不能重复关联附件");
        for(Long fileId:fileIds) {
            Map<String,Object> file=mapper.file(fileId);
            if(file==null) badRequest("附件不存在: "+fileId);
            if(!isAdmin(user) && !Objects.equals(number(file,"uploaderId"),user.getUserId())) forbidden("不能关联其他用户上传的附件");
        }
    }

    private void addFiles(Long submissionId,int version,List<Long> fileIds,Long studentId) {
        for(int i=0;i<fileIds.size();i++) mapper.addFile(submissionId,version,fileIds.get(i),i,studentId);
    }

    private SubmissionVO toVO(Map<String,Object> row) {
        return new SubmissionVO(number(row,"id"),number(row,"taskId"),string(row,"taskTitle"),number(row,"studentId"),
            string(row,"studentName"),string(row,"status"),integer(row,"currentVersion"),bool(row,"isLate"),
            dateTime(row,"submittedAt"),dateTime(row,"updatedAt"));
    }

    private SubmissionDetailVO buildDetail(Map<String,Object> row) {
        Long id=number(row,"id");
        int version=integer(row,"currentVersion");
        List<SubmissionFileVO> files=mapper.files(id,version).stream().map(value->new SubmissionFileVO(
            number(value,"id"),number(value,"fileId"),string(value,"fileName"),string(value,"fileType"),
            number(value,"fileSize"),integer(value,"versionNo"))).toList();
        List<SubmissionHistoryVO> history=mapper.history(id).stream().map(value->new SubmissionHistoryVO(
            number(value,"id"),integer(value,"versionNo"),string(value,"content"),string(value,"status"),
            bool(value,"isLate"),dateTime(value,"submittedAt"))).toList();
        return new SubmissionDetailVO(id,number(row,"taskId"),string(row,"taskTitle"),number(row,"studentId"),
            string(row,"studentName"),string(row,"content"),string(row,"status"),version,bool(row,"isLate"),
            dateTime(row,"submittedAt"),dateTime(row,"returnedAt"),number(row,"returnedBy"),string(row,"returnComment"),
            dateTime(row,"createdAt"),dateTime(row,"updatedAt"),files,history);
    }

    private Map<String,Object> requireTask(Long taskId) {
        Map<String,Object> task=mapper.task(taskId);
        if(task==null) badRequest("实验任务不存在");
        return task;
    }
    private Map<String,Object> requireSubmission(Long id) {
        Map<String,Object> row=mapper.detail(id);
        if(row==null) badRequest("实验提交不存在");
        return row;
    }
    private boolean isLate(Map<String,Object> task) { return LocalDateTime.now().isAfter(dateTime(task,"deadline")); }
    private String sanitizeFileName(String value) {
        String name = value == null || value.isBlank() ? "实验报告附件" : Paths.get(value).getFileName().toString();
        return name.replaceAll("[\\\\/:*?\"<>|]", "_");
    }
    private String extensionOf(String fileName) {
        int index = fileName.lastIndexOf('.');
        if (index < 0 || index == fileName.length() - 1) return "";
        return fileName.substring(index).toLowerCase();
    }
    private String contentType(MultipartFile file,String originalName) {
        if (file.getContentType() != null && !file.getContentType().isBlank()) return file.getContentType();
        String extension = extensionOf(originalName);
        if (".pdf".equals(extension)) return "application/pdf";
        if (".doc".equals(extension)) return "application/msword";
        if (".docx".equals(extension)) return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
        if (".xls".equals(extension)) return "application/vnd.ms-excel";
        if (".xlsx".equals(extension)) return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
        if (".png".equals(extension)) return "image/png";
        if (".jpg".equals(extension) || ".jpeg".equals(extension)) return "image/jpeg";
        return "application/octet-stream";
    }
    private void validateStatus(String status) {
        if(status==null||status.isBlank()) return;
        for(SubmissionStatus value:SubmissionStatus.values()) if(value.getCode().equals(status)) return;
        badRequest("未知提交状态: "+status);
    }
    private void requireStudent(LoginUser user) { if(!isStudent(user)) forbidden("仅学生可以提交实验报告"); }
    private boolean isAdmin(LoginUser user){return hasRole(user,"ROLE_ADMIN")||"admin".equals(user.getUserType());}
    private boolean isTeacher(LoginUser user){return hasRole(user,"ROLE_TEACHER")||"teacher".equals(user.getUserType());}
    private boolean isStudent(LoginUser user){return hasRole(user,"ROLE_STUDENT")||"student".equals(user.getUserType());}
    private boolean isLabManager(LoginUser user){return hasRole(user,"ROLE_LAB_MANAGER")||"manager".equals(user.getUserType());}
    private boolean hasRole(LoginUser user,String role){return user.getRoles().contains(role);}
    private void badRequest(String message){throw new BusinessException(ErrorCode.BAD_REQUEST,message);}
    private void forbidden(String message){throw new BusinessException(ErrorCode.FORBIDDEN,message);}
    private String trim(String value){return value==null?null:value.trim();}
    private String string(Map<String,Object> row,String key){Object value=row.get(key);return value==null?null:value.toString();}
    private Long number(Map<String,Object> row,String key){Object value=row.get(key);return value instanceof Number n?n.longValue():null;}
    private int integer(Map<String,Object> row,String key){Object value=row.get(key);return value instanceof Number n?n.intValue():0;}
    private boolean bool(Map<String,Object> row,String key){Object value=row.get(key);return value instanceof Boolean b?b:value instanceof Number n&&n.intValue()!=0;}
    private LocalDateTime dateTime(Map<String,Object> row,String key){Object value=row.get(key);if(value instanceof LocalDateTime d)return d;if(value instanceof java.sql.Timestamp t)return t.toLocalDateTime();return null;}

    public record SubmissionFileDownload(Path path, String fileName, String contentType, Long fileSize) {}
}
