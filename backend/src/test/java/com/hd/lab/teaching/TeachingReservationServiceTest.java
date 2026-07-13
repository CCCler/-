package com.hd.lab.teaching;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hd.lab.security.LoginUser;
import com.hd.lab.system.entity.SysUser;
import org.junit.jupiter.api.AfterEach;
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

import javax.sql.DataSource;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties="app.monitor.scheduling-enabled=false")
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DirtiesContext(classMode= DirtiesContext.ClassMode.AFTER_CLASS)
class TeachingReservationServiceTest {

    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired DataSource dataSource;
    @Autowired ObjectMapper objectMapper;

    private String suffix;
    private long teacherId,otherTeacherId,studentId,labManagerId,adminId;
    private long taskId,otherTaskId,roomId,otherRoomId,equipmentId;
    private LocalDateTime startTime,endTime;

    @BeforeAll
    void installSchema() throws Exception {
        try(Connection connection=dataSource.getConnection()) {
            ScriptUtils.executeSqlScript(connection,new FileSystemResource("../database/migration/2026-07-13-teaching-phase1.sql"));
            ScriptUtils.executeSqlScript(connection,new FileSystemResource("../database/migration/2026-07-13-teaching-phase3-task.sql"));
            ScriptUtils.executeSqlScript(connection,new FileSystemResource("../database/migration/2026-07-13-teaching-phase6-reservation.sql"));
        }
    }

    @BeforeEach
    void fixture() {
        suffix=Long.toString(System.nanoTime());
        teacherId=insertUser("p6_teacher_"+suffix,"teacher");
        otherTeacherId=insertUser("p6_other_teacher_"+suffix,"teacher");
        studentId=insertUser("p6_student_"+suffix,"student");
        labManagerId=insertUser("p6_manager_"+suffix,"manager");
        adminId=insertUser("p6_admin_"+suffix,"admin");
        roomId=insertRoom("P6-R-A-"+suffix,labManagerId);
        otherRoomId=insertRoom("P6-R-B-"+suffix,labManagerId);
        equipmentId=insertEquipment(roomId,"P6-E-A-"+suffix,"available");
        long courseId=insertCourse("P6-C-A-"+suffix,teacherId);
        long otherCourseId=insertCourse("P6-C-B-"+suffix,otherTeacherId);
        long classId=insertClass("P6-CLASS-A-"+suffix);
        long otherClassId=insertClass("P6-CLASS-B-"+suffix);
        jdbc.update("INSERT INTO course_class(course_id,class_id,status,deleted) VALUES (?,?,'active',0)",courseId,classId);
        jdbc.update("INSERT INTO course_class(course_id,class_id,status,deleted) VALUES (?,?,'active',0)",otherCourseId,otherClassId);
        jdbc.update("INSERT INTO student_class(class_id,student_id,status,deleted) VALUES (?,?,'active',0)",classId,studentId);
        taskId=insertTask(courseId,teacherId);
        otherTaskId=insertTask(otherCourseId,otherTeacherId);
        startTime=LocalDateTime.now().plusDays(3).withNano(0);
        endTime=startTime.plusHours(2);
    }

    @AfterEach
    void cleanup() {
        jdbc.update("DELETE re FROM reservation_equipment re JOIN experiment_reservation r ON r.id=re.reservation_id JOIN experiment_task t ON t.id=r.task_id WHERE t.task_no LIKE ?","P6-T-"+suffix+"-%");
        jdbc.update("DELETE r FROM experiment_reservation r JOIN experiment_task t ON t.id=r.task_id WHERE t.task_no LIKE ?","P6-T-"+suffix+"-%");
        jdbc.update("DELETE FROM experiment_task WHERE task_no LIKE ?","P6-T-%"+suffix+"%");
        jdbc.update("DELETE cc FROM course_class cc JOIN course c ON c.id=cc.course_id WHERE c.course_code LIKE ?","P6-C-%"+suffix+"%");
        jdbc.update("DELETE sc FROM student_class sc JOIN teaching_class tc ON tc.id=sc.class_id WHERE tc.class_code LIKE ?","P6-CLASS-%"+suffix+"%");
        jdbc.update("DELETE FROM teaching_class WHERE class_code LIKE ?","P6-CLASS-%"+suffix+"%");
        jdbc.update("DELETE FROM course WHERE course_code LIKE ?","P6-C-%"+suffix+"%");
        jdbc.update("DELETE FROM lab_equipment WHERE asset_no LIKE ?","P6-E-%"+suffix+"%");
        jdbc.update("DELETE FROM lab_room WHERE room_code LIKE ?","P6-R-%"+suffix+"%");
        jdbc.update("DELETE FROM sys_user WHERE username LIKE ?","p6_%_"+suffix);
    }

