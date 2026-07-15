package com.hd.lab.teaching.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

public interface TeachingQueryScopeMapper {

    @Select("SELECT id FROM course WHERE teacher_id=#{userId} AND deleted=0")
    List<Long> selectCourseIdsByTeacher(@Param("userId") Long userId);

    @Select("""
        SELECT t.id
        FROM experiment_task t
        INNER JOIN course c ON c.id=t.course_id AND c.deleted=0
        WHERE t.deleted=0 AND c.teacher_id=#{userId}
        """)
    List<Long> selectTaskIdsByTeacher(@Param("userId") Long userId);

    @Select("""
        SELECT DISTINCT c.id
        FROM course c
        INNER JOIN course_class cc ON cc.course_id=c.id AND cc.deleted=0 AND cc.status='active'
        INNER JOIN student_class sc ON sc.class_id=cc.class_id AND sc.deleted=0 AND sc.status='active'
        WHERE c.deleted=0 AND sc.student_id=#{userId}
        UNION
        SELECT DISTINCT t.course_id
        FROM experiment_submission s
        INNER JOIN experiment_task t ON t.id=s.task_id AND t.deleted=0
        WHERE s.deleted=0 AND s.student_id=#{userId}
        """)
    List<Long> selectCourseIdsVisibleToStudent(@Param("userId") Long userId);

    @Select("""
        SELECT DISTINCT t.id
        FROM experiment_task t
        INNER JOIN course_class cc ON cc.course_id=t.course_id AND cc.deleted=0 AND cc.status='active'
        INNER JOIN student_class sc ON sc.class_id=cc.class_id AND sc.deleted=0 AND sc.status='active'
        WHERE t.deleted=0 AND sc.student_id=#{userId}
          AND t.status IN ('published','in_progress','closed','archived')
        UNION
        SELECT DISTINCT s.task_id
        FROM experiment_submission s
        INNER JOIN experiment_task t ON t.id=s.task_id AND t.deleted=0
        WHERE s.deleted=0 AND s.student_id=#{userId}
        """)
    List<Long> selectTaskIdsVisibleToStudent(@Param("userId") Long userId);

    @Select("""
        SELECT s.id
        FROM experiment_submission s
        INNER JOIN experiment_task t ON t.id=s.task_id AND t.deleted=0
        INNER JOIN course c ON c.id=t.course_id AND c.deleted=0
        WHERE s.deleted=0 AND c.teacher_id=#{userId}
        """)
    List<Long> selectSubmissionIdsByTeacher(@Param("userId") Long userId);

    @Select("SELECT id FROM experiment_submission WHERE student_id=#{userId} AND deleted=0")
    List<Long> selectSubmissionIdsByStudent(@Param("userId") Long userId);

    @Select("""
        SELECT tc.id,tc.class_code classCode,tc.class_name className,tc.grade,tc.major,tc.status
        FROM course_class cc
        JOIN teaching_class tc ON tc.id=cc.class_id AND tc.deleted=0 AND tc.status='enabled'
        WHERE cc.course_id=#{courseId} AND cc.deleted=0 AND cc.status='active'
        ORDER BY tc.grade DESC,tc.major,tc.class_name,tc.id
        """)
    List<Map<String, Object>> selectActiveClassesByCourse(@Param("courseId") Long courseId);

    @Select("""
        SELECT id,class_code classCode,class_name className,grade,major,status
        FROM teaching_class
        WHERE deleted=0 AND status='enabled'
        ORDER BY grade DESC,major,class_name,id
        """)
    List<Map<String, Object>> selectEnabledClasses();

    @Update("""
        UPDATE course_class
        SET status='inactive',deleted=1,updated_by=#{userId},updated_at=NOW()
        WHERE course_id=#{courseId} AND deleted=0
        """)
    int deactivateCourseClasses(@Param("courseId") Long courseId, @Param("userId") Long userId);

    @Insert("""
        INSERT INTO course_class(course_id,class_id,status,created_at,updated_at,created_by,updated_by,deleted)
        VALUES (#{courseId},#{classId},'active',NOW(),NOW(),#{userId},#{userId},0)
        ON DUPLICATE KEY UPDATE status='active',deleted=0,updated_by=VALUES(updated_by),updated_at=NOW()
        """)
    int upsertCourseClass(@Param("courseId") Long courseId, @Param("classId") Long classId, @Param("userId") Long userId);

    @Select("""
        SELECT id,real_name label
        FROM sys_user
        WHERE deleted=0 AND status='enabled' AND user_type='teacher'
        ORDER BY real_name,id
        """)
    List<Map<String, Object>> selectTeacherOptions();

    @Select("""
        SELECT id,CONCAT(COALESCE(room_code,''),' · ',name) label
        FROM lab_room
        WHERE deleted=0
        ORDER BY room_code,name,id
        """)
    List<Map<String, Object>> selectRoomOptions();

    @Select("""
        SELECT id,CONCAT(COALESCE(asset_no,''),' · ',name) label
        FROM lab_equipment
        WHERE deleted=0
        ORDER BY asset_no,name,id
        """)
    List<Map<String, Object>> selectEquipmentOptions();
}
