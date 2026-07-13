# 教学管理 Phase 5 教师批阅与评分管理

## 1. 实现范围

本阶段仅实现人工批阅开始、完成批阅、分项评分、批阅详情、任务批阅列表和成绩查询。没有实现前端、实验预约、实验过程、二维码、3D 全景、数据分析或 AI 评分。

## 2. 数据库变化

迁移脚本：`database/migration/2026-07-13-teaching-phase5-review.sql`。

- `experiment_task` 新增兼容字段 `total_score DECIMAL(5,2) NULL DEFAULT 100.00`，用于服务端校验得分上限；不改写旧任务。
- 新增 `experiment_submission_review`：每次开始批阅新增记录，保存提交版本、批阅人、满分快照、得分、评价、批阅状态和完成时间。
- 新增 `submission_review_item`：可选分项评分，保存评分项、满分、得分、评价和排序。
- 复用 Phase 1 的 `score_history`，完成批阅时保存新旧成绩、新旧评语、原因、成绩版本和修改人。
- 新增权限 `teaching:review:view`、`teaching:review:manage`、`teaching:grade:view`。

迁移脚本在本地 MySQL 连续执行两次成功。执行前后 `experiment_task/experiment_submission/score_history` 行数均为 `1/3/0`，确认迁移没有修改已有业务数据。

## 3. 新增后端文件

- Controller：`backend/src/main/java/com/hd/lab/teaching/controller/TeachingReviewController.java`
- Service：`backend/src/main/java/com/hd/lab/teaching/service/TeachingReviewService.java`
- Mapper：`backend/src/main/java/com/hd/lab/teaching/mapper/TeachingReviewMapper.java`
- DTO：`ReviewStartDTO`、`ReviewCompleteDTO`、`ReviewItemDTO`、`GradeQueryDTO`
- VO：`ReviewDetailVO`、`ReviewListVO`、`ReviewItemVO`、`GradeVO`
- 测试：`backend/src/test/java/com/hd/lab/teaching/TeachingReviewServiceTest.java`

修改 `SubmissionStatus` 增加 `reviewing`，修改 `TeachingTaskEntity` 映射 `total_score`。未修改旧 Controller/Service 或前端文件。

## 4. API

| 方法 | URL | 权限 | 返回 |
|---|---|---|---|
| GET | `/api/teaching/reviews/tasks/{taskId}` | `teaching:review:view` | `ApiResponse<PageResult<ReviewListVO>>` |
| GET | `/api/teaching/reviews/{submissionId}` | `teaching:review:view` | `ApiResponse<ReviewDetailVO>` |
| POST | `/api/teaching/reviews/{submissionId}/start` | `teaching:review:manage` | `ApiResponse<ReviewDetailVO>` |
| POST | `/api/teaching/reviews/{submissionId}/complete` | `teaching:review:manage` | `ApiResponse<ReviewDetailVO>` |
| GET | `/api/teaching/grades` | `teaching:grade:view` | `ApiResponse<PageResult<GradeVO>>` |

开始和完成批阅均通过 `@OperationAudit` 写现有操作日志。没有提供通用“直接更新分数”接口，因此不存在绕过状态机覆盖成绩的入口。

## 5. 状态流转

```text
submitted / resubmitted / late_submitted
    -> reviewing
    -> reviewed

submitted / resubmitted
    -> returned
    -> resubmitted
    -> reviewing
    -> reviewed
```

- `start()` 只允许可批阅提交进入 `reviewing`，并校验 `expectedSubmissionVersion`。
- `complete()` 只允许当前提交和最新批阅记录都为 `reviewing`。
- 同一教师开始的批阅只能由本人完成；管理员可以在数据范围内处理。
- `reviewed` 不能再次开始或完成批阅。
- 非法流转抛出统一 `BusinessException`，业务码 `40000`。

## 6. 评分规则

- 总分必填且不小于 0。
- 总分不得超过 `experiment_task.total_score`；旧任务默认按 100 分。
- 分项评分可选；启用时每项得分不得超过该项满分，分项得分之和必须等于总分，分项满分之和不得超过任务满分。
- 完成批阅在同一事务内：完成 `experiment_submission_review`、新增分项、更新提交为 `reviewed`、写 `score_history`。
- `score_history.old_score/old_review_comment` 保留写入前值，`new_score/new_review_comment` 保存本次结果。任何后续成绩修改能力必须复用该历史链，本阶段不开放额外修改接口。

## 7. 权限和数据范围

- 教师：Controller 要求批阅权限，Service 再校验 `course.teacher_id = 当前教师 ID`。
- 学生：不能访问批阅接口，只能通过 `/api/teaching/grades` 查看自己的成绩和评价；即使传入其他 `studentId` 也会被拒绝。
- 管理员：可以查看、批阅全部范围，并查询全部成绩。
- 实验室管理员：不授予批阅或成绩权限；Service 也明确拒绝提交和成绩内容。

Controller 权限不能替代 `TeachingReviewService.requireTeacherScope()` 和成绩查询范围条件。

## 8. 测试结果

采用 RED-GREEN 流程：测试先因迁移和批阅接口不存在失败，实现后转绿。

`TeachingReviewServiceTest` 共 9 项：

1. 教师开始批阅。
2. 教师完成批阅并保存分项。
3. 学生不能批阅。
4. 教师不能批阅其他教师任务。
5. 成绩不能超过任务满分。
6. 完成批阅写入 `score_history`。
7. 退回后重新提交可以再次进入批阅并完成。
8. 管理员分页查询全部成绩。
9. 学生只能查询自己的成绩。

执行结果：

- `mvn.cmd -Dtest=TeachingReviewServiceTest test`：9/9 通过。
- `mvn.cmd test`：87/87 通过，0 failure，0 error。
- Phase 1–4、Spring Boot 上下文和 Mapper 扫描回归全部通过。

全量日志中的既有 `LoginAuditServiceTest` 会按设计输出一次模拟数据库不可用异常，但该测试和 Maven 构建均成功。

## 9. 风险

1. 旧提交中的既有 `score/review_comment` 没有对应 `experiment_submission_review`；仍可由旧查询读取，但不能推断或伪造历史批阅人和时间。
2. `total_score` 为兼容字段且旧任务默认 100 分；若业务采用不同满分，应在开放批阅前补齐任务满分。
3. 当前课程仍只有单一 `teacher_id`，暂不支持协作教师共同批阅。
4. 本阶段不开放已批阅成绩的再次修改接口；未来若增加，必须新增明确权限、修改原因和并发版本，并在同一事务写 `score_history`。
5. 分项模板尚未抽象为独立评分量表，当前评分项由每次完成批阅请求携带并作为该批阅记录的快照保存。