    @Test
    void teacherCreatesPendingReservation() throws Exception {
        mockMvc.perform(post("/api/teaching/reservations").with(teacher(teacherId))
                .contentType(MediaType.APPLICATION_JSON).content(createBody(taskId,roomId,equipmentId,1,startTime,endTime)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("pending"))
            .andExpect(jsonPath("$.data.teacherId").value(teacherId));
    }

    @Test
    void roomTimeConflictIsRejected() throws Exception {
        long first=createReservation(taskId,roomId,equipmentId,1,startTime,endTime,teacherId);
        approve(first);
        mockMvc.perform(post("/api/teaching/reservations").with(teacher(otherTeacherId))
                .contentType(MediaType.APPLICATION_JSON).content(createBody(otherTaskId,roomId,null,0,startTime.plusMinutes(30),endTime)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(40000));
    }

    @Test
    void equipmentQuantityShortageIsRejected() throws Exception {
        mockMvc.perform(post("/api/teaching/reservations").with(teacher(teacherId))
                .contentType(MediaType.APPLICATION_JSON).content(createBody(taskId,roomId,equipmentId,2,startTime,endTime)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(40000));
    }

    @Test
    void unavailableEquipmentIsRejected() throws Exception {
        jdbc.update("UPDATE lab_equipment SET status='maintenance' WHERE id=?",equipmentId);
        mockMvc.perform(post("/api/teaching/reservations").with(teacher(teacherId))
                .contentType(MediaType.APPLICATION_JSON).content(createBody(taskId,roomId,equipmentId,1,startTime,endTime)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(40000));
    }

    @Test
    void administratorApprovesReservation() throws Exception {
        long id=createReservation(taskId,roomId,equipmentId,1,startTime,endTime,teacherId);
        mockMvc.perform(post("/api/teaching/reservations/{id}/approve",id).with(admin())
                .contentType(MediaType.APPLICATION_JSON).content(commentBody("同意")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("approved"));
    }

    @Test
    void teacherCannotApproveReservation() throws Exception {
        long id=createReservation(taskId,roomId,equipmentId,1,startTime,endTime,teacherId);
        mockMvc.perform(post("/api/teaching/reservations/{id}/approve",id).with(teacher(teacherId))
                .contentType(MediaType.APPLICATION_JSON).content(commentBody("越权审批")))
            .andExpect(status().isForbidden());
    }

    @Test
    void teacherCancelsOwnPendingReservation() throws Exception {
        long id=createReservation(taskId,roomId,equipmentId,1,startTime,endTime,teacherId);
        mockMvc.perform(post("/api/teaching/reservations/{id}/cancel",id).with(teacher(teacherId))
                .contentType(MediaType.APPLICATION_JSON).content(commentBody("课程调整")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("cancelled"));
    }

    @Test
    void approvedReservationCannotBeApprovedAgain() throws Exception {
        long id=createReservation(taskId,roomId,equipmentId,1,startTime,endTime,teacherId);
        approve(id);
        mockMvc.perform(post("/api/teaching/reservations/{id}/approve",id).with(admin())
                .contentType(MediaType.APPLICATION_JSON).content(commentBody("重复审批")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(40000));
    }

    @Test
    void concurrentApprovalCannotOccupyLastEquipmentTwice() throws Exception {
        long first=createReservation(taskId,roomId,equipmentId,1,startTime,endTime,teacherId);
        long second=createReservation(otherTaskId,otherRoomId,equipmentId,1,startTime,endTime,otherTeacherId);
        var pool=Executors.newFixedThreadPool(2);
        var ready=new CountDownLatch(2); var fire=new CountDownLatch(1);
        try {
            var one=pool.submit(()->approveConcurrently(first,ready,fire));
            var two=pool.submit(()->approveConcurrently(second,ready,fire));
            ready.await(); fire.countDown();
            int code1=one.get(); int code2=two.get();
            org.junit.jupiter.api.Assertions.assertEquals(1,(code1==0?1:0)+(code2==0?1:0));
            org.junit.jupiter.api.Assertions.assertEquals(1,(code1==40000?1:0)+(code2==40000?1:0));
            Integer approved=jdbc.queryForObject("SELECT COUNT(*) FROM experiment_reservation WHERE id IN (?,?) AND status='approved'",Integer.class,first,second);
            org.junit.jupiter.api.Assertions.assertEquals(1,approved);
        } finally { pool.shutdownNow(); }
    }

    private int approveConcurrently(long id,CountDownLatch ready,CountDownLatch fire) throws Exception {
        ready.countDown(); fire.await();
        String response=mockMvc.perform(post("/api/teaching/reservations/{id}/approve",id).with(admin())
                .contentType(MediaType.APPLICATION_JSON).content(commentBody("并发审批")))
            .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("code").asInt();
    }
    private long createReservation(long targetTask,long targetRoom,Long targetEquipment,int quantity,LocalDateTime start,LocalDateTime end,long owner) throws Exception {
        String response=mockMvc.perform(post("/api/teaching/reservations").with(teacher(owner))
                .contentType(MediaType.APPLICATION_JSON).content(createBody(targetTask,targetRoom,targetEquipment,quantity,start,end)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0)).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("id").asLong();
    }
    private void approve(long id) throws Exception {mockMvc.perform(post("/api/teaching/reservations/{id}/approve",id).with(admin()).contentType(MediaType.APPLICATION_JSON).content(commentBody("同意"))).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));}
    private String createBody(long targetTask,long targetRoom,Long targetEquipment,int quantity,LocalDateTime start,LocalDateTime end) throws Exception {
        List<Map<String,Object>> equipment=targetEquipment==null?List.of():List.of(Map.of("equipmentId",targetEquipment,"quantity",quantity));
        return objectMapper.writeValueAsString(Map.of("taskId",targetTask,"roomId",targetRoom,"startTime",start.toString(),"endTime",end.toString(),"studentCount",20,"applyReason","实验排课","equipments",equipment));
    }
    private String commentBody(String comment) throws Exception{return objectMapper.writeValueAsString(Map.of("comment",comment));}
    private org.springframework.test.web.servlet.request.RequestPostProcessor teacher(long id){return user(id,"teacher","ROLE_TEACHER",List.of("teaching:reservation:view","teaching:reservation:create"));}
    private org.springframework.test.web.servlet.request.RequestPostProcessor admin(){return user(adminId,"admin","ROLE_ADMIN",List.of("teaching:reservation:view","teaching:reservation:approve"));}
    private org.springframework.test.web.servlet.request.RequestPostProcessor user(long id,String type,String role,List<String> permissions){SysUser value=new SysUser();value.setId(id);value.setUsername(type+"-"+id);value.setPassword("unused");value.setRealName(type);value.setUserType(type);value.setStatus("enabled");LoginUser principal=new LoginUser(value,List.of(role),permissions);return authentication(new UsernamePasswordAuthenticationToken(principal,null,principal.getAuthorities()));}
    private long insertUser(String username,String type){return insertAndId("INSERT INTO sys_user(username,password,real_name,user_type,status,created_at,updated_at,deleted) VALUES (?,'unused',?,?,'enabled',NOW(),NOW(),0)",username,username,type);}
    private long insertRoom(String code,long manager){return insertAndId("INSERT INTO lab_room(room_code,name,location,capacity,risk_level,manager_id,open_status,created_at,updated_at,deleted) VALUES (?,?,'教学楼',50,'normal',?,'open',NOW(),NOW(),0)",code,"Phase 6 实验室",manager);}
    private long insertEquipment(long room,String asset,String status){return insertAndId("INSERT INTO lab_equipment(room_id,asset_no,name,equipment_type,status,created_at,updated_at,deleted) VALUES (?,?,?,'仪器',?,NOW(),NOW(),0)",room,asset,"Phase 6 设备",status);}
    private long insertCourse(String code,long owner){return insertAndId("INSERT INTO course(course_code,name,teacher_id,semester,status,created_at,updated_at,created_by,updated_by,deleted) VALUES (?,'Phase 6 课程',?,'Phase 6','active',NOW(),NOW(),?,?,0)",code,owner,owner,owner);}
    private long insertClass(String code){return insertAndId("INSERT INTO teaching_class(class_code,class_name,status,deleted) VALUES (?,?,'enabled',0)",code,"Phase 6 班级");}
    private long insertTask(long course,long creator){return insertAndId("INSERT INTO experiment_task(task_no,course_id,title,content,deadline,status,version,created_at,updated_at,created_by,updated_by,deleted) VALUES (?,?,?,'预约任务',DATE_ADD(NOW(),INTERVAL 10 DAY),'published',0,NOW(),NOW(),?,?,0)","P6-T-"+suffix+"-"+System.nanoTime(),course,"Phase 6 实验",creator,creator);}
    private long insertAndId(String sql,Object... args){var holder=new org.springframework.jdbc.support.GeneratedKeyHolder();jdbc.update(connection->{var statement=connection.prepareStatement(sql,java.sql.Statement.RETURN_GENERATED_KEYS);for(int i=0;i<args.length;i++)statement.setObject(i+1,args[i]);return statement;},holder);return holder.getKey().longValue();}
}
