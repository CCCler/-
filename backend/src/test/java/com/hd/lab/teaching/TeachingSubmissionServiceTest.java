package com.hd.lab.teaching;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hd.lab.security.LoginUser;
import com.hd.lab.system.entity.SysUser;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.MediaType;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.sql.Connection;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.monitor.scheduling-enabled=false")
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Transactional
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class TeachingSubmissionServiceTest {

    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired DataSource dataSource;
    @Autowired ObjectMapper objectMapper;

    private long teacherId;
    private long otherTeacherId;
    private long studentId;
    private long otherStudentId;
    private long adminId;
    private long taskId;
    private long otherTaskId;
    private long fileId;
    private Path attachmentPath;
    private byte[] attachmentContent;

    @BeforeAll
    void installSchema() throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            ScriptUtils.executeSqlScript(connection, new FileSystemResource("../database/migration/teaching-management-v1.sql"));
            ScriptUtils.executeSqlScript(connection, new FileSystemResource("../database/migration/teaching-management-v1.sql"));
            ScriptUtils.executeSqlScript(connection, new FileSystemResource("../database/migration/teaching-management-v1.sql"));
        }
    }

    @BeforeEach
    void fixture() throws Exception {
        String suffix = Long.toString(System.nanoTime());
        teacherId = insertUser("p4_teacher_" + suffix, "teacher");
        otherTeacherId = insertUser("p4_other_teacher_" + suffix, "teacher");
        studentId = insertUser("p4_student_" + suffix, "student");
        otherStudentId = insertUser("p4_other_student_" + suffix, "student");
        adminId = insertUser("p4_admin_" + suffix, "admin");

        long courseId = insertCourse("P4-C-A-" + suffix, teacherId);
        long otherCourseId = insertCourse("P4-C-B-" + suffix, otherTeacherId);
        long classId = insertClass("P4-CLASS-A-" + suffix);
        long otherClassId = insertClass("P4-CLASS-B-" + suffix);
        jdbc.update("INSERT INTO course_class(course_id,class_id,status,deleted) VALUES (?,?,'active',0)", courseId, classId);
        jdbc.update("INSERT INTO course_class(course_id,class_id,status,deleted) VALUES (?,?,'active',0)", otherCourseId, otherClassId);
        jdbc.update("INSERT INTO student_class(class_id,student_id,status,deleted) VALUES (?,?,'active',0)", classId, studentId);
        jdbc.update("INSERT INTO student_class(class_id,student_id,status,deleted) VALUES (?,?,'active',0)", classId, otherStudentId);
        taskId = insertTask(courseId, teacherId, false);
        otherTaskId = insertTask(otherCourseId, otherTeacherId, false);
        attachmentContent = "实验报告附件内容".getBytes(StandardCharsets.UTF_8);
        String savedName = "p4-report-" + suffix + ".doc";
        attachmentPath = Path.of("uploads", "teaching", "submissions", savedName).toAbsolutePath().normalize();
        Files.createDirectories(attachmentPath.getParent());
        Files.write(attachmentPath, attachmentContent);
        String storedPath = Path.of("uploads", "teaching", "submissions", savedName).toString().replace('\\', '/');
        fileId = insertAndId("INSERT INTO file_resource(file_name,file_type,file_size,file_path,uploader_id,created_at) VALUES (?,?,?,?,?,NOW())",
            "分工.doc", "application/msword", (long) attachmentContent.length, storedPath, studentId);
    }

    @AfterEach
    void removeFixtureAttachment() throws Exception {
        if (attachmentPath != null) Files.deleteIfExists(attachmentPath);
    }

    @Test
    void studentSubmitsOwnVisibleTask() throws Exception {
        mockMvc.perform(post("/api/teaching/tasks/{taskId}/submissions", taskId)
                .with(student(studentId)).contentType(MediaType.APPLICATION_JSON).content(submitBody("第一版", List.of())))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
            .andExpect(jsonPath("$.data.studentId").value(studentId))
            .andExpect(jsonPath("$.data.status").value("submitted"))
            .andExpect(jsonPath("$.data.currentVersion").value(1));
    }

    @Test
    void mySubmissionIsNotSubmittedBeforeFirstReport() throws Exception {
        mockMvc.perform(get("/api/teaching/tasks/{taskId}/my-submission", taskId).with(student(studentId)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("not_submitted"))
            .andExpect(jsonPath("$.data.currentVersion").value(0));
    }

    @Test
    void studentReadsOwnSubmissionDetail() throws Exception {
        long submissionId = createSubmission(taskId, studentId, "详情报告");
        mockMvc.perform(get("/api/teaching/submissions/{id}", submissionId).with(student(studentId)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.id").value(submissionId))
            .andExpect(jsonPath("$.data.history.length()").value(1));
    }

    @Test
    void studentCannotSubmitTaskOutsideOwnClass() throws Exception {
        mockMvc.perform(post("/api/teaching/tasks/{taskId}/submissions", otherTaskId)
                .with(student(studentId)).contentType(MediaType.APPLICATION_JSON).content(submitBody("越权提交", List.of())))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(40300));
    }

    @Test
    void teacherOnlyViewsSubmissionsForOwnedTask() throws Exception {
        createSubmission(taskId, studentId, "学生报告");
        mockMvc.perform(get("/api/teaching/tasks/{taskId}/submissions", taskId).with(teacher(teacherId)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(1));
        mockMvc.perform(get("/api/teaching/tasks/{taskId}/submissions", taskId).with(teacher(otherTeacherId)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(40300));
    }

    @Test
    void resubmitCreatesSecondImmutableHistoryVersion() throws Exception {
        long submissionId = createSubmission(taskId, studentId, "第一版");
        returnSubmission(submissionId, teacherId);
        mockMvc.perform(post("/api/teaching/submissions/{id}/resubmit", submissionId)
                .with(student(studentId)).contentType(MediaType.APPLICATION_JSON)
                .content(resubmitBody("第二版", 1, List.of())))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("resubmitted"))
            .andExpect(jsonPath("$.data.currentVersion").value(2))
            .andExpect(jsonPath("$.data.history.length()").value(2))
            .andExpect(jsonPath("$.data.history[0].content").value("第一版"))
            .andExpect(jsonPath("$.data.history[1].content").value("第二版"));
    }

    @Test
    void returnedSubmissionCanBeResubmitted() throws Exception {
        long submissionId = createSubmission(taskId, studentId, "待修改");
        returnSubmission(submissionId, teacherId);
        mockMvc.perform(post("/api/teaching/submissions/{id}/resubmit", submissionId)
                .with(student(studentId)).contentType(MediaType.APPLICATION_JSON)
                .content(resubmitBody("已修改", 1, List.of())))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("resubmitted"));
    }

    @Test
    void illegalSubmissionTransitionReturnsBusinessError() throws Exception {
        long submissionId = createSubmission(taskId, studentId, "不可直接重交");
        mockMvc.perform(post("/api/teaching/submissions/{id}/resubmit", submissionId)
                .with(student(studentId)).contentType(MediaType.APPLICATION_JSON)
                .content(resubmitBody("第二版", 1, List.of())))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(40000));
    }

    @Test
    void submissionAssociatesExistingFileResource() throws Exception {
        mockMvc.perform(post("/api/teaching/tasks/{taskId}/submissions", taskId)
                .with(student(studentId)).contentType(MediaType.APPLICATION_JSON)
                .content(submitBody("带附件报告", List.of(fileId))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.files[0].fileId").value(fileId))
            .andExpect(jsonPath("$.data.files[0].fileName").value("分工.doc"));
    }

    @Test
    void ownerTeacherDownloadsSubmissionAttachment() throws Exception {
        long submissionId = createSubmission(taskId, studentId, "带附件报告", List.of(fileId));

        mockMvc.perform(get("/api/teaching/submissions/{submissionId}/files/{fileId}/download", submissionId, fileId).with(teacher(teacherId)))
            .andExpect(status().isOk())
            .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("attachment")))
            .andExpect(content().contentType("application/msword"))
            .andExpect(content().bytes(attachmentContent));
    }

    @Test
    void otherTeacherCannotDownloadSubmissionAttachment() throws Exception {
        long submissionId = createSubmission(taskId, studentId, "带附件报告", List.of(fileId));

        mockMvc.perform(get("/api/teaching/submissions/{submissionId}/files/{fileId}/download", submissionId, fileId).with(teacher(otherTeacherId)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(40300));
    }

    @Test
    void administratorViewsAllSubmissionsForTask() throws Exception {
        createSubmission(taskId, studentId, "报告一");
        createSubmission(taskId, otherStudentId, "报告二");
        mockMvc.perform(get("/api/teaching/tasks/{taskId}/submissions?page=1&size=1", taskId).with(admin()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.total", greaterThanOrEqualTo(2)))
            .andExpect(jsonPath("$.data.records.length()").value(1));
    }

    @Test
    void submissionAfterDeadlineIsMarkedLate() throws Exception {
        long lateTaskId = insertTask((Long) jdbc.queryForObject("SELECT course_id FROM experiment_task WHERE id=?", Long.class, taskId), teacherId, true);
        mockMvc.perform(post("/api/teaching/tasks/{taskId}/submissions", lateTaskId)
                .with(student(studentId)).contentType(MediaType.APPLICATION_JSON).content(submitBody("迟交报告", List.of())))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.late").value(true));
    }

    private long createSubmission(long targetTaskId, long targetStudentId, String content) throws Exception {
        return createSubmission(targetTaskId, targetStudentId, content, List.of());
    }

    private long createSubmission(long targetTaskId, long targetStudentId, String content, List<Long> fileIds) throws Exception {
        String response = mockMvc.perform(post("/api/teaching/tasks/{taskId}/submissions", targetTaskId)
                .with(student(targetStudentId)).contentType(MediaType.APPLICATION_JSON).content(submitBody(content, fileIds)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0)).andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(response);
        return json.path("data").path("id").asLong();
    }

    private void returnSubmission(long submissionId, long ownerTeacherId) throws Exception {
        mockMvc.perform(post("/api/teaching/submissions/{id}/return", submissionId)
                .with(teacher(ownerTeacherId)).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("comment", "请补充实验结论"))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("returned"));
    }

    private String submitBody(String content, List<Long> fileIds) throws Exception {
        return objectMapper.writeValueAsString(Map.of("content", content, "fileIds", fileIds));
    }

    private String resubmitBody(String content, int expectedVersion, List<Long> fileIds) throws Exception {
        return objectMapper.writeValueAsString(Map.of("content", content, "expectedVersion", expectedVersion, "fileIds", fileIds));
    }

    private org.springframework.test.web.servlet.request.RequestPostProcessor student(long id) {
        return user(id,"student","ROLE_STUDENT",List.of("teaching:submission:submit","teaching:submission:view"));
    }
    private org.springframework.test.web.servlet.request.RequestPostProcessor teacher(long id) {
        return user(id,"teacher","ROLE_TEACHER",List.of("teaching:submission:view","teaching:submission:return"));
    }
    private org.springframework.test.web.servlet.request.RequestPostProcessor admin() {
        return user(adminId,"admin","ROLE_ADMIN",List.of("teaching:submission:view","teaching:submission:return"));
    }
    private org.springframework.test.web.servlet.request.RequestPostProcessor user(long id,String type,String role,List<String> permissions) {
        SysUser value=new SysUser(); value.setId(id); value.setUsername(type+"-"+id); value.setPassword("unused");
        value.setRealName(type); value.setUserType(type); value.setStatus("enabled");
        LoginUser principal=new LoginUser(value,List.of(role),permissions);
        return authentication(new UsernamePasswordAuthenticationToken(principal,null,principal.getAuthorities()));
    }

    private long insertUser(String username,String type) {
        return insertAndId("INSERT INTO sys_user(username,password,real_name,user_type,status,created_at,updated_at,deleted) VALUES (?,'unused',?,?,'enabled',NOW(),NOW(),0)",username,username,type);
    }
    private long insertCourse(String code,long ownerId) {
        return insertAndId("INSERT INTO course(course_code,name,teacher_id,semester,status,created_at,updated_at,created_by,updated_by,deleted) VALUES (?,'Phase 4 课程',?,'Phase 4','active',NOW(),NOW(),?,?,0)",code,ownerId,ownerId,ownerId);
    }
    private long insertClass(String code) {
        return insertAndId("INSERT INTO teaching_class(class_code,class_name,status,deleted) VALUES (?,?,'enabled',0)",code,"Phase 4 班级");
    }
    private long insertTask(long courseId,long creatorId,boolean pastDeadline) {
        String deadline=pastDeadline?"DATE_SUB(NOW(),INTERVAL 1 DAY)":"DATE_ADD(NOW(),INTERVAL 7 DAY)";
        return insertAndId("INSERT INTO experiment_task(task_no,course_id,title,content,deadline,status,version,created_at,updated_at,created_by,updated_by,deleted) VALUES (?,?,?,'报告任务',"+deadline+",'published',0,NOW(),NOW(),?,?,0)",
            "P4-T-"+System.nanoTime(),courseId,"Phase 4 报告",creatorId,creatorId);
    }
    private long insertAndId(String sql,Object... args) {
        var holder=new org.springframework.jdbc.support.GeneratedKeyHolder();
        jdbc.update(connection->{var statement=connection.prepareStatement(sql,java.sql.Statement.RETURN_GENERATED_KEYS);for(int i=0;i<args.length;i++)statement.setObject(i+1,args[i]);return statement;},holder);
        return holder.getKey().longValue();
    }
}
