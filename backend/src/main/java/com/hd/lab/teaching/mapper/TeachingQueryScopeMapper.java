package com.hd.lab.teaching.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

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
}

