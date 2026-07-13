package com.hd.lab.teaching;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hd.lab.security.LoginUser;
import com.hd.lab.system.entity.SysUser;
import org.junit.jupiter.api.*;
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
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties="app.monitor.scheduling-enabled=false")
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DirtiesContext(classMode=DirtiesContext.ClassMode.AFTER_CLASS)
class TeachingPanoramaEquipmentServiceTest {
    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired DataSource dataSource;
    @Autowired ObjectMapper objectMapper;

    private String suffix,qrToken;
    private long teacherId,studentId,otherStudentId,managerId;
    private long roomId,otherRoomId,equipmentId,unallocatedEquipmentId,otherRoomEquipmentId;
    private long taskId,classId,reservationId,roomReservationId,processId,otherProcessId,sceneId,otherSceneId;

    @BeforeAll
    void installSchema() throws Exception {
        try(Connection connection=dataSource.getConnection()) {
            for(String file:List.of("phase1","phase3-task","phase6-reservation","phase7-process","phase7-5-convergence","phase8a-qr")) {
                ScriptUtils.executeSqlScript(connection,new FileSystemResource("../database/migration/2026-07-13-teaching-"+file+".sql"));
            }
        }
    }

    @BeforeEach
    void fixture() {
        suffix=Long.toString(System.nanoTime());qrToken="qr-p8b-"+suffix;
        teacherId=insertUser("p8b_teacher_"+suffix,"teacher");
        studentId=insertUser("p8b_student_"+suffix,"student");
        otherStudentId=insertUser("p8b_other_"+suffix,"student");
        managerId=insertUser("p8b_manager_"+suffix,"manager");
        roomId=insertRoom("P8B-R-"+suffix,managerId);otherRoomId=insertRoom("P8B-OR-"+suffix,managerId);
        equipmentId=insertEquipment(roomId,"P8B-E-"+suffix,qrToken);
        unallocatedEquipmentId=insertEquipment(roomId,"P8B-U-"+suffix,"qr-u-"+suffix);
        otherRoomEquipmentId=insertEquipment(otherRoomId,"P8B-O-"+suffix,"qr-o-"+suffix);
        long courseId=insertCourse("P8B-C-"+suffix,teacherId);classId=insertClass("P8B-CL-"+suffix);
        jdbc.update("INSERT INTO course_class(course_id,class_id,status,deleted) VALUES (?,?,'active',0)",courseId,classId);
        jdbc.update("INSERT INTO student_class(class_id,student_id,status,deleted) VALUES (?,?,'active',0),(?,?,'active',0)",classId,studentId,classId,otherStudentId);
        taskId=insertTask(courseId,teacherId);
        LocalDateTime start=LocalDateTime.now().minusHours(1).withNano(0),end=LocalDateTime.now().plusHours(1).withNano(0);
        roomReservationId=insertRoomReservation(start,end);reservationId=insertTeachingReservation(start,end);
        jdbc.update("INSERT INTO reservation_equipment(reservation_id,equipment_id,quantity,created_at,updated_at,created_by,updated_by,deleted) VALUES (?,?,1,NOW(),NOW(),?,?,0)",reservationId,equipmentId,teacherId,teacherId);
        processId=insertProcess(studentId,"P8B-P-"+suffix);otherProcessId=insertProcess(otherStudentId,"P8B-OP-"+suffix);
        sceneId=insertScene(roomId,"P8B-S-"+suffix);otherSceneId=insertScene(otherRoomId,"P8B-OS-"+suffix);
    }

