# 教学管理领域模块安全迁移计划

> 依据：`docs/teaching-management/design/architecture.md`、`docs/teaching-management/design/database-er.md`、`docs/teaching-management/design/state-machine.md`、`docs/teaching-management/design/module-boundary.md`。Phase 1–9B 已按渐进方式建立新领域能力；`course`、`experiment_task`、`experiment_submission`、旧接口和 `TeachingView.vue` 仍在线兼容，最终删除旧逻辑尚未执行，任何后续阶段都不得直接删除或破坏。

## 1. 迁移目标与完成标准

目标是把当前混在 `memberc` 聚合模块中的教学逻辑，安全迁移到独立 `com.hd.lab.teaching` 领域模块，同时保持旧接口、现有数据和当前 `TeachingView.vue` 在过渡期可运行。

完成标准：

1. 新教学包拥有 Controller、Service、Mapper、DTO、VO、状态规则与权限校验。
2. `/api/teaching/**` 成为新前端正式接口。
3. `/api/courses`、`/api/experiment-tasks`、`/api/experiment-submissions` 在兼容窗口内仍返回旧字段契约。
4. 旧、新 URL 共用同一业务 Service 和同一数据库事实源，不发生双写漂移。
5. `course`、`experiment_task`、`experiment_submission` 原数据不丢失，旧主键不改变。
6. 班级、过程、签到、成绩历史等新增关系可逐步启用，不阻断没有新关系的历史数据查询。
7. 每阶段有上线门禁、观测指标、回滚开关和可验证的上一稳定版本。

## 2. 当前代码映射

### 2.1 当前真实实现

当前不存在 `MemberCMapper` 教学 Mapper。教学 SQL 直接写在：

- `backend/src/main/java/com/hd/lab/memberc/MemberCService.java`
  - `listCourses()`：查询 `course`，关联 `sys_user` 教师。
  - `listExperimentTasks()`：查询 `experiment_task`，关联 `course`、`lab_room`。
  - `listExperimentSubmissions()`：查询 `experiment_submission`，关联 `experiment_task`、`sys_user`，学生按当前用户过滤。
  - `createExperimentSubmission()`：通过 `JdbcTemplate` 查询后 UPDATE/INSERT 提交。
  - `page()`、`camelizeList()`：Map 分页和字段驼峰转换辅助逻辑。
- `backend/src/main/java/com/hd/lab/memberc/MemberCController.java`
  - `courses()`、`experimentTasks()`、`experimentSubmissions()`、`createExperimentSubmission()`。
- `frontend/src/views/TeachingView.vue`
  - `load()` 直接调用 `memberCApi.experimentTasks()/experimentSubmissions()`。
  - `submitExperiment()` 直接调用 `memberCApi.submitExperiment()`。
- `frontend/src/api/modules.ts`
  - `memberCApi` 是页面实际使用入口。
  - 另有 `teachingApi`，但它只是对 `memberCApi` 的弱类型包装，当前页面未使用。
- `frontend/src/types/api.ts`
  - `ExperimentTask`、`ExperimentSubmission`、`ExperimentSubmissionPayload`、`PageResult`。
- `frontend/src/router/index.ts`
  - `/teaching -> TeachingView.vue`，权限 `teaching:view`。

### 2.2 旧代码到未来领域层映射

| 旧职责 | 当前位置 | 未来位置 | 迁移方式 |
| --- | --- | --- | --- |
| 旧 URL 接收与默认分页参数 | `MemberCController` 四个方法 | 兼容 `TeachingLegacyFacadeController` 或保留原方法委托 Adapter | 先委托，最后才删除原方法 |
| 新教学 REST API | 无 | `teaching/controller/*Controller.java` | 新增 `/api/teaching/**`，不覆盖旧路径 |
| 课程查询 | `MemberCService.listCourses()` | `teaching/service/CourseService` + `teaching/mapper/CourseMapper` | 先复制契约测试，再移动 SQL |
| 任务查询 | `MemberCService.listExperimentTasks()` | `TeachingTaskService` + `TeachingTaskMapper` | 保持旧字段别名和排序 |
| 提交查询/写入 | `MemberCService.listExperimentSubmissions()/createExperimentSubmission()` | `SubmissionService` + `SubmissionMapper` | 先兼容现状，再引入状态机/版本规则 |
| Map 请求/响应 | `MemberCRequests`、`Map<String,Object>` | `teaching/dto`、`teaching/vo` | Adapter 负责旧 Map/旧 payload 与新 DTO/VO 转换 |
| 分页 | `MemberCService.page()` 返回 Map | `PageResult<VO>` | 旧 Facade 再映射为旧 JSON 字段，避免破坏旧前端 |
| 教学 SQL | `MemberCService` 内联 `JdbcTemplate` | `teaching/mapper` 注解 SQL（与当前项目 Mapper 规范一致） | 不在一期同时改 ORM 策略与业务行为 |
| 前端页面 | `TeachingView.vue` | 教学容器 + Dashboard/Task/Review/Analytics 页面 | 先建立兼容路由，再逐页切流 |
| 前端 API | `api/modules.ts` 的 `memberCApi/teachingApi` | `frontend/src/api/teaching.ts` | 页面先改为 typed API，兼容期 teaching.ts 可仍访问旧 URL |
| 前端类型 | `types/api.ts` | `frontend/src/types/teaching.ts` | 兼容期 re-export，避免一次性修改所有 import |

