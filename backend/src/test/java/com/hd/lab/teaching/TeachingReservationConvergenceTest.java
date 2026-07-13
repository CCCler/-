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
class TeachingReservationConvergenceTest {
    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired DataSource dataSource;
    @Autowired ObjectMapper objectMapper;

    private long teacherId,studentId,otherStudentId,managerId,adminId;
    private long taskId,classId,roomId,equipmentId;
    private LocalDateTime startTime,endTime;

    @BeforeAll
    void installSchema() throws Exception {
        try(Connection connection=dataSource.getConnection()) {
            ScriptUtils.executeSqlScript(connection,new FileSystemResource("../database/migration/2026-07-13-teaching-phase1.sql"));
            ScriptUtils.executeSqlScript(connection,new FileSystemResource("../database/migration/2026-07-13-teaching-phase3-task.sql"));
            ScriptUtils.executeSqlScript(connection,new FileSystemResource("../database/migration/2026-07-13-teaching-phase6-reservation.sql"));
            ScriptUtils.executeSqlScript(connection,new FileSystemResource("../database/migration/2026-07-13-teaching-phase7-process.sql"));
            ScriptUtils.executeSqlScript(connection,new FileSystemResource("../database/migration/2026-07-13-teaching-phase7-5-convergence.sql"));
        }
    }

    @BeforeEach
    void fixture() {
        String suffix=Long.toString(System.nanoTime());
        teacherId=insertUser("p75_teacher_"+suffix,"teacher");
        studentId=insertUser("p75_student_"+suffix,"student");
        otherStudentId=insertUser("p75_student_other_"+suffix,"student");
        managerId=insertUser("p75_manager_"+suffix,"manager");
        adminId=insertUser("p75_admin_"+suffix,"admin");
        roomId=insertRoom("P75-R-"+suffix,managerId);
        equipmentId=insertEquipment(roomId,"P75-E-"+suffix);
        long courseId=insertCourse("P75-C-"+suffix,teacherId);
        classId=insertClass("P75-CLASS-"+suffix);
        jdbc.update("INSERT INTO course_class(course_id,class_id,status,deleted) VALUES (?,?,'active',0)",courseId,classId);
        jdbc.update("INSERT INTO student_class(class_id,student_id,status,deleted) VALUES (?,?,'active',0),(?,?,'active',0)",classId,studentId,classId,otherStudentId);
        taskId=insertTask(courseId,teacherId);
        startTime=LocalDateTime.now().plusDays(3).withNano(0);
        endTime=startTime.plusHours(2);
    }

