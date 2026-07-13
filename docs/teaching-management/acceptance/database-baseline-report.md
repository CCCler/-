# 教学管理数据库基线验收报告

> 验证日期：2026-07-13  
> 范围：教学管理 Phase 10B 数据库基线整合；不包含生产数据迁移、生产部署或业务功能变更。

## 1. 基线 SQL 用途

新环境使用 `database/schema/teaching-management-v1.sql` 一次性创建教学管理模块 v1 的最终结构。该脚本直接定义最终表、字段、默认值、索引和唯一约束，不包含历史 `ALTER`，也不包含测试数据、固定用户、固定角色 ID、`DROP`、`DELETE` 或 `UPDATE` 语句。

基线 SQL 只拥有教学领域表。`course`、`file_resource`、`lab_room`、`lab_equipment`、`room_reservation`、用户与 RBAC 等主数据表仍由平台基础 schema 或各自模块负责；完整应用的新环境初始化应先完成“不含本报告 18 张教学表”的平台基础结构，再执行本基线。

当前 `database/schema/init.sql` 仍包含 `experiment_task`、`experiment_submission` 等历史教学表定义，因此新环境不能直接采用“完整执行 `init.sql` 后再执行基线”的顺序，否则 `CREATE TABLE IF NOT EXISTS` 会保留旧结构。正确方式是由部署编排提供非教学基础 schema，再执行本基线；`init.sql + 增量迁移` 仅用于第 2 节所述历史升级路径。

权限初始化具有以下兼容行为：

- `sys_permission`、`sys_role`、`sys_role_permission` 三表均存在时，通过 `INSERT IGNORE` 初始化教学权限。
- RBAC 表不存在时跳过权限初始化，教学表仍可在纯空数据库中创建。
- 角色授权通过 `role_code` 和 `permission_code` 关联，不依赖主键值。
- 脚本使用基础 RBAC 与增强 RBAC 的共同字段，兼容 `database/schema/init.sql` 和当前最终 RBAC 结构。

## 2. 增量迁移用途

已有环境继续使用 `database/migration/` 中的历史升级路径，不使用基线覆盖已有表。Phase 10B 未修改或删除任何历史迁移文件；入口验收修复新增了数据型权限迁移，完整教学迁移依赖顺序为：

1. `2026-07-13-teaching-phase1.sql`
2. `2026-07-13-teaching-phase3-task.sql`
3. `2026-07-13-teaching-phase4-submission.sql`
4. `2026-07-13-teaching-phase5-review.sql`
5. `2026-07-13-teaching-phase6-reservation.sql`
6. `2026-07-13-teaching-phase7-process.sql`
7. `2026-07-13-teaching-phase7-5-convergence.sql`
8. `2026-07-13-teaching-phase8a-qr.sql`
9. `2026-07-13-teaching-phase10b-permission-alignment.sql`

Phase 7.5 必须在 Phase 7 后执行，不能使用文件名字典序代替业务依赖顺序。其他非教学迁移继续按所属模块的部署规范执行。

## 3. 最终表列表

| 领域 | 最终表 |
| --- | --- |
| 教学班级 | `teaching_class`、`student_class`、`course_class` |
| 实验任务 | `experiment_task`、`experiment_task_attachment`、`experiment_task_equipment` |
| 实验提交 | `experiment_submission`、`experiment_submission_file`、`submission_history` |
| 批阅评分 | `experiment_submission_review`、`submission_review_item`、`score_history` |
| 教学预约 | `experiment_reservation`、`reservation_equipment` |
| 实验过程 | `experiment_process`、`experiment_attendance`、`experiment_process_equipment`、`experiment_process_log` |

共 18 张教学表、242 个字段。全景模块没有教学专属表，因此基线未重复创建全景结构。

## 4. 字段变化总结

- `experiment_task` 已直接包含 `published_at`、`closed_at`、`archived_at`、`version`、`total_score` 等最终字段。
- `experiment_submission` 已直接包含 `current_version`、`is_late`、`returned_at`、`returned_by`、`return_comment`，并保留旧字段兼容。
- `experiment_reservation` 已直接包含 `class_id`、`room_reservation_id` 和并发 `version`。
- `experiment_process` 保持学生级执行实例，包含 `student_id`、`reservation_id`、实际起止时间和过程状态。
- `experiment_process_equipment` 包含 `user_id`、`borrow_id`、`usage_source` 以及过程设备幂等查询索引。
- 每张教学表均包含 `id BIGINT`、`created_at`、`updated_at`、`deleted`；并保留阶段实现所需审计字段。

