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
public interface TeachingReservationMapper {

    @Select("""
        SELECT t.id taskId,t.title taskTitle,t.status taskStatus,t.course_id courseId,c.teacher_id teacherId
        FROM experiment_task t JOIN course c ON c.id=t.course_id AND c.deleted=0
        WHERE t.id=#{taskId} AND t.deleted=0
        """)
    Map<String,Object> task(@Param("taskId") Long taskId);

    @Select("""
        SELECT id roomId,name roomName,location,capacity,manager_id managerId,open_status openStatus
        FROM lab_room WHERE id=#{roomId} AND deleted=0
        """)
    Map<String,Object> room(@Param("roomId") Long roomId);

    @Select("SELECT id roomId,name roomName,location,capacity,manager_id managerId,open_status openStatus FROM lab_room WHERE id=#{roomId} AND deleted=0 FOR UPDATE")
    Map<String,Object> lockRoom(@Param("roomId") Long roomId);

    @Select("SELECT id FROM sys_user WHERE id=#{teacherId} AND deleted=0 FOR UPDATE")
    Long lockTeacher(@Param("teacherId") Long teacherId);

    @Select("""
        SELECT tc.id FROM experiment_task t JOIN course_class cc ON cc.course_id=t.course_id AND cc.status='active' AND cc.deleted=0
        JOIN teaching_class tc ON tc.id=cc.class_id AND tc.deleted=0 WHERE t.id=#{taskId} AND t.deleted=0 ORDER BY tc.id FOR UPDATE
        """)
    List<Long> lockTaskClasses(@Param("taskId") Long taskId);

    @Select("""
        SELECT id equipmentId,asset_no assetNo,name equipmentName,status equipmentStatus,room_id roomId
        FROM lab_equipment WHERE id=#{equipmentId} AND deleted=0
        """)
    Map<String,Object> equipment(@Param("equipmentId") Long equipmentId);

    @Select("<script>SELECT id equipmentId,asset_no assetNo,name equipmentName,status equipmentStatus,room_id roomId " +
        "FROM lab_equipment WHERE deleted=0 AND id IN <foreach item='id' collection='ids' open='(' separator=',' close=')'>#{id}</foreach> ORDER BY id FOR UPDATE</script>")
    List<Map<String,Object>> lockEquipments(@Param("ids") List<Long> ids);

    @Select("SELECT COUNT(*) FROM course_class WHERE course_id=#{courseId} AND status='active' AND deleted=0")
    int activeClassCount(@Param("courseId") Long courseId);

    @Select("SELECT class_id FROM course_class WHERE course_id=#{courseId} AND status='active' AND deleted=0 ORDER BY class_id")
    List<Long> activeClassIds(@Param("courseId") Long courseId);

    @Select("SELECT COUNT(*) FROM course_class WHERE course_id=#{courseId} AND class_id=#{classId} AND status='active' AND deleted=0")
    int classBelongsToCourse(@Param("courseId") Long courseId,@Param("classId") Long classId);

    @Select("""
        SELECT COUNT(*) FROM experiment_reservation r
        WHERE r.room_id=#{roomId} AND r.deleted=0 AND r.status IN ('approved','in_use')
          AND r.start_time < #{endTime} AND r.end_time > #{startTime}
          AND (#{excludeId} IS NULL OR r.id!=#{excludeId})
        """)
    int roomConflict(@Param("roomId") Long roomId,@Param("startTime") LocalDateTime startTime,
                     @Param("endTime") LocalDateTime endTime,@Param("excludeId") Long excludeId);

    @Select("""
        SELECT COUNT(*) FROM experiment_reservation r
        WHERE r.teacher_id=#{teacherId} AND r.deleted=0 AND r.status IN ('approved','in_use')
          AND r.start_time < #{endTime} AND r.end_time > #{startTime}
          AND (#{excludeId} IS NULL OR r.id!=#{excludeId})
        """)
    int teacherConflict(@Param("teacherId") Long teacherId,@Param("startTime") LocalDateTime startTime,
                        @Param("endTime") LocalDateTime endTime,@Param("excludeId") Long excludeId);

