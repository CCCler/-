-- Teaching management Phase 5: manual reviews, itemized scores, and grade permissions.
-- Incremental and idempotent. Existing tasks, submissions, scores, and history remain unchanged.

SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='experiment_task' AND COLUMN_NAME='total_score'),
  'SELECT 1',
  'ALTER TABLE experiment_task ADD COLUMN total_score DECIMAL(5,2) NULL DEFAULT 100.00 COMMENT ''任务满分'' AFTER deadline'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS experiment_submission_review (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '批阅记录ID',
  submission_id BIGINT NOT NULL COMMENT '实验提交ID',
  submission_version INT NOT NULL COMMENT '被批阅的提交版本',
  reviewer_id BIGINT NOT NULL COMMENT '批阅教师ID',
  total_score DECIMAL(5,2) NOT NULL COMMENT '任务满分快照',
  score DECIMAL(5,2) NULL COMMENT '本次得分',
  comment VARCHAR(1000) NULL COMMENT '批阅评价',
  review_status VARCHAR(32) NOT NULL DEFAULT 'reviewing' COMMENT '批阅状态',
  review_time DATETIME NULL COMMENT '完成批阅时间',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  INDEX idx_submission_review_submission (submission_id, created_at, deleted),
  INDEX idx_submission_review_reviewer (reviewer_id, review_status, deleted),
  INDEX idx_submission_review_version (submission_id, submission_version, review_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验提交批阅记录表';

CREATE TABLE IF NOT EXISTS submission_review_item (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '分项评分ID',
  review_id BIGINT NOT NULL COMMENT '批阅记录ID',
  item_name VARCHAR(128) NOT NULL COMMENT '评分项',
  max_score DECIMAL(5,2) NOT NULL COMMENT '评分项满分',
  score DECIMAL(5,2) NOT NULL COMMENT '评分项得分',
  comment VARCHAR(500) NULL COMMENT '分项评价',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '排序',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  INDEX idx_review_item_review (review_id, sort_order, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验报告分项评分表';

INSERT INTO sys_permission
  (permission_code,permission_name,resource,action,permission_type,parent_id,sort_order,status,created_at,updated_at,created_by,updated_by,deleted)
SELECT code,name,resource,action,'button',NULL,sort_order,'enabled',NOW(),NOW(),1,1,0
FROM (
  SELECT 'teaching:review:view' code,'查看批阅' name,'/teaching/reviews' resource,'view' action,640 sort_order
  UNION ALL SELECT 'teaching:review:manage','执行批阅','/teaching/reviews','manage',641
  UNION ALL SELECT 'teaching:grade:view','查看成绩','/teaching/grades','view',642
) p WHERE NOT EXISTS (SELECT 1 FROM sys_permission x WHERE x.permission_code=p.code AND x.deleted=0);

INSERT IGNORE INTO sys_role_permission(role_id,permission_id)
SELECT r.id,p.id FROM sys_role r JOIN sys_permission p
  ON p.permission_code IN ('teaching:review:view','teaching:review:manage','teaching:grade:view')
WHERE r.role_code IN ('ROLE_ADMIN','ROLE_TEACHER') AND r.deleted=0 AND p.deleted=0;

INSERT IGNORE INTO sys_role_permission(role_id,permission_id)
SELECT r.id,p.id FROM sys_role r JOIN sys_permission p ON p.permission_code='teaching:grade:view'
WHERE r.role_code='ROLE_STUDENT' AND r.deleted=0 AND p.deleted=0;