关键索引已覆盖：

- 任务课程/状态与截止时间：`idx_experiment_task_course`、`idx_experiment_task_deadline`。
- 提交学生/状态及任务学生唯一约束：`idx_submission_student`、`uk_submission_task_student`。
- 预约实验室、教师、班级时间查询：`idx_experiment_reservation_room_time`、`idx_experiment_reservation_teacher_time`、`idx_experiment_reservation_class_time`。
- 过程设备幂等查询：`idx_process_equipment_idempotent`，并保留 `uk_process_equipment`。

## 5. 验证过程

验证使用本机 MySQL 8.0.17、Maven 3.8.8、Spring Boot 3.3.5。测试数据库均使用 `lab_teaching_*_20260713` 前缀，与现有 `lab_management` 隔离。

### 5.1 空库基线验证

1. 创建空数据库 `lab_teaching_baseline_20260713`。
2. 连续执行两次 `database/schema/teaching-management-v1.sql`。
3. 查询 `information_schema` 核对目标表、字段和索引。
4. 结果：两次执行均成功，目标教学表为 18 张；17 个 `teaching:*` 教学权限无重复，不再生成无前缀权限码。

### 5.2 历史迁移路径验证

1. 创建空数据库 `lab_teaching_migration_20260713`。
2. 将 `database/schema/init.sql` 的数据库名仅在临时验证输入中替换为临时库名。
3. 按第 2 节顺序执行九个教学迁移；最后一个迁移只补权限数据，不改变教学表结构。
4. 结果：全部迁移成功，目标教学表为 18 张。

### 5.3 Spring Boot 与 Mapper 验证

教学基线只负责教学表。为启动完整应用，在基线临时库中额外导入当前平台非教学表的“仅结构、无数据”快照，然后将测试数据源指向该临时库：

- `LabManagementApplicationTests`：通过，Spring Boot 上下文正常启动。
- `TeachingPhase1SkeletonTest`：通过，`@MapperScan("com.hd.lab.**.mapper")` 能发现教学 Mapper。
- 完整后端回归：35 个测试套件、148 个测试，0 失败、0 错误、0 跳过。

首次完整回归曾因验证支撑库取自“仅教学迁移后的旧非教学结构”，缺少设备模块 `lab_equipment.qr_token` 而失败；改为当前非教学最终空结构后全部通过。该问题属于验证环境依赖不完整，不属于教学基线缺表，也未通过越界修改教学 SQL 解决。

### 5.4 权限验证

- 在基础 RBAC 结构中连续执行两次基线：17 个 `teaching:*` 教学权限，重复权限编码和无前缀权限编码均为 0 个。
- 临时创建四种标准 `role_code` 后再次执行：按编码生成 44 条角色权限关系。
- 基线文件未包含固定角色 ID、固定用户或本地账号。

## 6. 差异检查结果

差异检查以 `information_schema.TABLES`、`COLUMNS`、`STATISTICS` 为依据，比较基线库与历史迁移库的 18 张教学表：

| 比较项 | 基线库 | 迁移库 | 差异 |
| --- | ---: | ---: | ---: |
| 表 | 18 | 18 | 0 |
| 字段 | 242 | 242 | 0 |
| 索引组成项 | 155 | 155 | 0 |

严格比较包含表引擎、表字符集/排序规则、表注释、字段顺序、字段类型、可空性、默认值、额外属性、字段字符集/排序规则、字段注释、索引名称、唯一性、索引列顺序、前缀长度和索引类型。最终结果为零差异。

## 7. 剩余风险与使用约束

- 本基线不是平台全库初始化脚本；完整应用启动前必须先创建用户、权限、课程、文件、实验室、设备和普通场地预约等外部模块结构。
- 当前平台尚未提供独立的“非教学基础 schema”文件；新环境部署编排必须从基础结构中排除本报告的 18 张教学表，不能直接把未裁剪的 `init.sql` 与基线串行执行。
- 跨模块关系沿用现有逻辑关联，没有在基线中新增可能阻断历史数据的物理外键。
- RBAC 表不存在时权限会被有意跳过；平台 RBAC 完成后需再次执行基线，或由统一权限部署流程初始化。
- 角色授权只识别 `ROLE_ADMIN`、`ROLE_TEACHER`、`ROLE_STUDENT`、`ROLE_LAB_MANAGER`；定制角色需由管理员按实际职责授权。
- 本次验证是本地空库和自动化回归，不替代生产备份恢复演练、历史数据抽样核对或正式部署验收。