    @AfterEach
    void cleanup() {
        jdbc.update("DELETE FROM panorama_scene WHERE title LIKE ?","P8B-%-"+suffix);
        jdbc.update("DELETE l FROM experiment_process_log l JOIN experiment_process p ON p.id=l.process_id WHERE p.process_no LIKE ?","P8B-%"+suffix);
        jdbc.update("DELETE pe FROM experiment_process_equipment pe JOIN experiment_process p ON p.id=pe.process_id WHERE p.process_no LIKE ?","P8B-%"+suffix);
        jdbc.update("DELETE FROM experiment_process WHERE process_no LIKE ?","P8B-%"+suffix);
        jdbc.update("DELETE FROM reservation_equipment WHERE reservation_id=?",reservationId);
        jdbc.update("DELETE FROM experiment_reservation WHERE id=?",reservationId);
        jdbc.update("DELETE FROM room_reservation WHERE id=?",roomReservationId);
        jdbc.update("DELETE FROM experiment_task WHERE id=?",taskId);
        jdbc.update("DELETE cc FROM course_class cc JOIN course c ON c.id=cc.course_id WHERE c.course_code=?","P8B-C-"+suffix);
        jdbc.update("DELETE sc FROM student_class sc JOIN teaching_class tc ON tc.id=sc.class_id WHERE tc.class_code=?","P8B-CL-"+suffix);
        jdbc.update("DELETE FROM teaching_class WHERE id=?",classId);
        jdbc.update("DELETE FROM course WHERE course_code=?","P8B-C-"+suffix);
        jdbc.update("DELETE FROM lab_equipment WHERE asset_no LIKE ?","P8B-%-"+suffix);
        jdbc.update("DELETE FROM lab_room WHERE room_code LIKE ?","P8B-%-"+suffix);
        jdbc.update("DELETE FROM sys_user WHERE username LIKE ?","p8b_%_"+suffix);
    }

    @Test void contextByEquipmentIdSucceeds() throws Exception {
        context(processId,equipmentId,sceneId,studentId).andExpect(jsonPath("$.data.allowed").value(true))
            .andExpect(jsonPath("$.data.canStart").value(true)).andExpect(jsonPath("$.data.processRoomId").value(roomId));
    }

    @Test void nonRunningProcessCannotStart() throws Exception {
        jdbc.update("UPDATE experiment_process SET status='completed' WHERE id=?",processId);
        panoramaStart(processId,equipmentId,sceneId,studentId).andExpect(jsonPath("$.code").value(40000));
    }

    @Test void studentCannotOperateAnotherProcess() throws Exception {
        panoramaStart(processId,equipmentId,sceneId,otherStudentId).andExpect(jsonPath("$.code").value(40300));
    }

    @Test void sceneRoomMismatchCannotOperate() throws Exception {
        context(processId,equipmentId,otherSceneId,studentId).andExpect(jsonPath("$.data.allowed").value(false))
            .andExpect(jsonPath("$.data.deniedReason").value("当前实验过程不属于该实验室，无法操作设备。"));
        panoramaStart(processId,equipmentId,otherSceneId,studentId).andExpect(jsonPath("$.code").value(40000));
    }

    @Test void equipmentOutsideProcessRoomCannotOperate() throws Exception {
        panoramaStart(processId,otherRoomEquipmentId,sceneId,studentId).andExpect(jsonPath("$.code").value(40000));
    }

    @Test void equipmentOutsideReservationCannotOperate() throws Exception {
        panoramaStart(processId,unallocatedEquipmentId,sceneId,studentId).andExpect(jsonPath("$.code").value(40000));
    }

    @Test void panoramaStartWritesSourceAndIsIdempotent() throws Exception {
        long first=panoramaStartId(processId,equipmentId,sceneId,studentId),second=panoramaStartId(processId,equipmentId,sceneId,studentId);
        assertEquals(first,second);assertEquals("panorama",jdbc.queryForObject("SELECT usage_source FROM experiment_process_equipment WHERE id=?",String.class,first));
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM experiment_process_equipment WHERE process_id=? AND equipment_id=?",Integer.class,processId,equipmentId));
    }