### 2.3 未来包结构

```text
backend/src/main/java/com/hd/lab/teaching/
├─ controller/
│  ├─ CourseController.java
│  ├─ TeachingClassController.java
│  ├─ TeachingTaskController.java
│  ├─ ExperimentProcessController.java
│  ├─ AttendanceController.java
│  ├─ SubmissionController.java
│  ├─ GradeController.java
│  └─ TeachingStatisticsController.java
├─ service/
│  ├─ CourseService.java
│  ├─ TeachingTaskService.java
│  ├─ SubmissionService.java
│  ├─ ExperimentProcessService.java
│  ├─ GradeService.java
│  └─ legacy/TeachingLegacyAdapterService.java
├─ mapper/
│  ├─ CourseMapper.java
│  ├─ TeachingTaskMapper.java
│  ├─ SubmissionMapper.java
│  ├─ TeachingClassMapper.java
│  ├─ ExperimentProcessMapper.java
│  └─ GradeHistoryMapper.java
├─ dto/
├─ vo/
├─ model/ or entity/
├─ enums/
└─ support/
```

## 3. 迁移原则

### 3.1 必须遵守

- **保留旧接口兼容**：旧 URL 在兼容窗口内不改方法、路径、认证方式、分页默认值和旧字段名称。
- **不一次性大重构**：查询、任务、提交、评分分阶段迁移；包结构、DTO、权限、状态机、数据库扩展不在同一发布一次完成。
- **新旧代码并存过渡**：旧 Controller/前端入口可存在，但业务规则只有一份，新旧入口委托同一新 Service。
- **数据逐步迁移**：保留三张主表和主键，只新增关系表/可空字段/索引；历史数据通过兼容规则可读。
- **每阶段可运行**：每一阶段都必须通过构建、测试和旧页面回归，才能进入下一阶段。
- **先读后写**：先迁移只读查询，确认结果等价后，再迁移任务和提交写操作。
- **单一写路径**：切换写接口时只允许一个业务实现落库；禁止旧 Service、新 Service 各自执行写 SQL。
- **扩展-迁移-收缩**：先扩展 schema/API，再迁移流量，最后清理旧代码；不先删除再补救。

### 3.2 兼容门禁

每阶段上线前必须满足：

1. 旧接口契约快照测试通过。
2. 新旧查询对同一数据库返回的关键字段、total、排序一致。
3. 新写路径可通过旧 URL 和新 URL 各执行一次幂等/冲突测试。
4. 权限测试证明新 URL 不扩大旧数据范围；旧 URL 接入新权限时有明确发布说明。
5. 迁移 SQL 在数据库副本演练并记录耗时、锁影响与回滚脚本。
6. Git 变更不夹带无关模块重构。

## 4. 后端迁移计划

### 4.1 阶段 1：建立 teaching 包结构

**目标**：建立空领域骨架、统一契约测试和兼容适配边界，不改变任何线上行为或 SQL 执行路径。

**修改文件**：

- `backend/pom.xml`：原则上不需要新增依赖；若无必要不得修改。
- 可选在 `MemberCController.java` 增加注释/委托准备，但本阶段建议不改业务方法。

**新增文件**：

- `teaching/controller`、`service`、`mapper`、`dto`、`vo`、`enums` 包目录及最小类骨架。
- `teaching/service/legacy/TeachingLegacyAdapterService.java` 接口/适配边界。
- `backend/src/test/java/com/hd/lab/teaching/TeachingLegacyContractTest.java`，固定旧四接口的路径、字段、分页与权限现状。
- `TeachingArchitectureContractTest.java`，防止 teaching Mapper 跨写设备/预约/RBAC 表（可用静态契约测试）。

**风险**：

- 空骨架被误接入生产路径；同名 Bean 或 RequestMapping 冲突。
- 过早引入复杂抽象，尚未迁移就改变行为。

**回滚方式**：

- 删除未被引用的新增包和测试即可；旧 `MemberCController/Service` 未改变。

**阶段验收**：后端全量测试与旧四接口烟测通过，应用启动无 Mapping/Bean 冲突。

### 4.2 阶段 2：迁移查询接口

**目标**：迁移课程、任务、提交查询，保持旧结果完全兼容；新 `/api/teaching/**` 提供 typed VO。

**修改文件**：

- `MemberCController.java`：旧 GET 方法改为委托 `TeachingLegacyAdapterService`。
- `MemberCService.java`：保留非教学逻辑；教学查询方法可先成为 deprecated 委托，暂不删除。
- `SecurityConfig.java`：通常无需改 URL 认证基线；新 Controller 使用 `@PreAuthorize`。

