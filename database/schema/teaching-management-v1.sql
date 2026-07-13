-- 智慧实验室教学管理模块 v1 数据库基线
-- 用途：在已有智慧实验室基础数据库上，一次性升级或创建教学管理模块最终结构。
-- 执行效果覆盖 database/migration/ 中 9 个教学增量 SQL；历史迁移文件继续保留作为逐阶段升级路径。
-- 本脚本不包含测试数据、用户或固定角色 ID；RBAC 基础表不存在时自动跳过权限初始化。
-- 生成日期：2026-07-13

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE IF NOT EXISTS `teaching_class` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '教学班级ID',
  `class_code` varchar(64) NOT NULL COMMENT '班级编码',
  `class_name` varchar(128) NOT NULL COMMENT '班级名称',
  `grade` varchar(32) DEFAULT NULL COMMENT '年级',
  `major` varchar(128) DEFAULT NULL COMMENT '专业',
  `status` varchar(32) NOT NULL DEFAULT 'enabled' COMMENT '状态',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_teaching_class_code` (`class_code`),
  KEY `idx_teaching_class_grade_major_status` (`grade`,`major`,`status`,`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='教学班级表';
CREATE TABLE IF NOT EXISTS `student_class` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '学生班级关系ID',
  `class_id` bigint(20) NOT NULL COMMENT '教学班级ID',
  `student_id` bigint(20) NOT NULL COMMENT '学生用户ID',
  `joined_at` datetime DEFAULT NULL COMMENT '加入时间',
  `left_at` datetime DEFAULT NULL COMMENT '离开时间',
  `status` varchar(32) NOT NULL DEFAULT 'active' COMMENT '成员状态',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_student_class_class` (`class_id`,`status`,`deleted`),
  KEY `idx_student_class_student` (`student_id`,`status`,`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学生班级关系表';
CREATE TABLE IF NOT EXISTS `course_class` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '课程班级关系ID',
  `course_id` bigint(20) NOT NULL COMMENT '课程ID',
  `class_id` bigint(20) NOT NULL COMMENT '教学班级ID',
  `status` varchar(32) NOT NULL DEFAULT 'active' COMMENT '关系状态',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_course_class` (`course_id`,`class_id`),
  KEY `idx_course_class_class` (`class_id`,`status`,`deleted`),
  KEY `idx_course_class_course` (`course_id`,`status`,`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程班级关系表';