    @Test
    void ordinaryReservationConflictsWithApprovedTeachingReservation() throws Exception {
        long teachingId=createTeachingReservation();
        approveTeaching(teachingId);
        mockMvc.perform(post("/api/reservations").with(student(studentId))
                .contentType(MediaType.APPLICATION_JSON).content(roomReservationBody(startTime.plusMinutes(30),endTime)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(40000));
    }

    @Test
    void teachingApprovalConflictsWithOrdinaryRoomReservation() throws Exception {
        insertRoomReservation("P75-ORD-"+System.nanoTime(),studentId,startTime.plusMinutes(30),endTime,"approved");
        long teachingId=createTeachingReservation();
        mockMvc.perform(post("/api/teaching/reservations/{id}/approve",teachingId).with(admin())
                .contentType(MediaType.APPLICATION_JSON).content(commentBody("同意")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(40000));
    }

    @Test
    void teachingApprovalCreatesAndLinksApprovedRoomReservation() throws Exception {
        long teachingId=createTeachingReservation();
        approveTeaching(teachingId);
        Map<String,Object> link=jdbc.queryForMap("SELECT r.room_reservation_id roomReservationId,rr.status roomStatus FROM experiment_reservation r JOIN room_reservation rr ON rr.id=r.room_reservation_id WHERE r.id=?",teachingId);
        org.junit.jupiter.api.Assertions.assertNotNull(link.get("roomReservationId"));
        org.junit.jupiter.api.Assertions.assertEquals("approved",link.get("roomStatus"));
    }

    @Test
    void cancellingApprovedTeachingReservationCancelsUnusedRoomReservation() throws Exception {
        long teachingId=createTeachingReservation();
        approveTeaching(teachingId);
        mockMvc.perform(post("/api/teaching/reservations/{id}/cancel",teachingId).with(teacher())
                .contentType(MediaType.APPLICATION_JSON).content(commentBody("课程调整")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("cancelled"));
        String roomStatus=jdbc.queryForObject("SELECT rr.status FROM experiment_reservation r JOIN room_reservation rr ON rr.id=r.room_reservation_id WHERE r.id=?",String.class,teachingId);
        org.junit.jupiter.api.Assertions.assertEquals("cancelled",roomStatus);
    }

    @Test
    void runningStudentProcessPreventsReservationCancellation() throws Exception {
        long teachingId=insertCurrentConvergedReservation("approved","approved");
        startProcess(studentId,teachingId);
        mockMvc.perform(post("/api/teaching/reservations/{id}/cancel",teachingId).with(teacher())
                .contentType(MediaType.APPLICATION_JSON).content(commentBody("错误取消")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(40000));
    }

    @Test
    void studentCannotStartWhenLinkedRoomReservationIsNotApproved() throws Exception {
        long teachingId=insertCurrentConvergedReservation("approved","pending");
        mockMvc.perform(post("/api/teaching/process/start").with(student(studentId))
                .contentType(MediaType.APPLICATION_JSON).content(processBody(teachingId)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(40000));
    }

    @Test
    void experimentProcessRemainsStudentScoped() throws Exception {
        long teachingId=insertCurrentConvergedReservation("approved","approved");
        long processId=startProcess(studentId,teachingId);
        mockMvc.perform(get("/api/teaching/process/{id}",processId).with(student(studentId)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.studentId").value(studentId))
            .andExpect(jsonPath("$.data.classId").value(classId));
    }

    @Test
    void teacherTaskQueryReturnsMultipleStudentProcesses() throws Exception {
        long teachingId=insertCurrentConvergedReservation("approved","approved");
        startProcess(studentId,teachingId);
        startProcess(otherStudentId,teachingId);
        mockMvc.perform(get("/api/teaching/process/tasks/{taskId}",taskId).with(teacherProcessViewer()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(2))
            .andExpect(jsonPath("$.data.records[0].studentId").exists())
            .andExpect(jsonPath("$.data.records[1].studentId").exists());
    }

    private long createTeachingReservation() throws Exception {
        String response=mockMvc.perform(post("/api/teaching/reservations").with(teacher())
                .contentType(MediaType.APPLICATION_JSON).content(teachingReservationBody()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0)).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("id").asLong();
    }
    private void approveTeaching(long id) throws Exception {mockMvc.perform(post("/api/teaching/reservations/{id}/approve",id).with(admin()).contentType(MediaType.APPLICATION_JSON).content(commentBody("同意"))).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));}
    private long startProcess(long student,long reservation) throws Exception {String response=mockMvc.perform(post("/api/teaching/process/start").with(student(student)).contentType(MediaType.APPLICATION_JSON).content(processBody(reservation))).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0)).andReturn().getResponse().getContentAsString();return objectMapper.readTree(response).path("data").path("id").asLong();}
    private long insertCurrentConvergedReservation(String teachingStatus,String roomStatus){LocalDateTime start=LocalDateTime.now().minusHours(1).withNano(0),end=LocalDateTime.now().plusHours(1).withNano(0);long rr=insertRoomReservation("P75-RR-"+System.nanoTime(),teacherId,start,end,roomStatus);return insertAndId("INSERT INTO experiment_reservation(reservation_no,task_id,teacher_id,class_id,room_id,room_reservation_id,start_time,end_time,student_count,status,apply_reason,version,created_at,updated_at,created_by,updated_by,deleted) VALUES (?,?,?,?,?,?,?,?,20,?,'过程测试',0,NOW(),NOW(),?,?,0)","P75-TR-"+System.nanoTime(),taskId,teacherId,classId,roomId,rr,start,end,teachingStatus,teacherId,teacherId);}
    private long insertRoomReservation(String no,long applicant,LocalDateTime start,LocalDateTime end,String status){return insertAndId("INSERT INTO room_reservation(reservation_no,room_id,applicant_id,purpose,start_time,end_time,participant_count,status,created_at,updated_at,created_by,updated_by,deleted) VALUES (?,?,?,'预约收敛测试',?,?,20,?,NOW(),NOW(),?,?,0)",no,roomId,applicant,start,end,status,applicant,applicant);}
    private String teachingReservationBody() throws Exception{return objectMapper.writeValueAsString(Map.of("taskId",taskId,"classId",classId,"roomId",roomId,"startTime",startTime.toString(),"endTime",endTime.toString(),"studentCount",20,"applyReason","实验排课","equipments",List.of(Map.of("equipmentId",equipmentId,"quantity",1))));}
    private String roomReservationBody(LocalDateTime start,LocalDateTime end) throws Exception{return objectMapper.writeValueAsString(Map.of("roomId",roomId,"purpose","普通预约","startTime",start.toString(),"endTime",end.toString(),"participantCount",10));}
    private String processBody(long reservation) throws Exception{return objectMapper.writeValueAsString(Map.of("taskId",taskId,"reservationId",reservation,"remark","开始实验"));}
    private String commentBody(String comment) throws Exception{return objectMapper.writeValueAsString(Map.of("comment",comment));}
    private org.springframework.test.web.servlet.request.RequestPostProcessor teacher(){return user(teacherId,"teacher","ROLE_TEACHER",List.of("teaching:reservation:view","teaching:reservation:create"));}
    private org.springframework.test.web.servlet.request.RequestPostProcessor teacherProcessViewer(){return user(teacherId,"teacher","ROLE_TEACHER",List.of("teaching:process:view","teaching:process:manage"));}
    private org.springframework.test.web.servlet.request.RequestPostProcessor admin(){return user(adminId,"admin","ROLE_ADMIN",List.of("teaching:reservation:view","teaching:reservation:approve"));}
    private org.springframework.test.web.servlet.request.RequestPostProcessor student(long id){return user(id,"student","ROLE_STUDENT",List.of("teaching:process:view","teaching:process:start"));}
    private org.springframework.test.web.servlet.request.RequestPostProcessor user(long id,String type,String role,List<String> permissions){SysUser value=new SysUser();value.setId(id);value.setUsername(type+"-"+id);value.setPassword("unused");value.setRealName(type);value.setUserType(type);value.setStatus("enabled");LoginUser principal=new LoginUser(value,List.of(role),permissions);return authentication(new UsernamePasswordAuthenticationToken(principal,null,principal.getAuthorities()));}
    private long insertUser(String username,String type){return insertAndId("INSERT INTO sys_user(username,password,real_name,user_type,status,created_at,updated_at,deleted) VALUES (?,'unused',?,?,'enabled',NOW(),NOW(),0)",username,username,type);}
    private long insertRoom(String code,long manager){return insertAndId("INSERT INTO lab_room(room_code,name,location,capacity,risk_level,manager_id,open_status,created_at,updated_at,deleted) VALUES (?,?,'实验楼',50,'normal',?,'open',NOW(),NOW(),0)",code,"Phase 7.5 实验室",manager);}
    private long insertEquipment(long room,String asset){return insertAndId("INSERT INTO lab_equipment(room_id,asset_no,name,equipment_type,status,created_at,updated_at,deleted) VALUES (?,?,?,'仪器','available',NOW(),NOW(),0)",room,asset,"Phase 7.5 设备");}
    private long insertCourse(String code,long owner){return insertAndId("INSERT INTO course(course_code,name,teacher_id,semester,status,created_at,updated_at,created_by,updated_by,deleted) VALUES (?,'Phase 7.5 课程',?,'Phase 7.5','active',NOW(),NOW(),?,?,0)",code,owner,owner,owner);}
    private long insertClass(String code){return insertAndId("INSERT INTO teaching_class(class_code,class_name,status,deleted) VALUES (?,?,'enabled',0)",code,"Phase 7.5 班级");}
    private long insertTask(long course,long creator){return insertAndId("INSERT INTO experiment_task(task_no,course_id,title,content,deadline,status,version,created_at,updated_at,created_by,updated_by,deleted) VALUES (?,?,?,'预约收敛任务',DATE_ADD(NOW(),INTERVAL 10 DAY),'published',0,NOW(),NOW(),?,?,0)","P75-T-"+System.nanoTime(),course,"Phase 7.5 实验",creator,creator);}
    private long insertAndId(String sql,Object... args){var holder=new org.springframework.jdbc.support.GeneratedKeyHolder();jdbc.update(connection->{var statement=connection.prepareStatement(sql,java.sql.Statement.RETURN_GENERATED_KEYS);for(int i=0;i<args.length;i++)statement.setObject(i+1,args[i]);return statement;},holder);return holder.getKey().longValue();}
}
