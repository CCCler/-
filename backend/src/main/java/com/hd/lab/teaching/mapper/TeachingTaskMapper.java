package com.hd.lab.teaching.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface TeachingTaskMapper {

    String TASK_SCOPE = """
        <if test='scope == "teacher"'> AND c.teacher_id = #{userId} </if>
        <if test='scope == "student"'>
          AND t.status IN ('published','in_progress','closed','archived')
          AND (EXISTS (
            SELECT 1 FROM course_class cc
            JOIN student_class sc ON sc.class_id=cc.class_id AND sc.deleted=0 AND sc.status='active'
            WHERE cc.course_id=t.course_id AND cc.deleted=0 AND cc.status='active' AND sc.student_id=#{userId}
          ) OR EXISTS (
            SELECT 1 FROM experiment_submission es
            WHERE es.task_id=t.id AND es.student_id=#{userId} AND es.deleted=0
          ))
        </if>
        <if test='scope == "none"'> AND 1=0 </if>
        """;

    String FILTERS = """
        <if test='courseId != null'> AND t.course_id=#{courseId} </if>
        <if test='status != null and status != ""'> AND t.status=#{status} </if>
        <if test='keyword != null and keyword != ""'>
          AND (t.task_no LIKE CONCAT('%',#{keyword},'%') OR t.title LIKE CONCAT('%',#{keyword},'%') OR c.name LIKE CONCAT('%',#{keyword},'%'))
        </if>
        """;

    @Select("<script>SELECT COUNT(*) FROM experiment_task t JOIN course c ON c.id=t.course_id AND c.deleted=0 " +
        "WHERE t.deleted=0 " + TASK_SCOPE + FILTERS + "</script>")
    long count(@Param("keyword") String keyword, @Param("courseId") Long courseId, @Param("status") String status,
               @Param("userId") Long userId, @Param("scope") String scope);

    @Select("<script>SELECT t.id,t.task_no taskNo,t.course_id courseId,c.course_code courseCode,c.name courseName," +
        "t.title,t.room_id roomId,r.name roomName,t.deadline,t.status,t.created_at createdAt,t.updated_at updatedAt " +
        "FROM experiment_task t JOIN course c ON c.id=t.course_id AND c.deleted=0 " +
        "LEFT JOIN lab_room r ON r.id=t.room_id AND r.deleted=0 WHERE t.deleted=0 " + TASK_SCOPE + FILTERS +
        " ORDER BY t.created_at DESC,t.id DESC LIMIT #{limit} OFFSET #{offset}</script>")
    List<Map<String, Object>> page(@Param("keyword") String keyword, @Param("courseId") Long courseId,
                                   @Param("status") String status, @Param("userId") Long userId,
                                   @Param("scope") String scope, @Param("offset") long offset,
                                   @Param("limit") int limit);

    @Select("""
        SELECT t.id,t.task_no taskNo,t.course_id courseId,c.course_code courseCode,c.name courseName,
          c.teacher_id teacherId,t.title,t.room_id roomId,r.name roomName,t.content,t.deadline,t.status,
          t.published_at publishedAt,t.closed_at closedAt,t.archived_at archivedAt,t.version,
          t.created_at createdAt,t.updated_at updatedAt
        FROM experiment_task t
        JOIN course c ON c.id=t.course_id AND c.deleted=0
        LEFT JOIN lab_room r ON r.id=t.room_id AND r.deleted=0
        WHERE t.id=#{id} AND t.deleted=0
        """)
    Map<String, Object> detail(@Param("id") Long id);

    @Select("""
        SELECT COUNT(*) FROM experiment_task t
        WHERE t.id=#{taskId} AND t.deleted=0
          AND t.status IN ('published','in_progress','closed','archived')
          AND (EXISTS (
            SELECT 1 FROM course_class cc JOIN student_class sc ON sc.class_id=cc.class_id AND sc.deleted=0 AND sc.status='active'
            WHERE cc.course_id=t.course_id AND cc.deleted=0 AND cc.status='active' AND sc.student_id=#{studentId}
          ) OR EXISTS (
            SELECT 1 FROM experiment_submission es WHERE es.task_id=t.id AND es.student_id=#{studentId} AND es.deleted=0
          ))
        """)
    int studentCanView(@Param("taskId") Long taskId, @Param("studentId") Long studentId);

    @Select("SELECT id,teacher_id teacherId,status FROM course WHERE id=#{id} AND deleted=0")
    Map<String, Object> course(@Param("id") Long id);

    @Select("SELECT COUNT(*) FROM lab_room WHERE id=#{roomId} AND deleted=0")
    int roomExists(@Param("roomId") Long roomId);

    @Select("SELECT COUNT(*) FROM course_class WHERE course_id=#{courseId} AND status='active' AND deleted=0")
    int activeClassCount(@Param("courseId") Long courseId);

    @Insert("""
        INSERT INTO experiment_task(task_no,course_id,title,room_id,content,deadline,status,version,
          created_at,updated_at,created_by,updated_by,deleted)
        VALUES (#{taskNo},#{courseId},#{title},#{roomId},#{content},#{deadline},'draft',0,NOW(),NOW(),#{userId},#{userId},0)
        """)
    int insert(@Param("taskNo") String taskNo, @Param("courseId") Long courseId, @Param("title") String title,
               @Param("roomId") Long roomId, @Param("content") String content,
               @Param("deadline") LocalDateTime deadline, @Param("userId") Long userId);

    @Select("SELECT id FROM experiment_task WHERE task_no=#{taskNo} AND deleted=0")
    Long idByTaskNo(@Param("taskNo") String taskNo);

    @Update("""
        UPDATE experiment_task SET title=#{title},room_id=#{roomId},content=#{content},deadline=#{deadline},
          updated_by=#{userId},updated_at=NOW(),version=COALESCE(version,0)+1
        WHERE id=#{id} AND status='draft' AND deleted=0
        """)
    int updateDraft(@Param("id") Long id, @Param("title") String title, @Param("roomId") Long roomId,
                    @Param("content") String content, @Param("deadline") LocalDateTime deadline,
                    @Param("userId") Long userId);

    @Update("""
        UPDATE experiment_task SET content=#{content},updated_by=#{userId},updated_at=NOW(),version=COALESCE(version,0)+1
        WHERE id=#{id} AND status='published' AND deleted=0
        """)
    int updatePublishedContent(@Param("id") Long id, @Param("content") String content, @Param("userId") Long userId);

    @Update("""
        UPDATE experiment_task SET status='published',published_at=NOW(),updated_by=#{userId},updated_at=NOW(),version=COALESCE(version,0)+1
        WHERE id=#{id} AND status='draft' AND deleted=0
        """)
    int publish(@Param("id") Long id, @Param("userId") Long userId);

    @Update("""
        UPDATE experiment_task SET status='closed',closed_at=NOW(),updated_by=#{userId},updated_at=NOW(),version=COALESCE(version,0)+1
        WHERE id=#{id} AND status IN ('published','in_progress') AND deleted=0
        """)
    int close(@Param("id") Long id, @Param("userId") Long userId);

    @Update("""
        UPDATE experiment_task SET status='archived',archived_at=NOW(),updated_by=#{userId},updated_at=NOW(),version=COALESCE(version,0)+1
        WHERE id=#{id} AND status='closed' AND deleted=0
        """)
    int archive(@Param("id") Long id, @Param("userId") Long userId);

    @Select("SELECT COUNT(*) FROM experiment_process WHERE task_id=#{taskId} AND deleted=0 AND status IN ('planned','ready','in_progress','suspended','running')")
    int activeProcessCount(@Param("taskId") Long taskId);

    @Select("SELECT COUNT(*) FROM experiment_submission WHERE task_id=#{taskId} AND deleted=0 AND status!='reviewed'")
    int unreviewedSubmissionCount(@Param("taskId") Long taskId);

    @Select("""
        SELECT a.id,a.file_id fileId,f.file_name fileName,f.file_type fileType,f.file_size fileSize
        FROM experiment_task_attachment a JOIN file_resource f ON f.id=a.file_id
        WHERE a.task_id=#{taskId} AND a.deleted=0 ORDER BY a.sort_order,a.id
        """)
    List<Map<String, Object>> attachments(@Param("taskId") Long taskId);

    @Select("SELECT id,uploader_id uploaderId FROM file_resource WHERE id=#{fileId}")
    Map<String, Object> file(@Param("fileId") Long fileId);

    @Update("UPDATE experiment_task_attachment SET deleted=1,updated_by=#{userId},updated_at=NOW() WHERE task_id=#{taskId} AND deleted=0")
    int clearAttachments(@Param("taskId") Long taskId, @Param("userId") Long userId);

    @Insert("INSERT INTO experiment_task_attachment(task_id,file_id,sort_order,created_by,updated_by,deleted) VALUES (#{taskId},#{fileId},#{sortOrder},#{userId},#{userId},0) ON DUPLICATE KEY UPDATE deleted=0,sort_order=VALUES(sort_order),updated_by=VALUES(updated_by),updated_at=NOW()")
    int addAttachment(@Param("taskId") Long taskId, @Param("fileId") Long fileId,
                      @Param("sortOrder") int sortOrder, @Param("userId") Long userId);

    @Select("""
        SELECT e.id,e.equipment_id equipmentId,le.name equipmentName,
          COALESCE(e.equipment_type,le.equipment_type) equipmentType,e.required_quantity requiredQuantity,e.remark
        FROM experiment_task_equipment e LEFT JOIN lab_equipment le ON le.id=e.equipment_id AND le.deleted=0
        WHERE e.task_id=#{taskId} AND e.deleted=0 ORDER BY e.id
        """)
    List<Map<String, Object>> equipmentRequirements(@Param("taskId") Long taskId);

    @Select("SELECT COUNT(*) FROM lab_equipment WHERE id=#{equipmentId} AND deleted=0")
    int equipmentExists(@Param("equipmentId") Long equipmentId);

    @Update("UPDATE experiment_task_equipment SET deleted=1,updated_by=#{userId},updated_at=NOW() WHERE task_id=#{taskId} AND deleted=0")
    int clearEquipment(@Param("taskId") Long taskId, @Param("userId") Long userId);

    @Insert("""
        INSERT INTO experiment_task_equipment(task_id,equipment_id,equipment_type,required_quantity,remark,created_by,updated_by,deleted)
        VALUES (#{taskId},#{equipmentId},#{equipmentType},#{quantity},#{remark},#{userId},#{userId},0)
        """)
    int addEquipment(@Param("taskId") Long taskId, @Param("equipmentId") Long equipmentId,
                     @Param("equipmentType") String equipmentType, @Param("quantity") int quantity,
                     @Param("remark") String remark, @Param("userId") Long userId);
}