    @Select("""
        SELECT COUNT(*) FROM experiment_reservation r
        JOIN experiment_task existing_task ON existing_task.id=r.task_id AND existing_task.deleted=0
        JOIN course_class existing_cc ON existing_cc.course_id=existing_task.course_id AND existing_cc.status='active' AND existing_cc.deleted=0
        JOIN experiment_task new_task ON new_task.id=#{taskId} AND new_task.deleted=0
        JOIN course_class new_cc ON new_cc.course_id=new_task.course_id AND new_cc.class_id=existing_cc.class_id AND new_cc.status='active' AND new_cc.deleted=0
        WHERE r.deleted=0 AND r.status IN ('approved','in_use')
          AND (r.class_id IS NULL OR existing_cc.class_id=r.class_id)
          AND (#{classId} IS NULL OR new_cc.class_id=#{classId})
          AND r.start_time < #{endTime} AND r.end_time > #{startTime}
          AND (#{excludeId} IS NULL OR r.id!=#{excludeId})
        """)
    int classConflict(@Param("taskId") Long taskId,@Param("classId") Long classId,@Param("startTime") LocalDateTime startTime,
                      @Param("endTime") LocalDateTime endTime,@Param("excludeId") Long excludeId);

    @Select("""
        SELECT COALESCE(SUM(re.quantity),0) FROM reservation_equipment re
        JOIN experiment_reservation r ON r.id=re.reservation_id AND r.deleted=0
        WHERE re.equipment_id=#{equipmentId} AND re.deleted=0 AND r.status IN ('approved','in_use')
          AND r.start_time < #{endTime} AND r.end_time > #{startTime}
          AND (#{excludeId} IS NULL OR r.id!=#{excludeId})
        """)
    int usedEquipmentQuantity(@Param("equipmentId") Long equipmentId,@Param("startTime") LocalDateTime startTime,
                              @Param("endTime") LocalDateTime endTime,@Param("excludeId") Long excludeId);

    @Select("""
        SELECT r.id FROM experiment_reservation r
        WHERE r.room_id=#{roomId} AND r.deleted=0 AND r.status IN ('approved','in_use')
          AND r.start_time < #{endTime} AND r.end_time > #{startTime} AND r.id!=#{excludeId} FOR UPDATE
        """)
    List<Long> lockRoomConflicts(@Param("roomId") Long roomId,@Param("startTime") LocalDateTime startTime,
                                 @Param("endTime") LocalDateTime endTime,@Param("excludeId") Long excludeId);

    @Select("""
        SELECT r.id FROM experiment_reservation r
        WHERE r.teacher_id=#{teacherId} AND r.deleted=0 AND r.status IN ('approved','in_use')
          AND r.start_time < #{endTime} AND r.end_time > #{startTime} AND r.id!=#{excludeId} FOR UPDATE
        """)
    List<Long> lockTeacherConflicts(@Param("teacherId") Long teacherId,@Param("startTime") LocalDateTime startTime,
                                    @Param("endTime") LocalDateTime endTime,@Param("excludeId") Long excludeId);

    @Select("""
        SELECT r.id FROM experiment_reservation r
        JOIN experiment_task existing_task ON existing_task.id=r.task_id AND existing_task.deleted=0
        JOIN course_class existing_cc ON existing_cc.course_id=existing_task.course_id AND existing_cc.status='active' AND existing_cc.deleted=0
        JOIN experiment_task new_task ON new_task.id=#{taskId} AND new_task.deleted=0
        JOIN course_class new_cc ON new_cc.course_id=new_task.course_id AND new_cc.class_id=existing_cc.class_id AND new_cc.status='active' AND new_cc.deleted=0
        WHERE r.deleted=0 AND r.status IN ('approved','in_use')
          AND (r.class_id IS NULL OR existing_cc.class_id=r.class_id)
          AND (#{classId} IS NULL OR new_cc.class_id=#{classId})
          AND r.start_time < #{endTime} AND r.end_time > #{startTime} AND r.id!=#{excludeId} FOR UPDATE
        """)
    List<Long> lockClassConflicts(@Param("taskId") Long taskId,@Param("classId") Long classId,@Param("startTime") LocalDateTime startTime,
                                  @Param("endTime") LocalDateTime endTime,@Param("excludeId") Long excludeId);

