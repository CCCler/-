package com.hd.lab.teaching.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

@Mapper
public interface TeachingSubmissionMapper {

    @Insert("""
        INSERT INTO file_resource(file_name,file_type,file_size,file_path,uploader_id,created_at)
        VALUES (#{file.fileName},#{file.fileType},#{file.fileSize},#{file.filePath},#{file.uploaderId},NOW())
        """)
    @Options(useGeneratedKeys = true, keyProperty = "file.id")
    int insertFileResource(@Param("file") Map<String,Object> file);

    @Select("""
        SELECT t.id taskId,t.title taskTitle,t.course_id courseId,t.status taskStatus,t.deadline,
          c.teacher_id teacherId,c.status courseStatus
        FROM experiment_task t JOIN course c ON c.id=t.course_id AND c.deleted=0
        WHERE t.id=#{taskId} AND t.deleted=0
        """)
    Map<String,Object> task(@Param("taskId") Long taskId);

    @Select("""
        SELECT COUNT(*) FROM experiment_task t
        WHERE t.id=#{taskId} AND t.deleted=0 AND t.status IN ('published','in_progress')
          AND EXISTS (
            SELECT 1 FROM course_class cc JOIN student_class sc
              ON sc.class_id=cc.class_id AND sc.deleted=0 AND sc.status='active'
            WHERE cc.course_id=t.course_id AND cc.deleted=0 AND cc.status='active' AND sc.student_id=#{studentId}
          )
        """)
    int studentCanSubmit(@Param("taskId") Long taskId,@Param("studentId") Long studentId);

    @Select("SELECT id FROM experiment_submission WHERE task_id=#{taskId} AND student_id=#{studentId} AND deleted=0")
    Long findByTaskAndStudent(@Param("taskId") Long taskId,@Param("studentId") Long studentId);

    @Insert("""
        INSERT INTO experiment_submission(task_id,student_id,content,file_id,status,submitted_at,current_version,is_late,
          created_at,updated_at,created_by,updated_by,deleted)
        VALUES (#{taskId},#{studentId},#{content},NULL,'submitted',NOW(),1,#{late},NOW(),NOW(),#{studentId},#{studentId},0)
        """)
    int insert(@Param("taskId") Long taskId,@Param("studentId") Long studentId,
               @Param("content") String content,@Param("late") boolean late);

    @Select("""
        SELECT s.id,s.task_id taskId,t.title taskTitle,s.student_id studentId,u.real_name studentName,
          s.content,s.status,COALESCE(s.current_version,1) currentVersion,COALESCE(s.is_late,0) isLate,
          s.submitted_at submittedAt,s.returned_at returnedAt,s.returned_by returnedBy,s.return_comment returnComment,
          s.created_at createdAt,s.updated_at updatedAt,c.teacher_id teacherId,t.deadline,t.status taskStatus
        FROM experiment_submission s
        JOIN experiment_task t ON t.id=s.task_id AND t.deleted=0
        JOIN course c ON c.id=t.course_id AND c.deleted=0
        JOIN sys_user u ON u.id=s.student_id AND u.deleted=0
        WHERE s.id=#{id} AND s.deleted=0
        """)
    Map<String,Object> detail(@Param("id") Long id);

    String FILTERS = """
        <if test='status != null and status != ""'> AND s.status=#{status} </if>
        <if test='studentId != null'> AND s.student_id=#{studentId} </if>
        <if test='keyword != null and keyword != ""'>
          AND (u.real_name LIKE CONCAT('%',#{keyword},'%') OR u.username LIKE CONCAT('%',#{keyword},'%') OR s.content LIKE CONCAT('%',#{keyword},'%'))
        </if>
        """;

    @Select("<script>SELECT COUNT(*) FROM experiment_submission s JOIN sys_user u ON u.id=s.student_id AND u.deleted=0 " +
        "WHERE s.task_id=#{taskId} AND s.deleted=0 " + FILTERS + "</script>")
    long countByTask(@Param("taskId") Long taskId,@Param("keyword") String keyword,
                     @Param("status") String status,@Param("studentId") Long studentId);

