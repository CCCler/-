package com.hd.lab.teaching.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface TeachingProcessMapper {
    @Select("SELECT id FROM sys_user WHERE id=#{studentId} AND deleted=0 FOR UPDATE")
    Long lockStudent(@Param("studentId") Long studentId);
    @Select("SELECT id FROM experiment_process WHERE id=#{processId} AND deleted=0 FOR UPDATE")
    Long lockProcess(@Param("processId") Long processId);
    @Select("""
        SELECT t.id taskId,t.title taskTitle,t.status taskStatus,t.deadline,t.room_id taskRoomId,
          t.course_id courseId,c.teacher_id teacherId
        FROM experiment_task t JOIN course c ON c.id=t.course_id AND c.deleted=0
        WHERE t.id=#{taskId} AND t.deleted=0
        """)
    Map<String,Object> task(@Param("taskId") Long taskId);

    @Select("""
        SELECT tc.id classId,tc.class_name className FROM experiment_task t
        JOIN course_class cc ON cc.course_id=t.course_id AND cc.status='active' AND cc.deleted=0
        JOIN teaching_class tc ON tc.id=cc.class_id AND tc.status='enabled' AND tc.deleted=0
        JOIN student_class sc ON sc.class_id=tc.id AND sc.student_id=#{studentId} AND sc.status='active' AND sc.deleted=0
        WHERE t.id=#{taskId} AND t.deleted=0 ORDER BY tc.id LIMIT 1
        """)
    Map<String,Object> studentClass(@Param("taskId") Long taskId,@Param("studentId") Long studentId);

    @Select("""
        SELECT r.id reservationId,r.task_id taskId,r.class_id classId,r.room_id roomId,r.room_reservation_id roomReservationId,
          r.start_time startTime,r.end_time endTime,r.status,rr.status roomReservationStatus,
          room.manager_id roomManagerId FROM experiment_reservation r
        JOIN lab_room room ON room.id=r.room_id AND room.deleted=0
        LEFT JOIN room_reservation rr ON rr.id=r.room_reservation_id AND rr.deleted=0
        WHERE r.id=#{reservationId} AND r.deleted=0
        """)
    Map<String,Object> reservation(@Param("reservationId") Long reservationId);

    @Select("SELECT COUNT(*) FROM reservation_equipment WHERE reservation_id=#{reservationId} AND deleted=0")
    int reservationEquipmentCount(@Param("reservationId") Long reservationId);

    @Select("SELECT COUNT(*) FROM reservation_equipment WHERE reservation_id=#{reservationId} AND equipment_id=#{equipmentId} AND quantity>0 AND deleted=0")
    int reservationHasEquipment(@Param("reservationId") Long reservationId,@Param("equipmentId") Long equipmentId);

    @Select("SELECT COUNT(*) FROM experiment_reservation WHERE task_id=#{taskId} AND (class_id IS NULL OR class_id=#{classId}) AND status IN ('approved','in_use') AND deleted=0")
    int activeReservationCount(@Param("taskId") Long taskId,@Param("classId") Long classId);

    @Select("SELECT COUNT(*) FROM experiment_process WHERE task_id=#{taskId} AND student_id=#{studentId} AND status='running' AND deleted=0")
    int runningCount(@Param("taskId") Long taskId,@Param("studentId") Long studentId);

    @Select("""
        SELECT id FROM experiment_process
        WHERE task_id=#{taskId} AND student_id=#{studentId} AND status='running' AND deleted=0
        ORDER BY id DESC LIMIT 1
        """)
    Long runningProcessId(@Param("taskId") Long taskId,@Param("studentId") Long studentId);

    @Select("""
        SELECT DISTINCT sc.student_id studentId,tc.id classId,u.real_name studentName
        FROM experiment_task t
        JOIN course_class cc ON cc.course_id=t.course_id AND cc.status='active' AND cc.deleted=0
        JOIN teaching_class tc ON tc.id=cc.class_id AND tc.status='enabled' AND tc.deleted=0
        JOIN student_class sc ON sc.class_id=tc.id AND sc.status='active' AND sc.deleted=0
        JOIN sys_user u ON u.id=sc.student_id AND u.deleted=0 AND u.status='enabled'
        WHERE t.id=#{taskId} AND t.deleted=0
        ORDER BY tc.id,u.real_name,sc.student_id
        """)
    List<Map<String,Object>> taskStudents(@Param("taskId") Long taskId);

    @Insert("""
        INSERT INTO experiment_process(process_no,task_id,class_id,student_id,room_id,reservation_id,start_time,end_time,
          actual_start_time,status,remark,version,created_at,updated_at,created_by,updated_by,deleted)
        VALUES (#{processNo},#{taskId},#{classId},#{studentId},#{roomId},#{reservationId},#{startTime},#{endTime},
          NOW(),'running',#{remark},0,NOW(),NOW(),#{studentId},#{studentId},0)
        """)
    int insertProcess(@Param("processNo") String processNo,@Param("taskId") Long taskId,@Param("classId") Long classId,
                      @Param("studentId") Long studentId,@Param("roomId") Long roomId,@Param("reservationId") Long reservationId,
                      @Param("startTime") LocalDateTime startTime,@Param("endTime") LocalDateTime endTime,@Param("remark") String remark);

    @Select("SELECT id FROM experiment_process WHERE process_no=#{processNo} AND deleted=0")
    Long idByNo(@Param("processNo") String processNo);

    @Select("""
        SELECT p.id,p.process_no processNo,p.task_id taskId,t.title taskTitle,c.teacher_id teacherId,
          p.student_id studentId,u.real_name studentName,p.class_id classId,tc.class_name className,
          p.room_id roomId,room.name roomName,room.manager_id roomManagerId,p.reservation_id reservationId,
          p.status,p.start_time startTime,p.end_time endTime,p.actual_start_time actualStartTime,
          p.actual_end_time actualEndTime,p.remark,p.version
        FROM experiment_process p JOIN experiment_task t ON t.id=p.task_id AND t.deleted=0
        JOIN course c ON c.id=t.course_id AND c.deleted=0 JOIN teaching_class tc ON tc.id=p.class_id AND tc.deleted=0
        LEFT JOIN sys_user u ON u.id=p.student_id AND u.deleted=0 LEFT JOIN lab_room room ON room.id=p.room_id AND room.deleted=0
        WHERE p.id=#{id} AND p.deleted=0
        """)
    Map<String,Object> detail(@Param("id") Long id);

    @Select("SELECT room_id FROM panorama_scene WHERE id=#{sceneId} AND status='enabled' AND deleted=0")
    Long panoramaSceneRoom(@Param("sceneId") Long sceneId);

    @Update("""
        UPDATE experiment_process SET status='completed',actual_end_time=NOW(),updated_at=NOW(),updated_by=#{userId},version=version+1
        WHERE id=#{id} AND status='running' AND deleted=0
        """)
    int finish(@Param("id") Long id,@Param("userId") Long userId);

    @Select("SELECT COUNT(*) FROM experiment_process_equipment WHERE process_id=#{processId} AND status='in_use' AND deleted=0")
    int activeEquipmentCount(@Param("processId") Long processId);

    @Select("""
        SELECT a.id,a.student_id studentId,u.real_name studentName,a.status,a.check_in_at checkInAt,
          a.check_out_at checkOutAt,a.source FROM experiment_attendance a
        JOIN sys_user u ON u.id=a.student_id AND u.deleted=0
        WHERE a.process_id=#{processId} AND a.student_id=#{studentId} AND a.deleted=0
        """)
    Map<String,Object> attendance(@Param("processId") Long processId,@Param("studentId") Long studentId);

    @Insert("""
        INSERT INTO experiment_attendance(process_id,student_id,check_in_at,status,source,
          created_at,updated_at,created_by,updated_by,deleted)
        VALUES (#{processId},#{studentId},NOW(),'present',#{source},NOW(),NOW(),#{studentId},#{studentId},0)
        """)
    int insertAttendance(@Param("processId") Long processId,@Param("studentId") Long studentId,@Param("source") String source);

    @Select("SELECT id,asset_no assetNo,name equipmentName,status,room_id roomId FROM lab_equipment WHERE id=#{equipmentId} AND deleted=0")
    Map<String,Object> equipment(@Param("equipmentId") Long equipmentId);

    @Insert("""
        INSERT INTO experiment_process_equipment(process_id,equipment_id,user_id,quantity,status,usage_source,allocated_at,remark,
          created_at,updated_at,created_by,updated_by,deleted)
        VALUES (#{processId},#{equipmentId},#{usageUserId},#{quantity},'in_use',#{usageSource},NOW(),#{remark},NOW(),NOW(),#{operatorId},#{operatorId},0)
        """)
    int startEquipment(@Param("processId") Long processId,@Param("equipmentId") Long equipmentId,
                       @Param("usageUserId") Long usageUserId,@Param("quantity") int quantity,
                       @Param("remark") String remark,@Param("usageSource") String usageSource,@Param("operatorId") Long operatorId);

    @Update("""
        UPDATE experiment_process_equipment SET status='completed',actual_return_at=NOW(),updated_at=NOW(),updated_by=#{userId}
        WHERE id=#{usageId} AND status='in_use' AND actual_return_at IS NULL AND allocated_at<=NOW() AND deleted=0
        """)
    int endEquipment(@Param("usageId") Long usageId,@Param("userId") Long userId);

    @Select("""
        SELECT id,process_id processId,equipment_id equipmentId,user_id userId,status,usage_source usageSource,
          allocated_at allocatedAt,actual_return_at actualReturnAt
        FROM experiment_process_equipment
        WHERE equipment_id=#{equipmentId} AND status='in_use' AND deleted=0 ORDER BY id LIMIT 1 FOR UPDATE
        """)
    Map<String,Object> activeEquipmentUsage(@Param("equipmentId") Long equipmentId);

    @Select("""
        SELECT id,process_id processId,equipment_id equipmentId,user_id userId,status,usage_source usageSource,
          allocated_at allocatedAt,actual_return_at actualReturnAt
        FROM experiment_process_equipment
        WHERE process_id=#{processId} AND equipment_id=#{equipmentId} AND user_id=#{userId} AND deleted=0
        ORDER BY id DESC LIMIT 1
        """)
    Map<String,Object> processEquipmentUsage(@Param("processId") Long processId,@Param("equipmentId") Long equipmentId,
                                             @Param("userId") Long userId);

    @Select("""
        SELECT pe.id,pe.equipment_id equipmentId,e.asset_no assetNo,e.name equipmentName,pe.user_id userId,
          u.real_name userName,pe.quantity,pe.status,pe.allocated_at startTime,pe.actual_return_at endTime,pe.remark
        FROM experiment_process_equipment pe JOIN lab_equipment e ON e.id=pe.equipment_id AND e.deleted=0
        LEFT JOIN sys_user u ON u.id=pe.user_id AND u.deleted=0 WHERE pe.process_id=#{processId} AND pe.deleted=0 ORDER BY pe.id
        """)
    List<Map<String,Object>> equipments(@Param("processId") Long processId);

    @Insert("""
        INSERT INTO experiment_process_log(process_id,operator_id,action_type,content,created_at,updated_at,created_by,updated_by,deleted)
        VALUES (#{processId},#{operatorId},#{actionType},#{content},NOW(),NOW(),#{operatorId},#{operatorId},0)
        """)
    int insertLog(@Param("processId") Long processId,@Param("operatorId") Long operatorId,
                  @Param("actionType") String actionType,@Param("content") String content);

    @Select("""
        SELECT l.id,l.process_id processId,l.operator_id operatorId,u.real_name operatorName,l.action_type actionType,
          l.content,l.created_at createdAt FROM experiment_process_log l
        JOIN sys_user u ON u.id=l.operator_id AND u.deleted=0 WHERE l.process_id=#{processId} AND l.deleted=0 ORDER BY l.id
        """)
    List<Map<String,Object>> logs(@Param("processId") Long processId);

    @Select("""
        SELECT COUNT(*) FROM message_notice
        WHERE receiver_id=#{studentId} AND notice_type='teaching_attendance'
          AND related_biz_type='experiment_process' AND related_biz_id=#{processId}
          AND status='active' AND (end_time IS NULL OR end_time>=NOW())
        """)
    int activeAttendanceNoticeCount(@Param("processId") Long processId,@Param("studentId") Long studentId);

    @Insert("""
        INSERT INTO message_notice(receiver_id,title,content,notice_type,related_biz_type,related_biz_id,action_url,
          start_time,end_time,status,read_flag,created_at)
        VALUES (#{studentId},#{title},#{content},'teaching_attendance','experiment_process',#{processId},#{actionUrl},
          #{startTime},#{endTime},'active',0,NOW())
        """)
    int insertAttendanceNotice(@Param("studentId") Long studentId,@Param("processId") Long processId,
                               @Param("title") String title,@Param("content") String content,
                               @Param("actionUrl") String actionUrl,@Param("startTime") LocalDateTime startTime,
                               @Param("endTime") LocalDateTime endTime);

    @Select("""
        SELECT n.id,n.related_biz_id processId,t.title taskTitle,n.content,n.action_url actionUrl,
          n.start_time startTime,n.end_time endTime,n.read_flag readFlag,n.created_at createdAt
        FROM message_notice n JOIN experiment_process p ON p.id=n.related_biz_id AND p.deleted=0
        JOIN experiment_task t ON t.id=p.task_id AND t.deleted=0
        WHERE n.receiver_id=#{studentId} AND n.notice_type='teaching_attendance'
          AND n.related_biz_type='experiment_process' AND n.status='active'
          AND p.status='running' AND NOT EXISTS (
            SELECT 1 FROM experiment_attendance a
            WHERE a.process_id=p.id AND a.student_id=#{studentId} AND a.deleted=0
          )
        ORDER BY n.created_at DESC
        """)
    List<Map<String,Object>> attendanceNotices(@Param("studentId") Long studentId);

    @Update("UPDATE message_notice SET read_flag=1 WHERE id=#{noticeId} AND receiver_id=#{studentId}")
    int markNoticeRead(@Param("noticeId") Long noticeId,@Param("studentId") Long studentId);

    @Select("""
        SELECT t.id taskId,p.id processId,sc.student_id studentId,u.real_name studentName,
          tc.id classId,tc.class_name className,
          CASE
            WHEN a.check_in_at IS NOT NULL THEN 'signed'
            WHEN n.id IS NOT NULL AND (n.start_time IS NULL OR n.start_time<=NOW()) AND (n.end_time IS NULL OR n.end_time>=NOW()) THEN 'requested'
            WHEN p.id IS NOT NULL THEN 'pending'
            ELSE 'not_started'
          END status,
          a.check_in_at checkInAt,a.source,n.start_time noticeStartTime,n.end_time noticeEndTime,n.read_flag noticeRead
        FROM experiment_task t
        JOIN course_class cc ON cc.course_id=t.course_id AND cc.status='active' AND cc.deleted=0
        JOIN teaching_class tc ON tc.id=cc.class_id AND tc.status='enabled' AND tc.deleted=0
        JOIN student_class sc ON sc.class_id=tc.id AND sc.status='active' AND sc.deleted=0
        JOIN sys_user u ON u.id=sc.student_id AND u.deleted=0 AND u.status='enabled'
        LEFT JOIN experiment_process p ON p.id=(
          SELECT p2.id FROM experiment_process p2
          WHERE p2.task_id=t.id AND p2.student_id=sc.student_id AND p2.deleted=0
          ORDER BY CASE WHEN p2.status='running' THEN 0 ELSE 1 END,p2.id DESC LIMIT 1
        )
        LEFT JOIN experiment_attendance a ON a.process_id=p.id AND a.student_id=sc.student_id AND a.deleted=0
        LEFT JOIN message_notice n ON n.id=(
          SELECT n2.id FROM message_notice n2
          WHERE n2.receiver_id=sc.student_id AND n2.notice_type='teaching_attendance'
            AND n2.related_biz_type='experiment_process' AND n2.related_biz_id=p.id AND n2.status='active'
          ORDER BY n2.id DESC LIMIT 1
        )
        WHERE t.id=#{taskId} AND t.deleted=0
        ORDER BY tc.id,u.real_name,sc.student_id
        """)
    List<Map<String,Object>> attendanceStatus(@Param("taskId") Long taskId);

    @Update("UPDATE experiment_reservation SET status='in_use',updated_at=NOW(),updated_by=#{userId},version=version+1 WHERE id=#{reservationId} AND status='approved' AND deleted=0")
    int markReservationInUse(@Param("reservationId") Long reservationId,@Param("userId") Long userId);

    @Select("""
        SELECT COUNT(*) FROM experiment_process p JOIN experiment_task t ON t.id=p.task_id AND t.deleted=0
        JOIN course c ON c.id=t.course_id AND c.deleted=0 LEFT JOIN lab_room room ON room.id=p.room_id AND room.deleted=0
        WHERE p.deleted=0 AND (#{taskId} IS NULL OR p.task_id=#{taskId}) AND (#{status} IS NULL OR p.status=#{status}) AND (
          #{scope}='all' OR (#{scope}='student' AND p.student_id=#{userId}) OR
          (#{scope}='teacher' AND c.teacher_id=#{userId}) OR (#{scope}='manager' AND room.manager_id=#{userId}))
        """)
    long countPage(@Param("scope") String scope,@Param("userId") Long userId,@Param("taskId") Long taskId,@Param("status") String status);

    @Select("""
        SELECT p.id,p.process_no processNo,p.task_id taskId,t.title taskTitle,p.student_id studentId,u.real_name studentName,
          p.class_id classId,tc.class_name className,p.room_id roomId,room.name roomName,p.reservation_id reservationId,
          p.status,p.actual_start_time actualStartTime,p.actual_end_time actualEndTime
        FROM experiment_process p JOIN experiment_task t ON t.id=p.task_id AND t.deleted=0
        JOIN course c ON c.id=t.course_id AND c.deleted=0 JOIN teaching_class tc ON tc.id=p.class_id AND tc.deleted=0
        LEFT JOIN sys_user u ON u.id=p.student_id AND u.deleted=0 LEFT JOIN lab_room room ON room.id=p.room_id AND room.deleted=0
        WHERE p.deleted=0 AND (#{taskId} IS NULL OR p.task_id=#{taskId}) AND (#{status} IS NULL OR p.status=#{status}) AND (
          #{scope}='all' OR (#{scope}='student' AND p.student_id=#{userId}) OR
          (#{scope}='teacher' AND c.teacher_id=#{userId}) OR (#{scope}='manager' AND room.manager_id=#{userId}))
        ORDER BY p.actual_start_time DESC,p.id DESC LIMIT #{limit} OFFSET #{offset}
        """)
    List<Map<String,Object>> page(@Param("scope") String scope,@Param("userId") Long userId,@Param("taskId") Long taskId,
                                  @Param("status") String status,@Param("offset") long offset,@Param("limit") int limit);
}
