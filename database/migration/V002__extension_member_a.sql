-- ============================================
-- 组员 A：样品送检 + 电子实验记录本 数据库脚本
-- 独立运行，不依赖其他脚本
-- ============================================

USE lab_management;
SET NAMES utf8mb4;

DELIMITER $$
DROP PROCEDURE IF EXISTS add_extension_member_a_column_if_missing $$
CREATE PROCEDURE add_extension_member_a_column_if_missing(
  IN target_table VARCHAR(64),
  IN target_column VARCHAR(64),
  IN column_definition TEXT
)
BEGIN
  IF NOT EXISTS (
    SELECT 1
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = target_table
      AND column_name = target_column
  ) THEN
    SET @extension_member_a_sql = CONCAT(
      'ALTER TABLE `', target_table, '` ADD COLUMN `', target_column, '` ', column_definition
    );
    PREPARE extension_member_a_stmt FROM @extension_member_a_sql;
    EXECUTE extension_member_a_stmt;
    DEALLOCATE PREPARE extension_member_a_stmt;
  END IF;
END $$
DELIMITER ;

-- 补上 init.sql 中已有的表缺少的字段
CALL add_extension_member_a_column_if_missing('inspection_report', 'conclusion', 'TEXT NULL COMMENT ''检测结论'' AFTER `report_no`');
CALL add_extension_member_a_column_if_missing('inspection_application', 'application_no', 'VARCHAR(64) NULL COMMENT ''申请编号'' AFTER `id`');
CALL add_extension_member_a_column_if_missing('inspection_application', 'description', 'VARCHAR(500) NULL COMMENT ''申请说明'' AFTER `test_item`');
CALL add_extension_member_a_column_if_missing('eln_notebook', 'notebook_no', 'VARCHAR(64) NULL COMMENT ''记录本编号'' AFTER `id`');
CALL add_extension_member_a_column_if_missing('eln_entry', 'entry_no', 'VARCHAR(64) NULL COMMENT ''记录编号'' AFTER `id`');
-- 样品表补上送检项目字段
CALL add_extension_member_a_column_if_missing('sample', 'inspection_item', 'VARCHAR(255) NULL COMMENT ''送检项目'' AFTER `type`');

-- 电子实验记录本补字段
CALL add_extension_member_a_column_if_missing('eln_notebook', 'experiment', 'VARCHAR(255) NULL COMMENT ''所属实验'' AFTER `title`');

-- 实验记录模板表
CREATE TABLE IF NOT EXISTS eln_template (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '模板ID',
  template_name VARCHAR(128) NOT NULL COMMENT '模板名称',
  description VARCHAR(500) NULL COMMENT '模板说明',
  sections TEXT NULL COMMENT '模板节定义 JSON',
  status VARCHAR(32) NOT NULL DEFAULT 'enabled' COMMENT '状态',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL,
  updated_by BIGINT NULL,
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  CONSTRAINT uk_eln_template_name UNIQUE (template_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验记录模板表';

-- 预置两个模板
INSERT IGNORE INTO eln_template (template_name, description, sections, created_at, updated_at) VALUES
('课程实验模板', '适用于教学实验课程记录', '[{"title":"实验目的","hint":"简述本次实验的目标"},{"title":"实验原理","hint":"相关理论背景"},{"title":"实验步骤","hint":"详细操作流程"},{"title":"实验数据","hint":"记录测量结果"},{"title":"实验结论","hint":"总结分析"}]', NOW(), NOW()),
('科研实验模板', '适用于科研项目实验记录', '[{"title":"研究背景","hint":"课题背景与研究问题"},{"title":"实验方案","hint":"实验设计与方法"},{"title":"过程记录","hint":"实验过程与观察"},{"title":"数据分析","hint":"数据整理与初步分析"},{"title":"下一步计划","hint":"后续工作安排"}]', NOW(), NOW());

-- 实验记录版本历史表
CREATE TABLE IF NOT EXISTS eln_entry_version (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '版本记录ID',
  entry_id BIGINT NOT NULL COMMENT '记录条目ID',
  entry_no VARCHAR(64) NOT NULL COMMENT '记录编号',
  version INT NOT NULL COMMENT '版本号',
  title VARCHAR(128) NOT NULL COMMENT '该版本标题',
  content TEXT NULL COMMENT '该版本正文',
  editor_id BIGINT NOT NULL COMMENT '编辑人ID',
  change_summary VARCHAR(500) NULL COMMENT '变更说明',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  INDEX idx_entry_version_entry (entry_id, version)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验记录版本历史表';

CALL add_extension_member_a_column_if_missing('eln_entry_version', 'attachments', 'TEXT NULL COMMENT ''该版本附件JSON'' AFTER `content`');

-- ------------------------------------------
-- 1. 检测任务表（样品送检模块）
-- ------------------------------------------
CREATE TABLE IF NOT EXISTS inspection_task (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '检测任务ID',
  task_no VARCHAR(64) NOT NULL COMMENT '任务编号',
  application_id BIGINT NOT NULL COMMENT '送检申请ID',
  sample_id BIGINT NOT NULL COMMENT '样品ID',
  assignee_id BIGINT NULL COMMENT '检测人员ID',
  schedule_date DATE NULL COMMENT '排期日期',
  result TEXT NULL COMMENT '检测结果',
  status VARCHAR(32) NOT NULL DEFAULT 'pending' COMMENT 'pending/assigned/in_progress/completed',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL,
  updated_by BIGINT NULL,
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  CONSTRAINT uk_inspection_task_no UNIQUE (task_no),
  INDEX idx_inspection_task_app (application_id),
  INDEX idx_inspection_task_assignee (assignee_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='检测任务表';

-- ------------------------------------------
-- 2. 实验记录附件表（电子实验记录本模块）
-- ------------------------------------------
CREATE TABLE IF NOT EXISTS eln_attachment (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '附件ID',
  entry_id BIGINT NOT NULL COMMENT '记录条目ID',
  file_name VARCHAR(255) NOT NULL COMMENT '文件名',
  file_type VARCHAR(64) NOT NULL COMMENT '文件类型',
  file_size BIGINT NOT NULL DEFAULT 0 COMMENT '文件大小',
  file_path VARCHAR(500) NOT NULL COMMENT '文件路径',
  uploader_id BIGINT NULL COMMENT '上传人',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  INDEX idx_eln_attachment_entry (entry_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='电子实验记录附件表';

-- ------------------------------------------
-- 3. 实验记录批注表（电子实验记录本模块）
-- ------------------------------------------
CREATE TABLE IF NOT EXISTS eln_review (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '批注ID',
  entry_id BIGINT NOT NULL COMMENT '记录条目ID',
  reviewer_id BIGINT NOT NULL COMMENT '批注人ID',
  comment TEXT NOT NULL COMMENT '批注意见',
  conclusion VARCHAR(32) NULL COMMENT '结论',
  status VARCHAR(32) NOT NULL DEFAULT 'reviewed' COMMENT '状态',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL,
  updated_by BIGINT NULL,
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  INDEX idx_eln_review_entry (entry_id, created_at),
  INDEX idx_eln_review_reviewer (reviewer_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='电子实验记录批注表';

CALL add_extension_member_a_column_if_missing('eln_review', 'entry_version', 'INT NULL COMMENT ''批注时的版本号'' AFTER `entry_id`');
DROP PROCEDURE IF EXISTS add_extension_member_a_column_if_missing;
