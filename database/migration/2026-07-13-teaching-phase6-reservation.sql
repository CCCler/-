-- Teaching management Phase 6: teaching experiment reservations and resource requests.
-- Incremental and idempotent. Existing room_reservation and resource master data remain unchanged.

CREATE TABLE IF NOT EXISTS experiment_reservation (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '教学实验预约ID',
  reservation_no VARCHAR(64) NOT NULL COMMENT '教学预约编号',
  task_id BIGINT NOT NULL COMMENT '实验任务ID',
  teacher_id BIGINT NOT NULL COMMENT '申请教师ID',
  room_id BIGINT NOT NULL COMMENT '实验室ID',
  start_time DATETIME NOT NULL COMMENT '预约开始时间',
  end_time DATETIME NOT NULL COMMENT '预约结束时间',
  student_count INT NOT NULL COMMENT '学生人数',
  status VARCHAR(32) NOT NULL DEFAULT 'pending' COMMENT '预约状态',
  apply_reason VARCHAR(500) NOT NULL COMMENT '申请原因',
  approve_user_id BIGINT NULL COMMENT '审批人ID',
  approve_time DATETIME NULL COMMENT '审批时间',
  approve_comment VARCHAR(500) NULL COMMENT '审批、驳回或取消说明',
  version INT NOT NULL DEFAULT 0 COMMENT '并发版本',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  UNIQUE KEY uk_experiment_reservation_no (reservation_no),
  INDEX idx_experiment_reservation_room_time (room_id,start_time,end_time,status,deleted),
  INDEX idx_experiment_reservation_teacher_time (teacher_id,start_time,end_time,status,deleted),
  INDEX idx_experiment_reservation_task (task_id,status,deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='教学实验预约表';

CREATE TABLE IF NOT EXISTS reservation_equipment (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '预约设备关联ID',
  reservation_id BIGINT NOT NULL COMMENT '教学预约ID',
  equipment_id BIGINT NOT NULL COMMENT '设备资产ID',
  quantity INT NOT NULL DEFAULT 1 COMMENT '预约数量',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  UNIQUE KEY uk_reservation_equipment (reservation_id,equipment_id),
  INDEX idx_reservation_equipment_asset (equipment_id,reservation_id,deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='教学预约设备需求表';

INSERT INTO sys_permission
  (permission_code,permission_name,resource,action,permission_type,parent_id,sort_order,status,created_at,updated_at,created_by,updated_by,deleted)
SELECT code,name,'/teaching/reservations',action,'button',NULL,sort_order,'enabled',NOW(),NOW(),1,1,0
FROM (
  SELECT 'teaching:reservation:view' code,'查看教学预约' name,'view' action,650 sort_order
  UNION ALL SELECT 'teaching:reservation:create','创建教学预约','create',651
  UNION ALL SELECT 'teaching:reservation:approve','审批教学预约','approve',652
) p WHERE NOT EXISTS (SELECT 1 FROM sys_permission x WHERE x.permission_code=p.code AND x.deleted=0);

INSERT IGNORE INTO sys_role_permission(role_id,permission_id)
SELECT r.id,p.id FROM sys_role r JOIN sys_permission p
  ON p.permission_code IN ('teaching:reservation:view','teaching:reservation:create')
WHERE r.role_code='ROLE_TEACHER' AND r.deleted=0 AND p.deleted=0;

INSERT IGNORE INTO sys_role_permission(role_id,permission_id)
SELECT r.id,p.id FROM sys_role r JOIN sys_permission p
  ON p.permission_code IN ('teaching:reservation:view','teaching:reservation:approve')
WHERE r.role_code IN ('ROLE_ADMIN','ROLE_LAB_MANAGER') AND r.deleted=0 AND p.deleted=0;

INSERT IGNORE INTO sys_role_permission(role_id,permission_id)
SELECT r.id,p.id FROM sys_role r JOIN sys_permission p ON p.permission_code='teaching:reservation:view'
WHERE r.role_code='ROLE_STUDENT' AND r.deleted=0 AND p.deleted=0;
