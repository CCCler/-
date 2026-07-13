# 教学管理 Phase 2 查询迁移分析

> 分析基线：2026-07-13 当前代码和 Phase 1 数据库/包骨架。本文在 Phase 2 开发前生成，只分析课程、实验任务、实验提交三个查询，不涉及创建、编辑、发布、提交、批阅、预约或前端页面。

## 1. 当前接口列表

| 能力 | HTTP / URL | Controller 方法 | Service 方法 | 当前返回 |
| --- | --- | --- | --- | --- |
| 课程查询 | `GET /api/courses?page=1&size=20` | `MemberCController.courses()` | `MemberCService.listCourses()` | `ApiResponse<Map<String,Object>>`，Map 内含 `records,total,page,size` |
| 实验任务查询 | `GET /api/experiment-tasks?page=1&size=20` | `MemberCController.experimentTasks()` | `MemberCService.listExperimentTasks()` | 同上 |
| 实验提交查询 | `GET /api/experiment-submissions?page=1&size=20` | `MemberCController.experimentSubmissions()` | `MemberCService.listExperimentSubmissions()` | 同上；学生按当前用户过滤 |

三个 GET 均位于 `backend/src/main/java/com/hd/lab/memberc/MemberCController.java`，仅受 `SecurityConfig` 的 `/api/** authenticated` 约束，没有 `@PreAuthorize`。课程和任务查询没有接收当前用户，因此当前返回全量；提交查询仅通过 `user_type == student` 限制本人。

## 2. 当前调用链

### 2.1 课程

```text
GET /api/courses
  -> MemberCController.courses(page,size)
  -> MemberCService.listCourses(page,size)
  -> JdbcTemplate
  -> course c LEFT JOIN sys_user t ON t.id=c.teacher_id
  -> MemberCService.page()
  -> camelizeList()
  -> ApiResponse.success(Map page)
```

SQL 字段：`c.id,c.course_code,c.name,t.real_name AS teacher_name,c.semester,c.status`；过滤 `c.deleted=0`；排序 `c.id DESC`。

### 2.2 实验任务

```text
GET /api/experiment-tasks
  -> MemberCController.experimentTasks(page,size)
  -> MemberCService.listExperimentTasks(page,size)
  -> JdbcTemplate
  -> experiment_task t
     LEFT JOIN course c ON c.id=t.course_id
     LEFT JOIN lab_room r ON r.id=t.room_id
  -> page()/camelizeList()
  -> ApiResponse.success(Map page)
```

SQL 字段：`t.id,t.task_no,c.name AS course_name,t.title,r.name AS room_name,t.content,t.deadline,t.status`；过滤 `t.deleted=0`；排序 `deadline ASC,id DESC`。

### 2.3 实验提交

```text
GET /api/experiment-submissions
  -> MemberCController.experimentSubmissions(page,size,LoginUser)
  -> MemberCService.listExperimentSubmissions(page,size,LoginUser)
  -> Query builder：学生追加 s.student_id=当前用户
  -> experiment_submission s
     INNER JOIN experiment_task t ON t.id=s.task_id
     LEFT JOIN sys_user u ON u.id=s.student_id
  -> page()/camelizeList()
  -> ApiResponse.success(Map page)
```

SQL 字段：`s.id,t.title AS task_title,u.real_name AS student_name,s.content,s.score,s.status,s.submitted_at,s.review_comment`；过滤 `s.deleted=0`；排序 `submitted_at DESC,id DESC`。

## 3. 数据来源

| 数据 | 主表 | 关联表 | 当前关联字段 | Phase 2 使用范围 |
| --- | --- | --- | --- | --- |
| 课程 | `course` | `sys_user` | `course.teacher_id -> sys_user.id` | 课程真实字段和教师范围 |
| 任务 | `experiment_task` | `course`,`lab_room` | `course_id`,`room_id` | 任务基本信息、课程名、实验室名 |
| 提交 | `experiment_submission` | `experiment_task`,`sys_user` | `task_id`,`student_id` | 提交基本信息和学生本人范围 |
| 学生课程可见性 | Phase 1 `course_class`,`student_class` | `course`,`sys_user` | `course_id,class_id,student_id` | 新查询优先使用正式班级关系 |
| 历史学生可见性 | `experiment_submission` | `experiment_task` | `student_id,task_id` | 新关系为空时，已有本人提交的任务仍可见 |

Phase 2 不读取 `experiment_process`、`experiment_attendance`、`experiment_process_equipment`、`score_history`，也不新增评分、预约、过程或设备字段。

## 4. 当前分层情况

