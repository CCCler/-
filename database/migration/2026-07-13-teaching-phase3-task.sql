-- Teaching management Phase 3: task lifecycle, attachments, and equipment requirements.
-- Incremental and idempotent. Existing columns and rows are not removed or reinterpreted.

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

CREATE TABLE IF NOT EXISTS experiment_task_attachment (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '任务附件关联ID',
  task_id BIGINT NOT NULL COMMENT '实验任务ID',
  file_id BIGINT NOT NULL COMMENT '通用文件资源ID',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '显示顺序',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  UNIQUE KEY uk_task_attachment (task_id, file_id),
  INDEX idx_task_attachment_file (file_id, deleted),
  INDEX idx_task_attachment_task (task_id, sort_order, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验任务附件关联表';

CREATE TABLE IF NOT EXISTS experiment_task_equipment (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '任务设备需求ID',
  task_id BIGINT NOT NULL COMMENT '实验任务ID',
  equipment_id BIGINT NULL COMMENT '指定设备ID',
  equipment_type VARCHAR(64) NULL COMMENT '设备类型需求',
  required_quantity INT NOT NULL DEFAULT 1 COMMENT '需求数量',
  remark VARCHAR(500) NULL COMMENT '需求说明',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  INDEX idx_task_equipment_task (task_id, deleted),
  INDEX idx_task_equipment_equipment (equipment_id, deleted),
  INDEX idx_task_equipment_type (equipment_type, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验任务设备需求表';

INSERT INTO sys_permission
  (permission_code,permission_name,resource,action,permission_type,parent_id,sort_order,status,created_at,updated_at,created_by,updated_by,deleted)
SELECT code,name,'/teaching/tasks',action,'button',NULL,sort_order,'enabled',NOW(),NOW(),1,1,0
FROM (
  SELECT 'teaching:task:view' code,'查看实验任务' name,'view' action,620 sort_order
  UNION ALL SELECT 'teaching:task:manage','管理实验任务','manage',621
  UNION ALL SELECT 'teaching:task:publish','发布实验任务','publish',622
) p WHERE NOT EXISTS (
  SELECT 1 FROM sys_permission x WHERE x.permission_code=p.code AND x.deleted=0
);

INSERT IGNORE INTO sys_role_permission(role_id,permission_id)
SELECT r.id,p.id
FROM sys_role r
JOIN sys_permission p ON p.permission_code IN ('teaching:task:view','teaching:task:manage','teaching:task:publish')
WHERE r.role_code IN ('ROLE_ADMIN','ROLE_TEACHER') AND r.deleted=0 AND p.deleted=0;

INSERT IGNORE INTO sys_role_permission(role_id,permission_id)
SELECT r.id,p.id
FROM sys_role r
JOIN sys_permission p ON p.permission_code='teaching:task:view'
WHERE r.role_code IN ('ROLE_STUDENT','ROLE_LAB_MANAGER') AND r.deleted=0 AND p.deleted=0;