CREATE TABLE IF NOT EXISTS `experiment_task` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '实验任务ID',
  `task_no` varchar(64) NOT NULL COMMENT '任务编号',
  `course_id` bigint(20) NOT NULL COMMENT '课程ID',
  `title` varchar(128) NOT NULL COMMENT '任务标题',
  `room_id` bigint(20) DEFAULT NULL COMMENT '推荐实验室',
  `content` text COMMENT '任务说明',
  `deadline` datetime NOT NULL COMMENT '截止时间',
  `total_score` decimal(5,2) DEFAULT '100.00' COMMENT '任务满分',
  `status` varchar(32) NOT NULL DEFAULT 'draft' COMMENT '状态',
  `published_at` datetime DEFAULT NULL COMMENT '发布时间',
  `closed_at` datetime DEFAULT NULL COMMENT '关闭时间',
  `archived_at` datetime DEFAULT NULL COMMENT '归档时间',
  `version` int(11) DEFAULT '0' COMMENT '乐观锁版本',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_experiment_task_no` (`task_no`),
  KEY `idx_experiment_task_course` (`course_id`,`status`),
  KEY `idx_experiment_task_deadline` (`deadline`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验任务表';
CREATE TABLE IF NOT EXISTS `experiment_task_attachment` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '任务附件关联ID',
  `task_id` bigint(20) NOT NULL COMMENT '实验任务ID',
  `file_id` bigint(20) NOT NULL COMMENT '通用文件资源ID',
  `sort_order` int(11) NOT NULL DEFAULT '0' COMMENT '显示顺序',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_task_attachment` (`task_id`,`file_id`),
  KEY `idx_task_attachment_file` (`file_id`,`deleted`),
  KEY `idx_task_attachment_task` (`task_id`,`sort_order`,`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验任务附件关联表';
CREATE TABLE IF NOT EXISTS `experiment_task_equipment` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '任务设备需求ID',
  `task_id` bigint(20) NOT NULL COMMENT '实验任务ID',
  `equipment_id` bigint(20) DEFAULT NULL COMMENT '指定设备ID',
  `equipment_type` varchar(64) DEFAULT NULL COMMENT '设备类型需求',
  `required_quantity` int(11) NOT NULL DEFAULT '1' COMMENT '需求数量',
  `remark` varchar(500) DEFAULT NULL COMMENT '需求说明',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_task_equipment_task` (`task_id`,`deleted`),
  KEY `idx_task_equipment_equipment` (`equipment_id`,`deleted`),
  KEY `idx_task_equipment_type` (`equipment_type`,`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验任务设备需求表';
CREATE TABLE IF NOT EXISTS `experiment_submission` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '实验提交ID',
  `task_id` bigint(20) NOT NULL COMMENT '实验任务ID',
  `student_id` bigint(20) NOT NULL COMMENT '学生ID',
  `content` text COMMENT '提交内容',
  `file_id` bigint(20) DEFAULT NULL COMMENT '附件文件ID',
  `score` decimal(5,2) DEFAULT NULL COMMENT '分数',
  `status` varchar(32) NOT NULL DEFAULT 'submitted' COMMENT '状态',
  `submitted_at` datetime NOT NULL COMMENT '提交时间',
  `current_version` int(11) DEFAULT '1' COMMENT '当前提交版本',
  `is_late` tinyint(4) DEFAULT '0' COMMENT '是否迟交',
  `returned_at` datetime DEFAULT NULL COMMENT '退回时间',
  `returned_by` bigint(20) DEFAULT NULL COMMENT '退回人',
  `return_comment` varchar(1000) DEFAULT NULL COMMENT '退回意见',
  `review_comment` varchar(1000) DEFAULT NULL COMMENT '评语',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_submission_task_student` (`task_id`,`student_id`),
  KEY `idx_submission_student` (`student_id`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验提交表';
CREATE TABLE IF NOT EXISTS `experiment_submission_file` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '提交文件关联ID',
  `submission_id` bigint(20) NOT NULL COMMENT '实验提交ID',
  `version_no` int(11) NOT NULL COMMENT '提交版本号',
  `file_id` bigint(20) NOT NULL COMMENT '通用文件资源ID',
  `sort_order` int(11) NOT NULL DEFAULT '0' COMMENT '显示顺序',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_submission_version_file` (`submission_id`,`version_no`,`file_id`),
  KEY `idx_submission_file_current` (`submission_id`,`version_no`,`sort_order`,`deleted`),
  KEY `idx_submission_file_resource` (`file_id`,`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验提交版本文件关联表';
CREATE TABLE IF NOT EXISTS `submission_history` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '提交版本历史ID',
  `submission_id` bigint(20) NOT NULL COMMENT '实验提交ID',
  `version_no` int(11) NOT NULL COMMENT '版本号',
  `content` text COMMENT '该版本报告内容',
  `status` varchar(32) NOT NULL COMMENT '该版本提交状态',
  `submitted_at` datetime NOT NULL COMMENT '该版本提交时间',
  `is_late` tinyint(4) NOT NULL DEFAULT '0' COMMENT '该版本是否迟交',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_submission_history_version` (`submission_id`,`version_no`),
  KEY `idx_submission_history_time` (`submission_id`,`submitted_at`,`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验报告提交版本历史表';
CREATE TABLE IF NOT EXISTS `experiment_submission_review` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '批阅记录ID',
  `submission_id` bigint(20) NOT NULL COMMENT '实验提交ID',
  `submission_version` int(11) NOT NULL COMMENT '被批阅的提交版本',
  `reviewer_id` bigint(20) NOT NULL COMMENT '批阅教师ID',
  `total_score` decimal(5,2) NOT NULL COMMENT '任务满分快照',
  `score` decimal(5,2) DEFAULT NULL COMMENT '本次得分',
  `comment` varchar(1000) DEFAULT NULL COMMENT '批阅评价',
  `review_status` varchar(32) NOT NULL DEFAULT 'reviewing' COMMENT '批阅状态',
  `review_time` datetime DEFAULT NULL COMMENT '完成批阅时间',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_submission_review_submission` (`submission_id`,`created_at`,`deleted`),
  KEY `idx_submission_review_reviewer` (`reviewer_id`,`review_status`,`deleted`),
  KEY `idx_submission_review_version` (`submission_id`,`submission_version`,`review_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验提交批阅记录表';
CREATE TABLE IF NOT EXISTS `submission_review_item` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '分项评分ID',
  `review_id` bigint(20) NOT NULL COMMENT '批阅记录ID',
  `item_name` varchar(128) NOT NULL COMMENT '评分项',
  `max_score` decimal(5,2) NOT NULL COMMENT '评分项满分',
  `score` decimal(5,2) NOT NULL COMMENT '评分项得分',
  `comment` varchar(500) DEFAULT NULL COMMENT '分项评价',
  `sort_order` int(11) NOT NULL DEFAULT '0' COMMENT '排序',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_review_item_review` (`review_id`,`sort_order`,`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验报告分项评分表';
CREATE TABLE IF NOT EXISTS `score_history` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '成绩修改历史ID',
  `submission_id` bigint(20) NOT NULL COMMENT '实验提交ID',
  `task_id` bigint(20) NOT NULL COMMENT '实验任务ID',
  `student_id` bigint(20) NOT NULL COMMENT '学生用户ID',
  `old_score` decimal(5,2) DEFAULT NULL COMMENT '原成绩',
  `new_score` decimal(5,2) DEFAULT NULL COMMENT '新成绩',
  `old_review_comment` varchar(1000) DEFAULT NULL COMMENT '原评语',
  `new_review_comment` varchar(1000) DEFAULT NULL COMMENT '新评语',
  `reason` varchar(500) NOT NULL COMMENT '修改原因',
  `grade_version` int(11) NOT NULL DEFAULT '1' COMMENT '成绩版本',
  `changed_by` bigint(20) NOT NULL COMMENT '修改人',
  `changed_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '修改时间',
  `audit_no` varchar(64) DEFAULT NULL COMMENT '操作审计编号',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_score_history_submission` (`submission_id`,`changed_at`),
  KEY `idx_score_history_task_student` (`task_id`,`student_id`),
  KEY `idx_score_history_changed_by` (`changed_by`,`changed_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='成绩修改历史表';
CREATE TABLE IF NOT EXISTS `experiment_reservation` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '教学实验预约ID',
  `reservation_no` varchar(64) NOT NULL COMMENT '教学预约编号',
  `task_id` bigint(20) NOT NULL COMMENT '实验任务ID',
  `teacher_id` bigint(20) NOT NULL COMMENT '申请教师ID',
  `class_id` bigint(20) DEFAULT NULL COMMENT '教学班级ID；历史空值按任务课程全部有效班级兼容',
  `room_id` bigint(20) NOT NULL COMMENT '实验室ID',
  `room_reservation_id` bigint(20) DEFAULT NULL COMMENT '权威场地预约ID；历史记录允许为空',
  `start_time` datetime NOT NULL COMMENT '预约开始时间',
  `end_time` datetime NOT NULL COMMENT '预约结束时间',
  `student_count` int(11) NOT NULL COMMENT '学生人数',
  `status` varchar(32) NOT NULL DEFAULT 'pending' COMMENT '预约状态',
  `apply_reason` varchar(500) NOT NULL COMMENT '申请原因',
  `approve_user_id` bigint(20) DEFAULT NULL COMMENT '审批人ID',
  `approve_time` datetime DEFAULT NULL COMMENT '审批时间',
  `approve_comment` varchar(500) DEFAULT NULL COMMENT '审批、驳回或取消说明',
  `version` int(11) NOT NULL DEFAULT '0' COMMENT '并发版本',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_experiment_reservation_no` (`reservation_no`),
  KEY `idx_experiment_reservation_room_time` (`room_id`,`start_time`,`end_time`,`status`,`deleted`),
  KEY `idx_experiment_reservation_teacher_time` (`teacher_id`,`start_time`,`end_time`,`status`,`deleted`),
  KEY `idx_experiment_reservation_task` (`task_id`,`status`,`deleted`),
  KEY `idx_experiment_reservation_class_time` (`class_id`,`start_time`,`end_time`,`status`,`deleted`),
  KEY `idx_experiment_reservation_room_link` (`room_reservation_id`,`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='教学实验预约表';
CREATE TABLE IF NOT EXISTS `reservation_equipment` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '预约设备关联ID',
  `reservation_id` bigint(20) NOT NULL COMMENT '教学预约ID',
  `equipment_id` bigint(20) NOT NULL COMMENT '设备资产ID',
  `quantity` int(11) NOT NULL DEFAULT '1' COMMENT '预约数量',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_reservation_equipment` (`reservation_id`,`equipment_id`),
  KEY `idx_reservation_equipment_asset` (`equipment_id`,`reservation_id`,`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='教学预约设备需求表';
CREATE TABLE IF NOT EXISTS `experiment_process` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '实验过程ID',
  `process_no` varchar(64) NOT NULL COMMENT '实验过程编号',
  `task_id` bigint(20) NOT NULL COMMENT '实验任务ID',
  `class_id` bigint(20) NOT NULL COMMENT '教学班级ID',
  `student_id` bigint(20) DEFAULT NULL COMMENT '当前实验学生ID',
  `room_id` bigint(20) DEFAULT NULL COMMENT '实际实验室ID',
  `reservation_id` bigint(20) DEFAULT NULL COMMENT '场地预约ID',
  `start_time` datetime NOT NULL COMMENT '计划开始时间',
  `end_time` datetime NOT NULL COMMENT '计划结束时间',
  `actual_start_time` datetime DEFAULT NULL COMMENT '实际开始时间',
  `actual_end_time` datetime DEFAULT NULL COMMENT '实际结束时间',
  `status` varchar(32) NOT NULL DEFAULT 'planned' COMMENT '过程状态',
  `remark` varchar(1000) DEFAULT NULL COMMENT '过程说明',
  `version` int(11) NOT NULL DEFAULT '0' COMMENT '乐观锁版本',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_experiment_process_no` (`process_no`),
  KEY `idx_process_task_status` (`task_id`,`status`,`deleted`),
  KEY `idx_process_class_time` (`class_id`,`start_time`,`end_time`),
  KEY `idx_process_room_time` (`room_id`,`start_time`,`end_time`,`status`),
  KEY `idx_process_reservation` (`reservation_id`),
  KEY `idx_process_student_task_status` (`student_id`,`task_id`,`status`,`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验过程表';
CREATE TABLE IF NOT EXISTS `experiment_attendance` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '实验签到ID',
  `process_id` bigint(20) NOT NULL COMMENT '实验过程ID',
  `student_id` bigint(20) NOT NULL COMMENT '学生用户ID',
  `check_in_at` datetime DEFAULT NULL COMMENT '签到时间',
  `check_out_at` datetime DEFAULT NULL COMMENT '签退时间',
  `status` varchar(32) NOT NULL DEFAULT 'pending' COMMENT '签到状态',
  `source` varchar(32) DEFAULT NULL COMMENT '签到来源',
  `managed_reason` varchar(500) DEFAULT NULL COMMENT '教师补录或更正原因',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_attendance_process_student` (`process_id`,`student_id`),
  KEY `idx_attendance_student` (`student_id`,`status`),
  KEY `idx_attendance_process_status` (`process_id`,`status`,`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验签到表';
CREATE TABLE IF NOT EXISTS `experiment_process_equipment` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '实验过程设备记录ID',
  `process_id` bigint(20) NOT NULL COMMENT '实验过程ID',
  `equipment_id` bigint(20) NOT NULL COMMENT '设备ID',
  `user_id` bigint(20) DEFAULT NULL COMMENT '设备使用人ID',
  `borrow_id` bigint(20) DEFAULT NULL COMMENT '设备借用记录ID',
  `quantity` int(11) NOT NULL DEFAULT '1' COMMENT '使用数量',
  `status` varchar(32) NOT NULL DEFAULT 'allocated' COMMENT '使用状态',
  `usage_source` varchar(32) DEFAULT NULL COMMENT '使用登记来源：manual/qr',
  `allocated_at` datetime DEFAULT NULL COMMENT '分配时间',
  `actual_return_at` datetime DEFAULT NULL COMMENT '实际归还时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '使用说明',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_process_equipment` (`process_id`,`equipment_id`),
  KEY `idx_process_equipment_equipment` (`equipment_id`,`status`,`deleted`),
  KEY `idx_process_equipment_borrow` (`borrow_id`),
  KEY `idx_process_equipment_idempotent` (`process_id`,`user_id`,`equipment_id`,`status`,`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验过程设备使用记录表';
CREATE TABLE IF NOT EXISTS `experiment_process_log` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '实验过程日志ID',
  `process_id` bigint(20) NOT NULL COMMENT '实验过程ID',
  `operator_id` bigint(20) NOT NULL COMMENT '操作人ID',
  `action_type` varchar(64) NOT NULL COMMENT '动作类型',
  `content` varchar(1000) DEFAULT NULL COMMENT '日志内容',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_process_log_process` (`process_id`,`created_at`,`deleted`),
  KEY `idx_process_log_operator` (`operator_id`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验过程动作日志表';

-- 旧教学库兼容升级：以下条件 DDL 使本脚本对任务开始前已存在的旧教学表具有与增量 migration 相同的升级效果。
-- 所有补列和补索引操作均通过 information_schema 判断，重复执行不会重复修改。

-- Phase 3 任务字段
SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='experiment_task' AND COLUMN_NAME='published_at'),
  'SELECT 1',
  'ALTER TABLE experiment_task ADD COLUMN published_at DATETIME NULL COMMENT ''发布时间'' AFTER status'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='experiment_task' AND COLUMN_NAME='closed_at'),
  'SELECT 1',
  'ALTER TABLE experiment_task ADD COLUMN closed_at DATETIME NULL COMMENT ''关闭时间'' AFTER published_at'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='experiment_task' AND COLUMN_NAME='archived_at'),
  'SELECT 1',
  'ALTER TABLE experiment_task ADD COLUMN archived_at DATETIME NULL COMMENT ''归档时间'' AFTER closed_at'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='experiment_task' AND COLUMN_NAME='version'),
  'SELECT 1',
  'ALTER TABLE experiment_task ADD COLUMN version INT NULL DEFAULT 0 COMMENT ''乐观锁版本'' AFTER archived_at'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;


-- Phase 4 提交字段
SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='experiment_submission' AND COLUMN_NAME='current_version'),
  'SELECT 1',
  'ALTER TABLE experiment_submission ADD COLUMN current_version INT NULL DEFAULT 1 COMMENT ''当前提交版本'' AFTER submitted_at'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='experiment_submission' AND COLUMN_NAME='is_late'),
  'SELECT 1',
  'ALTER TABLE experiment_submission ADD COLUMN is_late TINYINT NULL DEFAULT 0 COMMENT ''是否迟交'' AFTER current_version'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='experiment_submission' AND COLUMN_NAME='returned_at'),
  'SELECT 1',
  'ALTER TABLE experiment_submission ADD COLUMN returned_at DATETIME NULL COMMENT ''退回时间'' AFTER is_late'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='experiment_submission' AND COLUMN_NAME='returned_by'),
  'SELECT 1',
  'ALTER TABLE experiment_submission ADD COLUMN returned_by BIGINT NULL COMMENT ''退回人'' AFTER returned_at'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='experiment_submission' AND COLUMN_NAME='return_comment'),
  'SELECT 1',
  'ALTER TABLE experiment_submission ADD COLUMN return_comment VARCHAR(1000) NULL COMMENT ''退回意见'' AFTER returned_by'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;


-- Phase 5 评分字段
SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='experiment_task' AND COLUMN_NAME='total_score'),
  'SELECT 1',
  'ALTER TABLE experiment_task ADD COLUMN total_score DECIMAL(5,2) NULL DEFAULT 100.00 COMMENT ''任务满分'' AFTER deadline'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;


