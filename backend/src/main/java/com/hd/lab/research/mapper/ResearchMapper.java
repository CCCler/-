package com.hd.lab.research.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface ResearchMapper {

    @Insert("""
        INSERT INTO research_project
        (project_no, name, leader_id, start_date, end_date, status, created_by, updated_by, deleted)
        VALUES
        (#{projectNo}, #{name}, #{leaderId}, #{startDate}, #{endDate}, #{status}, #{operatorId}, #{operatorId}, 0)
        """)
    int insertProject(@Param("projectNo") String projectNo,
                      @Param("name") String name,
                      @Param("leaderId") Long leaderId,
                      @Param("startDate") LocalDate startDate,
                      @Param("endDate") LocalDate endDate,
                      @Param("status") String status,
                      @Param("operatorId") Long operatorId);

    @Select("""
        SELECT p.id,
               p.project_no AS projectNo,
               p.name AS projectName,
               COALESCE(u.real_name, CONCAT('USER-', p.leader_id)) AS leader,
               CONCAT(COALESCE(DATE_FORMAT(p.start_date, '%Y.%m'), '-'), '-', COALESCE(DATE_FORMAT(p.end_date, '%Y.%m'), '-')) AS period,
               p.status
        FROM research_project p
        LEFT JOIN sys_user u ON u.id = p.leader_id
        WHERE p.deleted = 0 AND p.project_no = #{projectNo}
        """)
    Map<String, Object> selectProjectByNo(@Param("projectNo") String projectNo);

    @Select("""
        SELECT p.id, p.project_no AS projectNo, p.name AS projectName,
               COALESCE(u.real_name, CONCAT('USER-', p.leader_id)) AS leader,
               CONCAT(COALESCE(DATE_FORMAT(p.start_date, '%Y.%m'), '-'), '-', COALESCE(DATE_FORMAT(p.end_date, '%Y.%m'), '-')) AS period,
               p.status
        FROM research_project p
        LEFT JOIN sys_user u ON u.id = p.leader_id
        WHERE p.deleted = 0
        ORDER BY p.id DESC
        """)
    List<Map<String, Object>> selectProjects();

    @Select("""
        SELECT id, project_no AS projectNo, name AS projectName
        FROM research_project
        WHERE deleted = 0
        ORDER BY id DESC
        """)
    List<Map<String, Object>> selectProjectOptions();

    @Select("""
        SELECT id
        FROM research_project
        WHERE deleted = 0 AND project_no = #{projectNo}
        """)
    Long selectProjectIdByNo(@Param("projectNo") String projectNo);

    @Select("""
        SELECT project_no
        FROM research_project
        WHERE deleted = 0 AND id = #{projectId}
        """)
    String selectProjectNoById(@Param("projectId") Long projectId);

    @Select("""
        SELECT COUNT(1)
        FROM research_project
        WHERE deleted = 0 AND id = #{projectId}
        """)
    long countProjectById(@Param("projectId") Long projectId);

    @Insert("""
        INSERT INTO research_activity
        (activity_no, project_id, title, start_time, end_time, status, created_by, updated_by, deleted)
        VALUES
        (#{activityNo}, #{projectId}, #{title}, #{startTime}, #{endTime}, 'pending', #{operatorId}, #{operatorId}, 0)
        """)
    int insertActivity(@Param("activityNo") String activityNo,
                       @Param("projectId") Long projectId,
                       @Param("title") String title,
                       @Param("startTime") LocalDateTime startTime,
                       @Param("endTime") LocalDateTime endTime,
                       @Param("operatorId") Long operatorId);

    @Insert("""
        INSERT INTO activity_resource
        (activity_id, resource_name, resource_type, occupied_at, created_by, updated_by, deleted)
        VALUES
        ((SELECT id FROM research_activity WHERE activity_no = #{activityNo}),
         #{resourceName}, #{resourceType}, #{occupiedAt}, #{operatorId}, #{operatorId}, 0)
        """)
    int insertActivityResource(@Param("activityNo") String activityNo,
                               @Param("resourceName") String resourceName,
                               @Param("resourceType") String resourceType,
                               @Param("occupiedAt") LocalDateTime occupiedAt,
                               @Param("operatorId") Long operatorId);

    @Select("""
        SELECT a.id,
               a.activity_no AS activityNo,
               p.project_no AS projectNo,
               a.title AS activityName,
               a.status,
               DATE_FORMAT(a.created_at, '%Y-%m-%d %H:%i') AS createdAt,
               DATE_FORMAT(a.start_time, '%Y-%m-%d %H:%i') AS scheduledAt
        FROM research_activity a
        INNER JOIN research_project p ON p.id = a.project_id
        WHERE a.deleted = 0 AND a.activity_no = #{activityNo}
        """)
    Map<String, Object> selectActivityByNo(@Param("activityNo") String activityNo);

    @Select("""
        SELECT resource_name
        FROM activity_resource
        WHERE deleted = 0
          AND activity_id = #{activityId}
        ORDER BY id
        """)
    List<String> selectResourceNamesByActivityId(@Param("activityId") Long activityId);

    @Update("""
        UPDATE research_activity
        SET status = #{status},
            approve_user_id = #{operatorId},
            approve_time = NOW(),
            approve_comment = #{comment},
            updated_by = #{operatorId},
            updated_at = NOW()
        WHERE deleted = 0 AND id = #{id} AND status = 'pending'
        """)
    int approveActivity(@Param("id") Long id,
                        @Param("status") String status,
                        @Param("comment") String comment,
                        @Param("operatorId") Long operatorId);

    @Select("""
        SELECT a.id,
               a.activity_no AS activityNo,
               p.project_no AS projectNo,
               a.title AS activityName,
               a.status,
               DATE_FORMAT(a.start_time, '%Y-%m-%d %H:%i') AS scheduledAt
        FROM research_activity a
        INNER JOIN research_project p ON p.id = a.project_id
        WHERE a.deleted = 0 AND a.id = #{id}
        """)
    Map<String, Object> selectActivityById(@Param("id") Long id);

    @Select("""
        SELECT a.id, a.activity_no AS activityNo, p.project_no AS projectNo,
               a.title AS activityName, a.status,
               DATE_FORMAT(a.created_at, '%Y-%m-%d %H:%i') AS createdAt,
               DATE_FORMAT(a.start_time, '%Y-%m-%d %H:%i') AS scheduledAt,
               DATE_FORMAT(a.end_time, '%Y-%m-%d %H:%i') AS endedAt,
               COALESCE(u.real_name, '') AS approver,
               DATE_FORMAT(a.approve_time, '%Y-%m-%d %H:%i') AS approvedAt,
               a.approve_comment AS approveComment
        FROM research_activity a
        INNER JOIN research_project p ON p.id = a.project_id
        LEFT JOIN sys_user u ON u.id = a.approve_user_id
        WHERE a.deleted = 0
        ORDER BY a.created_at DESC, a.id DESC
        """)
    List<Map<String, Object>> selectActivities();

    @Select("""
        SELECT status
        FROM research_activity
        WHERE deleted = 0 AND id = #{id}
        """)
    String selectActivityStatusById(@Param("id") Long id);

    @Insert("""
        INSERT INTO research_output
        (output_no, project_id, title, output_type, file_id, status, created_by, updated_by, deleted)
        VALUES
        (#{outputNo}, #{projectId}, #{title}, #{outputType}, #{fileId}, #{status}, #{operatorId}, #{operatorId}, 0)
        """)
    int insertOutput(@Param("outputNo") String outputNo,
                     @Param("projectId") Long projectId,
                     @Param("title") String title,
                     @Param("outputType") String outputType,
                     @Param("fileId") Long fileId,
                     @Param("status") String status,
                     @Param("operatorId") Long operatorId);

    @Select("""
        SELECT o.id,
               o.output_no AS outputNo,
               p.project_no AS projectNo,
               o.title,
               o.output_type AS outputType,
               o.status
        FROM research_output o
        INNER JOIN research_project p ON p.id = o.project_id
        WHERE o.deleted = 0 AND o.output_no = #{outputNo}
        """)
    Map<String, Object> selectOutputByNo(@Param("outputNo") String outputNo);

    @Select("""
        SELECT o.id, o.output_no AS outputNo, p.project_no AS projectNo,
               o.title, o.output_type AS outputType, o.file_id AS fileId, o.status,
               DATE_FORMAT(o.archived_at, '%Y-%m-%d %H:%i') AS archivedAt
        FROM research_output o
        INNER JOIN research_project p ON p.id = o.project_id
        WHERE o.deleted = 0
        ORDER BY o.id DESC
        """)
    List<Map<String, Object>> selectOutputs();

    @Select("""
        SELECT COUNT(1)
        FROM research_minutes
        WHERE deleted = 0 AND activity_id = #{activityId}
        """)
    long countMinutesByActivityId(@Param("activityId") Long activityId);

    @Insert("""
        INSERT INTO research_minutes
        (activity_id, title, content, file_id, created_by, updated_by, deleted)
        VALUES (#{activityId}, #{title}, #{content}, #{fileId}, #{operatorId}, #{operatorId}, 0)
        """)
    int insertMinutes(@Param("activityId") Long activityId,
                      @Param("title") String title,
                      @Param("content") String content,
                      @Param("fileId") Long fileId,
                      @Param("operatorId") Long operatorId);

    @Select("""
        SELECT m.id, a.activity_no AS activityNo, a.title AS activityName,
               m.title, m.content, m.file_id AS fileId,
               COALESCE(u.real_name, CONCAT('USER-', m.created_by)) AS recorder,
               DATE_FORMAT(m.created_at, '%Y-%m-%d %H:%i') AS createdAt
        FROM research_minutes m
        INNER JOIN research_activity a ON a.id = m.activity_id
        LEFT JOIN sys_user u ON u.id = m.created_by
        WHERE m.deleted = 0
        ORDER BY m.id DESC
        """)
    List<Map<String, Object>> selectMinutes();

    @Select("""
        SELECT m.id, a.activity_no AS activityNo, a.title AS activityName,
               m.title, m.content, m.file_id AS fileId,
               COALESCE(u.real_name, CONCAT('USER-', m.created_by)) AS recorder,
               DATE_FORMAT(m.created_at, '%Y-%m-%d %H:%i') AS createdAt
        FROM research_minutes m
        INNER JOIN research_activity a ON a.id = m.activity_id
        LEFT JOIN sys_user u ON u.id = m.created_by
        WHERE m.deleted = 0 AND m.activity_id = #{activityId}
        """)
    Map<String, Object> selectMinutesByActivityId(@Param("activityId") Long activityId);
}