**新增文件**：

- `CourseController.java`、`TeachingTaskController.java`、`SubmissionController.java` 的只读接口。
- `CourseService/TeachingTaskService/SubmissionService` 查询方法。
- `CourseMapper/TeachingTaskMapper/SubmissionMapper`，迁入当前三段查询 SQL。
- 查询 DTO/VO 与 `TeachingLegacyAdapterServiceImpl`。
- 新旧查询等价测试、分页/排序测试、学生数据范围测试。

**SQL 迁移规则**：

- 第一版保留当前 JOIN、WHERE、ORDER BY 和字段别名。
- Mapper 先返回 typed projection/VO；Adapter 再转换成旧字段集合。
- 不同时改变默认 page/size（旧默认 1/20）、排序和空值行为。

**风险**：

- `JdbcTemplate` Map 转 typed VO 后时间/数字序列化变化。
- `snake_case -> camelCase` 行为与现有 `camelizeList()` 不一致。
- 新权限使旧客户端突然 403，或学生/教师数据范围与旧行为不一致。

**回滚方式**：

- 通过内部配置 `teaching.legacy.read-delegate-enabled=false` 或发布回退，把旧 GET 方法重新指向原 `MemberCService` 查询。
- 新 Controller 可临时下线；数据库无变化，不需数据回滚。

**阶段验收**：同库双读比对关键字段、记录数、顺序；旧 `TeachingView.vue` 不修改也能正常加载。

### 4.3 阶段 3：迁移任务管理

**目标**：在新模块实现任务 CRUD 和发布/撤回/关闭/补做/归档/取消，旧任务 GET 继续兼容。

**修改文件**：

- `TeachingTaskController/Service/Mapper`：增加写操作和状态机。
- `MemberCController/Service`：只保留旧任务 GET 委托；没有旧任务写接口，不需要造兼容写入口。
- 审计权限迁移脚本（属于数据库阶段脚本的一部分）。

**新增文件**：

- `TaskCreateDTO/TaskUpdateDTO/TaskReasonDTO`、`ExperimentTaskVO/StateActionVO`。
- `TaskStatus` 枚举与 `TaskStatePolicy`。
- 任务管理 Service/Mapper 测试、状态迁移测试、`@PreAuthorize` 合约测试。

**风险**：

- 当前 `experiment_task.status` 为自由字符串，历史异常值导致枚举映射失败。
- 发布时依赖尚未建立的课程班级关系，旧任务无法满足新前置条件。
- 状态写操作与旧查询缓存/视图不一致。

**回滚方式**：

- 新写接口通过功能开关关闭；旧查询保持可用。
- 状态迁移必须在同一事务内，失败不落半状态。
- 对已经合法产生的新状态不做盲目 SQL 回退；回滚应用后仍由兼容查询展示未知状态，必要时使用审核过的补偿脚本。

**阶段验收**：新任务完整状态机测试通过；历史 `draft/published` 任务可读；旧任务列表字段无变化。

### 4.4 阶段 4：迁移提交管理

**目标**：把当前提交查询和创建/覆盖逻辑迁入 `SubmissionService`，逐步引入草稿、版本、退回、重提和附件规则。

**修改文件**：

- `MemberCController.createExperimentSubmission()`：改为调用 Legacy Adapter。
- `MemberCService.createExperimentSubmission()`：先 deprecated 委托，观察期后删除方法体。
- `SubmissionController/Service/Mapper`：新旧写入口共用唯一写方法。

**新增文件**：

- `SubmissionDraftDTO/SubmitDTO/ReturnDTO`、Submission VO/Version VO。
- 可选提交版本表迁移（如果产品已确认版本要求）；若未确认，先不扩展唯一约束。
- 附件绑定适配与提交状态策略。
- 旧 payload Adapter：忽略学生客户端传入的 `studentId`，以 JWT 当前用户为准。

**切换顺序**：

1. 旧 POST 先委托新 Service，但保持“创建或更新并返回 id/status”的旧响应。
2. 新 `/api/teaching/submissions/**` 开启草稿/提交命令。
3. 新前端切到新接口后，旧 POST 进入 deprecated 监测期。
4. 观察无旧客户端调用后再停止旧 POST 写能力。

**风险**：

- 当前 `(task_id,student_id)` 唯一键与多版本/多过程提交冲突。
- 旧接口允许传 `studentId`，修复越权可能改变依赖这一漏洞的非正规调用。
- 旧逻辑原地覆盖提交，新逻辑保留版本，响应/最终记录语义不同。

**回滚方式**：

- 新写功能开关关闭，新 POST 草稿/版本命令停止；旧 URL 仍委托兼容写方法。
- 不删除已写入的版本/附件关系；旧查询忽略新扩展表仍能读取主提交。
- 如唯一约束尚未调整，可安全回到旧一任务一学生模型；调整唯一约束必须单独发布且有反向检查脚本。

**阶段验收**：同一学生不能代他人提交；旧 POST 契约通过；重复/版本冲突、截止时间和课程成员权限测试通过。

