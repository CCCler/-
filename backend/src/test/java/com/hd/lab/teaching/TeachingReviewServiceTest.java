package com.hd.lab.teaching;

import com.fasterxml.jackson.databind.JsonNode;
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
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties="app.monitor.scheduling-enabled=false")
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Transactional
@DirtiesContext(classMode= DirtiesContext.ClassMode.AFTER_CLASS)
class TeachingReviewServiceTest {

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

    @BeforeAll
    void installSchema() throws Exception {
        try(Connection connection=dataSource.getConnection()) {
            ScriptUtils.executeSqlScript(connection,new FileSystemResource("../database/migration/2026-07-13-teaching-phase1.sql"));
            ScriptUtils.executeSqlScript(connection,new FileSystemResource("../database/migration/2026-07-13-teaching-phase3-task.sql"));
            ScriptUtils.executeSqlScript(connection,new FileSystemResource("../database/migration/2026-07-13-teaching-phase4-submission.sql"));
            ScriptUtils.executeSqlScript(connection,new FileSystemResource("../database/migration/2026-07-13-teaching-phase5-review.sql"));
        }
    }

    @BeforeEach
    void fixture() {
        String suffix=Long.toString(System.nanoTime());
        teacherId=insertUser("p5_teacher_"+suffix,"teacher");
        otherTeacherId=insertUser("p5_other_teacher_"+suffix,"teacher");
        studentId=insertUser("p5_student_"+suffix,"student");
        otherStudentId=insertUser("p5_other_student_"+suffix,"student");
        adminId=insertUser("p5_admin_"+suffix,"admin");
        long courseId=insertCourse("P5-C-A-"+suffix,teacherId);
        long otherCourseId=insertCourse("P5-C-B-"+suffix,otherTeacherId);
        long classId=insertClass("P5-CLASS-A-"+suffix);
        long otherClassId=insertClass("P5-CLASS-B-"+suffix);
        jdbc.update("INSERT INTO course_class(course_id,class_id,status,deleted) VALUES (?,?,'active',0)",courseId,classId);
        jdbc.update("INSERT INTO course_class(course_id,class_id,status,deleted) VALUES (?,?,'active',0)",otherCourseId,otherClassId);
        jdbc.update("INSERT INTO student_class(class_id,student_id,status,deleted) VALUES (?,?,'active',0)",classId,studentId);
        jdbc.update("INSERT INTO student_class(class_id,student_id,status,deleted) VALUES (?,?,'active',0)",classId,otherStudentId);
        taskId=insertTask(courseId,teacherId);
        otherTaskId=insertTask(otherCourseId,otherTeacherId);
    }