| 层 | 当前状态 | Phase 2 目标 |
| --- | --- | --- |
| Controller | `MemberCController` 聚合多个领域 | 新增 `TeachingQueryController`，只提供三个 `/api/teaching/**` GET |
| Service | `MemberCService` 内联查询、分页和 Map 转换 | 新增 `TeachingQueryService`，做权限数据范围、筛选、分页和 VO 映射 |
| Mapper | 当前没有教学 Mapper，SQL 在 Service 的 `JdbcTemplate` | Phase 2 Mapper 只查询角色可见 ID，避免复制旧三段列表 SQL |
| Entity | 当前教学查询无 Entity | 新增最小只读教学 Entity，表达现有表真实字段，不直接返回 |
| DTO | 当前只有 Controller query 参数 | 新增 `TeachingCourseDTO`、`TeachingTaskQueryDTO`、`TeachingSubmissionQueryDTO` |
| VO | 当前使用 `Map<String,Object>` | 新增 typed Course/Task/Submission VO，字段不超出现有 SQL |

## 5. 可迁移代码

- `MemberCService.listCourses/listExperimentTasks/listExperimentSubmissions` 的字段口径、排序和分页上限可以作为新契约基线。
- `MemberCService.page()` 的安全页码规则：page 最小 1，size 限制 1–100。
- 当前 `LoginUser.getUserId()/getUserType()/getRoles()` 可用于数据范围判断。
- `ApiResponse<T>`、`PageResult<T>`、`@AuthenticationPrincipal LoginUser`、`@PreAuthorize` 直接复用。
- 现有 `@MapperScan("com.hd.lab.**.mapper")` 已在 Phase 1 验证，可扫描 teaching Mapper。
- Phase 1 `TeachingSchemaMapper` 可保留为扫描契约，新增真实查询 Mapper。

## 6. 不能直接迁移的代码

- 不能直接复制 `MemberCService` 三段列表 SQL到新 Mapper，否则在禁止修改 Legacy Service 的前提下会形成两套查询事实。
- 不能直接复用 `Map<String,Object>` 作为新接口返回，否则无法满足 DTO/VO 和类型约束。
- 不能复用当前“教师和管理员都看全部”的提交逻辑；教师必须按 `course.teacher_id` 限制。
- 不能把 `user_type` 作为唯一授权依据；Controller 用 `@PreAuthorize`，Service 仍需做角色和数据范围。
- 不能直接依赖 Phase 1 班级关系返回学生任务，因为新表当前可能为空；需要兼容已有提交对应任务，且无任何关系的任务不能擅自对学生公开。
- 不能提前加入 `score/reviewComment` 到 Phase 2 新提交 VO；虽然旧表/旧接口已有这些字段，它们属于评分展示，当前目标只迁移提交基本查询。旧接口仍保持原字段。
- 不能修改 `MemberCController`、`MemberCService`、`TeachingView.vue`、`frontend/src/api/modules.ts`。

## 7. Phase 2 迁移策略

为同时满足“Legacy 文件零修改”“旧接口继续运行”“不复制列表 SQL”，采用临时只读 Gateway：

1. 新 `LegacyTeachingQueryGateway` 只委托 `MemberCService` 三个现有查询方法，批量读取旧结果。
2. 新 `TeachingQueryScopeMapper` 只查询教师/学生可见的 course/task/submission ID，不承担列表投影。
3. 新 `TeachingQueryService` 在 typed VO 上完成关键词/状态筛选和最终分页。
4. 管理员读取全部；教师用负责课程/任务/提交 ID 过滤；学生课程/任务按正式班级关系与本人历史提交取并集，提交只保留本人；实验室管理员只读课程/任务资源，不返回提交。
5. 新 Controller 使用 `/api/teaching/courses|tasks|submissions` 和 `@PreAuthorize`。
6. 旧接口完全不动，继续走原链路；Phase 3 前再评估让 Legacy Controller 委托新 Service 的 Facade 切换。

该 Gateway 是明确的过渡依赖，不是最终领域边界。它让 Phase 2 不复制列表 SQL，但代价是新查询会批量拉取 Legacy 数据后分页，数据量扩大后必须在后续阶段把唯一列表查询正式下沉 Mapper，并让旧接口通过 Adapter 复用它。

## 8. 风险与验证重点

- **性能**：内存过滤适合当前小数据和迁移期，不适合长期大数据；设置每批 100 并按 total 循环读取。
- **数据可见性**：Phase 1 班级关系为空时，学生只能看到本人已有提交对应任务，不恢复旧“看全部”行为。
- **旧字段兼容**：新 VO 不包含评分字段，但旧提交接口必须继续包含 `score/reviewComment`。
- **权限**：管理员、教师、学生、实验室管理员四类必须分别测试；权限注解和 Service 范围缺一不可。
- **分页**：必须在数据范围和筛选完成后计算 total 与切页，不能过滤单个旧分页后直接返回。
- **不可变更文件**：最终使用 Git diff 单独验证四个禁止修改文件零差异。