    @Select("""
        SELECT re.quantity FROM reservation_equipment re JOIN experiment_reservation r ON r.id=re.reservation_id AND r.deleted=0
        WHERE re.equipment_id=#{equipmentId} AND re.deleted=0 AND r.status IN ('approved','in_use')
          AND r.start_time < #{endTime} AND r.end_time > #{startTime} AND r.id!=#{excludeId} FOR UPDATE
        """)
    List<Integer> lockEquipmentUsage(@Param("equipmentId") Long equipmentId,@Param("startTime") LocalDateTime startTime,
                                     @Param("endTime") LocalDateTime endTime,@Param("excludeId") Long excludeId);

    @Insert("""
        INSERT INTO experiment_reservation(reservation_no,task_id,teacher_id,class_id,room_id,start_time,end_time,student_count,
          status,apply_reason,version,created_at,updated_at,created_by,updated_by,deleted)
        VALUES (#{reservationNo},#{taskId},#{teacherId},#{classId},#{roomId},#{startTime},#{endTime},#{studentCount},
          'pending',#{applyReason},0,NOW(),NOW(),#{teacherId},#{teacherId},0)
        """)
    int insertReservation(@Param("reservationNo") String reservationNo,@Param("taskId") Long taskId,
                          @Param("teacherId") Long teacherId,@Param("classId") Long classId,@Param("roomId") Long roomId,
                          @Param("startTime") LocalDateTime startTime,@Param("endTime") LocalDateTime endTime,
                          @Param("studentCount") int studentCount,@Param("applyReason") String applyReason);

    @Select("SELECT id FROM experiment_reservation WHERE reservation_no=#{reservationNo} AND deleted=0")
    Long idByNo(@Param("reservationNo") String reservationNo);

    @Insert("""
        INSERT INTO reservation_equipment(reservation_id,equipment_id,quantity,created_at,updated_at,created_by,updated_by,deleted)
        VALUES (#{reservationId},#{equipmentId},#{quantity},NOW(),NOW(),#{userId},#{userId},0)
        """)
    int insertEquipment(@Param("reservationId") Long reservationId,@Param("equipmentId") Long equipmentId,
                        @Param("quantity") int quantity,@Param("userId") Long userId);

    @Select("""
        SELECT r.id,r.reservation_no reservationNo,r.task_id taskId,t.title taskTitle,r.teacher_id teacherId,
          teacher.real_name teacherName,r.class_id classId,tc.class_name className,r.room_id roomId,room.name roomName,room.location roomLocation,
          r.room_reservation_id roomReservationId,rr.status roomReservationStatus,
          room.manager_id roomManagerId,r.start_time startTime,r.end_time endTime,r.student_count studentCount,
          r.status,r.apply_reason applyReason,r.approve_user_id approveUserId,approver.real_name approveUserName,
          r.approve_time approveTime,r.approve_comment approveComment,r.version,r.created_at createdAt,r.updated_at updatedAt
        FROM experiment_reservation r JOIN experiment_task t ON t.id=r.task_id AND t.deleted=0
        JOIN sys_user teacher ON teacher.id=r.teacher_id AND teacher.deleted=0
        JOIN lab_room room ON room.id=r.room_id AND room.deleted=0
        LEFT JOIN teaching_class tc ON tc.id=r.class_id AND tc.deleted=0
        LEFT JOIN room_reservation rr ON rr.id=r.room_reservation_id AND rr.deleted=0
        LEFT JOIN sys_user approver ON approver.id=r.approve_user_id AND approver.deleted=0
        WHERE r.id=#{id} AND r.deleted=0
        """)
    Map<String,Object> detail(@Param("id") Long id);

