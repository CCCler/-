-- Teaching management Phase 7: student experiment process records and action logs.
-- Incremental and idempotent. Existing process, attendance, and equipment records remain unchanged.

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

CREATE TABLE IF NOT EXISTS experiment_process_log (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '实验过程日志ID',
  process_id BIGINT NOT NULL COMMENT '实验过程ID',
  operator_id BIGINT NOT NULL COMMENT '操作人ID',
  action_type VARCHAR(64) NOT NULL COMMENT '动作类型',
  content VARCHAR(1000) NULL COMMENT '日志内容',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  INDEX idx_process_log_process (process_id,created_at,deleted),
  INDEX idx_process_log_operator (operator_id,created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验过程动作日志表';

SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='experiment_process' AND INDEX_NAME='idx_process_student_task_status'),
  'SELECT 1',
  'CREATE INDEX idx_process_student_task_status ON experiment_process(student_id,task_id,status,deleted)'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

INSERT INTO sys_permission
  (permission_code,permission_name,resource,action,permission_type,parent_id,sort_order,status,created_at,updated_at,created_by,updated_by,deleted)
SELECT code,name,'/teaching/process',action,'button',NULL,sort_order,'enabled',NOW(),NOW(),1,1,0
FROM (
  SELECT 'teaching:process:view' code,'查看实验过程' name,'view' action,660 sort_order
  UNION ALL SELECT 'teaching:process:start','操作个人实验过程','start',661
  UNION ALL SELECT 'teaching:process:manage','管理实验过程','manage',662
) p WHERE NOT EXISTS (SELECT 1 FROM sys_permission x WHERE x.permission_code=p.code AND x.deleted=0);

INSERT IGNORE INTO sys_role_permission(role_id,permission_id)
SELECT r.id,p.id FROM sys_role r JOIN sys_permission p
  ON p.permission_code IN ('teaching:process:view','teaching:process:start')
WHERE r.role_code='ROLE_STUDENT' AND r.deleted=0 AND p.deleted=0;

INSERT IGNORE INTO sys_role_permission(role_id,permission_id)
SELECT r.id,p.id FROM sys_role r JOIN sys_permission p
  ON p.permission_code IN ('teaching:process:view','teaching:process:manage')
WHERE r.role_code IN ('ROLE_ADMIN','ROLE_TEACHER','ROLE_LAB_MANAGER') AND r.deleted=0 AND p.deleted=0;