    @Test
    void teacherStartsReview() throws Exception {
        long submissionId=createSubmission(taskId,studentId);
        mockMvc.perform(post("/api/teaching/reviews/{id}/start",submissionId).with(teacher(teacherId))
                .contentType(MediaType.APPLICATION_JSON).content(startBody(1)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.submissionStatus").value("reviewing"))
            .andExpect(jsonPath("$.data.reviewStatus").value("reviewing"));
    }

    @Test
    void teacherCompletesReviewWithItems() throws Exception {
        long submissionId=createSubmission(taskId,studentId);
        startReview(submissionId,teacherId);
        mockMvc.perform(post("/api/teaching/reviews/{id}/complete",submissionId).with(teacher(teacherId))
                .contentType(MediaType.APPLICATION_JSON).content(completeBody(90)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.submissionStatus").value("reviewed"))
            .andExpect(jsonPath("$.data.score").value(90))
            .andExpect(jsonPath("$.data.items.length()").value(2));
    }

    @Test
    void studentCannotReview() throws Exception {
        long submissionId=createSubmission(taskId,studentId);
        mockMvc.perform(post("/api/teaching/reviews/{id}/start",submissionId).with(student(studentId))
                .contentType(MediaType.APPLICATION_JSON).content(startBody(1)))
            .andExpect(status().isForbidden());
    }

    @Test
    void teacherCannotReviewOtherTeachersTask() throws Exception {
        long submissionId=insertSubmission(otherTaskId,studentId,"submitted",1);
        mockMvc.perform(post("/api/teaching/reviews/{id}/start",submissionId).with(teacher(teacherId))
                .contentType(MediaType.APPLICATION_JSON).content(startBody(1)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(40300));
    }

    @Test
    void scoreCannotExceedTaskTotalScore() throws Exception {
        long submissionId=createSubmission(taskId,studentId);
        startReview(submissionId,teacherId);
        mockMvc.perform(post("/api/teaching/reviews/{id}/complete",submissionId).with(teacher(teacherId))
                .contentType(MediaType.APPLICATION_JSON).content(completeBody(101)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(40000));
    }

    @Test
    void completingReviewWritesScoreHistory() throws Exception {
        long submissionId=createSubmission(taskId,studentId);
        startReview(submissionId,teacherId);
        completeReview(submissionId,teacherId,88);
        Integer count=jdbc.queryForObject("SELECT COUNT(*) FROM score_history WHERE submission_id=? AND new_score=88",Integer.class,submissionId);
        org.junit.jupiter.api.Assertions.assertEquals(1,count);
    }

    @Test
    void returnedAndResubmittedReportCanBeReviewed() throws Exception {
        long submissionId=createSubmission(taskId,studentId);
        mockMvc.perform(post("/api/teaching/submissions/{id}/return",submissionId).with(teacher(teacherId))
                .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(Map.of("comment","请修改"))))
            .andExpect(status().isOk());
        mockMvc.perform(post("/api/teaching/submissions/{id}/resubmit",submissionId).with(student(studentId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("content","第二版","fileIds",List.of(),"expectedVersion",1))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("resubmitted"));
        startReview(submissionId,teacherId);
        completeReview(submissionId,teacherId,92);
        mockMvc.perform(get("/api/teaching/reviews/{id}",submissionId).with(teacher(teacherId)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.reviewedSubmissionVersion").value(2));
    }

    @Test
    void administratorQueriesAllGrades() throws Exception {
        long first=createSubmission(taskId,studentId);
        long second=createSubmission(taskId,otherStudentId);
        startReview(first,teacherId); completeReview(first,teacherId,80);
        startReview(second,teacherId); completeReview(second,teacherId,85);
        mockMvc.perform(get("/api/teaching/grades?page=1&size=1").with(admin()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.total",greaterThanOrEqualTo(2)))
            .andExpect(jsonPath("$.data.records.length()").value(1));
    }

    @Test
    void studentOnlyQueriesOwnGrade() throws Exception {
        long first=createSubmission(taskId,studentId);
        long second=createSubmission(taskId,otherStudentId);
        startReview(first,teacherId); completeReview(first,teacherId,80);
        startReview(second,teacherId); completeReview(second,teacherId,85);
        mockMvc.perform(get("/api/teaching/grades").with(student(studentId)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(1))
            .andExpect(jsonPath("$.data.records[0].studentId").value(studentId));
    }

    private long createSubmission(long targetTask,long targetStudent) throws Exception {
        String result=mockMvc.perform(post("/api/teaching/tasks/{id}/submissions",targetTask).with(student(targetStudent))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("content","实验报告","fileIds",List.of()))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0)).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(result).path("data").path("id").asLong();
    }
    private void startReview(long submissionId,long ownerTeacher) throws Exception {
        mockMvc.perform(post("/api/teaching/reviews/{id}/start",submissionId).with(teacher(ownerTeacher))
                .contentType(MediaType.APPLICATION_JSON).content(startBody(currentVersion(submissionId))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
    }
    private void completeReview(long submissionId,long ownerTeacher,int score) throws Exception {
        mockMvc.perform(post("/api/teaching/reviews/{id}/complete",submissionId).with(teacher(ownerTeacher))
                .contentType(MediaType.APPLICATION_JSON).content(completeBody(score)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
    }
    private int currentVersion(long submissionId) { return jdbc.queryForObject("SELECT COALESCE(current_version,1) FROM experiment_submission WHERE id=?",Integer.class,submissionId); }
    private String startBody(int version) throws Exception { return objectMapper.writeValueAsString(Map.of("expectedSubmissionVersion",version)); }
    private String completeBody(int score) throws Exception {
        return objectMapper.writeValueAsString(Map.of("score",score,"comment","完成良好","reason","教师批阅",
            "items",List.of(Map.of("itemName","实验过程","maxScore",60,"score",55,"comment","过程完整"),
                Map.of("itemName","实验结论","maxScore",40,"score",score-55,"comment","结论清晰"))));
    }

    private org.springframework.test.web.servlet.request.RequestPostProcessor teacher(long id){return user(id,"teacher","ROLE_TEACHER",List.of("teaching:review:view","teaching:review:manage","teaching:submission:view","teaching:submission:return"));}
    private org.springframework.test.web.servlet.request.RequestPostProcessor student(long id){return user(id,"student","ROLE_STUDENT",List.of("teaching:submission:submit","teaching:submission:view","teaching:grade:view"));}
    private org.springframework.test.web.servlet.request.RequestPostProcessor admin(){return user(adminId,"admin","ROLE_ADMIN",List.of("teaching:review:view","teaching:review:manage","teaching:grade:view"));}
    private org.springframework.test.web.servlet.request.RequestPostProcessor user(long id,String type,String role,List<String> permissions){SysUser value=new SysUser();value.setId(id);value.setUsername(type+"-"+id);value.setPassword("unused");value.setRealName(type);value.setUserType(type);value.setStatus("enabled");LoginUser principal=new LoginUser(value,List.of(role),permissions);return authentication(new UsernamePasswordAuthenticationToken(principal,null,principal.getAuthorities()));}

    private long insertUser(String username,String type){return insertAndId("INSERT INTO sys_user(username,password,real_name,user_type,status,created_at,updated_at,deleted) VALUES (?,'unused',?,?,'enabled',NOW(),NOW(),0)",username,username,type);}
    private long insertCourse(String code,long owner){return insertAndId("INSERT INTO course(course_code,name,teacher_id,semester,status,created_at,updated_at,created_by,updated_by,deleted) VALUES (?,'Phase 5 课程',?,'Phase 5','active',NOW(),NOW(),?,?,0)",code,owner,owner,owner);}
    private long insertClass(String code){return insertAndId("INSERT INTO teaching_class(class_code,class_name,status,deleted) VALUES (?,?,'enabled',0)",code,"Phase 5 班级");}
    private long insertTask(long courseId,long creator){return insertAndId("INSERT INTO experiment_task(task_no,course_id,title,content,deadline,status,total_score,version,created_at,updated_at,created_by,updated_by,deleted) VALUES (?,?,?,'评分任务',DATE_ADD(NOW(),INTERVAL 7 DAY),'published',100,0,NOW(),NOW(),?,?,0)","P5-T-"+System.nanoTime(),courseId,"Phase 5 报告",creator,creator);}
    private long insertSubmission(long targetTask,long targetStudent,String status,int version){return insertAndId("INSERT INTO experiment_submission(task_id,student_id,content,status,submitted_at,current_version,is_late,created_at,updated_at,created_by,updated_by,deleted) VALUES (?,?,'报告',?,NOW(),?,0,NOW(),NOW(),?,?,0)",targetTask,targetStudent,status,version,targetStudent,targetStudent);}
    private long insertAndId(String sql,Object... args){var holder=new org.springframework.jdbc.support.GeneratedKeyHolder();jdbc.update(connection->{var statement=connection.prepareStatement(sql,java.sql.Statement.RETURN_GENERATED_KEYS);for(int i=0;i<args.length;i++)statement.setObject(i+1,args[i]);return statement;},holder);return holder.getKey().longValue();}
}