### 4.5 阶段 5：迁移评分

**目标**：实现教师批阅、退回、评分和成绩修改历史；保留 `experiment_submission.score/review_comment` 作为当前成绩快照。

**修改文件**：

- `SubmissionController/Service/Mapper`：批阅/退回状态。
- 新 `GradeController/GradeService`：成绩更正与历史查询。
- `OperationAudit` 接入评分和成绩更正。

**新增文件**：

- `SubmissionReviewDTO/ReviewVO`、`GradeChangeDTO/GradeHistoryVO`。
- `GradeHistoryMapper` 与 `score_history` 表对应模型。
- 批阅权限、课程教师数据范围、成绩乐观锁和审计测试。

**风险**：

- 历史 `reviewed` 提交已有成绩但没有历史行。
- 成绩快照与 `score_history` 在事务失败时不一致。
- 已归档任务是否可改分尚未确认。

**回滚方式**：

- 禁用评分/改分新接口，查询仍显示 `experiment_submission.score/review_comment`。
- `score_history` 是追加审计表，不在应用回滚时删除；保留用于追溯。
- 快照与历史必须同事务写入；不允许靠异步最终一致性补成绩审计。

**阶段验收**：首次评分、退回重提、成绩更正、版本冲突、归档限制和完整审计通过。

### 4.6 阶段 6：删除旧教学逻辑

**目标**：在兼容观察期结束且无旧调用后，清理 memberc 中的教学实现，但是否保留旧 URL Facade 由弃用策略决定。

**修改文件**：

- `MemberCController.java`：删除四个教学方法，或把旧路径迁到独立 `TeachingLegacyFacadeController`。
- `MemberCService.java`：删除 `listCourses/listExperimentTasks/listExperimentSubmissions/createExperimentSubmission` 及仅为其使用的 SQL/辅助代码；确认 `page()/camelizeList()` 是否仍被其他 memberc 业务使用后才可删除。
- 清理 deprecated 标记、功能开关和临时双读指标。

**新增文件**：

- 原则上无。若决定长期保留旧 URL，则新增/保留独立 `TeachingLegacyFacadeController.java` 及其契约测试，替代在 `MemberCController` 中继续保留教学方法。

**删除文件**：

- 只删除已确认无调用的临时 Adapter 版本或旧契约转换层。
- 不删除旧 URL Facade，除非监控证明兼容窗口结束且发布了破坏性版本通知。

**风险**：

- 隐藏客户端仍调用旧 URL。
- 删除共享辅助函数影响 IoT、安全、耗材、效能等 MemberC 逻辑。
- 日志/监控采样不足，误判无流量。

**回滚方式**：

- 保留上一发布制品和 Legacy Facade 分支；快速回滚应用即可，数据库向后兼容。
- 不在同一发布删除旧代码、旧权限和旧数据库兼容字段。

**阶段验收**：至少一个明确兼容窗口内旧调用量为零；全量 memberc 回归通过；旧 URL 若保留 Facade 仍有契约测试。

## 5. 数据库迁移方案

### 5.1 基本策略

- `course`、`experiment_task`、`experiment_submission` 保持表名、主键和现有列，不做重建/换表迁移。
- 使用新的时间戳增量脚本，例如 `database/migration/2026-07-xx-teaching-domain.sql`；不直接修改生产初始化结果。
- 先新增可空字段和新表，再回填，再加约束；大表索引单独评估锁时间。
- 新表初期不强制真实 FK，沿用项目逻辑关联策略；但必须建索引并由 Service 校验引用。
- DDL 与数据回填分脚本或分事务批次，避免一个脚本失败后无法判断执行进度。

### 5.2 表命名对齐

本计划采用需求中指定的物理表名：

| 本计划表名 | 与 ER 文档概念的对应 |
| --- | --- |
| `teaching_class` | 同名 |
| `course_class` | 同名 |
| `student_class` | 对应 `database-er.md` 中的概念表 `teaching_class_student`；实施前只保留一个物理名称，禁止两表并存 |
| `experiment_process` | 同名 |
| `attendance` | 对应概念表 `experiment_attendance` |
| `score_history` | 对应成绩修改历史概念 |

若团队更倾向领域前缀，可在实施评审统一改为 `teaching_class_student/experiment_attendance/grade_history`；一旦首个迁移落库，不再随意改名。

### 5.3 已有表扩展

#### `course`

- 保留：`id,course_code,name,teacher_id,semester,status` 与审计/软删字段。
- 第一阶段不迁移 `teacher_id`；它仍是主讲教师权威字段。
- 可选新增：`version INT NOT NULL DEFAULT 0` 用于乐观锁；在多人授课需求确认前不新增 `course_teacher`。
- 状态历史值 `draft/active` 保留；新增 `closed` 时先扩展应用兼容，再产生新值。

#### `experiment_task`

- 保留：`task_no,course_id,room_id,content,deadline,status`。
- 可选新增：`published_at,closed_at,archived_at,version`，初期均允许 NULL。
- 旧 `room_id` 继续表示推荐实验室；实际实施场地进入 `experiment_process.room_id`。
- 历史 `draft/published` 原样保留，不批量改为新状态。

