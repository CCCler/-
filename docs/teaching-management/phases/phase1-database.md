# 教学管理 Phase 1 数据库迁移说明

> 对应脚本：`database/migration/2026-07-13-teaching-phase1.sql`。本阶段只新增教学领域表和后端包骨架，不修改已有教学数据，不开发 API 或前端页面。

## 1. 迁移范围

新增七张表：

| 表名 | 用途 | 主要关系 |
| --- | --- | --- |
| `teaching_class` | 教学班级主数据 | 通过 `student_class.class_id`、`course_class.class_id` 被引用 |
| `student_class` | 学生与班级关系及成员历史 | `class_id -> teaching_class.id`，`student_id -> sys_user.id` |
| `course_class` | 课程与授课班级关系 | `course_id -> course.id`，`class_id -> teaching_class.id` |
| `experiment_process` | 一次具体实验实施 | `task_id -> experiment_task.id`，并逻辑引用班级、房间和预约 |
| `experiment_attendance` | 学生在一次实验过程中的签到/签退 | `process_id -> experiment_process.id`，`student_id -> sys_user.id` |
| `experiment_process_equipment` | 一次实验过程实际使用的设备 | 逻辑引用 `experiment_process`、`lab_equipment`、`equipment_borrow` |
| `score_history` | 成绩和评语修改历史 | 逻辑引用 `experiment_submission`、`experiment_task`、`sys_user` |

脚本采用 `CREATE TABLE IF NOT EXISTS`，遵循当前仓库时间戳命名和手写 MySQL 迁移方式。与项目现有 schema 一致，仅建立逻辑关联与索引，不局部引入真实外键。

## 2. 公共字段

所有新增表都包含：

- `id BIGINT PRIMARY KEY AUTO_INCREMENT`
- `created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP`
- `updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP`
- `deleted TINYINT NOT NULL DEFAULT 0`

同时保留 `created_by/updated_by`，用于后续接入当前用户和操作审计。`score_history` 虽按业务应只追加不删除，仍按本阶段统一要求包含 `deleted`；后续业务不得把它作为普通可删除记录使用。

## 3. 字段说明

### 3.1 班级与课程关系

- `teaching_class.class_code/class_name/grade/major/status`：班级编码、名称、年级、专业和状态。
- `student_class.joined_at/left_at/status`：保存成员有效期，不把 `sys_user.dept` 当作正式班级关系。
- `course_class.status`：保存课程与班级关系状态；唯一键 `(course_id,class_id)` 防止重复绑定。

### 3.2 实验过程

- `experiment_process.process_no`：过程业务编号。
- `task_id/class_id/room_id/reservation_id`：分别引用任务、教学班级、实际实验室和现有预约。
- `start_time/end_time`：计划时间；`actual_start_time/actual_end_time`：实际时间。
- `status/version`：过程状态与乐观锁版本。

### 3.3 签到与设备

- `experiment_attendance` 以 `(process_id,student_id)` 唯一，保存签到、签退、来源和人工更正原因。
- `experiment_process_equipment` 以 `(process_id,equipment_id)` 唯一，保存借用引用、数量、使用状态、分配和归还时间。
- 设备主状态仍由 `lab_equipment`/设备模块维护，本表只记录教学过程使用事实。

### 3.4 成绩历史

- `score_history` 保存新旧成绩、新旧评语、修改原因、版本、修改人和审计编号。
- `experiment_submission.score/review_comment` 继续作为当前成绩快照；本表不替代主提交。
- 本阶段不回填历史成绩，不修改任何已有提交。

## 4. 旧表检查结论

| 旧表 | Phase 1 是否 ALTER | 结论 |
| --- | --- | --- |
| `course` | 否 | 现有 `id/teacher_id/semester/status` 足以作为新关系的课程主表 |
| `experiment_task` | 否 | 新过程通过 `experiment_process.task_id` 关联；现有任务字段含义不变 |
| `experiment_submission` | 否 | `score_history.submission_id` 可直接关联；本阶段不需要提前新增 process/reviewer/version 字段 |

设计中出现的 `process_id`、`reviewer_id`、`reviewed_at`、生命周期时间和乐观锁列都属于后续功能阶段的可选字段。若后续确需，只能通过独立迁移新增可空字段，并先补兼容测试；本阶段不提前 ALTER。

## 5. 索引

- 班级：班级编码唯一索引，年级/专业/状态查询索引。
- 关系：课程班级唯一索引，学生/班级双向查询索引。
- 过程：过程编号唯一，任务状态、班级时间、房间时间和预约索引。
- 签到：过程学生唯一，学生状态和过程状态索引。
- 设备：过程设备唯一，设备状态和借用记录索引。
- 成绩：按提交时间、任务学生、修改人时间查询索引。

## 6. 兼容性

- 脚本不包含 UPDATE、DELETE、TRUNCATE、DROP 或已有表 ALTER。
- 七张表初始为空；旧接口继续只依赖 `course`、`experiment_task`、`experiment_submission`。
- 后续查询必须使用 LEFT JOIN 或独立查询处理没有班级、过程、签到、成绩历史的旧数据。
- `MemberCController`、`MemberCService` 和 `TeachingView.vue` 本阶段保持不变。

## 7. 回滚方式

应用层回滚不要求删除新表：旧版本不会访问这些表，保留空表是最安全的回滚方式。

若必须物理回滚，先确认七张表仍为空且无后续模块依赖，再按依赖逆序人工执行：

```sql
DROP TABLE IF EXISTS score_history;
DROP TABLE IF EXISTS experiment_process_equipment;
DROP TABLE IF EXISTS experiment_attendance;
DROP TABLE IF EXISTS experiment_process;
DROP TABLE IF EXISTS course_class;
DROP TABLE IF EXISTS student_class;
DROP TABLE IF EXISTS teaching_class;
```

回滚 SQL 不放入正向迁移脚本，避免误执行。只要任一新表已有业务数据，就不得直接 DROP，应先停止新功能、备份并制定数据迁移方案。

## 8. 验证方法

1. 运行 `TeachingPhase1SkeletonTest` 验证迁移脚本包含七张表及统一生命周期字段。
2. Spring Boot 上下文测试验证应用正常启动。
3. `TeachingSchemaMapper` 由 `@MapperScan("com.hd.lab.**.mapper")` 注册，验证 teaching Mapper 包扫描正常。
4. 在 MySQL 8 测试/本地库执行迁移两次，确认成功且七张表存在。
5. 对比迁移前后 `course/experiment_task/experiment_submission` 行数与列定义，确认本脚本未修改它们。

