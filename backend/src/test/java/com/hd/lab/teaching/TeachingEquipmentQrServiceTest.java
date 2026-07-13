package com.hd.lab.teaching;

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

import static org.hamcrest.Matchers.hasItems;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties="app.monitor.scheduling-enabled=false")
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DirtiesContext(classMode= DirtiesContext.ClassMode.AFTER_CLASS)
class TeachingEquipmentQrServiceTest {
    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired DataSource dataSource;
    @Autowired ObjectMapper objectMapper;

    private String suffix,qrToken;
    private long teacherId,studentId,otherStudentId,managerId,adminId;
    private long taskId,classId,roomId,otherRoomId,reservationId,roomReservationId;
    private long equipmentId,unallocatedEquipmentId,otherRoomEquipmentId,maintenanceEquipmentId;
    private long processId,otherProcessId;

    @BeforeAll
    void installSchema() throws Exception {
        try(Connection connection=dataSource.getConnection()) {
            ScriptUtils.executeSqlScript(connection,new FileSystemResource("../database/migration/2026-07-13-teaching-phase1.sql"));
            ScriptUtils.executeSqlScript(connection,new FileSystemResource("../database/migration/2026-07-13-teaching-phase3-task.sql"));
            ScriptUtils.executeSqlScript(connection,new FileSystemResource("../database/migration/2026-07-13-teaching-phase6-reservation.sql"));
            ScriptUtils.executeSqlScript(connection,new FileSystemResource("../database/migration/2026-07-13-teaching-phase7-process.sql"));
            ScriptUtils.executeSqlScript(connection,new FileSystemResource("../database/migration/2026-07-13-teaching-phase7-5-convergence.sql"));
            ScriptUtils.executeSqlScript(connection,new FileSystemResource("../database/migration/2026-07-13-teaching-phase8a-qr.sql"));
        }
    }

    @BeforeEach
    void fixture() {
        suffix=Long.toString(System.nanoTime());
        qrToken="qr-p8a-"+suffix;
        teacherId=insertUser("p8a_teacher_"+suffix,"teacher");
        studentId=insertUser("p8a_student_"+suffix,"student");
        otherStudentId=insertUser("p8a_student_other_"+suffix,"student");
        managerId=insertUser("p8a_manager_"+suffix,"manager");
        adminId=insertUser("p8a_admin_"+suffix,"admin");
        roomId=insertRoom("P8A-R-"+suffix,managerId);
        otherRoomId=insertRoom("P8A-R-OTHER-"+suffix,managerId);
        equipmentId=insertEquipment(roomId,"P8A-E-"+suffix,qrToken,"available");
        unallocatedEquipmentId=insertEquipment(roomId,"P8A-E-UNALLOC-"+suffix,"qr-unalloc-"+suffix,"available");
        otherRoomEquipmentId=insertEquipment(otherRoomId,"P8A-E-ROOM-"+suffix,"qr-room-"+suffix,"available");
        maintenanceEquipmentId=insertEquipment(roomId,"P8A-E-MAINT-"+suffix,"qr-maint-"+suffix,"maintenance");
        long courseId=insertCourse("P8A-C-"+suffix,teacherId);
        classId=insertClass("P8A-CLASS-"+suffix);
        jdbc.update("INSERT INTO course_class(course_id,class_id,status,deleted) VALUES (?,?,'active',0)",courseId,classId);
        jdbc.update("INSERT INTO student_class(class_id,student_id,status,deleted) VALUES (?,?,'active',0),(?,?,'active',0)",classId,studentId,classId,otherStudentId);
        taskId=insertTask(courseId,teacherId);
        LocalDateTime start=LocalDateTime.now().minusHours(1).withNano(0),end=LocalDateTime.now().plusHours(1).withNano(0);
        roomReservationId=insertRoomReservation(start,end);
        reservationId=insertTeachingReservation(start,end);
        jdbc.update("INSERT INTO reservation_equipment(reservation_id,equipment_id,quantity,created_at,updated_at,created_by,updated_by,deleted) VALUES (?,?,1,NOW(),NOW(),?,?,0)",reservationId,equipmentId,teacherId,teacherId);
        processId=insertProcess(studentId,"P8A-P-"+suffix);
        otherProcessId=insertProcess(otherStudentId,"P8A-P-OTHER-"+suffix);
    }

