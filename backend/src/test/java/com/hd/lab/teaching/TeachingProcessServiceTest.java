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

import static org.hamcrest.Matchers.hasItems;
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
class TeachingProcessServiceTest {
    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired DataSource dataSource;
    @Autowired ObjectMapper objectMapper;

    private long teacherId,studentId,otherStudentId,adminId;
    private long taskId,classId,roomId,equipmentId,reservationId;

    @BeforeAll
    void installSchema() throws Exception {
        try(Connection connection=dataSource.getConnection()) {
            ScriptUtils.executeSqlScript(connection,new FileSystemResource("../database/migration/teaching-management-v1.sql"));
            ScriptUtils.executeSqlScript(connection,new FileSystemResource("../database/migration/teaching-management-v1.sql"));
            ScriptUtils.executeSqlScript(connection,new FileSystemResource("../database/migration/teaching-management-v1.sql"));
            ScriptUtils.executeSqlScript(connection,new FileSystemResource("../database/migration/teaching-management-v1.sql"));
        }
    }

    @BeforeEach
    void fixture() {
        String suffix=Long.toString(System.nanoTime());
        teacherId=insertUser("p7_teacher_"+suffix,"teacher");
        studentId=insertUser("p7_student_"+suffix,"student");
        otherStudentId=insertUser("p7_other_student_"+suffix,"student");
        adminId=insertUser("p7_admin_"+suffix,"admin");
        roomId=insertRoom("P7-R-"+suffix,adminId);
        equipmentId=insertEquipment(roomId,"P7-E-"+suffix);
        long courseId=insertCourse("P7-C-"+suffix,teacherId);
        classId=insertClass("P7-CLASS-"+suffix);
        jdbc.update("INSERT INTO course_class(course_id,class_id,status,deleted) VALUES (?,?,'active',0)",courseId,classId);
        jdbc.update("INSERT INTO student_class(class_id,student_id,status,deleted) VALUES (?,?,'active',0)",classId,studentId);
        taskId=insertTask(courseId,teacherId);
        reservationId=insertReservation(taskId,teacherId,roomId);
    }

