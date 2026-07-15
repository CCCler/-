package com.hd.lab.teaching.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Mapper
public interface TeachingReviewMapper {

    @Select("SELECT t.id taskId,c.teacher_id teacherId FROM experiment_task t JOIN course c ON c.id=t.course_id AND c.deleted=0 WHERE t.id=#{taskId} AND t.deleted=0")
    Map<String,Object> task(@Param("taskId") Long taskId);

    @Select("""
        SELECT s.id submissionId,s.task_id taskId,t.title taskTitle,t.course_id courseId,c.name courseName,
          c.teacher_id teacherId,s.student_id studentId,u.real_name studentName,s.status submissionStatus,
          COALESCE(s.current_version,1) submissionVersion,s.score oldScore,s.review_comment oldComment,
          COALESCE(t.total_score,100.00) totalScore,s.submitted_at submittedAt
        FROM experiment_submission s
        JOIN experiment_task t ON t.id=s.task_id AND t.deleted=0
        JOIN course c ON c.id=t.course_id AND c.deleted=0
        JOIN sys_user u ON u.id=s.student_id AND u.deleted=0
        WHERE s.id=#{submissionId} AND s.deleted=0
        """)
    Map<String,Object> submission(@Param("submissionId") Long submissionId);

    @Select("""
        SELECT r.id reviewId,r.submission_id submissionId,s.task_id taskId,t.title taskTitle,
          s.student_id studentId,stu.real_name studentName,r.reviewer_id reviewerId,rev.real_name reviewerName,
          r.submission_version reviewedSubmissionVersion,s.status submissionStatus,r.review_status reviewStatus,
          r.total_score totalScore,r.score,r.comment,r.review_time reviewTime
        FROM experiment_submission_review r
        JOIN experiment_submission s ON s.id=r.submission_id AND s.deleted=0
        JOIN experiment_task t ON t.id=s.task_id AND t.deleted=0
        JOIN sys_user stu ON stu.id=s.student_id AND stu.deleted=0
        JOIN sys_user rev ON rev.id=r.reviewer_id AND rev.deleted=0
        WHERE r.submission_id=#{submissionId} AND r.deleted=0
        ORDER BY r.id DESC LIMIT 1
        """)
    Map<String,Object> latestReview(@Param("submissionId") Long submissionId);

    @Select("""
        SELECT id,item_name itemName,max_score maxScore,score,comment,sort_order sortOrder
        FROM submission_review_item WHERE review_id=#{reviewId} AND deleted=0 ORDER BY sort_order,id
        """)
    List<Map<String,Object>> reviewItems(@Param("reviewId") Long reviewId);

    @Update("""
        UPDATE experiment_submission SET status='reviewing',updated_at=NOW(),updated_by=#{reviewerId}
        WHERE id=#{submissionId} AND COALESCE(current_version,1)=#{expectedVersion}
          AND status IN ('submitted','resubmitted','late_submitted') AND deleted=0
        """)
    int markReviewing(@Param("submissionId") Long submissionId,@Param("expectedVersion") int expectedVersion,
                      @Param("reviewerId") Long reviewerId);

    @Insert("""
        INSERT INTO experiment_submission_review(submission_id,submission_version,reviewer_id,total_score,score,comment,
          review_status,review_time,created_at,updated_at,created_by,updated_by,deleted)
        VALUES (#{submissionId},#{submissionVersion},#{reviewerId},#{totalScore},NULL,NULL,'reviewing',NULL,
          NOW(),NOW(),#{reviewerId},#{reviewerId},0)
        """)
    int insertReview(@Param("submissionId") Long submissionId,@Param("submissionVersion") int submissionVersion,
                     @Param("reviewerId") Long reviewerId,@Param("totalScore") BigDecimal totalScore);

