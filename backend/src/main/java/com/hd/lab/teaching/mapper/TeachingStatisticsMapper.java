package com.hd.lab.teaching.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface TeachingStatisticsMapper {
    String TASK_SCOPE = " AND (#{scope}='all' OR (#{scope}='teacher' AND c.teacher_id=#{userId}) OR " +
        "(#{scope}='student' AND EXISTS (SELECT 1 FROM course_class cc JOIN student_class sc ON sc.class_id=cc.class_id AND sc.deleted=0 AND sc.status='active' WHERE cc.course_id=t.course_id AND cc.deleted=0 AND cc.status='active' AND sc.student_id=#{userId})) OR " +
        "(#{scope}='manager' AND room.manager_id=#{userId})) ";

    @Select({"<script>", "SELECT t.status label,COUNT(*) value FROM experiment_task t JOIN course c ON c.id=t.course_id LEFT JOIN lab_room room ON room.id=t.room_id WHERE t.deleted=0 AND c.deleted=0", TASK_SCOPE,
        "<if test='courseId!=null'> AND t.course_id=#{courseId}</if><if test='taskId!=null'> AND t.id=#{taskId}</if><if test='teacherId!=null'> AND c.teacher_id=#{teacherId}</if><if test='roomId!=null'> AND t.room_id=#{roomId}</if>",
        "<if test='classId!=null'> AND EXISTS (SELECT 1 FROM course_class cc WHERE cc.course_id=t.course_id AND cc.class_id=#{classId} AND cc.deleted=0 AND cc.status='active')</if>",
        "<if test='startTime!=null'> AND t.created_at&gt;=#{startTime}</if><if test='endTime!=null'> AND t.created_at&lt;#{endTime}</if> GROUP BY t.status ORDER BY t.status", "</script>"})
    List<Map<String,Object>> tasks(@Param("scope") String scope,@Param("userId") Long userId,@Param("courseId") Long courseId,@Param("classId") Long classId,@Param("taskId") Long taskId,@Param("teacherId") Long teacherId,@Param("roomId") Long roomId,@Param("startTime") LocalDateTime startTime,@Param("endTime") LocalDateTime endTime);

    @Select({"<script>", "SELECT s.status label,COUNT(*) value FROM experiment_submission s JOIN experiment_task t ON t.id=s.task_id JOIN course c ON c.id=t.course_id LEFT JOIN lab_room room ON room.id=t.room_id WHERE s.deleted=0 AND t.deleted=0", TASK_SCOPE,
        "<if test='scope==\"student\"'> AND s.student_id=#{userId}</if><if test='courseId!=null'> AND t.course_id=#{courseId}</if><if test='taskId!=null'> AND t.id=#{taskId}</if><if test='teacherId!=null'> AND c.teacher_id=#{teacherId}</if><if test='roomId!=null'> AND t.room_id=#{roomId}</if>",
        "<if test='classId!=null'> AND EXISTS (SELECT 1 FROM student_class sc WHERE sc.student_id=s.student_id AND sc.class_id=#{classId} AND sc.deleted=0 AND sc.status='active')</if>",
        "<if test='startTime!=null'> AND s.submitted_at&gt;=#{startTime}</if><if test='endTime!=null'> AND s.submitted_at&lt;#{endTime}</if> GROUP BY s.status ORDER BY s.status", "</script>"})
    List<Map<String,Object>> submissions(@Param("scope") String scope,@Param("userId") Long userId,@Param("courseId") Long courseId,@Param("classId") Long classId,@Param("taskId") Long taskId,@Param("teacherId") Long teacherId,@Param("roomId") Long roomId,@Param("startTime") LocalDateTime startTime,@Param("endTime") LocalDateTime endTime);

    @Select({"<script>", "SELECT CASE WHEN s.score IS NULL THEN 'ungraded' WHEN s.score&gt;=90 THEN '90-100' WHEN s.score&gt;=80 THEN '80-89' WHEN s.score&gt;=70 THEN '70-79' WHEN s.score&gt;=60 THEN '60-69' ELSE '0-59' END label,COUNT(*) value,COALESCE(AVG(s.score),0) average,MAX(s.score) highest,MIN(s.score) lowest FROM experiment_submission s JOIN experiment_task t ON t.id=s.task_id JOIN course c ON c.id=t.course_id LEFT JOIN lab_room room ON room.id=t.room_id WHERE s.deleted=0", TASK_SCOPE,
        "<if test='scope==\"student\"'> AND s.student_id=#{userId}</if><if test='courseId!=null'> AND t.course_id=#{courseId}</if><if test='taskId!=null'> AND t.id=#{taskId}</if><if test='teacherId!=null'> AND c.teacher_id=#{teacherId}</if><if test='startTime!=null'> AND s.submitted_at&gt;=#{startTime}</if><if test='endTime!=null'> AND s.submitted_at&lt;#{endTime}</if> GROUP BY label ORDER BY label", "</script>"})
    List<Map<String,Object>> scores(@Param("scope") String scope,@Param("userId") Long userId,@Param("courseId") Long courseId,@Param("taskId") Long taskId,@Param("teacherId") Long teacherId,@Param("startTime") LocalDateTime startTime,@Param("endTime") LocalDateTime endTime);

    @Select({"<script>", "SELECT p.status label,COUNT(*) value FROM experiment_process p JOIN experiment_task t ON t.id=p.task_id JOIN course c ON c.id=t.course_id LEFT JOIN lab_room room ON room.id=p.room_id WHERE p.deleted=0", TASK_SCOPE,
        "<if test='scope==\"student\"'> AND p.student_id=#{userId}</if><if test='courseId!=null'> AND t.course_id=#{courseId}</if><if test='classId!=null'> AND p.class_id=#{classId}</if><if test='taskId!=null'> AND t.id=#{taskId}</if><if test='teacherId!=null'> AND c.teacher_id=#{teacherId}</if><if test='roomId!=null'> AND p.room_id=#{roomId}</if>",
        "<if test='startTime!=null'> AND p.actual_start_time&gt;=#{startTime}</if><if test='endTime!=null'> AND p.actual_start_time&lt;#{endTime}</if> GROUP BY p.status ORDER BY p.status", "</script>"})
    List<Map<String,Object>> processes(@Param("scope") String scope,@Param("userId") Long userId,@Param("courseId") Long courseId,@Param("classId") Long classId,@Param("taskId") Long taskId,@Param("teacherId") Long teacherId,@Param("roomId") Long roomId,@Param("startTime") LocalDateTime startTime,@Param("endTime") LocalDateTime endTime);

    @Select({"<script>", "SELECT CONCAT('room:',COALESCE(room.name,'未指定')) label,COUNT(*) value FROM experiment_process p JOIN experiment_task t ON t.id=p.task_id JOIN course c ON c.id=t.course_id LEFT JOIN lab_room room ON room.id=p.room_id WHERE p.deleted=0", TASK_SCOPE,
        "<if test='courseId!=null'> AND t.course_id=#{courseId}</if><if test='taskId!=null'> AND t.id=#{taskId}</if><if test='teacherId!=null'> AND c.teacher_id=#{teacherId}</if><if test='roomId!=null'> AND p.room_id=#{roomId}</if><if test='startTime!=null'> AND p.actual_start_time&gt;=#{startTime}</if><if test='endTime!=null'> AND p.actual_start_time&lt;#{endTime}</if> GROUP BY room.id,room.name",
        "UNION ALL SELECT CONCAT('equipment:',e.name) label,COUNT(*) value FROM experiment_process_equipment pe JOIN experiment_process p ON p.id=pe.process_id JOIN experiment_task t ON t.id=p.task_id JOIN course c ON c.id=t.course_id LEFT JOIN lab_room room ON room.id=p.room_id JOIN lab_equipment e ON e.id=pe.equipment_id WHERE pe.deleted=0 AND p.deleted=0", TASK_SCOPE,
        "<if test='courseId!=null'> AND t.course_id=#{courseId}</if><if test='taskId!=null'> AND t.id=#{taskId}</if><if test='teacherId!=null'> AND c.teacher_id=#{teacherId}</if><if test='roomId!=null'> AND p.room_id=#{roomId}</if><if test='equipmentId!=null'> AND pe.equipment_id=#{equipmentId}</if><if test='startTime!=null'> AND pe.created_at&gt;=#{startTime}</if><if test='endTime!=null'> AND pe.created_at&lt;#{endTime}</if> GROUP BY e.id,e.name", "</script>"})
    List<Map<String,Object>> resources(@Param("scope") String scope,@Param("userId") Long userId,@Param("courseId") Long courseId,@Param("taskId") Long taskId,@Param("teacherId") Long teacherId,@Param("roomId") Long roomId,@Param("equipmentId") Long equipmentId,@Param("startTime") LocalDateTime startTime,@Param("endTime") LocalDateTime endTime);
}