#### `experiment_submission`

- 保留：`task_id,student_id,content,file_id,score,status,submitted_at,review_comment`。
- 可选新增：`process_id NULL,version DEFAULT 1,reviewer_id NULL,reviewed_at NULL,grade_version DEFAULT 0`。
- 第一阶段保留唯一键 `uk_submission_task_student(task_id,student_id)`；只有明确支持多过程多提交后，才设计替代唯一键，且必须先检查重复语义。
- `score/review_comment` 保持当前最终快照，`score_history` 只记录变化历史。

### 5.4 新增表字段建议

#### `teaching_class`

`id,class_code,class_name,grade,major,status,created_at,updated_at,created_by,updated_by,deleted`

- 唯一索引：`uk_teaching_class_code(class_code)`。
- 查询索引：`idx_teaching_class_grade_major_status(grade,major,status,deleted)`。

#### `course_class`

`id,course_id,class_id,status,created_at,updated_at,created_by,updated_by,deleted`

- 唯一索引：`uk_course_class(course_id,class_id)`（若软删后允许重绑，需要把唯一性策略设计清楚）。
- 反查索引：`idx_course_class_class(class_id,status,deleted)`。

#### `student_class`

`id,class_id,student_id,joined_at,left_at,status,created_at,updated_at,created_by,updated_by,deleted`

- 查询索引：`idx_student_class_class(class_id,status,deleted)`、`idx_student_class_student(student_id,status,deleted)`。
- 唯一约束：不能简单只用 `(class_id,student_id)` 阻止历史重入；可用活动关系唯一策略或 Service 校验，实施前评审。

#### `experiment_process`

`id,process_no,task_id,class_id,room_id,reservation_id,start_time,end_time,actual_start_time,actual_end_time,status,remark,version,created_at,updated_at,created_by,updated_by,deleted`

- 唯一索引：`uk_experiment_process_no(process_no)`。
- 查询索引：`idx_process_task_status(task_id,status,deleted)`、`idx_process_class_time(class_id,start_time,end_time)`、`idx_process_room_time(room_id,start_time,end_time,status)`、`idx_process_reservation(reservation_id)`。
- `reservation_id` 引用现有 `room_reservation`，不复制预约状态。

#### `attendance`

`id,process_id,student_id,check_in_at,check_out_at,status,source,managed_reason,created_at,updated_at,created_by,updated_by,deleted`

- 唯一索引：`uk_attendance_process_student(process_id,student_id)`。
- 查询索引：`idx_attendance_student(student_id,status)`、`idx_attendance_process_status(process_id,status,deleted)`。

#### `score_history`

`id,submission_id,task_id,student_id,old_score,new_score,old_review_comment,new_review_comment,reason,grade_version,changed_by,changed_at,audit_no`

- 追加写，不软删除。
- 查询索引：`idx_score_history_submission(submission_id,changed_at)`、`idx_score_history_task_student(task_id,student_id)`、`idx_score_history_changed_by(changed_by,changed_at)`。

### 5.5 数据初始化与回填

#### 班级关系

- 不把 `sys_user.dept` 自动当成可靠班级主数据直接落库。
- 可生成候选报告：按 `user_type='student'` 的 `dept` 分组，人工确认后再创建 `teaching_class` 和 `student_class`。
- 无法确认班级的历史学生保持“未归班”，旧提交仍按 `student_id` 可读。
- `course_class` 不能从现有表可靠推导，必须由课程教师/管理员确认；不得把所有学生自动绑定全部课程。

#### 实验过程

- 不为每条旧任务强制生成过程。历史任务在新 UI 中显示“历史任务（无过程记录）”。
- 如演示需要，可为 `published` 且有 `room_id` 的任务生成候选过程，但时间不能仅由 deadline 推断，必须人工确认。

#### 签到

- 历史库没有可信签到数据，不做伪造回填。
- 历史任务统计中的签到率显示“无数据”，而不是 0%。

#### 成绩历史

- 对已有 `status='reviewed'` 且 `score IS NOT NULL` 的提交，可插入一条 `baseline` 历史记录：`old_score=NULL,new_score=当前score,reason='legacy baseline'`，`changed_by` 优先 `updated_by`，时间优先 `updated_at/submitted_at`。
- baseline 必须标记来源，不能伪装成真实成绩修改。
- 回填前后校验 reviewed 数量、非空 score 数量与 baseline 数量。

### 5.6 兼容旧数据

- 新查询使用 LEFT JOIN 新表，缺失班级/过程/历史时返回 NULL/空集合，不过滤掉旧课程、任务、提交。
- Adapter 保留旧字段：课程 `teacherName`，任务 `courseName/roomName`，提交 `taskTitle/studentName/content/score/status/submittedAt/reviewComment`。
- 新状态解析必须支持当前 `draft/published/submitted/reviewed/pending/approved/rejected`。
- 新权限和数据范围启用前，先评估旧非教师角色实际调用；安全收紧需要发布说明，但不能保留已知越权。
- 回填脚本必须幂等：使用唯一业务键、批次标识或 `INSERT ... SELECT ... WHERE NOT EXISTS`，并输出受影响行数。