-- Phase 7 过程字段与索引
SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='experiment_process' AND COLUMN_NAME='student_id'),
  'SELECT 1',
  'ALTER TABLE experiment_process ADD COLUMN student_id BIGINT NULL COMMENT ''当前实验学生ID'' AFTER class_id'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='experiment_process_equipment' AND COLUMN_NAME='user_id'),
  'SELECT 1',
  'ALTER TABLE experiment_process_equipment ADD COLUMN user_id BIGINT NULL COMMENT ''设备使用人ID'' AFTER equipment_id'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='experiment_process' AND INDEX_NAME='idx_process_student_task_status'),
  'SELECT 1',
  'CREATE INDEX idx_process_student_task_status ON experiment_process(student_id,task_id,status,deleted)'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;


-- Phase 7.5 预约收敛字段与索引
SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='experiment_reservation' AND COLUMN_NAME='class_id'),
  'SELECT 1',
  'ALTER TABLE experiment_reservation ADD COLUMN class_id BIGINT NULL COMMENT ''教学班级ID；历史空值按任务课程全部有效班级兼容'' AFTER teacher_id'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='experiment_reservation' AND COLUMN_NAME='room_reservation_id'),
  'SELECT 1',
  'ALTER TABLE experiment_reservation ADD COLUMN room_reservation_id BIGINT NULL COMMENT ''权威场地预约ID；历史记录允许为空'' AFTER room_id'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='experiment_reservation' AND INDEX_NAME='idx_experiment_reservation_class_time'),
  'SELECT 1',
  'CREATE INDEX idx_experiment_reservation_class_time ON experiment_reservation(class_id,start_time,end_time,status,deleted)'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='experiment_reservation' AND INDEX_NAME='idx_experiment_reservation_room_link'),
  'SELECT 1',
  'CREATE INDEX idx_experiment_reservation_room_link ON experiment_reservation(room_reservation_id,deleted)'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;


