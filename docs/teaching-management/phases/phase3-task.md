# 教学管理 Phase 3 实验任务后端实现

## 1. 阶段范围

本阶段只实现实验任务的后端创建、编辑、详情、分页、发布、关闭、归档，以及任务附件和设备需求关联。没有修改 `TeachingView.vue` 或前端路由，没有实现实验提交、评分、预约、实验过程或前端页面。

## 2. 新增文件

### 后端

- `backend/src/main/java/com/hd/lab/teaching/controller/TeachingTaskController.java`
- `backend/src/main/java/com/hd/lab/teaching/service/TeachingTaskService.java`
- `backend/src/main/java/com/hd/lab/teaching/mapper/TeachingTaskMapper.java`
- `backend/src/main/java/com/hd/lab/teaching/dto/CreateTaskDTO.java`
- `backend/src/main/java/com/hd/lab/teaching/dto/UpdateTaskDTO.java`
- `backend/src/main/java/com/hd/lab/teaching/dto/TaskQueryDTO.java`
- `backend/src/main/java/com/hd/lab/teaching/dto/TaskEquipmentDTO.java`
- `backend/src/main/java/com/hd/lab/teaching/vo/TaskListVO.java`
- `backend/src/main/java/com/hd/lab/teaching/vo/TaskDetailVO.java`
- `backend/src/main/java/com/hd/lab/teaching/vo/TaskAttachmentVO.java`
- `backend/src/main/java/com/hd/lab/teaching/vo/TaskEquipmentVO.java`
- `backend/src/test/java/com/hd/lab/teaching/TeachingTaskServiceTest.java`

### 数据库与文档

- `database/migration/2026-07-13-teaching-phase3-task.sql`
- `docs/teaching-management/phases/history/phase3-database.md`
- `docs/teaching-management/phases/phase3-task.md`

## 3. 修改文件

- `backend/src/main/java/com/hd/lab/teaching/controller/TeachingQueryController.java`
  - 移除 Phase 2 临时任务 GET 映射，统一由 `TeachingTaskController.page()` 提供，避免重复路由；课程和提交查询不变。
- `backend/src/main/java/com/hd/lab/teaching/entity/TeachingTaskEntity.java`
  - 映射新增的状态时间、版本和更新人字段。

`MemberCController`、`MemberCService`、`TeachingView.vue`、前端路由和 `frontend/src/api/modules.ts` 均未修改。

## 4. 数据库变化

迁移脚本为 `database/migration/2026-07-13-teaching-phase3-task.sql`：

- `experiment_task` 新增可空兼容字段：`published_at`、`closed_at`、`archived_at`、`version`。
- 新增 `experiment_task_attachment`，逻辑关联 `experiment_task` 和通用 `file_resource`。
- 新增 `experiment_task_equipment`，记录设备 ID/类型、需求数量和说明；不更新设备状态，不创建借用记录。
- 新增 `teaching:task:view`、`teaching:task:manage`、`teaching:task:publish` 权限及角色授权。

脚本已在本地 MySQL 连续执行两次，第二次无重复列、重复表或重复权限错误。实际结构检查确认两个新表、四个新字段和三项权限均存在。

## 5. API

| 方法 | URL | Controller 方法 | 返回 |
|---|---|---|---|
| GET | `/api/teaching/tasks` | `TeachingTaskController.page()` | `ApiResponse<PageResult<TaskListVO>>` |
| POST | `/api/teaching/tasks` | `TeachingTaskController.create()` | `ApiResponse<TaskDetailVO>` |
| PUT | `/api/teaching/tasks/{id}` | `TeachingTaskController.update()` | `ApiResponse<TaskDetailVO>` |
| GET | `/api/teaching/tasks/{id}` | `TeachingTaskController.detail()` | `ApiResponse<TaskDetailVO>` |
| POST | `/api/teaching/tasks/{id}/publish` | `TeachingTaskController.publish()` | `ApiResponse<TaskDetailVO>` |
| POST | `/api/teaching/tasks/{id}/close` | `TeachingTaskController.close()` | `ApiResponse<TaskDetailVO>` |
| POST | `/api/teaching/tasks/{id}/archive` | `TeachingTaskController.archive()` | `ApiResponse<TaskDetailVO>` |

所有写接口都通过 `@OperationAudit` 复用现有操作日志能力。附件上传仍由通用文件模块负责，本阶段只校验 `file_resource` 并维护关联。

## 6. 权限和数据范围

- Controller：查看使用 `teaching:task:view`，并兼容 Phase 2 的 `teaching:view` 和实验室管理员 `room:view`；创建、编辑、关闭、归档使用 `teaching:task:manage`；发布使用 `teaching:task:publish`。
- Service：管理员可管理全部；教师必须满足 `course.teacher_id = 当前用户 ID`；学生只可查看已发布、进行中、已关闭或已归档且属于有效课程班级的任务；实验室管理员只读。
- 即使调用者拥有 Controller 权限，`TeachingTaskService.requireManageScope()`、`requireCourseManageScope()` 和 `requireViewScope()` 仍会执行数据范围校验。

## 7. 状态流转

- 创建固定进入 `draft`。
- `draft -> published`：课程必须有效、至少关联一个有效班级、截止时间晚于当前时间。
- `published -> in_progress`：由后续实验过程模块在首个过程开始时驱动，本阶段不新增过程接口。
- `published/in_progress -> closed`：不得存在 `planned/ready/in_progress/suspended` 实验过程。
- `closed -> archived`：不得存在未批阅的有效提交。

草稿允许完整编辑。已发布任务只允许修改说明和附件，禁止修改标题、截止时间、推荐实验室和设备需求。进行中、关闭、归档任务禁止普通编辑。所有非法流转通过统一 `BusinessException` 返回业务码 `40000`。

## 8. 测试结果

采用 RED-GREEN 流程：测试最初因 Phase 3 迁移和接口不存在失败；实现后转绿。`TeachingTaskServiceTest` 共 9 项：

1. 教师创建草稿任务。
2. 教师不能修改其他教师任务。
3. 学生不能创建任务。
4. 草稿发布为已发布。
5. 非法状态转换返回业务异常。
6. 管理员查看全部任务。
7. 数据库分页正常。
8. 附件关联和详情查询正常。
9. 已发布任务可以关闭并归档。

执行结果：

- `mvn.cmd -Dtest=TeachingTaskServiceTest test`：9/9 通过。
- `mvn.cmd test`：67/67 通过，0 failure，0 error。
- Spring Boot 上下文、MyBatis Mapper 扫描、Phase 1/Phase 2 回归全部通过。

全量测试日志中的 `LoginAuditServiceTest` 会按既有测试设计记录一次模拟数据库不可用异常，但该测试和全量构建均成功。

## 9. 已知风险

1. `experiment_task.version` 已维护递增，但当前 DTO 尚未暴露 `expectedVersion`；并发写冲突依靠状态条件避免错误流转，后续可在不改变现有字段含义的前提下补充完整乐观锁契约。
2. 教师归属仍以 `course.teacher_id` 为唯一依据，暂不支持多教师共同管理。
3. 旧任务可能没有课程班级关系；这类任务不能直接发布，需要先完成课程班级数据补齐。
4. 归档会读取旧 `experiment_submission` 判断是否全部批阅，但本阶段没有实现或改写提交、批阅逻辑。
5. `file_resource` 当前没有软删除字段，附件关联只能验证资源记录存在和上传者归属；通用文件生命周期仍应由文件模块统一治理。
