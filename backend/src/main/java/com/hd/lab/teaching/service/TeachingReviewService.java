package com.hd.lab.teaching.service;

import com.hd.lab.business.dto.PageResult;
import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import com.hd.lab.security.LoginUser;
import com.hd.lab.teaching.dto.GradeQueryDTO;
import com.hd.lab.teaching.dto.ReviewCompleteDTO;
import com.hd.lab.teaching.dto.ReviewItemDTO;
import com.hd.lab.teaching.dto.ReviewStartDTO;
import com.hd.lab.teaching.enums.SubmissionStatus;
import com.hd.lab.teaching.mapper.TeachingReviewMapper;
import com.hd.lab.teaching.vo.GradeVO;
import com.hd.lab.teaching.vo.ReviewDetailVO;
import com.hd.lab.teaching.vo.ReviewItemVO;
import com.hd.lab.teaching.vo.ReviewListVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class TeachingReviewService {

    private final TeachingReviewMapper mapper;

    public TeachingReviewService(TeachingReviewMapper mapper) {
        this.mapper = mapper;
    }

    public PageResult<ReviewListVO> reviews(Long taskId, int requestedPage, int requestedSize, LoginUser user) {
        Map<String, Object> task = mapper.task(taskId);
        if (task == null) badRequest("实验任务不存在");
        requireTeacherScope(task, user);
        int page = Math.max(requestedPage, 1);
        int size = Math.min(Math.max(requestedSize, 1), 100);
        long total = mapper.countReviews(taskId);
        List<ReviewListVO> records = mapper.pageReviews(taskId, (long) (page - 1) * size, size).stream().map(this::toListVO).toList();
        return new PageResult<>(records, total, page, size);
    }

    public ReviewDetailVO detail(Long submissionId, LoginUser user) {
        Map<String, Object> submission = requireSubmission(submissionId);
        requireTeacherScope(submission, user);
        Map<String, Object> review = mapper.latestReview(submissionId);
        return review == null ? emptyReview(submission) : buildReview(review);
    }

    @Transactional
    public ReviewDetailVO start(Long submissionId, ReviewStartDTO dto, LoginUser user) {
        Map<String, Object> submission = requireSubmission(submissionId);
        requireTeacherScope(submission, user);
        String status = string(submission, "submissionStatus");
        if (!isSubmittableForReview(status)) badRequest("当前提交状态不允许开始批阅");
        int version = integer(submission, "submissionVersion");
        if (version != dto.expectedSubmissionVersion()) badRequest("提交版本已变化，请刷新后重试");
        if (mapper.markReviewing(submissionId, version, user.getUserId()) != 1) badRequest("提交状态或版本已变化，无法开始批阅");
        mapper.insertReview(submissionId, version, user.getUserId(), decimal(submission, "totalScore"));
        return buildReview(mapper.latestReview(submissionId));
    }

    @Transactional
    public ReviewDetailVO complete(Long submissionId, ReviewCompleteDTO dto, LoginUser user) {
        Map<String, Object> submission = requireSubmission(submissionId);
        requireTeacherScope(submission, user);
        String submissionStatus = string(submission, "submissionStatus");
        Map<String, Object> review = ensureReviewForComplete(submissionId, submissionStatus, submission, user);
        if (!isAdmin(user) && !Objects.equals(number(review, "reviewerId"), user.getUserId())) forbidden("只能提交自己负责的批阅");
        validateScore(dto, decimal(review, "totalScore"));
        Long reviewId = number(review, "reviewId");

        if (SubmissionStatus.REVIEWING.getCode().equals(submissionStatus) || isSubmittableForReview(submissionStatus)) {
            if (!SubmissionStatus.REVIEWING.getCode().equals(string(review, "reviewStatus"))) badRequest("不存在进行中的批阅记录");
            if (mapper.completeReview(reviewId, number(review, "reviewerId"), dto.score(), trim(dto.comment())) != 1) badRequest("批阅记录状态已变化");
            for (int i = 0; i < dto.safeItems().size(); i++) {
                ReviewItemDTO item = dto.safeItems().get(i);
                mapper.insertItem(reviewId, item.itemName().trim(), item.maxScore(), item.score(), trim(item.comment()), i, user.getUserId());
            }
            if (mapper.markReviewed(submissionId, dto.score(), trim(dto.comment()), user.getUserId()) != 1) badRequest("提交状态已变化，无法完成批阅");
        } else if (SubmissionStatus.REVIEWED.getCode().equals(submissionStatus)) {
            if (!SubmissionStatus.REVIEWED.getCode().equals(string(review, "reviewStatus"))) badRequest("当前批阅记录不允许修改");
            if (dto.reason() == null || dto.reason().isBlank()) badRequest("修改已批阅成绩时必须填写修改理由");
            if (mapper.updateReviewedReview(reviewId, number(review, "reviewerId"), dto.score(), trim(dto.comment())) != 1) badRequest("批阅记录状态已变化");
            if (mapper.updateReviewedSubmission(submissionId, dto.score(), trim(dto.comment()), user.getUserId()) != 1) badRequest("提交状态已变化，无法修改评分");
        } else {
            badRequest("当前提交状态不允许完成或修改批阅");
        }

        int gradeVersion = mapper.nextGradeVersion(submissionId);
        mapper.insertScoreHistory(submissionId, number(submission, "taskId"), number(submission, "studentId"),
            decimalOrNull(submission, "oldScore"), dto.score(), string(submission, "oldComment"), trim(dto.comment()),
            defaultReason(dto.reason(), SubmissionStatus.REVIEWED.getCode().equals(submissionStatus)), gradeVersion, user.getUserId());
        return buildReview(mapper.latestReview(submissionId));
    }

    private Map<String, Object> ensureReviewForComplete(Long submissionId, String submissionStatus, Map<String, Object> submission, LoginUser user) {
        Map<String, Object> review = mapper.latestReview(submissionId);
        if (review != null) return review;
        int version = integer(submission, "submissionVersion");
        if (isSubmittableForReview(submissionStatus)) {
            if (mapper.markReviewing(submissionId, version, user.getUserId()) != 1) badRequest("提交状态或版本已变化，无法评分");
            mapper.insertReview(submissionId, version, user.getUserId(), decimal(submission, "totalScore"));
        } else if (SubmissionStatus.REVIEWING.getCode().equals(submissionStatus)) {
            mapper.insertReview(submissionId, version, user.getUserId(), decimal(submission, "totalScore"));
        } else if (SubmissionStatus.REVIEWED.getCode().equals(submissionStatus)) {
            mapper.insertReviewedReview(submissionId, version, user.getUserId(),
                decimal(submission, "totalScore"), decimalOrNull(submission, "oldScore"), string(submission, "oldComment"));
        }
        review = mapper.latestReview(submissionId);
        if (review == null) badRequest("不存在可提交的批阅记录");
        return review;
    }

    public PageResult<GradeVO> grades(GradeQueryDTO query, LoginUser user) {
        if (isLabManager(user)) forbidden("实验室管理员不可查看成绩");
        if (!isAdmin(user) && !isTeacher(user) && !isStudent(user)) forbidden("无权查看成绩");
        if (isStudent(user) && query.studentId() != null && !Objects.equals(query.studentId(), user.getUserId())) forbidden("学生只能查询自己的成绩");
        int page = Math.max(query.page(), 1);
        int size = Math.min(Math.max(query.size(), 1), 100);
        String scope = isAdmin(user) ? "all" : isTeacher(user) ? "teacher" : isStudent(user) ? "student" : "none";
        long total = mapper.countGrades(scope, user.getUserId(), query.courseId(), query.taskId(), query.studentId());
        List<GradeVO> records = mapper.pageGrades(scope, user.getUserId(), query.courseId(), query.taskId(), query.studentId(),
            (long) (page - 1) * size, size).stream().map(this::toGradeVO).toList();
        return new PageResult<>(records, total, page, size);
    }

    private boolean isSubmittableForReview(String status) {
        return SubmissionStatus.SUBMITTED.getCode().equals(status)
            || SubmissionStatus.RESUBMITTED.getCode().equals(status)
            || SubmissionStatus.LATE_SUBMITTED.getCode().equals(status);
    }

    private void validateScore(ReviewCompleteDTO dto, BigDecimal taskTotal) {
        if (dto.score() == null) badRequest("分数不能为空");
        if (dto.score().compareTo(BigDecimal.ZERO) < 0) badRequest("分数不能小于 0");
        if (dto.score().compareTo(taskTotal) > 0) badRequest("分数不能超过任务满分");
        if (dto.safeItems().isEmpty()) return;
        BigDecimal itemScore = BigDecimal.ZERO;
        BigDecimal itemMax = BigDecimal.ZERO;
        for (ReviewItemDTO item : dto.safeItems()) {
            if (item.score().compareTo(item.maxScore()) > 0) badRequest("评分项得分不能超过该项满分 " + item.itemName());
            itemScore = itemScore.add(item.score());
            itemMax = itemMax.add(item.maxScore());
        }
        if (itemScore.compareTo(dto.score()) != 0) badRequest("分项得分之和必须等于总分");
        if (itemMax.compareTo(taskTotal) > 0) badRequest("分项满分之和不能超过任务满分");
    }

    private void requireTeacherScope(Map<String, Object> row, LoginUser user) {
        if (isLabManager(user) || isStudent(user)) forbidden("无权查看或执行批阅");
        if (isAdmin(user)) return;
        if (isTeacher(user) && Objects.equals(number(row, "teacherId"), user.getUserId())) return;
        forbidden("只能批阅自己负责课程的实验提交");
    }

    private ReviewDetailVO buildReview(Map<String, Object> row) {
        Long reviewId = number(row, "reviewId");
        List<ReviewItemVO> items = mapper.reviewItems(reviewId).stream().map(value -> new ReviewItemVO(number(value, "id"),
            string(value, "itemName"), decimal(value, "maxScore"), decimal(value, "score"), string(value, "comment"), integer(value, "sortOrder"))).toList();
        return new ReviewDetailVO(reviewId, number(row, "submissionId"), number(row, "taskId"), string(row, "taskTitle"),
            number(row, "studentId"), string(row, "studentName"), number(row, "reviewerId"), string(row, "reviewerName"),
            integer(row, "reviewedSubmissionVersion"), string(row, "submissionStatus"), string(row, "reviewStatus"),
            decimal(row, "totalScore"), decimalOrNull(row, "score"), string(row, "comment"), dateTime(row, "reviewTime"), items);
    }

    private ReviewDetailVO emptyReview(Map<String, Object> row) {
        return new ReviewDetailVO(null, number(row, "submissionId"), number(row, "taskId"), string(row, "taskTitle"),
            number(row, "studentId"), string(row, "studentName"), null, null, integer(row, "submissionVersion"),
            string(row, "submissionStatus"), null, decimal(row, "totalScore"), null, null, null, List.of());
    }

    private ReviewListVO toListVO(Map<String, Object> row) {
        return new ReviewListVO(number(row, "submissionId"), number(row, "taskId"),
            number(row, "studentId"), string(row, "studentName"), integer(row, "submissionVersion"), string(row, "submissionStatus"),
            number(row, "reviewId"), string(row, "reviewStatus"), decimalOrNull(row, "score"), dateTime(row, "submittedAt"), dateTime(row, "reviewTime"));
    }

    private GradeVO toGradeVO(Map<String, Object> row) {
        return new GradeVO(number(row, "submissionId"), number(row, "taskId"), string(row, "taskTitle"),
            number(row, "courseId"), string(row, "courseName"), number(row, "studentId"), string(row, "studentName"), decimal(row, "score"),
            decimal(row, "totalScore"), string(row, "comment"), number(row, "reviewerId"), string(row, "reviewerName"), dateTime(row, "reviewTime"));
    }

    private Map<String, Object> requireSubmission(Long id) {
        Map<String, Object> row = mapper.submission(id);
        if (row == null) badRequest("实验提交不存在");
        return row;
    }

    private String defaultReason(String reason, boolean modifyingReviewed) {
        if (reason != null && !reason.isBlank()) return reason.trim();
        return modifyingReviewed ? "修改评分" : "完成批阅";
    }

    private boolean isAdmin(LoginUser user) { return hasRole(user, "ROLE_ADMIN") || "admin".equals(user.getUserType()); }
    private boolean isTeacher(LoginUser user) { return hasRole(user, "ROLE_TEACHER") || "teacher".equals(user.getUserType()); }
    private boolean isStudent(LoginUser user) { return hasRole(user, "ROLE_STUDENT") || "student".equals(user.getUserType()); }
    private boolean isLabManager(LoginUser user) { return hasRole(user, "ROLE_LAB_MANAGER") || "manager".equals(user.getUserType()); }
    private boolean hasRole(LoginUser user, String role) { return user.getRoles().contains(role); }
    private void badRequest(String message) { throw new BusinessException(ErrorCode.BAD_REQUEST, message); }
    private void forbidden(String message) { throw new BusinessException(ErrorCode.FORBIDDEN, message); }
    private String trim(String value) { return value == null ? null : value.trim(); }
    private String string(Map<String, Object> row, String key) { Object value = row.get(key); return value == null ? null : value.toString(); }
    private Long number(Map<String, Object> row, String key) { Object value = row.get(key); return value instanceof Number n ? n.longValue() : null; }
    private int integer(Map<String, Object> row, String key) { Object value = row.get(key); return value instanceof Number n ? n.intValue() : 0; }
    private BigDecimal decimal(Map<String, Object> row, String key) { BigDecimal value = decimalOrNull(row, key); return value == null ? BigDecimal.ZERO : value; }
    private BigDecimal decimalOrNull(Map<String, Object> row, String key) {
        Object value = row.get(key);
        if (value instanceof BigDecimal b) return b;
        if (value instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        return null;
    }
    private LocalDateTime dateTime(Map<String, Object> row, String key) {
        Object value = row.get(key);
        if (value instanceof LocalDateTime d) return d;
        if (value instanceof java.sql.Timestamp t) return t.toLocalDateTime();
        return null;
    }
}