-- Phase 8A 设备来源字段与索引
SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='experiment_process_equipment' AND COLUMN_NAME='usage_source'),
  'SELECT 1',
  'ALTER TABLE experiment_process_equipment ADD COLUMN usage_source VARCHAR(32) NULL COMMENT ''使用登记来源：manual/qr'' AFTER status'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='experiment_process_equipment' AND INDEX_NAME='idx_process_equipment_idempotent'),
  'SELECT 1',
  'CREATE INDEX idx_process_equipment_idempotent ON experiment_process_equipment(process_id,user_id,equipment_id,status,deleted)'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET FOREIGN_KEY_CHECKS = 1;

-- 教学权限初始化：仅当主系统 RBAC 三张基础表均已创建时执行。
SET @teaching_rbac_table_count = (
  SELECT COUNT(*)
  FROM information_schema.TABLES
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME IN ('sys_permission', 'sys_role', 'sys_role_permission')
);

SET @teaching_permission_sql = IF(
  @teaching_rbac_table_count = 3,
  'INSERT IGNORE INTO sys_permission (permission_code, permission_name, resource, action, permission_type, parent_id, sort_order, status, created_by, updated_by, deleted) VALUES
   (''teaching:view'', ''教学管理查看'', ''/teaching'', ''view'', ''menu'', NULL, 60, ''enabled'', NULL, NULL, 0),
   (''teaching:task:view'', ''查看实验任务'', ''/teaching/tasks'', ''view'', ''button'', NULL, 620, ''enabled'', NULL, NULL, 0),
   (''teaching:task:manage'', ''管理实验任务'', ''/teaching/tasks'', ''manage'', ''button'', NULL, 621, ''enabled'', NULL, NULL, 0),
   (''teaching:task:publish'', ''发布实验任务'', ''/teaching/tasks'', ''publish'', ''button'', NULL, 622, ''enabled'', NULL, NULL, 0),
   (''teaching:submission:view'', ''查看实验提交'', ''/teaching/submissions'', ''view'', ''button'', NULL, 630, ''enabled'', NULL, NULL, 0),
   (''teaching:submission:submit'', ''提交实验报告'', ''/teaching/submissions'', ''submit'', ''button'', NULL, 631, ''enabled'', NULL, NULL, 0),
   (''teaching:submission:return'', ''退回实验报告'', ''/teaching/submissions'', ''return'', ''button'', NULL, 632, ''enabled'', NULL, NULL, 0),
   (''teaching:review:view'', ''查看批阅'', ''/teaching/reviews'', ''view'', ''button'', NULL, 640, ''enabled'', NULL, NULL, 0),
   (''teaching:review:manage'', ''执行批阅'', ''/teaching/reviews'', ''manage'', ''button'', NULL, 641, ''enabled'', NULL, NULL, 0),
   (''teaching:grade:view'', ''查看成绩'', ''/teaching/grades'', ''view'', ''button'', NULL, 642, ''enabled'', NULL, NULL, 0),
   (''teaching:reservation:view'', ''查看教学预约'', ''/teaching/reservations'', ''view'', ''button'', NULL, 650, ''enabled'', NULL, NULL, 0),
   (''teaching:reservation:create'', ''创建教学预约'', ''/teaching/reservations'', ''create'', ''button'', NULL, 651, ''enabled'', NULL, NULL, 0),
   (''teaching:reservation:approve'', ''审批教学预约'', ''/teaching/reservations'', ''approve'', ''button'', NULL, 652, ''enabled'', NULL, NULL, 0),
   (''teaching:process:view'', ''查看实验过程'', ''/teaching/process'', ''view'', ''button'', NULL, 660, ''enabled'', NULL, NULL, 0),
   (''teaching:process:start'', ''操作个人实验过程'', ''/teaching/process'', ''start'', ''button'', NULL, 661, ''enabled'', NULL, NULL, 0),
   (''teaching:process:manage'', ''管理实验过程'', ''/teaching/process'', ''manage'', ''button'', NULL, 662, ''enabled'', NULL, NULL, 0),
   (''teaching:statistics:view'', ''查看教学统计'', ''/teaching/dashboard'', ''view'', ''button'', NULL, 670, ''enabled'', NULL, NULL, 0)',
  'SELECT 1'
);
PREPARE teaching_permission_stmt FROM @teaching_permission_sql;
EXECUTE teaching_permission_stmt;
DEALLOCATE PREPARE teaching_permission_stmt;

