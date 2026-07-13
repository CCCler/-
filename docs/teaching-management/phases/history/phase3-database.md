# 教学管理 Phase 3 数据库说明

## 1. `experiment_task` 检查结论

现有定义位于 `database/schema/init.sql` 的 `experiment_task`。`task_no`、`course_id`、`title`、`room_id`、`content`、`deadline`、`status` 和审计字段足以承载任务草稿及基本内容，但缺少状态动作时间和并发版本。

迁移脚本 `database/migration/2026-07-13-teaching-phase3-task.sql` 仅新增以下兼容字段，不删除字段、不修改已有含义，也不更新旧数据：

| 字段 | 类型 | 用途 | 旧数据兼容 |
|---|---|---|---|
| `published_at` | `DATETIME NULL` | 记录发布动作时间 | 旧任务保持 `NULL` |
| `closed_at` | `DATETIME NULL` | 记录关闭动作时间 | 旧任务保持 `NULL` |
| `archived_at` | `DATETIME NULL` | 记录归档动作时间 | 旧任务保持 `NULL` |
| `version` | `INT NULL DEFAULT 0` | 乐观锁版本 | 旧任务为 `0` 或兼容 `NULL` |

## 2. 新增表

### 2.1 `experiment_task_attachment`

任务与通用 `file_resource` 的关联表。主键为 `id`，逻辑关系为 `task_id -> experiment_task.id`、`file_id -> file_resource.id`；不复制文件名、路径或上传能力。包含 `created_at`、`updated_at`、`created_by`、`updated_by`、`deleted`，并用 `(task_id,file_id)` 唯一索引防止重复绑定。

### 2.2 `experiment_task_equipment`

任务对设备资源的需求关系。主键为 `id`，`task_id` 逻辑关联 `experiment_task.id`，`equipment_id` 可选关联 `lab_equipment.id`；也可以只通过 `equipment_type` 表达类型需求。`required_quantity` 只表示需求数量，不修改 `lab_equipment.status`，不创建借用记录。表包含完整审计字段和软删除字段。

## 3. 权限数据

脚本幂等新增 `teaching:task:view`、`teaching:task:manage`、`teaching:task:publish`：管理员和教师获得三项权限，学生与实验室管理员仅获得查看权限。Service 仍需执行数据范围校验，角色授权不能替代课程归属校验。

## 4. 执行与幂等性

脚本沿用 `database/migration` 的增量 SQL 规范，通过 `information_schema.COLUMNS` 和临时存储过程幂等增加字段，通过 `CREATE TABLE IF NOT EXISTS` 建表，通过存在性查询或 `INSERT IGNORE` 写权限关系。脚本可重复执行，不改变已有任务行。

## 5. 回滚方式

上线前应先备份新增表。若 Phase 3 尚未产生业务数据，可按依赖顺序删除 `experiment_task_equipment`、`experiment_task_attachment`，再删除四个新增列和三项新增权限关系。若已产生任务状态时间、附件或设备需求数据，不建议直接执行 DDL 回滚；应停用新接口并保留新增结构，待数据导出和影响确认后再处理。旧 `experiment_task` 核心字段和旧接口无需回滚。