    @Select("""
        SELECT r.id,r.reservation_no reservationNo,r.task_id taskId,t.title taskTitle,r.teacher_id teacherId,
          teacher.real_name teacherName,r.class_id classId,tc.class_name className,r.room_id roomId,room.name roomName,
          r.room_reservation_id roomReservationId,r.start_time startTime,r.end_time endTime,
          r.student_count studentCount,r.status,r.apply_reason applyReason,r.created_at createdAt
        FROM experiment_reservation r JOIN experiment_task t ON t.id=r.task_id AND t.deleted=0
        JOIN sys_user teacher ON teacher.id=r.teacher_id AND teacher.deleted=0 JOIN lab_room room ON room.id=r.room_id AND room.deleted=0
        LEFT JOIN teaching_class tc ON tc.id=r.class_id AND tc.deleted=0
        WHERE r.deleted=0 AND (
          (#{scope}='teacher' AND r.teacher_id=#{userId}) OR
          (#{scope}='student' AND EXISTS (SELECT 1 FROM course_class cc JOIN student_class sc ON sc.class_id=cc.class_id AND sc.status='active' AND sc.deleted=0 WHERE cc.course_id=t.course_id AND cc.status='active' AND cc.deleted=0 AND sc.student_id=#{userId} AND (r.class_id IS NULL OR sc.class_id=r.class_id))) OR
          (#{scope}='manager' AND room.manager_id=#{userId}) OR #{scope}='all'
        ) AND (#{status} IS NULL OR r.status=#{status})
          AND (#{startFrom} IS NULL OR r.start_time >= #{startFrom})
          AND (#{startTo} IS NULL OR r.start_time <= #{startTo})
        ORDER BY r.start_time DESC,r.id DESC LIMIT #{limit} OFFSET #{offset}
        """)
    List<Map<String,Object>> myPage(@Param("scope") String scope,@Param("userId") Long userId,
                                    @Param("status") String status,@Param("startFrom") LocalDateTime startFrom,
                                    @Param("startTo") LocalDateTime startTo,@Param("offset") long offset,@Param("limit") int limit);

    @Select("""
        SELECT COUNT(*) FROM experiment_reservation r JOIN experiment_task t ON t.id=r.task_id AND t.deleted=0
        JOIN lab_room room ON room.id=r.room_id AND room.deleted=0 WHERE r.deleted=0 AND (
          (#{scope}='teacher' AND r.teacher_id=#{userId}) OR
          (#{scope}='student' AND EXISTS (SELECT 1 FROM course_class cc JOIN student_class sc ON sc.class_id=cc.class_id AND sc.status='active' AND sc.deleted=0 WHERE cc.course_id=t.course_id AND cc.status='active' AND cc.deleted=0 AND sc.student_id=#{userId} AND (r.class_id IS NULL OR sc.class_id=r.class_id))) OR
          (#{scope}='manager' AND room.manager_id=#{userId}) OR #{scope}='all'
        ) AND (#{status} IS NULL OR r.status=#{status})
          AND (#{startFrom} IS NULL OR r.start_time >= #{startFrom})
          AND (#{startTo} IS NULL OR r.start_time <= #{startTo})
        """)
    long myCount(@Param("scope") String scope,@Param("userId") Long userId,@Param("status") String status,
                 @Param("startFrom") LocalDateTime startFrom,@Param("startTo") LocalDateTime startTo);

    @Select("""
        SELECT id,reservation_no reservationNo,task_id taskId,teacher_id teacherId,class_id classId,room_id roomId,
          room_reservation_id roomReservationId,
          start_time startTime,end_time endTime,student_count studentCount,status,apply_reason applyReason,
          approve_user_id approveUserId,approve_time approveTime,approve_comment approveComment,version
        FROM experiment_reservation WHERE id=#{id} AND deleted=0 FOR UPDATE
        """)
    Map<String,Object> lockReservation(@Param("id") Long id);

    @Select("""
        SELECT COUNT(*) FROM experiment_reservation r JOIN experiment_task t ON t.id=r.task_id AND t.deleted=0
        JOIN course_class cc ON cc.course_id=t.course_id AND cc.status='active' AND cc.deleted=0
        JOIN student_class sc ON sc.class_id=cc.class_id AND sc.status='active' AND sc.deleted=0
        WHERE r.id=#{reservationId} AND r.deleted=0 AND sc.student_id=#{studentId}
          AND (r.class_id IS NULL OR sc.class_id=r.class_id)
        """)
    int studentCanView(@Param("reservationId") Long reservationId,@Param("studentId") Long studentId);

