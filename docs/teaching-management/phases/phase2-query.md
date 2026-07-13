# 教学管理 Phase 2 查询迁移说明

## 1. 阶段范围

本阶段只把课程、实验任务和实验提交的查询能力迁移到 `com.hd.lab.teaching` 领域包，并新增只读 REST API。未实现任务创建、编辑、发布、提交、批阅、预约、实验过程或任何前端功能。

受保护的旧文件 `backend/src/main/java/com/hd/lab/memberc/MemberCController.java`、`backend/src/main/java/com/hd/lab/memberc/MemberCService.java`、`frontend/src/views/TeachingView.vue`、`frontend/src/api/modules.ts` 均未修改。

## 2. 新增文件

### 2.1 查询入口与服务

- `backend/src/main/java/com/hd/lab/teaching/controller/TeachingQueryController.java`
  - `courses(TeachingCourseDTO)`
  - `tasks(TeachingTaskQueryDTO)`
  - `submissions(TeachingSubmissionQueryDTO)`
- `backend/src/main/java/com/hd/lab/teaching/service/TeachingQueryService.java`
  - 负责角色范围裁剪、条件筛选、类型转换和分页。
- `backend/src/main/java/com/hd/lab/teaching/service/LegacyTeachingQueryGateway.java`
  - 复用 `MemberCService` 的现有查询快照，避免新旧接口各自复制一套业务查询逻辑。
- `backend/src/main/java/com/hd/lab/teaching/mapper/TeachingQueryScopeMapper.java`
  - 只查询教师或学生有权访问的课程、任务、提交 ID；权限范围不在 Controller 中计算。

### 2.2 DTO、VO 与实体映射

- DTO：
  - `TeachingCourseDTO`
  - `TeachingTaskQueryDTO`
  - `TeachingSubmissionQueryDTO`
- VO：
  - `TeachingCourseVO`
  - `TeachingTaskVO`
  - `TeachingSubmissionVO`
- Entity：
  - `TeachingCourseEntity` 对应 `course`
  - `TeachingTaskEntity` 对应 `experiment_task`
  - `TeachingSubmissionEntity` 对应 `experiment_submission`

三个接口均返回 VO，不直接暴露 Entity。字段限定为现有查询数据，不提前引入评分、预约、实验过程或设备使用字段。

### 2.3 测试与分析文档

- `backend/src/test/java/com/hd/lab/teaching/TeachingPhase2QueryTest.java`
- `docs/teaching-management/phases/history/phase2-analysis.md`
- `docs/teaching-management/phases/phase2-query.md`

本阶段没有修改既有业务文件；上述内容均为新增文件。

## 3. API 列表

| 方法 | URL | 返回结构 | 权限 |
|---|---|---|---|
| GET | `/api/teaching/courses` | `ApiResponse<PageResult<TeachingCourseVO>>` | `teaching:view` 或 `room:view` |
| GET | `/api/teaching/tasks` | `ApiResponse<PageResult<TeachingTaskVO>>` | `teaching:view` 或 `room:view` |
| GET | `/api/teaching/submissions` | `ApiResponse<PageResult<TeachingSubmissionVO>>` | `teaching:view` |

课程支持 `page`、`size`、`keyword`、`semester`、`status`；任务支持 `page`、`size`、`keyword`、`courseId`、`status`；提交支持 `page`、`size`、`keyword`、`taskId`、`status`。页大小在 `TeachingQueryService` 中限制为 1 至 100。

## 4. 新旧接口关系

旧接口继续由 `MemberCController` 和 `MemberCService` 原样提供：

- `/api/courses`
- `/api/experiment-tasks`
- `/api/experiment-submissions`

新接口通过 `LegacyTeachingQueryGateway` 复用旧服务的查询结果，再由 `TeachingQueryService` 执行新领域的权限范围裁剪与 DTO/VO 转换。旧 Controller 无需接入新服务，因此旧调用方行为不变；新接口也没有复制旧查询 SQL。

