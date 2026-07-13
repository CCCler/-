package com.hd.lab.teaching;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hd.lab.security.LoginUser;
import com.hd.lab.system.entity.SysUser;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.monitor.scheduling-enabled=false")
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Transactional
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class TeachingTaskServiceTest {

    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired DataSource dataSource;
    @Autowired ObjectMapper objectMapper;

    private long teacherId;
    private long otherTeacherId;
    private long studentId;
    private long adminId;
    private long teacherCourseId;
    private long otherCourseId;
    private long fileId;

    @BeforeAll
    void installSchema() throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            ScriptUtils.executeSqlScript(connection,
                new FileSystemResource("../database/migration/2026-07-13-teaching-phase1.sql"));
            ScriptUtils.executeSqlScript(connection,
                new FileSystemResource("../database/migration/2026-07-13-teaching-phase3-task.sql"));
        }
    }

    @BeforeEach
    void fixture() {
        String suffix = Long.toString(System.nanoTime());
        teacherId = insertUser("p3_teacher_" + suffix, "teacher");
        otherTeacherId = insertUser("p3_other_teacher_" + suffix, "teacher");
        studentId = insertUser("p3_student_" + suffix, "student");
        adminId = insertUser("p3_admin_" + suffix, "admin");
        teacherCourseId = insertCourse("P3-C-A-" + suffix, teacherId);
        otherCourseId = insertCourse("P3-C-B-" + suffix, otherTeacherId);
        long classId = insertAndId("INSERT INTO teaching_class(class_code,class_name,status,deleted) VALUES (?,?,'enabled',0)",
            "P3-CLASS-" + suffix, "Phase 3 班级");
        jdbc.update("INSERT INTO course_class(course_id,class_id,status,deleted) VALUES (?,?,'active',0)", teacherCourseId, classId);
        jdbc.update("INSERT INTO course_class(course_id,class_id,status,deleted) VALUES (?,?,'active',0)", otherCourseId, classId);
        fileId = insertAndId("INSERT INTO file_resource(file_name,file_type,file_size,file_path,uploader_id,created_at) VALUES (?,?,?,?,?,NOW())",
            "task.pdf", "application/pdf", 128L, "/test/task.pdf", teacherId);
    }

    @Test
    void teacherCreatesDraftTask() throws Exception {
        mockMvc.perform(post("/api/teaching/tasks").with(user(teacherId, "teacher", "ROLE_TEACHER", "teaching:task:manage"))
                .contentType(MediaType.APPLICATION_JSON).content(createBody(teacherCourseId, List.of())))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
            .andExpect(jsonPath("$.data.status").value("draft"))
            .andExpect(jsonPath("$.data.courseId").value(teacherCourseId));
    }

    @Test
    void teacherCannotModifyAnotherTeachersTask() throws Exception {
        long taskId = insertTask(otherCourseId, otherTeacherId, "draft");
        mockMvc.perform(put("/api/teaching/tasks/{id}", taskId)
                .with(user(teacherId, "teacher", "ROLE_TEACHER", "teaching:task:manage"))
                .contentType(MediaType.APPLICATION_JSON).content(updateBody("越权修改")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(40300));
    }

    @Test
    void studentCannotCreateTask() throws Exception {
        mockMvc.perform(post("/api/teaching/tasks").with(user(studentId, "student", "ROLE_STUDENT", "teaching:task:view"))
                .contentType(MediaType.APPLICATION_JSON).content(createBody(teacherCourseId, List.of())))
            .andExpect(status().isForbidden());
    }

    @Test
    void publishChangesDraftToPublished() throws Exception {
        long taskId = insertTask(teacherCourseId, teacherId, "draft");
        mockMvc.perform(post("/api/teaching/tasks/{id}/publish", taskId)
                .with(user(teacherId, "teacher", "ROLE_TEACHER", "teaching:task:publish")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
            .andExpect(jsonPath("$.data.status").value("published"));
    }

    @Test
    void illegalStateTransitionReturnsBusinessError() throws Exception {
        long taskId = insertTask(teacherCourseId, teacherId, "draft");
        mockMvc.perform(post("/api/teaching/tasks/{id}/archive", taskId)
                .with(user(teacherId, "teacher", "ROLE_TEACHER", "teaching:task:manage")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(40000));
    }

    @Test
    void publishedTaskCanCloseAndThenArchive() throws Exception {
        long taskId = insertTask(teacherCourseId, teacherId, "published");
        var manager = user(teacherId, "teacher", "ROLE_TEACHER", "teaching:task:manage");
        mockMvc.perform(post("/api/teaching/tasks/{id}/close", taskId).with(manager))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("closed"));
        mockMvc.perform(post("/api/teaching/tasks/{id}/archive", taskId)
                .with(user(teacherId, "teacher", "ROLE_TEACHER", "teaching:task:manage")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("archived"));
    }

    @Test
    void administratorCanViewAllTasks() throws Exception {
        long first = insertTask(teacherCourseId, teacherId, "draft");
        long second = insertTask(otherCourseId, otherTeacherId, "published");
        mockMvc.perform(get("/api/teaching/tasks").with(user(adminId, "admin", "ROLE_ADMIN", "teaching:task:view")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.total", greaterThanOrEqualTo(2)))
            .andExpect(jsonPath("$.data.records[*].id", org.hamcrest.Matchers.hasItems((int) first, (int) second)));
    }

    @Test
    void taskQueryUsesDatabasePagination() throws Exception {
        insertTask(teacherCourseId, teacherId, "draft");
        insertTask(teacherCourseId, teacherId, "published");
        mockMvc.perform(get("/api/teaching/tasks?page=1&size=1")
                .with(user(teacherId, "teacher", "ROLE_TEACHER", "teaching:task:view")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.size").value(1))
            .andExpect(jsonPath("$.data.records.length()").value(1))
            .andExpect(jsonPath("$.data.total", greaterThanOrEqualTo(2)));
    }

    @Test
    void taskDetailReturnsAssociatedAttachment() throws Exception {
        mockMvc.perform(post("/api/teaching/tasks").with(user(teacherId, "teacher", "ROLE_TEACHER", "teaching:task:manage"))
                .contentType(MediaType.APPLICATION_JSON).content(createBody(teacherCourseId, List.of(fileId))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.attachments[0].fileId").value(fileId))
            .andExpect(jsonPath("$.data.attachments[0].fileName").value("task.pdf"));
    }

    private String createBody(long courseId, List<Long> attachmentIds) throws Exception {
        return objectMapper.writeValueAsString(Map.of(
            "courseId", courseId, "title", "Phase 3 实验任务", "content", "实验要求",
            "deadline", LocalDateTime.now().plusDays(7).withNano(0).toString(), "attachmentIds", attachmentIds));
    }

    private String updateBody(String title) throws Exception {
        return objectMapper.writeValueAsString(Map.of(
            "title", title, "content", "更新后的实验要求",
            "deadline", LocalDateTime.now().plusDays(8).withNano(0).toString(), "attachmentIds", List.of()));
    }

    private org.springframework.test.web.servlet.request.RequestPostProcessor user(long id, String type, String role, String permission) {
        SysUser value = new SysUser();
        value.setId(id); value.setUsername(type + "-" + id); value.setPassword("unused");
        value.setRealName(type); value.setUserType(type); value.setStatus("enabled");
        LoginUser principal = new LoginUser(value, List.of(role), List.of(permission));
        return authentication(new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }

    private long insertUser(String username, String type) {
        return insertAndId("INSERT INTO sys_user(username,password,real_name,user_type,status,created_at,updated_at,deleted) VALUES (?,'unused',?,?,'enabled',NOW(),NOW(),0)", username, username, type);
    }

    private long insertCourse(String code, long ownerId) {
        return insertAndId("INSERT INTO course(course_code,name,teacher_id,semester,status,created_at,updated_at,created_by,updated_by,deleted) VALUES (?,'Phase 3 课程',?,'Phase 3','active',NOW(),NOW(),?,?,0)", code, ownerId, ownerId, ownerId);
    }

    private long insertTask(long courseId, long creatorId, String status) {
        return insertAndId("INSERT INTO experiment_task(task_no,course_id,title,content,deadline,status,created_at,updated_at,created_by,updated_by,deleted) VALUES (?,?,?,'要求',DATE_ADD(NOW(),INTERVAL 7 DAY),?,NOW(),NOW(),?,?,0)",
            "P3-T-" + System.nanoTime(), courseId, "测试任务", status, creatorId, creatorId);
    }

    private long insertAndId(String sql, Object... args) {
        var holder = new org.springframework.jdbc.support.GeneratedKeyHolder();
        jdbc.update(connection -> {
            var statement = connection.prepareStatement(sql, java.sql.Statement.RETURN_GENERATED_KEYS);
            for (int i = 0; i < args.length; i++) statement.setObject(i + 1, args[i]);
            return statement;
        }, holder);
        return holder.getKey().longValue();
    }
}