    @Insert("""
        INSERT INTO experiment_submission_review(submission_id,submission_version,reviewer_id,total_score,score,comment,
          review_status,review_time,created_at,updated_at,created_by,updated_by,deleted)
        VALUES (#{submissionId},#{submissionVersion},#{reviewerId},#{totalScore},#{score},#{comment},'reviewed',NOW(),
          NOW(),NOW(),#{reviewerId},#{reviewerId},0)
        """)
    int insertReviewedReview(@Param("submissionId") Long submissionId,@Param("submissionVersion") int submissionVersion,
                             @Param("reviewerId") Long reviewerId,@Param("totalScore") BigDecimal totalScore,
                             @Param("score") BigDecimal score,@Param("comment") String comment);

    @Update("""
        UPDATE experiment_submission_review SET score=#{score},comment=#{comment},review_status='reviewed',
          review_time=NOW(),updated_at=NOW(),updated_by=#{reviewerId}
        WHERE id=#{reviewId} AND reviewer_id=#{reviewerId} AND review_status='reviewing' AND deleted=0
        """)
    int completeReview(@Param("reviewId") Long reviewId,@Param("reviewerId") Long reviewerId,
                       @Param("score") BigDecimal score,@Param("comment") String comment);

    @Update("""
        UPDATE experiment_submission_review SET score=#{score},comment=#{comment},review_time=NOW(),
          updated_at=NOW(),updated_by=#{reviewerId}
        WHERE id=#{reviewId} AND reviewer_id=#{reviewerId} AND review_status='reviewed' AND deleted=0
        """)
    int updateReviewedReview(@Param("reviewId") Long reviewId,@Param("reviewerId") Long reviewerId,
                             @Param("score") BigDecimal score,@Param("comment") String comment);

    @Update("""
        UPDATE experiment_submission SET score=#{score},review_comment=#{comment},status='reviewed',
          updated_at=NOW(),updated_by=#{reviewerId}
        WHERE id=#{submissionId} AND status='reviewing' AND deleted=0
        """)
    int markReviewed(@Param("submissionId") Long submissionId,@Param("score") BigDecimal score,
                     @Param("comment") String comment,@Param("reviewerId") Long reviewerId);

    @Update("""
        UPDATE experiment_submission SET score=#{score},review_comment=#{comment},
          updated_at=NOW(),updated_by=#{reviewerId}
        WHERE id=#{submissionId} AND status='reviewed' AND deleted=0
        """)
    int updateReviewedSubmission(@Param("submissionId") Long submissionId,@Param("score") BigDecimal score,
                                 @Param("comment") String comment,@Param("reviewerId") Long reviewerId);

    @Insert("""
        INSERT INTO submission_review_item(review_id,item_name,max_score,score,comment,sort_order,
          created_at,updated_at,created_by,updated_by,deleted)
        VALUES (#{reviewId},#{itemName},#{maxScore},#{score},#{comment},#{sortOrder},NOW(),NOW(),#{reviewerId},#{reviewerId},0)
        """)
    int insertItem(@Param("reviewId") Long reviewId,@Param("itemName") String itemName,
                   @Param("maxScore") BigDecimal maxScore,@Param("score") BigDecimal score,
                   @Param("comment") String comment,@Param("sortOrder") int sortOrder,
                   @Param("reviewerId") Long reviewerId);

    @Select("SELECT COALESCE(MAX(grade_version),0)+1 FROM score_history WHERE submission_id=#{submissionId} AND deleted=0")
    int nextGradeVersion(@Param("submissionId") Long submissionId);

    @Insert("""
        INSERT INTO score_history(submission_id,task_id,student_id,old_score,new_score,old_review_comment,new_review_comment,
          reason,grade_version,changed_by,changed_at,created_at,updated_at,created_by,updated_by,deleted)
        VALUES (#{submissionId},#{taskId},#{studentId},#{oldScore},#{newScore},#{oldComment},#{newComment},
          #{reason},#{gradeVersion},#{reviewerId},NOW(),NOW(),NOW(),#{reviewerId},#{reviewerId},0)
        """)
    int insertScoreHistory(@Param("submissionId") Long submissionId,@Param("taskId") Long taskId,
                           @Param("studentId") Long studentId,@Param("oldScore") BigDecimal oldScore,
                           @Param("newScore") BigDecimal newScore,@Param("oldComment") String oldComment,
                           @Param("newComment") String newComment,@Param("reason") String reason,
                           @Param("gradeVersion") int gradeVersion,@Param("reviewerId") Long reviewerId);