    @Test void panoramaEndIsIdempotent() throws Exception {
        panoramaStartId(processId,equipmentId,sceneId,studentId);panoramaEnd(processId,equipmentId,sceneId,studentId);
        LocalDateTime first=jdbc.queryForObject("SELECT actual_return_at FROM experiment_process_equipment WHERE process_id=? AND equipment_id=?",LocalDateTime.class,processId,equipmentId);
        panoramaEnd(processId,equipmentId,sceneId,studentId);
        assertEquals(first,jdbc.queryForObject("SELECT actual_return_at FROM experiment_process_equipment WHERE process_id=? AND equipment_id=?",LocalDateTime.class,processId,equipmentId));
    }

    @Test void panoramaAndQrConcurrentStartHaveSingleWinner() throws Exception {
        assertSingleWinner(
            ()->concurrentPanorama(processId,studentId),
            ()->concurrentQr(otherProcessId,otherStudentId));
    }

    @Test void panoramaAndManualCannotDoubleOccupy() throws Exception {
        panoramaStartId(processId,equipmentId,sceneId,studentId);
        mockMvc.perform(post("/api/teaching/process/{id}/equipment/start",otherProcessId).with(student(otherStudentId))
                .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(Map.of("equipmentId",equipmentId,"quantity",1))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(40000));
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM experiment_process_equipment WHERE equipment_id=? AND status='in_use'",Integer.class,equipmentId));
    }

    @Test void panoramaOperationsWriteLogs() throws Exception {
        context(processId,equipmentId,sceneId,studentId);panoramaStartId(processId,equipmentId,sceneId,studentId);panoramaEnd(processId,equipmentId,sceneId,studentId);
        mockMvc.perform(get("/api/teaching/process/{id}",processId).with(student(studentId))).andExpect(jsonPath("$.data.logs[*].actionType",
            hasItems("PANORAMA_EQUIPMENT_CONTEXT","PANORAMA_EQUIPMENT_START","PANORAMA_EQUIPMENT_END")));
    }

    @Test void deniedPanoramaOperationWritesDeniedLog() throws Exception {
        panoramaStart(processId,otherRoomEquipmentId,sceneId,studentId).andExpect(jsonPath("$.code").value(40000));
        assertTrue(jdbc.queryForList("SELECT action_type FROM experiment_process_log WHERE process_id=?",String.class,processId).contains("PANORAMA_EQUIPMENT_DENIED"));
    }

    @Test void owningTeacherWithManagePermissionCanProxyOperate() throws Exception {
        panoramaStart(processId,equipmentId,sceneId,teacherId,teacher()).andExpect(jsonPath("$.code").value(0));
        assertEquals(studentId,jdbc.queryForObject("SELECT user_id FROM experiment_process_equipment WHERE process_id=? AND equipment_id=?",Long.class,processId,equipmentId));
        assertEquals(teacherId,jdbc.queryForObject("SELECT created_by FROM experiment_process_equipment WHERE process_id=? AND equipment_id=?",Long.class,processId,equipmentId));
    }

