# 教学管理 Phase 4 实验报告提交

## 1. 实现范围

本阶段只实现学生首次提交、本人提交查询、教师范围查询、提交详情、教师退回、学生重新提交、版本历史和文件关联。没有实现教师评分、成绩统计、预约、实验过程、二维码、3D 全景或任何前端页面。

## 2. 数据库变化

迁移脚本：`database/migration/2026-07-13-teaching-phase4-submission.sql`。

### `experiment_submission` 兼容扩展

- `current_version INT NULL DEFAULT 1`：当前版本号。
- `is_late TINYINT NULL DEFAULT 0`：按实际提交时间与 `experiment_task.deadline` 比较得到的迟交标记。
- `returned_at DATETIME NULL`：最近退回时间。
- `returned_by BIGINT NULL`：最近退回教师或管理员。
- `return_comment VARCHAR(1000) NULL`：最近退回意见。

旧 `file_id`、`score`、`review_comment` 和唯一键均保留。本阶段不读写评分字段。

### 新增表

- `experiment_submission_file`：按 `submission_id + version_no` 关联现有 `file_resource`，不实现文件上传或存储。
- `submission_history`：保存每次正式提交的内容、状态、提交时间、迟交标记和版本号；历史版本只新增，不覆盖。

迁移在本地 MySQL 连续执行两次成功。执行前后 `course/experiment_task/experiment_submission` 行数均为 `1/1/3`，确认没有修改现有业务数据。

## 3. 后端文件

### 新增

- `backend/src/main/java/com/hd/lab/teaching/controller/TeachingSubmissionController.java`
- `backend/src/main/java/com/hd/lab/teaching/service/TeachingSubmissionService.java`
- `backend/src/main/java/com/hd/lab/teaching/mapper/TeachingSubmissionMapper.java`
- DTO：`SubmissionCreateDTO`、`SubmissionQueryDTO`、`SubmissionResubmitDTO`、`SubmissionReturnDTO`
- VO：`SubmissionVO`、`SubmissionDetailVO`、`SubmissionHistoryVO`、`SubmissionFileVO`
- 测试：`backend/src/test/java/com/hd/lab/teaching/TeachingSubmissionServiceTest.java`

### 修改

- `TeachingSubmissionEntity`：映射兼容新增字段，不加入评分写能力。
- `SubmissionStatus`：增加虚拟状态 `not_submitted`；该状态表示尚无主表记录，不写入数据库。

## 4. API

| 方法 | URL | 权限 | 返回 |
|---|---|---|---|
| POST | `/api/teaching/tasks/{taskId}/submissions` | `teaching:submission:submit` | `ApiResponse<SubmissionDetailVO>` |
| GET | `/api/teaching/tasks/{taskId}/my-submission` | `teaching:submission:submit` 或 `teaching:submission:view` | `ApiResponse<SubmissionDetailVO>` |
| GET | `/api/teaching/tasks/{taskId}/submissions` | `teaching:submission:view` | `ApiResponse<PageResult<SubmissionVO>>` |
| GET | `/api/teaching/submissions/{id}` | `teaching:submission:view` | `ApiResponse<SubmissionDetailVO>` |
| POST | `/api/teaching/submissions/{id}/resubmit` | `teaching:submission:submit` | `ApiResponse<SubmissionDetailVO>` |
| POST | `/api/teaching/submissions/{id}/return` | `teaching:submission:return` | `ApiResponse<SubmissionDetailVO>` |

首次提交、重新提交和退回通过现有 `@OperationAudit` 记录操作。Phase 2 的兼容查询 `GET /api/teaching/submissions` 和三个旧接口保持不变。

## 5. 状态流转

```text
NOT_SUBMITTED（无数据库记录）
  -> SUBMITTED（首次提交，version=1）
  -> RETURNED（教师退回，仅更新主表状态和退回意见）
  -> RESUBMITTED（学生重交，version+1，新增历史和文件关联）
  -> RETURNED（可再次退回）
```

- `submitted/resubmitted/late_submitted -> returned`。
- 只有 `returned -> resubmitted`。
- 已提交状态不能通过再次调用首次提交接口覆盖。
- `expectedVersion` 必须与当前版本一致，否则拒绝重新提交。
- 迟交不另改写简化状态，而由每个版本的 `is_late` 保存；这样兼容用户指定的 `SUBMITTED/RESUBMITTED` 状态链和旧数据。
- 非法转换统一抛出 `BusinessException`，返回业务码 `40000`。

## 6. 权限和数据范围

- 学生：Service 从 `LoginUser.userId` 取得学生 ID，DTO 不接受 `studentId`；必须属于任务课程的有效班级，任务必须为 `published/in_progress`；只能查看和重新提交本人记录。
- 教师：只能分页查看、查看详情和退回 `course.teacher_id = 当前教师 ID` 的任务提交。
- 管理员：可以查看和退回全部范围内提交，但不能使用学生提交接口冒充学生。
- 实验室管理员：迁移不授予提交权限；即使误配查看权限，Service 数据范围仍拒绝读取提交内容。

Controller 使用 `@PreAuthorize`，Service 使用 `requireTeacherTaskScope()`、`requireViewScope()` 和 `studentCanSubmit()` 做数据级校验。

## 7. 文件复用

Phase 4 不实现上传接口。`TeachingSubmissionService.validateFiles()` 只验证 `file_resource` 存在且属于当前学生，然后由 `experiment_submission_file` 绑定到具体版本。接口不返回 `file_path`，历史版本的文件关联不会在重交时删除。

## 8. 测试结果

采用 RED-GREEN 流程：测试先因 Phase 4 迁移和接口不存在失败，实现后转绿。

`TeachingSubmissionServiceTest` 共 11 项，覆盖：

1. 学生首次提交成功。
2. 未提交状态返回 `not_submitted`。
3. 学生读取自己的提交详情。
4. 学生不能提交其他班级任务。
5. 教师只能查看本人负责任务的提交。
6. 重新提交生成第二个不可覆盖历史版本。
7. 退回后可以重新提交。
8. 非法状态转换被拒绝。
9. 复用 `file_resource` 关联附件。
10. 管理员分页查看任务全部提交。
11. 截止时间后提交正确标记迟交。

执行结果：

- `mvn.cmd -Dtest=TeachingSubmissionServiceTest test`：11/11 通过。
- `mvn.cmd test`：78/78 通过，0 failure，0 error。
- Phase 1、Phase 2、Phase 3 回归和 Spring Boot/Mapper 扫描全部通过。

全量测试日志中既有 `LoginAuditServiceTest` 会故意记录模拟数据库不可用异常，但测试和 Maven 构建成功。

## 9. 风险

1. 旧提交没有 `submission_history` 记录；当前仍可查询主表快照，但若以后要求完整历史，需要单独的数据回填策略，不能伪造原始提交时间。
2. 迟交目前根据服务器时间和任务截止时间自动判定并允许提交；如后续需要“迟交授权”，应新增明确授权模型，不复用评分或退回字段。
3. `file_resource` 仍缺少统一软删除和业务绑定授权回调；Phase 4 只能校验记录及上传者，文件生命周期由通用文件模块负责。
4. 教师范围仍以单一 `course.teacher_id` 为准，多教师协作需独立关系模型。
5. 主表保留最新快照是为兼容旧查询；历史真实性以 `submission_history` 为准，后续代码不得直接覆盖历史记录。