    @Test
    void studentStartsExperiment() throws Exception {
        mockMvc.perform(post("/api/teaching/process/start").with(student(studentId))
                .contentType(MediaType.APPLICATION_JSON).content(startBody()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("running"))
            .andExpect(jsonPath("$.data.studentId").value(studentId));
    }

    @Test
    void duplicateRunningProcessIsRejected() throws Exception {
        startProcess();
        mockMvc.perform(post("/api/teaching/process/start").with(student(studentId))
                .contentType(MediaType.APPLICATION_JSON).content(startBody()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(40000));
    }

    @Test
    void unauthorizedStudentCannotStartExperiment() throws Exception {
        mockMvc.perform(post("/api/teaching/process/start").with(student(otherStudentId))
                .contentType(MediaType.APPLICATION_JSON).content(startBody()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(40300));
    }

    @Test
    void studentChecksInSuccessfully() throws Exception {
        long processId=startProcess();
        requestAttendance(processId);
        mockMvc.perform(post("/api/teaching/process/{id}/attendance",processId).with(student(studentId)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.attendance.status").value("present"))
            .andExpect(jsonPath("$.data.attendance.studentId").value(studentId));
    }

    @Test
    void studentFinishesRunningExperiment() throws Exception {
        long processId=startProcess();
        mockMvc.perform(post("/api/teaching/process/{id}/finish",processId).with(student(studentId)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("completed"));
    }

    @Test
    void equipmentUsageRecordsStartAndEnd() throws Exception {
        long processId=startProcess();
        mockMvc.perform(post("/api/teaching/process/{id}/equipment/start",processId).with(student(studentId))
                .contentType(MediaType.APPLICATION_JSON).content(equipmentBody()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.equipments[0].status").value("in_use"))
            .andExpect(jsonPath("$.data.equipments[0].userId").value(studentId));
        mockMvc.perform(post("/api/teaching/process/{id}/equipment/end",processId).with(student(studentId))
                .contentType(MediaType.APPLICATION_JSON).content(equipmentBody()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.equipments[0].status").value("completed"))
            .andExpect(jsonPath("$.data.equipments[0].endTime").isNotEmpty());
    }

    @Test
    void teacherViewsProcessesForOwnedTask() throws Exception {
        long processId=startProcess();
        mockMvc.perform(get("/api/teaching/process/tasks/{taskId}",taskId).with(teacher()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(1))
            .andExpect(jsonPath("$.data.records[0].id").value(processId));
    }

    @Test
    void completedProcessCannotFinishAgain() throws Exception {
        long processId=startProcess();
        mockMvc.perform(post("/api/teaching/process/{id}/finish",processId).with(student(studentId))).andExpect(status().isOk());
        mockMvc.perform(post("/api/teaching/process/{id}/finish",processId).with(student(studentId)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(40000));
    }

    @Test
    void processActionsWriteLogs() throws Exception {
        long processId=startProcess();
        requestAttendance(processId);
        mockMvc.perform(post("/api/teaching/process/{id}/attendance",processId).with(student(studentId))).andExpect(status().isOk());
        mockMvc.perform(post("/api/teaching/process/{id}/finish",processId).with(student(studentId))).andExpect(status().isOk());
        mockMvc.perform(get("/api/teaching/process/{id}",processId).with(student(studentId)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.logs[*].actionType",hasItems("start","attendance","finish")));
    }

    @Test
    void runningStudentProcessPreventsTaskClosure() throws Exception {
        startProcess();
        mockMvc.perform(post("/api/teaching/tasks/{id}/close",taskId).with(teacherTaskManager()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(40000));
    }

    private long startProcess() throws Exception {
        String response=mockMvc.perform(post("/api/teaching/process/start").with(student(studentId))
                .contentType(MediaType.APPLICATION_JSON).content(startBody()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0)).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("id").asLong();
    }
    private void requestAttendance(long processId) throws Exception {
        mockMvc.perform(post("/api/teaching/process/{id}/attendance-request",processId).with(teacher()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
    }
    private String startBody() throws Exception{return objectMapper.writeValueAsString(Map.of("taskId",taskId,"reservationId",reservationId,"remark","开始实验"));}
    private String equipmentBody() throws Exception{return objectMapper.writeValueAsString(Map.of("equipmentId",equipmentId,"quantity",1,"remark","学生使用"));}
    private org.springframework.test.web.servlet.request.RequestPostProcessor student(long id){return user(id,"student","ROLE_STUDENT",List.of("teaching:process:view","teaching:process:start"));}
    private org.springframework.test.web.servlet.request.RequestPostProcessor teacher(){return user(teacherId,"teacher","ROLE_TEACHER",List.of("teaching:process:view","teaching:process:manage"));}
    private org.springframework.test.web.servlet.request.RequestPostProcessor teacherTaskManager(){return user(teacherId,"teacher","ROLE_TEACHER",List.of("teaching:task:manage"));}
    private org.springframework.test.web.servlet.request.RequestPostProcessor user(long id,String type,String role,List<String> permissions){SysUser value=new SysUser();value.setId(id);value.setUsername(type+"-"+id);value.setPassword("unused");value.setRealName(type);value.setUserType(type);value.setStatus("enabled");LoginUser principal=new LoginUser(value,List.of(role),permissions);return authentication(new UsernamePasswordAuthenticationToken(principal,null,principal.getAuthorities()));}
    private long insertUser(String username,String type){return insertAndId("INSERT INTO sys_user(username,password,real_name,user_type,status,created_at,updated_at,deleted) VALUES (?,'unused',?,?,'enabled',NOW(),NOW(),0)",username,username,type);}
    private long insertRoom(String code,long manager){return insertAndId("INSERT INTO lab_room(room_code,name,location,capacity,risk_level,manager_id,open_status,created_at,updated_at,deleted) VALUES (?,?,'实验楼',50,'normal',?,'open',NOW(),NOW(),0)",code,"Phase 7 实验室",manager);}
    private long insertEquipment(long room,String asset){return insertAndId("INSERT INTO lab_equipment(room_id,asset_no,name,equipment_type,status,created_at,updated_at,deleted) VALUES (?,?,?,'仪器','available',NOW(),NOW(),0)",room,asset,"Phase 7 设备");}
    private long insertCourse(String code,long owner){return insertAndId("INSERT INTO course(course_code,name,teacher_id,semester,status,created_at,updated_at,created_by,updated_by,deleted) VALUES (?,'Phase 7 课程',?,'Phase 7','active',NOW(),NOW(),?,?,0)",code,owner,owner,owner);}
    private long insertClass(String code){return insertAndId("INSERT INTO teaching_class(class_code,class_name,status,deleted) VALUES (?,?,'enabled',0)",code,"Phase 7 班级");}
    private long insertTask(long course,long creator){return insertAndId("INSERT INTO experiment_task(task_no,course_id,title,content,deadline,status,version,created_at,updated_at,created_by,updated_by,deleted) VALUES (?,?,?,'过程任务',DATE_ADD(NOW(),INTERVAL 7 DAY),'published',0,NOW(),NOW(),?,?,0)","P7-T-"+System.nanoTime(),course,"Phase 7 实验",creator,creator);}
    private long insertReservation(long task,long teacher,long room){return insertAndId("INSERT INTO experiment_reservation(reservation_no,task_id,teacher_id,room_id,start_time,end_time,student_count,status,apply_reason,version,created_at,updated_at,created_by,updated_by,deleted) VALUES (?,?,?, ?,DATE_SUB(NOW(),INTERVAL 1 HOUR),DATE_ADD(NOW(),INTERVAL 1 HOUR),20,'approved','过程测试',0,NOW(),NOW(),?,?,0)","P7-RSV-"+System.nanoTime(),task,teacher,room,teacher,teacher);}
    private long insertAndId(String sql,Object... args){var holder=new org.springframework.jdbc.support.GeneratedKeyHolder();jdbc.update(connection->{var statement=connection.prepareStatement(sql,java.sql.Statement.RETURN_GENERATED_KEYS);for(int i=0;i<args.length;i++)statement.setObject(i+1,args[i]);return statement;},holder);return holder.getKey().longValue();}
}