### 5.7 数据库回滚

- 应用回滚优先于 schema 回滚：新增表/列保持存在，旧应用会忽略它们。
- 不在紧急回滚时 DROP 新表/列；DROP 只在迁移完成后的独立清理窗口考虑。
- 数据回填提供反向删除条件，只删除本批次可识别的候选/baseline 数据，不删除人工后续修改。
- 索引如影响写性能可单独删除，但先保存 DDL 与执行耗时。

## 6. 前端迁移方案

### 6.1 当前到目标映射

当前：

- `frontend/src/views/TeachingView.vue`
- `frontend/src/api/modules.ts` 的 `memberCApi` 与未使用 `teachingApi`
- `frontend/src/types/api.ts` 教学类型
- `/teaching` 单路由

目标首批拆分（按本任务指定）：

| 目标页面/组件 | 建议文件 | 职责 |
| --- | --- | --- |
| 教学总览 | `frontend/src/views/teaching/TeachingDashboard.vue` | 指标、待办、近期任务 |
| 任务管理 | `frontend/src/views/teaching/TaskManagement.vue` | 任务列表、筛选、分页、状态动作 |
| 提交批阅 | `frontend/src/views/teaching/SubmissionReview.vue` | 学生提交与教师批阅工作区；后续可再拆角色子组件 |
| 教学分析 | `frontend/src/views/teaching/TeachingAnalytics.vue` | 提交、成绩、资源统计 |

该命名是迁移最小集合；完整 UI 设计中的更多页面可在后续阶段继续拆分。不要在第一批同时创建十个空页面。

### 6.2 前端阶段

#### F1：建立 typed API 与类型

**修改文件**：`frontend/src/api/modules.ts` 仅增加 deprecated 注释/导出桥接；`types/api.ts` 可 re-export。

**新增文件**：`frontend/src/api/teaching.ts`、`frontend/src/types/teaching.ts`、API 契约测试。

**切换方式**：`teaching.ts` 第一版仍可调用旧 URL，但返回 typed `PageResult`；`TeachingView.vue` 从 `memberCApi` 切到 `teachingApiClient`，UI 不变。

**风险**：字段类型和空值变化；旧 `teachingApi` 命名冲突。

**回滚**：恢复 `TeachingView.vue` 对 `memberCApi` 的 import；无路由/数据变化。

#### F2：路由壳与 Dashboard

**修改文件**：`router/index.ts`、`MainLayout.vue` 菜单策略、`TeachingView.vue`。

**新增文件**：`views/teaching/TeachingDashboard.vue`、教学布局/二级导航组件。

**路由策略**：`/teaching` 保持不变，先渲染 Dashboard；旧单页可临时保留 `/teaching/legacy`，仅在内部回滚开关开启时可访问，不进入菜单。

**风险**：旧书签行为改变；后端统计 API 未就绪。

**回滚**：路由重新指向原 `TeachingView.vue`；Dashboard 文件可保留不使用。

#### F3：任务管理切流

**新增**：`TaskManagement.vue` 和 TaskTable/TaskForm/StatusActions 组件。

**路由**：新增 `/teaching/tasks`；Dashboard 任务卡跳转新页。

**API**：列表先用新查询；写按钮按后端阶段 3 功能开关显示。

**风险**：新旧列表分页/排序不一致；权限按钮错误显示。

**回滚**：隐藏任务子路由入口，Dashboard 跳回旧 `/teaching`；后端旧 GET 仍兼容。

#### F4：提交与批阅切流

**新增**：`SubmissionReview.vue` 及学生列表、报告、评分子组件；学生提交编辑可先作为角色化区域，后续拆独立页。

**API**：新 submission draft/submit/review/history；旧 POST 仅作为兼容。

**风险**：未保存草稿、附件、版本冲突、教师与学生同页权限泄漏。

**回滚**：关闭新提交/批阅路由和按钮；学生临时回旧 `TeachingView.vue` 提交，前提是旧 Adapter 仍开启。

#### F5：教学分析切流

**新增**：`TeachingAnalytics.vue`，复用 `MetricCard/TrendChart`。

**风险**：历史班级/签到缺失导致 0 与“无数据”混淆。

**回滚**：隐藏分析菜单；不影响核心教学流程。

#### F6：清理旧前端

**修改/删除**：确认无路由/测试引用后，删除或改造原 `TeachingView.vue`；从 `modules.ts` 删除教学方法；从 `types/api.ts` 删除已迁移定义。

**门禁**：全局 `rg` 无 `memberCApi.experimentTasks/experimentSubmissions/submitExperiment` 页面调用；新路由稳定一个兼容窗口。

**回滚**：保留上一构建产物/提交；不要在同一发布删除旧前端和旧后端 Facade。

