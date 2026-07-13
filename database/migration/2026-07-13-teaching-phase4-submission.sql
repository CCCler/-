-- Teaching management Phase 4: versioned experiment report submissions.
-- Incremental and idempotent. Existing submission rows and legacy fields remain unchanged.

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

CREATE TABLE IF NOT EXISTS experiment_submission_file (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '提交文件关联ID',
  submission_id BIGINT NOT NULL COMMENT '实验提交ID',
  version_no INT NOT NULL COMMENT '提交版本号',
  file_id BIGINT NOT NULL COMMENT '通用文件资源ID',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '显示顺序',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  UNIQUE KEY uk_submission_version_file (submission_id, version_no, file_id),
  INDEX idx_submission_file_current (submission_id, version_no, sort_order, deleted),
  INDEX idx_submission_file_resource (file_id, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验提交版本文件关联表';

CREATE TABLE IF NOT EXISTS submission_history (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '提交版本历史ID',
  submission_id BIGINT NOT NULL COMMENT '实验提交ID',
  version_no INT NOT NULL COMMENT '版本号',
  content TEXT NULL COMMENT '该版本报告内容',
  status VARCHAR(32) NOT NULL COMMENT '该版本提交状态',
  submitted_at DATETIME NOT NULL COMMENT '该版本提交时间',
  is_late TINYINT NOT NULL DEFAULT 0 COMMENT '该版本是否迟交',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  UNIQUE KEY uk_submission_history_version (submission_id, version_no),
  INDEX idx_submission_history_time (submission_id, submitted_at, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验报告提交版本历史表';

INSERT INTO sys_permission
  (permission_code,permission_name,resource,action,permission_type,parent_id,sort_order,status,created_at,updated_at,created_by,updated_by,deleted)
SELECT code,name,'/teaching/submissions',action,'button',NULL,sort_order,'enabled',NOW(),NOW(),1,1,0
FROM (
  SELECT 'teaching:submission:view' code,'查看实验提交' name,'view' action,630 sort_order
  UNION ALL SELECT 'teaching:submission:submit','提交实验报告','submit',631
  UNION ALL SELECT 'teaching:submission:return','退回实验报告','return',632
) p WHERE NOT EXISTS (SELECT 1 FROM sys_permission x WHERE x.permission_code=p.code AND x.deleted=0);

INSERT IGNORE INTO sys_role_permission(role_id,permission_id)
SELECT r.id,p.id FROM sys_role r JOIN sys_permission p
  ON p.permission_code IN ('teaching:submission:view','teaching:submission:return')
WHERE r.role_code IN ('ROLE_ADMIN','ROLE_TEACHER') AND r.deleted=0 AND p.deleted=0;

INSERT IGNORE INTO sys_role_permission(role_id,permission_id)
SELECT r.id,p.id FROM sys_role r JOIN sys_permission p
  ON p.permission_code IN ('teaching:submission:view','teaching:submission:submit')
WHERE r.role_code='ROLE_STUDENT' AND r.deleted=0 AND p.deleted=0;
