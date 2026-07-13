# 教学管理 Phase 7 数据库说明

## 1. 复用表

Phase 7 继续使用 Phase 1 已创建的：

- `experiment_process`：保存任务、班级、实验室、预约、计划/实际时间、状态和说明。
- `experiment_attendance`：保存过程与学生签到、签退时间和状态。
- `experiment_process_equipment`：保存过程、设备、数量、分配和归还时间。

为兼容本阶段“学生个人过程”语义，迁移 `database/migration/2026-07-13-teaching-phase7-process.sql` 只增加：

- `experiment_process.student_id BIGINT NULL`：标识当前学生；旧班级级过程保持 `NULL`。
- `experiment_process_equipment.user_id BIGINT NULL`：明确设备使用人；旧记录保持 `NULL`。

设备开始时间复用 `allocated_at`，结束时间复用 `actual_return_at`，不创建重复时间字段。

## 2. 新增 `experiment_process_log`

包含用户要求的 `id`、`process_id`、`operator_id`、`action_type`、`content`、`created_at`、`updated_at` 和 `deleted`，并补充 `created_by/updated_by` 与索引。过程启动、签到、设备开始、设备结束、正常结束和异常中断都应新增日志，禁止覆盖历史日志。

## 3. 状态兼容

个人过程使用 `running/completed/interrupted`；`not_started` 表示尚无数据库记录。Phase 1 已有的 `planned/ready/in_progress/suspended/cancelled/terminated` 保留给原班级级过程，不改写旧数据。

## 4. 权限与幂等

新增 `teaching:process:view/start/manage`。学生获得个人查看和操作权限；教师、实验室管理员、管理员获得查看和管理权限。Service 仍按学生本人、任务教师和实验室负责人执行数据范围校验。

脚本使用动态 DDL、`CREATE TABLE IF NOT EXISTS` 和幂等权限写入。索引 `idx_process_student_task_status` 支持重复运行过程检查。回滚前需保留过程日志审计；已有个人过程数据时不建议删除新增列或日志表。