### 6.3 组件拆分原则

- 页面负责路由参数、页面级查询和布局。
- `TaskTable/TaskForm/SubmissionReview` 等组件负责单一工作区，不直接读取 Router 或 localStorage。
- `PermissionButton/SearchPanel/StatusTag/MetricCard/TrendChart` 继续复用；教学状态映射向后兼容扩展。
- 不把全部教学数据放入巨型 Pinia Store；跨页只保存筛选/学期，详情以路由 ID 重新获取。

## 7. 接口兼容策略

### 7.1 路径映射

| 旧接口 | 新接口 | 兼容行为 |
| --- | --- | --- |
| `GET /api/courses` | `GET /api/teaching/courses` | 旧 Facade 调新 `CourseService`，返回旧字段子集与旧分页默认值 |
| `GET /api/experiment-tasks` | `GET /api/teaching/tasks` | 旧 Facade 调新 `TeachingTaskService`，保留旧排序和字段 |
| `GET /api/experiment-submissions` | `GET /api/teaching/submissions` | 旧 Facade 调新 `SubmissionService`，保留 studentName 等字段；数据范围由新安全规则执行 |
| `POST /api/experiment-submissions` | 新草稿/提交命令接口 | `TeachingLegacyAdapterService` 把旧 payload 转为“保存并提交”；忽略客户端 studentId，使用 JWT 当前用户 |

### 7.2 是否需要 Facade Controller

**需要。** 推荐在阶段 2 后使用独立 `TeachingLegacyFacadeController` 接管旧四路径，原因：

- `MemberCController` 可逐步解除教学职责。
- 旧 URL 的 deprecated、日志、调用量监控和响应转换集中。
- 避免新 `Teaching*Controller` 同时承担新旧响应语义。

Facade 只做：参数默认值、调用 Adapter、旧 VO 转换、弃用响应头/日志（若采用）。Facade 不写 SQL、不实现状态机、不访问 Mapper。

### 7.3 是否需要 Adapter Service

**需要。** `TeachingLegacyAdapterService` 负责：

- 旧 query/payload 到新 DTO。
- 新 `PageResult<VO>` 到旧 JSON 字段集合。
- 旧 POST 单步“提交”到新草稿+提交命令的事务编排。
- 记录旧接口调用量、客户端与错误率。

Adapter 不复制业务校验；所有权限、课程成员、截止时间、状态规则由新领域 Service 执行。

### 7.4 切流与下线

1. **0% 新前端**：新接口内部验证，旧前端完全不变。
2. **影子读**：旧请求主读旧实现、后台比较新查询结果；只记录差异，不影响响应。
3. **旧 URL 委托新实现**：仍服务旧前端，验证 Adapter。
4. **新前端灰度**：按环境或账号启用新路由；写路径仍唯一。
5. **100% 新前端**：旧 URL 保留并监控。
6. **弃用窗口**：响应/文档声明 deprecated，调用量连续为零。
7. **清理**：删除旧 memberc 教学逻辑；是否保留 Facade 根据外部客户端决定。

禁止在生产做“旧写一份、新写一份”的双写验证。写一致性用事务测试、数据库副本和单一写路径验证。

## 8. 测试迁移

### 8.1 数据库测试

- 空库执行全量 schema + 所有增量迁移。
- 现有演示库副本执行增量迁移，验证三张旧表行数、主键、唯一键、状态与成绩不变。
- 回填前后核对：课程/任务/提交计数、reviewed/score 计数、baseline history 数量。
- 新表唯一约束、索引命中、重复执行幂等测试。
- 旧数据无班级/过程时 LEFT JOIN 不丢行。
- 大表迁移锁和耗时评估；失败脚本可从明确检查点继续。

### 8.2 接口测试

- 旧四接口契约快照：HTTP 方法、URL、默认分页、字段、排序、`ApiResponse` 业务码。
- 新旧 GET 等价测试：同一身份/参数下 records、total 和关键字段一致。
- 旧 POST Adapter 与新提交命令的主记录结果一致。
- 状态机接口测试：合法流转成功，非法流转 `40902`，关联冲突 `40901`。
- 参数校验、资源不存在、重复提交、版本冲突、截止时间测试。

### 8.3 权限测试

- 未认证请求 401；Token 无效 401。
- 管理员有权限才可全局操作，不以 userType 自动放行。
- 教师只能管理本人课程/任务/提交。
- 学生只能看所属课程并操作本人提交；旧 payload 的他人 `studentId` 无效。
- 实验室管理员只处理设备/场地协作，不获得成绩和报告全文。
- 每个新 Controller 的 `@PreAuthorize` 契约测试，以及 Service 数据范围测试。

### 8.4 前端测试

- `frontend/src/api/teaching.test.ts`：路径、参数、响应解包、业务错误。
- 路由测试：新子路由 permission meta、无权限重定向、旧 `/teaching` 兼容。
- 页面测试：加载、空态、分页、筛选、状态标签、按钮权限、命令 loading、错误保留表单。
- 学生提交与教师批阅分别挂载不同 auth 角色，验证敏感区域不渲染。
- `vue-tsc --noEmit`、Vite build、Vitest 全量通过。

