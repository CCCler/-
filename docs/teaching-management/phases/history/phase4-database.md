# 教学管理 Phase 4 数据库说明

## 1. `experiment_submission` 检查结论

现有表定义位于 `database/schema/init.sql`。`status`、`submitted_at`、`content` 和 `(task_id,student_id)` 唯一键可以继续作为当前提交快照，但原结构只能原地覆盖一份内容，无法表达版本号、迟交判断和退回信息。现有 `file_id` 只能关联单个文件，不能承载每个版本的多附件。

迁移脚本 `database/migration/2026-07-13-teaching-phase4-submission.sql` 不删除或改写旧字段，只增加：

| 字段 | 类型 | 用途 | 兼容策略 |
|---|---|---|---|
| `current_version` | `INT NULL DEFAULT 1` | 当前版本号 | 旧数据默认按第 1 版处理 |
| `is_late` | `TINYINT NULL DEFAULT 0` | 是否晚于任务截止时间 | 旧数据保持非迟交默认值 |
| `returned_at` | `DATETIME NULL` | 最近退回时间 | 旧数据为 `NULL` |
| `returned_by` | `BIGINT NULL` | 最近退回人 | 旧数据为 `NULL` |
| `return_comment` | `VARCHAR(1000) NULL` | 最近退回意见 | 旧数据为 `NULL` |

`score` 和 `review_comment` 原字段保持不变，Phase 4 不读写评分。

## 2. `experiment_submission_file`

该表复用通用 `file_resource`，只保存 `submission_id`、`version_no`、`file_id` 和排序信息。每次正式提交或重新提交都为对应版本新增关联，不实现文件上传和物理存储。`(submission_id,version_no,file_id)` 唯一键防止同一版本重复绑定文件。

## 3. `submission_history`

每个提交版本保存一条不可覆盖的内容快照，字段包括 `submission_id`、`version_no`、`content`、`status`、`submitted_at` 和 `is_late`。`(submission_id,version_no)` 唯一键保证版本连续且不可重复；主表继续保存最新快照以兼容旧查询。

两张新增表都包含 `id BIGINT`、`created_at`、`updated_at`、`created_by`、`updated_by` 和 `deleted`。

## 4. 权限

迁移新增 `teaching:submission:view`、`teaching:submission:submit`、`teaching:submission:return`。管理员、教师获得查看和退回权限；学生获得查看本人提交和提交权限；实验室管理员不授予提交内容权限。

## 5. 幂等和回滚

脚本通过 `information_schema.COLUMNS` 与动态 DDL 幂等增加列，通过 `CREATE TABLE IF NOT EXISTS` 建表，通过存在性查询和 `INSERT IGNORE` 写权限。回滚前必须备份版本历史和文件关联；如果已产生新版本，不应直接删除新增表。安全回滚方式是先停用 Phase 4 接口并保留结构，导出历史后再按 `experiment_submission_file -> submission_history -> 新增列` 的顺序处理。旧主表和旧接口无需删除。