    @AfterEach
    void cleanup() {
        jdbc.update("DELETE l FROM experiment_process_log l JOIN experiment_process p ON p.id=l.process_id WHERE p.process_no LIKE ?","P8A-P-%"+suffix);
        jdbc.update("DELETE pe FROM experiment_process_equipment pe JOIN experiment_process p ON p.id=pe.process_id WHERE p.process_no LIKE ?","P8A-P-%"+suffix);
        jdbc.update("DELETE FROM experiment_process WHERE process_no LIKE ?","P8A-P-%"+suffix);
        jdbc.update("DELETE FROM reservation_equipment WHERE reservation_id=?",reservationId);
        jdbc.update("DELETE FROM experiment_reservation WHERE id=?",reservationId);
        jdbc.update("DELETE FROM room_reservation WHERE id=?",roomReservationId);
        jdbc.update("DELETE FROM experiment_task WHERE id=?",taskId);
        jdbc.update("DELETE cc FROM course_class cc JOIN course c ON c.id=cc.course_id WHERE c.course_code=?","P8A-C-"+suffix);
        jdbc.update("DELETE sc FROM student_class sc JOIN teaching_class tc ON tc.id=sc.class_id WHERE tc.class_code=?","P8A-CLASS-"+suffix);
        jdbc.update("DELETE FROM teaching_class WHERE id=?",classId);
        jdbc.update("DELETE FROM course WHERE course_code=?","P8A-C-"+suffix);
        jdbc.update("DELETE FROM lab_equipment WHERE asset_no LIKE ?","P8A-E-%"+suffix);
        jdbc.update("DELETE FROM lab_room WHERE room_code LIKE ?","P8A-R-%"+suffix);
        jdbc.update("DELETE FROM sys_user WHERE username LIKE ?","p8a_%_"+suffix);
    }