-- 角色授权按 role_code 与 permission_code 关联，不依赖任何固定主键。
SET @teaching_role_permission_sql = IF(
  @teaching_rbac_table_count = 3,
  'INSERT IGNORE INTO sys_role_permission (role_id, permission_id)
   SELECT r.id, p.id
   FROM sys_role r
   JOIN sys_permission p
     ON (r.role_code = ''ROLE_ADMIN'' AND p.permission_code IN (''teaching:view'', ''teaching:task:view'', ''teaching:task:manage'', ''teaching:task:publish'', ''teaching:submission:view'', ''teaching:submission:return'', ''teaching:review:view'', ''teaching:review:manage'', ''teaching:grade:view'', ''teaching:reservation:view'', ''teaching:reservation:approve'', ''teaching:process:view'', ''teaching:process:manage'', ''teaching:statistics:view''))
     OR (r.role_code = ''ROLE_TEACHER'' AND p.permission_code IN (''teaching:view'', ''teaching:task:view'', ''teaching:task:manage'', ''teaching:task:publish'', ''teaching:submission:view'', ''teaching:submission:return'', ''teaching:review:view'', ''teaching:review:manage'', ''teaching:grade:view'', ''teaching:reservation:view'', ''teaching:reservation:create'', ''teaching:process:view'', ''teaching:process:manage'', ''teaching:statistics:view''))
     OR (r.role_code = ''ROLE_STUDENT'' AND p.permission_code IN (''teaching:view'', ''teaching:task:view'', ''teaching:submission:view'', ''teaching:submission:submit'', ''teaching:grade:view'', ''teaching:reservation:view'', ''teaching:process:view'', ''teaching:process:start'', ''teaching:statistics:view''))
     OR (r.role_code = ''ROLE_LAB_MANAGER'' AND p.permission_code IN (''teaching:view'', ''teaching:task:view'', ''teaching:reservation:view'', ''teaching:reservation:approve'', ''teaching:process:view'', ''teaching:process:manage'', ''teaching:statistics:view''))
   WHERE r.deleted = 0 AND p.deleted = 0',
  'SELECT 1'
);
PREPARE teaching_role_permission_stmt FROM @teaching_role_permission_sql;
EXECUTE teaching_role_permission_stmt;
DEALLOCATE PREPARE teaching_role_permission_stmt;