    @Test void laboratoryManagerCanViewButCannotOperate() throws Exception {
        mockMvc.perform(get("/api/teaching/process/{processId}/equipment/{equipmentId}/context",processId,equipmentId)
                .param("sceneId",Long.toString(sceneId)).with(manager()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
        panoramaStart(processId,equipmentId,sceneId,managerId,manager()).andExpect(jsonPath("$.code").value(40300));
    }

    private org.springframework.test.web.servlet.ResultActions context(long process,long equipment,long scene,long student) throws Exception {
        return mockMvc.perform(get("/api/teaching/process/{processId}/equipment/{equipmentId}/context",process,equipment).param("sceneId",Long.toString(scene)).with(student(student)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
    }
    private org.springframework.test.web.servlet.ResultActions panoramaStart(long process,long equipment,long scene,long student) throws Exception {
        return mockMvc.perform(post("/api/teaching/process/{processId}/equipment/{equipmentId}/panorama/start",process,equipment).param("sceneId",Long.toString(scene)).with(student(student))).andExpect(status().isOk());
    }
    private org.springframework.test.web.servlet.ResultActions panoramaStart(long process,long equipment,long scene,long ignored,org.springframework.test.web.servlet.request.RequestPostProcessor principal) throws Exception {
        return mockMvc.perform(post("/api/teaching/process/{processId}/equipment/{equipmentId}/panorama/start",process,equipment).param("sceneId",Long.toString(scene)).with(principal)).andExpect(status().isOk());
    }
    private long panoramaStartId(long process,long equipment,long scene,long student) throws Exception {
        String response=panoramaStart(process,equipment,scene,student).andExpect(jsonPath("$.code").value(0)).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("activeUsageId").asLong();
    }
    private void panoramaEnd(long process,long equipment,long scene,long student) throws Exception {
        mockMvc.perform(post("/api/teaching/process/{processId}/equipment/{equipmentId}/panorama/end",process,equipment).param("sceneId",Long.toString(scene)).with(student(student)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0)).andExpect(jsonPath("$.data.canStart").value(false));
    }
    private void assertSingleWinner(Checked first,Checked second) throws Exception {
        var pool=Executors.newFixedThreadPool(2);var ready=new CountDownLatch(2);var fire=new CountDownLatch(1);
        try {
            var a=pool.submit(()->race(first,ready,fire));var b=pool.submit(()->race(second,ready,fire));ready.await();fire.countDown();
            int ac=a.get(),bc=b.get();assertEquals(1,(ac==0?1:0)+(bc==0?1:0));assertEquals(1,(ac==40000?1:0)+(bc==40000?1:0));
        } finally {pool.shutdownNow();}
    }
    private int race(Checked action,CountDownLatch ready,CountDownLatch fire) throws Exception {ready.countDown();fire.await();return action.run();}
    private int concurrentPanorama(long process,long student) throws Exception {return code(mockMvc.perform(post("/api/teaching/process/{p}/equipment/{e}/panorama/start",process,equipmentId).param("sceneId",Long.toString(sceneId)).with(student(student))).andReturn().getResponse().getContentAsString());}
    private int concurrentQr(long process,long student) throws Exception {return code(mockMvc.perform(post("/api/teaching/process/{p}/equipment/scan/start",process).with(student(student)).contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(Map.of("qrToken",qrToken)))).andReturn().getResponse().getContentAsString());}
    private int code(String json) throws Exception{return objectMapper.readTree(json).path("code").asInt();}
    @FunctionalInterface interface Checked{int run() throws Exception;}

    private org.springframework.test.web.servlet.request.RequestPostProcessor student(long id){return user(id,"student","ROLE_STUDENT",List.of("teaching:process:view","teaching:process:start"));}
    private org.springframework.test.web.servlet.request.RequestPostProcessor teacher(){return user(teacherId,"teacher","ROLE_TEACHER",List.of("teaching:process:view","teaching:process:manage"));}
    private org.springframework.test.web.servlet.request.RequestPostProcessor manager(){return user(managerId,"manager","ROLE_LAB_MANAGER",List.of("teaching:process:view","teaching:process:manage"));}
    private org.springframework.test.web.servlet.request.RequestPostProcessor user(long id,String type,String role,List<String> permissions){SysUser value=new SysUser();value.setId(id);value.setUsername(type+id);value.setPassword("unused");value.setRealName(type);value.setUserType(type);value.setStatus("enabled");LoginUser principal=new LoginUser(value,List.of(role),permissions);return authentication(new UsernamePasswordAuthenticationToken(principal,null,principal.getAuthorities()));}
    private long insertUser(String username,String type){return insertAndId("INSERT INTO sys_user(username,password,real_name,user_type,status,created_at,updated_at,deleted) VALUES (?,'unused',?,?,'enabled',NOW(),NOW(),0)",username,username,type);}
    private long insertRoom(String code,long manager){return insertAndId("INSERT INTO lab_room(room_code,name,location,capacity,risk_level,manager_id,open_status,created_at,updated_at,deleted) VALUES (?,?,'实验楼',50,'normal',?,'open',NOW(),NOW(),0)",code,"Phase 8B 实验室",manager);}
    private long insertEquipment(long room,String asset,String token){return insertAndId("INSERT INTO lab_equipment(room_id,asset_no,name,equipment_type,status,qr_token,created_at,updated_at,deleted) VALUES (?,?,?,'仪器','available',?,NOW(),NOW(),0)",room,asset,"Phase 8B 设备",token);}
    private long insertCourse(String code,long owner){return insertAndId("INSERT INTO course(course_code,name,teacher_id,semester,status,created_at,updated_at,created_by,updated_by,deleted) VALUES (?,'Phase 8B 课程',?,'Phase 8B','active',NOW(),NOW(),?,?,0)",code,owner,owner,owner);}
    private long insertClass(String code){return insertAndId("INSERT INTO teaching_class(class_code,class_name,status,deleted) VALUES (?,?,'enabled',0)",code,"Phase 8B 班级");}
    private long insertTask(long course,long creator){return insertAndId("INSERT INTO experiment_task(task_no,course_id,title,content,deadline,status,version,created_at,updated_at,created_by,updated_by,deleted) VALUES (?,?,?,'全景任务',DATE_ADD(NOW(),INTERVAL 7 DAY),'in_progress',0,NOW(),NOW(),?,?,0)","P8B-T-"+suffix,course,"Phase 8B 实验",creator,creator);}
    private long insertRoomReservation(LocalDateTime start,LocalDateTime end){return insertAndId("INSERT INTO room_reservation(reservation_no,room_id,applicant_id,purpose,start_time,end_time,participant_count,status,created_at,updated_at,created_by,updated_by,deleted) VALUES (?,?,?,'全景实验',?,?,20,'approved',NOW(),NOW(),?,?,0)","P8B-RR-"+suffix,roomId,teacherId,start,end,teacherId,teacherId);}
    private long insertTeachingReservation(LocalDateTime start,LocalDateTime end){return insertAndId("INSERT INTO experiment_reservation(reservation_no,task_id,teacher_id,class_id,room_id,room_reservation_id,start_time,end_time,student_count,status,apply_reason,version,created_at,updated_at,created_by,updated_by,deleted) VALUES (?,?,?,?,?,?,?,?,20,'in_use','全景实验',0,NOW(),NOW(),?,?,0)","P8B-TR-"+suffix,taskId,teacherId,classId,roomId,roomReservationId,start,end,teacherId,teacherId);}
    private long insertProcess(long student,String no){return insertAndId("INSERT INTO experiment_process(process_no,task_id,class_id,student_id,room_id,reservation_id,start_time,end_time,actual_start_time,status,version,created_at,updated_at,created_by,updated_by,deleted) VALUES (?,?,?,?,?,?,DATE_SUB(NOW(),INTERVAL 1 HOUR),DATE_ADD(NOW(),INTERVAL 1 HOUR),NOW(),'running',0,NOW(),NOW(),?,?,0)",no,taskId,classId,student,roomId,reservationId,student,student);}
    private long insertScene(long room,String title){return insertAndId("INSERT INTO panorama_scene(room_id,title,resource_url,visibility,status,created_at,updated_at,deleted) VALUES (?,?,'/models/lab.glb','public','enabled',NOW(),NOW(),0)",room,title);}
    private long insertAndId(String sql,Object... args){var holder=new org.springframework.jdbc.support.GeneratedKeyHolder();jdbc.update(connection->{var statement=connection.prepareStatement(sql,java.sql.Statement.RETURN_GENERATED_KEYS);for(int i=0;i<args.length;i++)statement.setObject(i+1,args[i]);return statement;},holder);return holder.getKey().longValue();}
}