    @Test
    void validQrTokenResolvesEquipment() throws Exception {
        mockMvc.perform(get("/api/teaching/process/{id}/equipment/scan-context",processId).param("qrToken",qrToken).with(student(studentId)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.equipmentId").value(equipmentId))
            .andExpect(jsonPath("$.data.assetNo").value("P8A-E-"+suffix)).andExpect(jsonPath("$.data.allowed").value(true));
    }

    @Test
    void invalidQrTokenIsRejectedAndLoggedWithoutToken() throws Exception {
        String invalid="invalid-secret-"+suffix;
        mockMvc.perform(get("/api/teaching/process/{id}/equipment/scan-context",processId).param("qrToken",invalid).with(student(studentId)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(40000));
        List<Map<String,Object>> logs=jdbc.queryForList("SELECT action_type,content FROM experiment_process_log WHERE process_id=?",processId);
        org.junit.jupiter.api.Assertions.assertTrue(logs.stream().anyMatch(v->"QR_EQUIPMENT_DENIED".equals(v.get("action_type"))));
        org.junit.jupiter.api.Assertions.assertTrue(logs.stream().noneMatch(v->String.valueOf(v.get("content")).contains(invalid)));
    }

    @Test
    void deletedOrUnavailableEquipmentIsRejected() throws Exception {
        jdbc.update("UPDATE lab_equipment SET deleted=1 WHERE id=?",equipmentId);
        mockMvc.perform(post("/api/teaching/process/{id}/equipment/scan/start",processId).with(student(studentId)).contentType(MediaType.APPLICATION_JSON).content(qrBody(qrToken)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(40000));
        mockMvc.perform(post("/api/teaching/process/{id}/equipment/scan/start",processId).with(student(studentId)).contentType(MediaType.APPLICATION_JSON).content(qrBody("qr-maint-"+suffix)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(40000));
    }

    @Test
    void studentCannotOperateAnotherStudentsProcess() throws Exception {
        mockMvc.perform(post("/api/teaching/process/{id}/equipment/scan/start",processId).with(student(otherStudentId)).contentType(MediaType.APPLICATION_JSON).content(qrBody(qrToken)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(40300));
    }

    @Test
    void nonRunningProcessIsRejected() throws Exception {
        jdbc.update("UPDATE experiment_process SET status='completed' WHERE id=?",processId);
        mockMvc.perform(post("/api/teaching/process/{id}/equipment/scan/start",processId).with(student(studentId)).contentType(MediaType.APPLICATION_JSON).content(qrBody(qrToken)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(40000));
    }

    @Test
    void equipmentFromAnotherRoomIsRejected() throws Exception {
        mockMvc.perform(post("/api/teaching/process/{id}/equipment/scan/start",processId).with(student(studentId)).contentType(MediaType.APPLICATION_JSON).content(qrBody("qr-room-"+suffix)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(40000));
    }

    @Test
    void equipmentOutsideReservationAllocationIsRejected() throws Exception {
        mockMvc.perform(post("/api/teaching/process/{id}/equipment/scan/start",processId).with(student(studentId)).contentType(MediaType.APPLICATION_JSON).content(qrBody("qr-unalloc-"+suffix)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(40000));
    }

    @Test
    void qrScanStartsEquipmentUsage() throws Exception {
        mockMvc.perform(post("/api/teaching/process/{id}/equipment/scan/start",processId).with(student(studentId)).contentType(MediaType.APPLICATION_JSON).content(qrBody(qrToken)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.activeUsageId").isNumber())
            .andExpect(jsonPath("$.data.usageStatus").value("in_use"));
        org.junit.jupiter.api.Assertions.assertEquals("qr",jdbc.queryForObject("SELECT usage_source FROM experiment_process_equipment WHERE process_id=? AND equipment_id=?",String.class,processId,equipmentId));
    }

    @Test
    void repeatedQrStartIsIdempotent() throws Exception {
        long first=scanStart(processId,studentId);
        long second=scanStart(processId,studentId);
        org.junit.jupiter.api.Assertions.assertEquals(first,second);
        org.junit.jupiter.api.Assertions.assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM experiment_process_equipment WHERE process_id=? AND equipment_id=?",Integer.class,processId,equipmentId));
    }

    @Test
    void qrScanEndsEquipmentUsage() throws Exception {
        scanStart(processId,studentId);
        mockMvc.perform(post("/api/teaching/process/{id}/equipment/scan/end",processId).with(student(studentId)).contentType(MediaType.APPLICATION_JSON).content(qrBody(qrToken)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.usageStatus").value("completed"));
        org.junit.jupiter.api.Assertions.assertNotNull(jdbc.queryForObject("SELECT actual_return_at FROM experiment_process_equipment WHERE process_id=? AND equipment_id=?",LocalDateTime.class,processId,equipmentId));
    }

    @Test
    void repeatedQrEndIsIdempotentWithoutChangingEndTime() throws Exception {
        scanStart(processId,studentId); scanEnd(processId,studentId);
        LocalDateTime first=jdbc.queryForObject("SELECT actual_return_at FROM experiment_process_equipment WHERE process_id=? AND equipment_id=?",LocalDateTime.class,processId,equipmentId);
        scanEnd(processId,studentId);
        LocalDateTime second=jdbc.queryForObject("SELECT actual_return_at FROM experiment_process_equipment WHERE process_id=? AND equipment_id=?",LocalDateTime.class,processId,equipmentId);
        org.junit.jupiter.api.Assertions.assertEquals(first,second);
    }

    @Test
    void concurrentStudentsCannotOccupySameEquipment() throws Exception {
        var pool=Executors.newFixedThreadPool(2);var ready=new CountDownLatch(2);var fire=new CountDownLatch(1);
        try {
            var first=pool.submit(()->concurrentStart(processId,studentId,ready,fire));
            var second=pool.submit(()->concurrentStart(otherProcessId,otherStudentId,ready,fire));
            ready.await();fire.countDown();int firstCode=first.get(),secondCode=second.get();
            org.junit.jupiter.api.Assertions.assertEquals(1,(firstCode==0?1:0)+(secondCode==0?1:0));
            org.junit.jupiter.api.Assertions.assertEquals(1,(firstCode==40000?1:0)+(secondCode==40000?1:0));
            org.junit.jupiter.api.Assertions.assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM experiment_process_equipment WHERE equipment_id=? AND status='in_use' AND deleted=0",Integer.class,equipmentId));
        } finally {pool.shutdownNow();}
    }

    @Test
    void qrStartAndEndWriteProcessLogs() throws Exception {
        scanStart(processId,studentId);scanEnd(processId,studentId);
        mockMvc.perform(get("/api/teaching/process/{id}",processId).with(student(studentId)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.logs[*].actionType",hasItems("QR_EQUIPMENT_START","QR_EQUIPMENT_END")));
    }

    @Test
    void qrLogsNeverContainFullToken() throws Exception {
        scanStart(processId,studentId);scanEnd(processId,studentId);
        List<String> contents=jdbc.queryForList("SELECT content FROM experiment_process_log WHERE process_id=?",String.class,processId);
        org.junit.jupiter.api.Assertions.assertTrue(contents.stream().noneMatch(value->value!=null&&value.contains(qrToken)));
    }

    @Test
    void existingManualStartAndEndUseSameRules() throws Exception {
        mockMvc.perform(post("/api/teaching/process/{id}/equipment/start",processId).with(student(studentId)).contentType(MediaType.APPLICATION_JSON).content(manualBody()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.equipments[0].status").value("in_use"));
        mockMvc.perform(post("/api/teaching/process/{id}/equipment/end",processId).with(student(studentId)).contentType(MediaType.APPLICATION_JSON).content(manualBody()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.equipments[0].status").value("completed"));
        org.junit.jupiter.api.Assertions.assertEquals("manual",jdbc.queryForObject("SELECT usage_source FROM experiment_process_equipment WHERE process_id=? AND equipment_id=?",String.class,processId,equipmentId));
    }

    private long scanStart(long process,long student) throws Exception {String response=mockMvc.perform(post("/api/teaching/process/{id}/equipment/scan/start",process).with(student(student)).contentType(MediaType.APPLICATION_JSON).content(qrBody(qrToken))).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0)).andReturn().getResponse().getContentAsString();return objectMapper.readTree(response).path("data").path("activeUsageId").asLong();}
    private void scanEnd(long process,long student) throws Exception {mockMvc.perform(post("/api/teaching/process/{id}/equipment/scan/end",process).with(student(student)).contentType(MediaType.APPLICATION_JSON).content(qrBody(qrToken))).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));}
    private int concurrentStart(long process,long student,CountDownLatch ready,CountDownLatch fire) throws Exception {ready.countDown();fire.await();String response=mockMvc.perform(post("/api/teaching/process/{id}/equipment/scan/start",process).with(student(student)).contentType(MediaType.APPLICATION_JSON).content(qrBody(qrToken))).andReturn().getResponse().getContentAsString();return objectMapper.readTree(response).path("code").asInt();}
    private String qrBody(String token) throws Exception{return objectMapper.writeValueAsString(Map.of("qrToken",token));}
    private String manualBody() throws Exception{return objectMapper.writeValueAsString(Map.of("equipmentId",equipmentId,"quantity",1,"remark","手动登记"));}
    private org.springframework.test.web.servlet.request.RequestPostProcessor student(long id){return user(id,"student","ROLE_STUDENT",List.of("teaching:process:view","teaching:process:start"));}
    private org.springframework.test.web.servlet.request.RequestPostProcessor user(long id,String type,String role,List<String> permissions){SysUser value=new SysUser();value.setId(id);value.setUsername(type+"-"+id);value.setPassword("unused");value.setRealName(type);value.setUserType(type);value.setStatus("enabled");LoginUser principal=new LoginUser(value,List.of(role),permissions);return authentication(new UsernamePasswordAuthenticationToken(principal,null,principal.getAuthorities()));}
    private long insertUser(String username,String type){return insertAndId("INSERT INTO sys_user(username,password,real_name,user_type,status,created_at,updated_at,deleted) VALUES (?,'unused',?,?,'enabled',NOW(),NOW(),0)",username,username,type);}
    private long insertRoom(String code,long manager){return insertAndId("INSERT INTO lab_room(room_code,name,location,capacity,risk_level,manager_id,open_status,created_at,updated_at,deleted) VALUES (?,?,'实验楼',50,'normal',?,'open',NOW(),NOW(),0)",code,"Phase 8A 实验室",manager);}
    private long insertEquipment(long room,String asset,String token,String status){return insertAndId("INSERT INTO lab_equipment(room_id,asset_no,name,equipment_type,status,qr_token,created_at,updated_at,deleted) VALUES (?,?,?,'仪器',?,?,NOW(),NOW(),0)",room,asset,"Phase 8A 设备",status,token);}
    private long insertCourse(String code,long owner){return insertAndId("INSERT INTO course(course_code,name,teacher_id,semester,status,created_at,updated_at,created_by,updated_by,deleted) VALUES (?,'Phase 8A 课程',?,'Phase 8A','active',NOW(),NOW(),?,?,0)",code,owner,owner,owner);}
    private long insertClass(String code){return insertAndId("INSERT INTO teaching_class(class_code,class_name,status,deleted) VALUES (?,?,'enabled',0)",code,"Phase 8A 班级");}
    private long insertTask(long course,long creator){return insertAndId("INSERT INTO experiment_task(task_no,course_id,title,content,deadline,status,version,created_at,updated_at,created_by,updated_by,deleted) VALUES (?,?,?,'二维码任务',DATE_ADD(NOW(),INTERVAL 7 DAY),'in_progress',0,NOW(),NOW(),?,?,0)","P8A-T-"+suffix,course,"Phase 8A 实验",creator,creator);}
    private long insertRoomReservation(LocalDateTime start,LocalDateTime end){return insertAndId("INSERT INTO room_reservation(reservation_no,room_id,applicant_id,purpose,start_time,end_time,participant_count,status,created_at,updated_at,created_by,updated_by,deleted) VALUES (?,?,?,'二维码实验',?,?,20,'approved',NOW(),NOW(),?,?,0)","P8A-RR-"+suffix,roomId,teacherId,start,end,teacherId,teacherId);}
    private long insertTeachingReservation(LocalDateTime start,LocalDateTime end){return insertAndId("INSERT INTO experiment_reservation(reservation_no,task_id,teacher_id,class_id,room_id,room_reservation_id,start_time,end_time,student_count,status,apply_reason,version,created_at,updated_at,created_by,updated_by,deleted) VALUES (?,?,?,?,?,?,?,?,20,'in_use','二维码实验',0,NOW(),NOW(),?,?,0)","P8A-TR-"+suffix,taskId,teacherId,classId,roomId,roomReservationId,start,end,teacherId,teacherId);}
    private long insertProcess(long student,String no){return insertAndId("INSERT INTO experiment_process(process_no,task_id,class_id,student_id,room_id,reservation_id,start_time,end_time,actual_start_time,status,version,created_at,updated_at,created_by,updated_by,deleted) VALUES (?,?,?,?,?,?,DATE_SUB(NOW(),INTERVAL 1 HOUR),DATE_ADD(NOW(),INTERVAL 1 HOUR),NOW(),'running',0,NOW(),NOW(),?,?,0)",no,taskId,classId,student,roomId,reservationId,student,student);}
    private long insertAndId(String sql,Object... args){var holder=new org.springframework.jdbc.support.GeneratedKeyHolder();jdbc.update(connection->{var statement=connection.prepareStatement(sql,java.sql.Statement.RETURN_GENERATED_KEYS);for(int i=0;i<args.length;i++)statement.setObject(i+1,args[i]);return statement;},holder);return holder.getKey().longValue();}
}
