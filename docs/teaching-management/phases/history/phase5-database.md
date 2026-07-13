# 教学管理 Phase 5 数据库说明

## 1. 现有能力检查

`score_history` 已由 `database/migration/2026-07-13-teaching-phase1.sql` 创建，包含 `submission_id`、`task_id`、`student_id`、新旧分数、新旧评语、修改原因、成绩版本、修改人与修改时间，可直接承担每次成绩落库的历史留痕。本阶段不另建重复成绩历史表。

现有 `experiment_task` 缺少满分，无法校验得分上限。迁移 `database/migration/2026-07-13-teaching-phase5-review.sql` 只新增兼容字段 `total_score DECIMAL(5,2) NULL DEFAULT 100.00`；旧任务按默认 100 分兼容，后续任务可显式设置满分。

## 2. `experiment_submission_review`

每次开始批阅新增一条记录，至少包含用户要求的 `id`、`submission_id`、`reviewer_id`、`score`、`comment`、`review_status`、`review_time`、`created_at`、`updated_at`。额外保存 `submission_version` 和 `total_score` 快照，确保批阅记录能准确指向被评版本及当时满分。

`review_status` 本阶段使用 `reviewing/reviewed`。开始批阅时分数和完成时间为空；完成时在同一事务内写入得分、评价和完成时间。

## 3. `submission_review_item`

支持可选分项评分，保存 `review_id`、`item_name`、`max_score`、`score`、`comment` 和排序。每项得分不得为空、不得小于 0、不得超过该项满分；所有分项得分之和必须等于总分，分项满分之和不得超过任务满分。

两张表均包含 `id BIGINT`、创建/更新时间、创建/更新人和 `deleted`。

## 4. 成绩写入一致性

完成批阅在一个事务内完成：更新 `experiment_submission_review`、新增 `submission_review_item`、更新 `experiment_submission` 最新成绩与状态、写入 `score_history`。`score_history.old_score/old_review_comment` 保存修改前值，`new_score/new_review_comment` 保存本次值，因此禁止无历史直接覆盖成绩。

## 5. 权限与迁移

新增 `teaching:review:view`、`teaching:review:manage`、`teaching:grade:view`。教师和管理员获得批阅与成绩权限，学生只获得成绩查看权限，实验室管理员不获得提交或成绩权限。

脚本通过动态 DDL、`CREATE TABLE IF NOT EXISTS`、存在性查询和 `INSERT IGNORE` 保证幂等。若已产生批阅数据，回滚应先停用接口并保留表；直接删除批阅表或 `total_score` 会破坏成绩审计链，不建议物理回滚。