提交查询网关以不带用户筛选参数的方式取得旧服务快照，然后按 `TeachingQueryScopeMapper` 返回的授权 ID 过滤。这既保持旧服务不变，也规避旧服务动态提交查询在追加学生条件时缺少 SQL 空格的问题。

## 5. 权限说明

- 管理员：通过 `SecurityUtils.isAdmin()` 查询全部课程、任务和提交。
- 教师：`TeachingQueryScopeMapper` 根据 `course.teacher_id = 当前用户 ID` 限定课程，并沿 `course -> experiment_task -> experiment_submission` 限定任务和提交。
- 学生：课程和任务范围来自有效的 `student_class`、`course_class` 关系；为兼容尚未补齐班级关系的旧数据，学生已有提交关联的任务也可见。提交始终只允许 `student_id = 当前用户 ID`。
- 实验室管理员：凭 `room:view` 只读课程和任务资源；本阶段不能查询教学提交。

Controller 使用 `@PreAuthorize` 做接口权限入口校验，Service 使用 `SecurityUtils` 和 Mapper 范围查询做数据级隔离，因此数据权限不是只在 Controller 判断。

## 6. 测试结果

### 6.1 自动化测试

- `mvn.cmd -Dtest=TeachingPhase2QueryTest test`：6 个测试全部通过。
  - 教师只能查询自己负责的任务。
  - 学生只能看到班级可见或自己已提交的任务。
  - 管理员可查询全部。
  - 权限裁剪后的分页正确。
  - 学生只能查询自己的提交。
  - 三个旧接口仍可调用。
- `mvn.cmd test`：58 个测试全部通过，0 failure，0 error。
- `TeachingPhase1SkeletonTest` 随全量测试通过，覆盖 Spring Boot 上下文、Mapper 扫描和 Phase 1 表结构，因此本阶段新增 Mapper 未破坏启动和扫描。

### 6.2 本地真实接口冒烟

在本地 MySQL 与 Spring Boot 端口 `18080` 上，以 `admin`、`teacher01`、`student01` 登录验证：

- 三个 `/api/teaching/*` 查询接口均返回业务码 `0`。
- 教师任务查询和学生任务、提交查询均返回各自授权范围。
- 三个旧接口均返回业务码 `0`。

冒烟服务验证后已停止，未保留后台监听进程。

## 7. 已知风险

1. `LegacyTeachingQueryGateway` 当前按批次读取旧查询快照，再由新服务过滤和分页。它适合兼容迁移期，但数据量很大时会增加内存和 SQL 次数；Phase 3 前应将稳定字段查询逐步下沉为 teaching Mapper 的数据库分页，同时保持旧接口适配。
2. 旧 `MemberCService` 的提交列表在传入学生 ID 时存在动态 SQL 拼接空格风险。本阶段按禁止修改旧服务的约束，通过无范围快照加授权 ID 过滤绕开；后续若修复旧服务，应单独建立回归测试。
3. 旧数据可能没有 `student_class`、`course_class` 关系。本阶段用学生自己的历史提交作为任务可见性的兼容补充；正式启用班级模型前需要完成数据回填与一致性核验。
4. 教师范围目前以 `course.teacher_id` 为准。若后续支持多教师授课，需要新增明确的课程教师关系，而不是扩展现有字段含义。

## 8. Phase 3 准备事项

1. 先确定任务写操作的状态机校验位置和事务边界，再实现创建、编辑、发布、关闭、归档。
2. 为课程班级关系准备真实数据回填脚本和唯一索引核验，不在写接口中临时推断班级归属。
3. 将查询网关逐步替换为 teaching Mapper 原生数据库分页，并用兼容测试保证新旧接口结果一致。
4. 为写操作定义独立 Command DTO，继续禁止直接接收或返回 Entity。
5. Phase 3 开始前单独确认旧提交查询 SQL 的修复范围；不要把兼容修复与任务写能力混在同一变更中。
