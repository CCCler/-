package com.hd.lab.teaching;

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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.List;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.monitor.scheduling-enabled=false")
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Transactional
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class TeachingPhase2QueryTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private DataSource dataSource;

    private long teacherId;
    private long otherTeacherId;
    private long studentId;
    private long adminId;
    private long teacherTaskId;
    private long otherTaskId;

    @BeforeAll
    void installPhaseOneSchema() throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            ScriptUtils.executeSqlScript(connection,
                new FileSystemResource("../database/migration/2026-07-13-teaching-phase1.sql"));
        }
    }

    @BeforeEach
    void createFixture() {
        String suffix = Long.toString(System.nanoTime());
        teacherId = insertUser("phase2_teacher_" + suffix, "teacher");
        otherTeacherId = insertUser("phase2_other_teacher_" + suffix, "teacher");
        studentId = insertUser("phase2_student_" + suffix, "student");
        adminId = insertUser("phase2_admin_" + suffix, "admin");

        long classId = insertAndId("""
            INSERT INTO teaching_class(class_code,class_name,status,created_by,updated_by,deleted)
            VALUES (?,?, 'enabled', ?, ?, 0)
            """, "P2-CLASS-" + suffix, "Phase 2 班级", adminId, adminId);
        jdbc.update("INSERT INTO student_class(class_id,student_id,status,created_by,updated_by,deleted) VALUES (?,?,'active',?,?,0)",
            classId, studentId, adminId, adminId);

        long teacherCourseId = insertCourse("P2-C-A-" + suffix, "教师负责课程", teacherId);
        long otherCourseId = insertCourse("P2-C-B-" + suffix, "其他教师课程", otherTeacherId);
        jdbc.update("INSERT INTO course_class(course_id,class_id,status,created_by,updated_by,deleted) VALUES (?,?,'active',?,?,0)",
            teacherCourseId, classId, adminId, adminId);

        teacherTaskId = insertTask("P2-T-A-" + suffix, teacherCourseId, "教师范围任务");
        otherTaskId = insertTask("P2-T-B-" + suffix, otherCourseId, "其他范围任务");
        jdbc.update("""
            INSERT INTO experiment_submission(task_id,student_id,content,file_id,score,status,submitted_at,review_comment,
              created_at,updated_at,created_by,updated_by,deleted)
            VALUES (?,?,?,NULL,NULL,'submitted',NOW(),NULL,NOW(),NOW(),?,?,0)
            """, teacherTaskId, studentId, "Phase 2 提交", studentId, studentId);
    }

    @Test
    void teacherOnlySeesTasksFromOwnedCourses() throws Exception {
        mockMvc.perform(get("/api/teaching/tasks").with(user(teacherId, "teacher", "ROLE_TEACHER")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(0))
            .andExpect(jsonPath("$.data.total").value(1))
            .andExpect(jsonPath("$.data.records[0].id").value(teacherTaskId));
    }

    @Test
    void studentOnlySeesTasksFromOwnClasses() throws Exception {
        mockMvc.perform(get("/api/teaching/tasks").with(user(studentId, "student", "ROLE_STUDENT")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.total").value(1))
            .andExpect(jsonPath("$.data.records[0].id").value(teacherTaskId));
    }

    @Test
    void administratorSeesAllTasks() throws Exception {
        mockMvc.perform(get("/api/teaching/tasks").with(user(adminId, "admin", "ROLE_ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.total").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)))
            .andExpect(jsonPath("$.data.records[*].id", org.hamcrest.Matchers.hasItems((int) teacherTaskId, (int) otherTaskId)));
    }

    @Test
    void paginationIsAppliedAfterScopeFiltering() throws Exception {
        mockMvc.perform(get("/api/teaching/tasks?page=1&size=1").with(user(adminId, "admin", "ROLE_ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.page").value(1))
            .andExpect(jsonPath("$.data.size").value(1))
            .andExpect(jsonPath("$.data.records.length()").value(1))
            .andExpect(jsonPath("$.data.total").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)));
    }

    @Test
    void studentOnlySeesOwnSubmissions() throws Exception {
        mockMvc.perform(get("/api/teaching/submissions").with(user(studentId, "student", "ROLE_STUDENT")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.total").value(1))
            .andExpect(jsonPath("$.data.records[0].studentName").value("phase2_student"));
    }

    @Test
    void legacyEndpointsRemainAvailable() throws Exception {
        mockMvc.perform(get("/api/courses").with(user(adminId, "admin", "ROLE_ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(0));
        mockMvc.perform(get("/api/experiment-tasks").with(user(adminId, "admin", "ROLE_ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(0));
        mockMvc.perform(get("/api/experiment-submissions").with(user(adminId, "admin", "ROLE_ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(0));
    }

    private org.springframework.test.web.servlet.request.RequestPostProcessor user(long id, String type, String role) {
        SysUser user = new SysUser();
        user.setId(id);
        user.setUsername(type + "-" + id);
        user.setPassword("unused");
        user.setRealName(type);
        user.setUserType(type);
        user.setStatus("enabled");
        LoginUser principal = new LoginUser(user, List.of(role), List.of("teaching:view"));
        return authentication(new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }

    private long insertUser(String username, String type) {
        return insertAndId("""
            INSERT INTO sys_user(username,password,real_name,user_type,status,created_at,updated_at,deleted)
            VALUES (?,'unused',?,?, 'enabled',NOW(),NOW(),0)
            """, username, username.startsWith("phase2_student") ? "phase2_student" : username, type);
    }

    private long insertCourse(String code, String name, long ownerId) {
        return insertAndId("""
            INSERT INTO course(course_code,name,teacher_id,semester,status,created_at,updated_at,created_by,updated_by,deleted)
            VALUES (?,?,?,'Phase 2','active',NOW(),NOW(),?,?,0)
            """, code, name, ownerId, ownerId, ownerId);
    }

    private long insertTask(String taskNo, long courseId, String title) {
        return insertAndId("""
            INSERT INTO experiment_task(task_no,course_id,title,room_id,content,deadline,status,
              created_at,updated_at,created_by,updated_by,deleted)
            VALUES (?,?,?,NULL,'Phase 2',DATE_ADD(NOW(),INTERVAL 7 DAY),'published',NOW(),NOW(),?,?,0)
            """, taskNo, courseId, title, teacherId, teacherId);
    }

    private long insertAndId(String sql, Object... args) {
        org.springframework.jdbc.support.GeneratedKeyHolder keyHolder = new org.springframework.jdbc.support.GeneratedKeyHolder();
        jdbc.update(connection -> {
            var statement = connection.prepareStatement(sql, java.sql.Statement.RETURN_GENERATED_KEYS);
            for (int i = 0; i < args.length; i++) {
                statement.setObject(i + 1, args[i]);
            }
            return statement;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }
}