    @Select("""
        SELECT COUNT(*) FROM experiment_reservation r JOIN lab_room room ON room.id=r.room_id AND room.deleted=0
        WHERE r.status='pending' AND r.deleted=0 AND (#{all}=1 OR room.manager_id=#{userId})
        """)
    long pendingCount(@Param("all") boolean all,@Param("userId") Long userId);

    @Select("""
        SELECT r.id,r.reservation_no reservationNo,r.task_id taskId,t.title taskTitle,r.teacher_id teacherId,
          teacher.real_name teacherName,r.class_id classId,tc.class_name className,r.room_id roomId,room.name roomName,
          r.room_reservation_id roomReservationId,r.start_time startTime,r.end_time endTime,
          r.student_count studentCount,r.status,r.apply_reason applyReason,r.created_at createdAt
        FROM experiment_reservation r JOIN experiment_task t ON t.id=r.task_id AND t.deleted=0
        JOIN sys_user teacher ON teacher.id=r.teacher_id AND teacher.deleted=0 JOIN lab_room room ON room.id=r.room_id AND room.deleted=0
        LEFT JOIN teaching_class tc ON tc.id=r.class_id AND tc.deleted=0
        WHERE r.status='pending' AND r.deleted=0 AND (#{all}=1 OR room.manager_id=#{userId})
        ORDER BY r.created_at,r.id LIMIT #{limit} OFFSET #{offset}
        """)
    List<Map<String,Object>> pendingPage(@Param("all") boolean all,@Param("userId") Long userId,
                                         @Param("offset") long offset,@Param("limit") int limit);

    @Select("SELECT equipment_id equipmentId,quantity FROM reservation_equipment WHERE reservation_id=#{reservationId} AND deleted=0 ORDER BY equipment_id")
    List<Map<String,Object>> reservationEquipments(@Param("reservationId") Long reservationId);

    @Select("""
        SELECT re.id,re.equipment_id equipmentId,e.asset_no assetNo,e.name equipmentName,e.status equipmentStatus,re.quantity
        FROM reservation_equipment re JOIN lab_equipment e ON e.id=re.equipment_id AND e.deleted=0
        WHERE re.reservation_id=#{reservationId} AND re.deleted=0 ORDER BY re.id
        """)
    List<Map<String,Object>> equipmentDetails(@Param("reservationId") Long reservationId);

    @Update("""
        UPDATE experiment_reservation SET status=#{status},approve_user_id=#{userId},approve_time=NOW(),
          approve_comment=#{comment},updated_at=NOW(),updated_by=#{userId},version=version+1
        WHERE id=#{id} AND status='pending' AND deleted=0
        """)
    int decide(@Param("id") Long id,@Param("status") String status,@Param("comment") String comment,@Param("userId") Long userId);

    @Update("""
        UPDATE experiment_reservation SET status='approved',room_reservation_id=#{roomReservationId},
          approve_user_id=#{userId},approve_time=NOW(),approve_comment=#{comment},updated_at=NOW(),updated_by=#{userId},version=version+1
        WHERE id=#{id} AND status='pending' AND room_reservation_id IS NULL AND deleted=0
        """)
    int approveAndLink(@Param("id") Long id,@Param("roomReservationId") Long roomReservationId,
                       @Param("comment") String comment,@Param("userId") Long userId);

    @Select("SELECT COUNT(*) FROM experiment_process WHERE reservation_id=#{reservationId} AND status IN ('running','completed','interrupted') AND deleted=0")
    int startedProcessCount(@Param("reservationId") Long reservationId);

    @Update("""
        UPDATE experiment_reservation SET status='cancelled',approve_comment=#{comment},updated_at=NOW(),
          updated_by=#{userId},version=version+1 WHERE id=#{id} AND status IN ('pending','approved') AND deleted=0
        """)
    int cancel(@Param("id") Long id,@Param("comment") String comment,@Param("userId") Long userId);
}