    @Select("SELECT COUNT(*) FROM experiment_submission WHERE task_id=#{taskId} AND deleted=0")
    long countReviews(@Param("taskId") Long taskId);

    @Select("""
        SELECT s.id submissionId,s.task_id taskId,s.student_id studentId,u.real_name studentName,
          COALESCE(s.current_version,1) submissionVersion,s.status submissionStatus,
          r.id reviewId,r.review_status reviewStatus,r.score,s.submitted_at submittedAt,r.review_time reviewTime
        FROM experiment_submission s JOIN sys_user u ON u.id=s.student_id AND u.deleted=0
        LEFT JOIN experiment_submission_review r ON r.id=(SELECT MAX(x.id) FROM experiment_submission_review x WHERE x.submission_id=s.id AND x.deleted=0)
        WHERE s.task_id=#{taskId} AND s.deleted=0 ORDER BY s.submitted_at DESC,s.id DESC LIMIT #{limit} OFFSET #{offset}
        """)
    List<Map<String,Object>> pageReviews(@Param("taskId") Long taskId,@Param("offset") long offset,@Param("limit") int limit);

    String GRADE_SCOPE = """
        <if test='scope == "teacher"'> AND c.teacher_id=#{userId} </if>
        <if test='scope == "student"'> AND s.student_id=#{userId} </if>
        <if test='scope == "none"'> AND 1=0 </if>
        <if test='courseId != null'> AND t.course_id=#{courseId} </if>
        <if test='taskId != null'> AND s.task_id=#{taskId} </if>
        <if test='studentId != null'> AND s.student_id=#{studentId} </if>
        """;

    @Select("<script>SELECT COUNT(*) FROM experiment_submission s JOIN experiment_task t ON t.id=s.task_id AND t.deleted=0 " +
        "JOIN course c ON c.id=t.course_id AND c.deleted=0 WHERE s.deleted=0 AND s.status='reviewed' " + GRADE_SCOPE + "</script>")
    long countGrades(@Param("scope") String scope,@Param("userId") Long userId,@Param("courseId") Long courseId,
                     @Param("taskId") Long taskId,@Param("studentId") Long studentId);

    @Select("<script>SELECT s.id submissionId,s.task_id taskId,t.title taskTitle,t.course_id courseId,c.name courseName," +
        "s.student_id studentId,stu.real_name studentName,s.score,COALESCE(t.total_score,100.00) totalScore," +
        "s.review_comment comment,r.reviewer_id reviewerId,rev.real_name reviewerName,r.review_time reviewTime " +
        "FROM experiment_submission s JOIN experiment_task t ON t.id=s.task_id AND t.deleted=0 " +
        "JOIN course c ON c.id=t.course_id AND c.deleted=0 JOIN sys_user stu ON stu.id=s.student_id AND stu.deleted=0 " +
        "LEFT JOIN experiment_submission_review r ON r.id=(SELECT MAX(x.id) FROM experiment_submission_review x WHERE x.submission_id=s.id AND x.review_status='reviewed' AND x.deleted=0) " +
        "LEFT JOIN sys_user rev ON rev.id=r.reviewer_id AND rev.deleted=0 WHERE s.deleted=0 AND s.status='reviewed' " + GRADE_SCOPE +
        " ORDER BY r.review_time DESC,s.id DESC LIMIT #{limit} OFFSET #{offset}</script>")
    List<Map<String,Object>> pageGrades(@Param("scope") String scope,@Param("userId") Long userId,
                                        @Param("courseId") Long courseId,@Param("taskId") Long taskId,
                                        @Param("studentId") Long studentId,@Param("offset") long offset,@Param("limit") int limit);
}