### 8.5 回归测试

- MemberC 非教学功能：Dashboard、IoT、安全、耗材、效能全部回归，防止删除共享辅助函数造成影响。
- 当前 `TeachingView.vue` 在阶段 1–3 仍能加载任务、提交和完成学生提交。
- 旧 URL 通过真实 JWT 调用，检查 `ApiResponse.code`，不能只看 HTTP 200。
- 设备、房间预约、文件、审计与 RBAC 跨模块回归。
- 浏览器按管理员、教师、学生、实验室管理员完成真实主流程。

### 8.6 每阶段发布门禁

| 门禁 | 阶段 1 | 阶段 2 | 阶段 3 | 阶段 4 | 阶段 5 | 阶段 6 |
| --- | --- | --- | --- | --- | --- | --- |
| 后端全测 | 必须 | 必须 | 必须 | 必须 | 必须 | 必须 |
| 旧接口契约 | 必须 | 必须 | 必须 | 必须 | 必须 | 视 Facade 保留 |
| 新旧查询比对 | — | 必须 | 必须 | 必须 | 必须 | 完成 |
| 数据迁移演练 | — | 如有 | 必须 | 必须 | 必须 | 清理前必须 |
| 权限矩阵 | 骨架 | 查询 | 任务 | 提交 | 成绩 | 全回归 |
| 旧页面回归 | 必须 | 必须 | 必须 | 必须 | 必须 | 新页面取代后验证重定向 |
| 回滚演练 | 应做 | 必须 | 必须 | 必须 | 必须 | 必须 |

## 9. 风险登记与观测

| 风险 | 级别 | 观测信号 | 缓解 |
| --- | --- | --- | --- |
| 新旧查询字段/排序漂移 | 高 | shadow diff 数量、契约测试 | 先复制 SQL 语义，再优化 |
| 写路径双实现 | 高 | 同业务重复 UPDATE/INSERT、重复日志 | 强制单一 Service，旧入口只 Adapter |
| 历史数据无班级/过程 | 高 | 新查询记录数下降 | LEFT JOIN、历史标签、人工归班 |
| 权限收紧影响旧调用 | 高 | 403 增长、旧接口调用人分布 | 上线前审计调用，发布说明，不能保留越权 |
| 唯一键不支持多版本 | 高 | 重提冲突 | 先确定提交模型，约束变更独立发布 |
| memberc 共享方法误删 | 中 | IoT/安全/耗材回归失败 | 引用搜索 + 全量测试后再删 |
| schema 脚本不可重复 | 中 | 第二次执行失败 | 前置检查、批次表/幂等 SQL |
| 统计把无数据当 0 | 中 | 历史签到率异常为 0 | NULL/无数据语义，口径测试 |
| 旧客户端长期不下线 | 中 | legacy 调用量持续存在 | Facade 长期保留或明确版本治理 |

建议观测项：旧/新 URL 请求量、p95、业务错误码、403 比例、records/total 差异、提交写成功率、状态冲突率、数据库慢查询、迁移批次行数。

## 10. 总体发布与回滚时间线

```mermaid
flowchart LR
    P1["阶段1 包结构/契约"] --> P2["阶段2 查询迁移"]
    P2 --> D1["数据库扩展/回填演练"]
    D1 --> P3["阶段3 任务管理"]
    P3 --> P4["阶段4 提交管理"]
    P4 --> P5["阶段5 评分历史"]
    P5 --> F["新前端逐页切流"]
    F --> O["兼容观察窗口"]
    O --> P6["阶段6 清理旧逻辑"]
```

任一阶段失败时：

1. 先关闭本阶段新路由/功能开关。
2. 把旧 URL 委托切回上一稳定实现（若仍处查询迁移期）。
3. 回滚应用制品；保留向后兼容的新表/列。
4. 停止后续回填，记录批次边界；不要立即 DROP 或覆盖数据。
5. 用旧接口契约与主流程确认恢复，再分析差异。

## 11. 最终清理清单

只有全部满足后才能删除旧教学逻辑：

- 新教学查询、任务、提交、评分稳定通过至少一个完整兼容观察窗口。
- 新前端不再引用 `memberCApi` 教学方法。
- 旧 URL 调用量为零，或决定长期保留 Facade。
- `MemberCService` 教学方法无内部调用，删除后 MemberC 全量回归通过。
- 所有历史课程、任务、提交可由新接口查询。
- 无班级/过程历史数据在 UI/API 中有明确兼容语义。
- 数据回填和 score baseline 有审计报告。
- 回滚到上一应用版本的演练成功。
- 旧接口、旧代码、旧权限、旧兼容字段不在同一发布同时删除。

完成清理后，`memberc` 继续承载其余 IoT、安全、耗材、效能职责；教学领域独立，但仍通过设备、实验室预约、全景、用户权限和公共文件/审计服务协作，不复制它们的主数据与业务规则。