    @Select("<script>SELECT s.id,s.task_id taskId,t.title taskTitle,s.student_id studentId,u.real_name studentName," +
        "s.status,COALESCE(s.current_version,1) currentVersion,COALESCE(s.is_late,0) isLate," +
        "s.submitted_at submittedAt,s.updated_at updatedAt FROM experiment_submission s " +
        "JOIN experiment_task t ON t.id=s.task_id AND t.deleted=0 JOIN sys_user u ON u.id=s.student_id AND u.deleted=0 " +
        "WHERE s.task_id=#{taskId} AND s.deleted=0 " + FILTERS +
        " ORDER BY s.submitted_at DESC,s.id DESC LIMIT #{limit} OFFSET #{offset}</script>")
    List<Map<String,Object>> pageByTask(@Param("taskId") Long taskId,@Param("keyword") String keyword,
                                        @Param("status") String status,@Param("studentId") Long studentId,
                                        @Param("offset") long offset,@Param("limit") int limit);

    @Update("""
        UPDATE experiment_submission SET status='returned',returned_at=NOW(),returned_by=#{teacherId},
          return_comment=#{comment},updated_at=NOW(),updated_by=#{teacherId}
        WHERE id=#{id} AND status IN ('submitted','resubmitted','late_submitted','reviewing') AND deleted=0
        """)
    int markReturned(@Param("id") Long id,@Param("teacherId") Long teacherId,@Param("comment") String comment);

    @Update("""
        UPDATE experiment_submission SET content=#{content},status='resubmitted',submitted_at=NOW(),
          current_version=#{nextVersion},is_late=#{late},returned_at=NULL,returned_by=NULL,return_comment=NULL,
          updated_at=NOW(),updated_by=#{studentId}
        WHERE id=#{id} AND student_id=#{studentId} AND status='returned'
          AND COALESCE(current_version,1)=#{expectedVersion} AND deleted=0
        """)
    int resubmit(@Param("id") Long id,@Param("studentId") Long studentId,@Param("content") String content,
                 @Param("expectedVersion") int expectedVersion,@Param("nextVersion") int nextVersion,
                 @Param("late") boolean late);

    @Insert("""
        INSERT INTO submission_history(submission_id,version_no,content,status,submitted_at,is_late,
          created_at,updated_at,created_by,updated_by,deleted)
        VALUES (#{submissionId},#{versionNo},#{content},#{status},NOW(),#{late},NOW(),NOW(),#{studentId},#{studentId},0)
        """)
    int addHistory(@Param("submissionId") Long submissionId,@Param("versionNo") int versionNo,
                   @Param("content") String content,@Param("status") String status,
                   @Param("late") boolean late,@Param("studentId") Long studentId);

    @Select("""
        SELECT id,version_no versionNo,content,status,COALESCE(is_late,0) isLate,submitted_at submittedAt
        FROM submission_history WHERE submission_id=#{submissionId} AND deleted=0 ORDER BY version_no
        """)
    List<Map<String,Object>> history(@Param("submissionId") Long submissionId);

    @Select("SELECT id,uploader_id uploaderId FROM file_resource WHERE id=#{fileId}")
    Map<String,Object> file(@Param("fileId") Long fileId);

    @Select("""
        SELECT f.id,f.file_name fileName,f.file_type fileType,f.file_size fileSize,f.file_path filePath,
          s.id submissionId,s.student_id studentId,c.teacher_id teacherId
        FROM file_resource f
        JOIN experiment_submission_file sf ON sf.file_id=f.id AND sf.deleted=0
        JOIN experiment_submission s ON s.id=sf.submission_id AND s.deleted=0
        JOIN experiment_task t ON t.id=s.task_id AND t.deleted=0
        JOIN course c ON c.id=t.course_id AND c.deleted=0
        WHERE f.id=#{fileId} AND s.id=#{submissionId}
        LIMIT 1
        """)
    Map<String,Object> downloadableFile(@Param("submissionId") Long submissionId, @Param("fileId") Long fileId);

    @Insert("""
        INSERT INTO experiment_submission_file(submission_id,version_no,file_id,sort_order,created_by,updated_by,deleted)
        VALUES (#{submissionId},#{versionNo},#{fileId},#{sortOrder},#{studentId},#{studentId},0)
        """)
    int addFile(@Param("submissionId") Long submissionId,@Param("versionNo") int versionNo,
                @Param("fileId") Long fileId,@Param("sortOrder") int sortOrder,@Param("studentId") Long studentId);

    @Select("""
        SELECT sf.id,sf.file_id fileId,f.file_name fileName,f.file_type fileType,f.file_size fileSize,sf.version_no versionNo
        FROM experiment_submission_file sf JOIN file_resource f ON f.id=sf.file_id
        WHERE sf.submission_id=#{submissionId} AND sf.version_no=#{versionNo} AND sf.deleted=0
        ORDER BY sf.sort_order,sf.id
        """)
    List<Map<String,Object>> files(@Param("submissionId") Long submissionId,@Param("versionNo") int versionNo);
}
