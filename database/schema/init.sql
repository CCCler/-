-- 智慧实验室运行及管理平台数据库初始化脚本
-- MySQL 8.x

CREATE DATABASE IF NOT EXISTS lab_management
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE lab_management;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS backup_record;
DROP TABLE IF EXISTS server_node;
DROP TABLE IF EXISTS panorama_hotspot;
DROP TABLE IF EXISTS panorama_scene;
DROP TABLE IF EXISTS research_activity;
DROP TABLE IF EXISTS research_project;
DROP TABLE IF EXISTS eln_entry;
DROP TABLE IF EXISTS eln_notebook;
DROP TABLE IF EXISTS inspection_report;
DROP TABLE IF EXISTS inspection_application;
DROP TABLE IF EXISTS sample;
DROP TABLE IF EXISTS api_log;
DROP TABLE IF EXISTS api_client;
DROP TABLE IF EXISTS data_dictionary;
DROP TABLE IF EXISTS message_notice;
DROP TABLE IF EXISTS operation_log;
DROP TABLE IF EXISTS file_resource;
DROP TABLE IF EXISTS metric_snapshot;
DROP TABLE IF EXISTS efficiency_metric;
DROP TABLE IF EXISTS stock_flow;
DROP TABLE IF EXISTS material_apply;
DROP TABLE IF EXISTS material_batch;
DROP TABLE IF EXISTS material_item;
DROP TABLE IF EXISTS experiment_submission;
DROP TABLE IF EXISTS experiment_task;
DROP TABLE IF EXISTS course;
DROP TABLE IF EXISTS rectification_task;
DROP TABLE IF EXISTS hygiene_rectification;
DROP TABLE IF EXISTS hygiene_score;
DROP TABLE IF EXISTS duty_checkin;
DROP TABLE IF EXISTS duty_schedule;
DROP TABLE IF EXISTS duty_area;
DROP TABLE IF EXISTS safety_event;
DROP TABLE IF EXISTS threshold_rule;
DROP TABLE IF EXISTS sensor_reading;
DROP TABLE IF EXISTS iot_device;
DROP TABLE IF EXISTS room_reservation;
DROP TABLE IF EXISTS maintenance_order;
DROP TABLE IF EXISTS equipment_borrow;
DROP TABLE IF EXISTS lab_equipment;
DROP TABLE IF EXISTS room_schedule;
DROP TABLE IF EXISTS lab_station;
DROP TABLE IF EXISTS lab_room;
DROP TABLE IF EXISTS user_qualification;
DROP TABLE IF EXISTS access_record;
DROP TABLE IF EXISTS sys_role_permission;
DROP TABLE IF EXISTS sys_user_role;
DROP TABLE IF EXISTS sys_permission;
DROP TABLE IF EXISTS sys_role;
DROP TABLE IF EXISTS sys_user;

SET FOREIGN_KEY_CHECKS = 1;

CREATE TABLE sys_user (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '用户ID',
  username VARCHAR(64) NOT NULL COMMENT '登录账号',
  password VARCHAR(255) NOT NULL COMMENT '加密密码',
  real_name VARCHAR(64) NOT NULL COMMENT '姓名',
  phone VARCHAR(32) NULL COMMENT '手机号',
  email VARCHAR(128) NULL COMMENT '邮箱',
  dept VARCHAR(128) NULL COMMENT '所属部门',
  user_type VARCHAR(32) NOT NULL COMMENT '用户类型',
  status VARCHAR(32) NOT NULL DEFAULT 'enabled' COMMENT '状态',
  last_login_at DATETIME NULL COMMENT '最近登录时间',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  CONSTRAINT uk_sys_user_username UNIQUE (username),
  INDEX idx_sys_user_type_status (user_type, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

CREATE TABLE sys_role (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '角色ID',
  role_code VARCHAR(64) NOT NULL COMMENT '角色编码',
  role_name VARCHAR(64) NOT NULL COMMENT '角色名称',
  description VARCHAR(255) NULL COMMENT '描述',
  status VARCHAR(32) NOT NULL DEFAULT 'enabled' COMMENT '状态',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  CONSTRAINT uk_sys_role_code UNIQUE (role_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

CREATE TABLE sys_permission (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '权限ID',
  permission_code VARCHAR(128) NOT NULL COMMENT '权限编码',
  permission_name VARCHAR(128) NOT NULL COMMENT '权限名称',
  resource VARCHAR(128) NOT NULL COMMENT '资源路径或菜单编码',
  action VARCHAR(32) NOT NULL COMMENT '动作',
  permission_type VARCHAR(32) NOT NULL COMMENT '权限类型',
  parent_id BIGINT NULL COMMENT '父级权限',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '排序',
  status VARCHAR(32) NOT NULL DEFAULT 'enabled' COMMENT '状态',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  CONSTRAINT uk_sys_permission_code UNIQUE (permission_code),
  INDEX idx_sys_permission_parent (parent_id),
  INDEX idx_sys_permission_type (permission_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='权限表';

CREATE TABLE sys_user_role (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'ID',
  user_id BIGINT NOT NULL COMMENT '用户ID',
  role_id BIGINT NOT NULL COMMENT '角色ID',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  CONSTRAINT uk_user_role UNIQUE (user_id, role_id),
  INDEX idx_user_role_role (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色关联表';

CREATE TABLE sys_role_permission (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'ID',
  role_id BIGINT NOT NULL COMMENT '角色ID',
  permission_id BIGINT NOT NULL COMMENT '权限ID',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  CONSTRAINT uk_role_permission UNIQUE (role_id, permission_id),
  INDEX idx_role_permission_permission (permission_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色权限关联表';

CREATE TABLE access_record (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '进出记录ID',
  user_id BIGINT NOT NULL COMMENT '用户ID',
  room_id BIGINT NULL COMMENT '房间ID',
  access_type VARCHAR(32) NOT NULL COMMENT '进入或离开',
  access_time DATETIME NOT NULL COMMENT '进出时间',
  device_code VARCHAR(64) NULL COMMENT '门禁设备编码',
  remark VARCHAR(255) NULL COMMENT '备注',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  INDEX idx_access_user_time (user_id, access_time),
  INDEX idx_access_room_time (room_id, access_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='人员进出记录表';

CREATE TABLE user_qualification (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '资质ID',
  user_id BIGINT NOT NULL COMMENT '用户ID',
  qualification_type VARCHAR(64) NOT NULL COMMENT '资质类型',
  certificate_no VARCHAR(128) NULL COMMENT '证书编号',
  valid_from DATE NULL COMMENT '有效开始日期',
  valid_to DATE NULL COMMENT '有效结束日期',
  status VARCHAR(32) NOT NULL DEFAULT 'valid' COMMENT '状态',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  INDEX idx_qualification_user (user_id, qualification_type, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户实验资质表';

CREATE TABLE lab_room (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '房间ID',
  room_code VARCHAR(64) NOT NULL COMMENT '房间编号',
  name VARCHAR(128) NOT NULL COMMENT '房间名称',
  location VARCHAR(255) NOT NULL COMMENT '位置',
  capacity INT NOT NULL COMMENT '容量',
  risk_level VARCHAR(32) NOT NULL DEFAULT 'normal' COMMENT '风险等级',
  manager_id BIGINT NULL COMMENT '负责人',
  open_status VARCHAR(32) NOT NULL DEFAULT 'open' COMMENT '开放状态',
  remark VARCHAR(500) NULL COMMENT '备注',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  CONSTRAINT uk_lab_room_code UNIQUE (room_code),
  INDEX idx_lab_room_status (open_status, risk_level)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验室房间表';

CREATE TABLE lab_station (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '工位ID',
  room_id BIGINT NOT NULL COMMENT '房间ID',
  station_code VARCHAR(64) NOT NULL COMMENT '工位编号',
  status VARCHAR(32) NOT NULL DEFAULT 'available' COMMENT '状态',
  remark VARCHAR(255) NULL COMMENT '备注',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  CONSTRAINT uk_station_room_code UNIQUE (room_id, station_code),
  INDEX idx_lab_station_room (room_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验工位表';

CREATE TABLE room_schedule (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '开放时段ID',
  room_id BIGINT NOT NULL COMMENT '房间ID',
  weekday TINYINT NOT NULL COMMENT '星期几',
  start_time TIME NOT NULL COMMENT '开始时间',
  end_time TIME NOT NULL COMMENT '结束时间',
  enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  INDEX idx_room_schedule_room_weekday (room_id, weekday, enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='房间开放时段表';

CREATE TABLE lab_equipment (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '设备ID',
  room_id BIGINT NOT NULL COMMENT '所属房间',
  asset_no VARCHAR(64) NOT NULL COMMENT '资产编号',
  name VARCHAR(128) NOT NULL COMMENT '设备名称',
  equipment_type VARCHAR(64) NOT NULL COMMENT '设备类型',
  model VARCHAR(128) NULL COMMENT '型号',
  status VARCHAR(32) NOT NULL DEFAULT 'available' COMMENT '状态',
  purchase_date DATE NULL COMMENT '采购日期',
  price DECIMAL(12,2) NULL COMMENT '价格',
  high_value TINYINT NOT NULL DEFAULT 0 COMMENT '是否高价值设备',
  manager_id BIGINT NULL COMMENT '管理员',
  qrcode_url VARCHAR(255) NULL COMMENT '二维码地址',
  image_file_id BIGINT NULL COMMENT '设备图片文件ID',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  CONSTRAINT uk_equipment_asset_no UNIQUE (asset_no),
  INDEX idx_equipment_room_status (room_id, status),
  INDEX idx_equipment_type (equipment_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备表';

CREATE TABLE equipment_borrow (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '借用ID',
  borrow_no VARCHAR(64) NOT NULL COMMENT '借用单号',
  equipment_id BIGINT NOT NULL COMMENT '设备ID',
  applicant_id BIGINT NOT NULL COMMENT '申请人',
  start_time DATETIME NOT NULL COMMENT '借用开始时间',
  end_time DATETIME NOT NULL COMMENT '借用结束时间',
  purpose VARCHAR(500) NOT NULL COMMENT '用途',
  status VARCHAR(32) NOT NULL DEFAULT 'pending' COMMENT '状态',
  approve_user_id BIGINT NULL COMMENT '审批人',
  approve_time DATETIME NULL COMMENT '审批时间',
  approve_comment VARCHAR(500) NULL COMMENT '审批意见',
  return_time DATETIME NULL COMMENT '实际归还时间',
  return_check VARCHAR(500) NULL COMMENT '归还验收说明',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  CONSTRAINT uk_equipment_borrow_no UNIQUE (borrow_no),
  INDEX idx_borrow_equipment_time (equipment_id, start_time, end_time, status),
  INDEX idx_borrow_applicant (applicant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备借用表';

CREATE TABLE maintenance_order (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '维保工单ID',
  order_no VARCHAR(64) NOT NULL COMMENT '工单编号',
  equipment_id BIGINT NOT NULL COMMENT '设备ID',
  fault_desc VARCHAR(1000) NOT NULL COMMENT '故障描述',
  priority VARCHAR(32) NOT NULL DEFAULT 'normal' COMMENT '优先级',
  status VARCHAR(32) NOT NULL DEFAULT 'pending' COMMENT '状态',
  handler_id BIGINT NULL COMMENT '处理人',
  closed_at DATETIME NULL COMMENT '关闭时间',
  result VARCHAR(1000) NULL COMMENT '处理结果',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  CONSTRAINT uk_maintenance_order_no UNIQUE (order_no),
  INDEX idx_maintenance_equipment (equipment_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='维保工单表';

CREATE TABLE room_reservation (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '预约ID',
  reservation_no VARCHAR(64) NOT NULL COMMENT '预约编号',
  room_id BIGINT NOT NULL COMMENT '房间ID',
  applicant_id BIGINT NOT NULL COMMENT '申请人',
  purpose VARCHAR(500) NOT NULL COMMENT '用途',
  start_time DATETIME NOT NULL COMMENT '开始时间',
  end_time DATETIME NOT NULL COMMENT '结束时间',
  participant_count INT NOT NULL DEFAULT 1 COMMENT '使用人数',
  status VARCHAR(32) NOT NULL DEFAULT 'pending' COMMENT '状态',
  approve_user_id BIGINT NULL COMMENT '审批人',
  approve_time DATETIME NULL COMMENT '审批时间',
  reject_reason VARCHAR(500) NULL COMMENT '驳回原因',
  cancel_reason VARCHAR(500) NULL COMMENT '取消原因',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  CONSTRAINT uk_room_reservation_no UNIQUE (reservation_no),
  INDEX idx_reservation_room_time (room_id, start_time, end_time, status),
  INDEX idx_reservation_applicant (applicant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='场地预约表';

CREATE TABLE iot_device (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'IoT设备ID',
  room_id BIGINT NOT NULL COMMENT '房间ID',
  device_code VARCHAR(64) NOT NULL COMMENT '设备编码',
  device_secret VARCHAR(128) NOT NULL COMMENT '上报密钥',
  sensor_type VARCHAR(64) NOT NULL COMMENT '传感器类型',
  status VARCHAR(32) NOT NULL DEFAULT 'online' COMMENT '状态',
  last_seen_at DATETIME NULL COMMENT '最近上报时间',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  CONSTRAINT uk_iot_device_code UNIQUE (device_code),
  INDEX idx_iot_room_type (room_id, sensor_type, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='物联网设备表';

CREATE TABLE sensor_reading (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '读数ID',
  device_id BIGINT NOT NULL COMMENT '设备ID',
  room_id BIGINT NOT NULL COMMENT '房间ID',
  metric VARCHAR(64) NOT NULL COMMENT '指标',
  value DECIMAL(12,3) NOT NULL COMMENT '指标值',
  unit VARCHAR(32) NOT NULL COMMENT '单位',
  collected_at DATETIME NOT NULL COMMENT '采集时间',
  alarm_flag TINYINT NOT NULL DEFAULT 0 COMMENT '是否异常',
  INDEX idx_reading_room_metric_time (room_id, metric, collected_at),
  INDEX idx_reading_device_time (device_id, collected_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='传感器读数表';

CREATE TABLE threshold_rule (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '阈值规则ID',
  room_id BIGINT NULL COMMENT '房间ID',
  metric VARCHAR(64) NOT NULL COMMENT '指标',
  min_value DECIMAL(12,3) NULL COMMENT '最小值',
  max_value DECIMAL(12,3) NULL COMMENT '最大值',
  level VARCHAR(32) NOT NULL COMMENT '告警等级',
  continuous_count INT NOT NULL DEFAULT 1 COMMENT '连续触发次数',
  enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  INDEX idx_threshold_metric_room (metric, room_id, enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='阈值规则表';

CREATE TABLE safety_event (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '安全事件ID',
  event_no VARCHAR(64) NOT NULL COMMENT '事件编号',
  room_id BIGINT NULL COMMENT '房间ID',
  event_type VARCHAR(64) NOT NULL COMMENT '事件类型',
  level VARCHAR(32) NOT NULL COMMENT '等级',
  source VARCHAR(32) NOT NULL COMMENT '来源',
  description VARCHAR(1000) NOT NULL COMMENT '描述',
  status VARCHAR(32) NOT NULL DEFAULT 'pending' COMMENT '状态',
  reported_by BIGINT NULL COMMENT '上报人',
  reported_at DATETIME NOT NULL COMMENT '上报时间',
  closed_at DATETIME NULL COMMENT '关闭时间',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  CONSTRAINT uk_safety_event_no UNIQUE (event_no),
  INDEX idx_safety_room_status (room_id, status),
  INDEX idx_safety_level_status (level, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='安全事件表';

CREATE TABLE rectification_task (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '整改任务ID',
  task_no VARCHAR(64) NOT NULL COMMENT '任务编号',
  event_id BIGINT NOT NULL COMMENT '安全事件ID',
  owner_id BIGINT NOT NULL COMMENT '责任人',
  deadline DATETIME NOT NULL COMMENT '截止时间',
  result VARCHAR(1000) NULL COMMENT '整改结果',
  evidence_file_id BIGINT NULL COMMENT '凭证附件',
  status VARCHAR(32) NOT NULL DEFAULT 'pending' COMMENT '状态',
  review_user_id BIGINT NULL COMMENT '复核人',
  review_comment VARCHAR(500) NULL COMMENT '复核意见',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  CONSTRAINT uk_rectification_task_no UNIQUE (task_no),
  INDEX idx_rectification_event (event_id),
  INDEX idx_rectification_owner_status (owner_id, status),
  INDEX idx_rectification_deadline (deadline, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='整改任务表';

CREATE TABLE duty_area (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, name VARCHAR(128) NOT NULL, location VARCHAR(255) NULL,
  status VARCHAR(32) NOT NULL DEFAULT 'enabled', created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP, deleted TINYINT NOT NULL DEFAULT 0,
  CONSTRAINT uk_duty_area_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='卫生值日区域表';

CREATE TABLE duty_schedule (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, schedule_no VARCHAR(64) NOT NULL, area_id BIGINT NOT NULL, user_id BIGINT NOT NULL,
  duty_date DATE NOT NULL, status VARCHAR(32) NOT NULL DEFAULT 'scheduled', created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP, created_by BIGINT NULL, updated_by BIGINT NULL,
  deleted TINYINT NOT NULL DEFAULT 0, CONSTRAINT uk_duty_schedule_no UNIQUE (schedule_no),
  CONSTRAINT uk_duty_area_user_date UNIQUE (area_id, user_id, duty_date), INDEX idx_duty_schedule_date_status (duty_date, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='卫生值日排班表';

CREATE TABLE duty_checkin (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, schedule_id BIGINT NOT NULL, photo_url VARCHAR(500) NOT NULL, remark VARCHAR(500) NULL,
  checked_in_at DATETIME NOT NULL, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, created_by BIGINT NULL,
  deleted TINYINT NOT NULL DEFAULT 0, CONSTRAINT uk_duty_checkin_schedule UNIQUE (schedule_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='卫生值日打卡表';

CREATE TABLE hygiene_score (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, schedule_id BIGINT NOT NULL, inspector_id BIGINT NOT NULL, score DECIMAL(5,2) NOT NULL,
  comment VARCHAR(1000) NULL, result VARCHAR(32) NOT NULL, scored_at DATETIME NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, created_by BIGINT NULL, deleted TINYINT NOT NULL DEFAULT 0,
  CONSTRAINT uk_hygiene_score_schedule UNIQUE (schedule_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='卫生检查评分表';

CREATE TABLE hygiene_rectification (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, task_no VARCHAR(64) NOT NULL, schedule_id BIGINT NOT NULL, owner_id BIGINT NOT NULL,
  description VARCHAR(1000) NOT NULL, deadline DATE NOT NULL, status VARCHAR(32) NOT NULL DEFAULT 'pending',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_by BIGINT NULL, deleted TINYINT NOT NULL DEFAULT 0, CONSTRAINT uk_hygiene_rectification_no UNIQUE (task_no),
  INDEX idx_hygiene_rectification_owner (owner_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='卫生整改任务表';

CREATE TABLE course (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '课程ID',
  course_code VARCHAR(64) NOT NULL COMMENT '课程编号',
  name VARCHAR(128) NOT NULL COMMENT '课程名称',
  teacher_id BIGINT NOT NULL COMMENT '任课教师',
  semester VARCHAR(64) NOT NULL COMMENT '学期',
  status VARCHAR(32) NOT NULL DEFAULT 'draft' COMMENT '状态',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  CONSTRAINT uk_course_code UNIQUE (course_code),
  INDEX idx_course_teacher (teacher_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程表';

CREATE TABLE experiment_task (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '实验任务ID',
  task_no VARCHAR(64) NOT NULL COMMENT '任务编号',
  course_id BIGINT NOT NULL COMMENT '课程ID',
  title VARCHAR(128) NOT NULL COMMENT '任务标题',
  room_id BIGINT NULL COMMENT '推荐实验室',
  content TEXT NULL COMMENT '任务说明',
  deadline DATETIME NOT NULL COMMENT '截止时间',
  status VARCHAR(32) NOT NULL DEFAULT 'draft' COMMENT '状态',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  CONSTRAINT uk_experiment_task_no UNIQUE (task_no),
  INDEX idx_experiment_task_course (course_id, status),
  INDEX idx_experiment_task_deadline (deadline)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验任务表';

CREATE TABLE experiment_submission (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '实验提交ID',
  task_id BIGINT NOT NULL COMMENT '实验任务ID',
  student_id BIGINT NOT NULL COMMENT '学生ID',
  content TEXT NULL COMMENT '提交内容',
  file_id BIGINT NULL COMMENT '附件文件ID',
  score DECIMAL(5,2) NULL COMMENT '分数',
  status VARCHAR(32) NOT NULL DEFAULT 'submitted' COMMENT '状态',
  submitted_at DATETIME NOT NULL COMMENT '提交时间',
  review_comment VARCHAR(1000) NULL COMMENT '评语',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  CONSTRAINT uk_submission_task_student UNIQUE (task_id, student_id),
  INDEX idx_submission_student (student_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验提交表';

CREATE TABLE material_item (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '物品ID',
  material_code VARCHAR(64) NOT NULL COMMENT '物品编号',
  name VARCHAR(128) NOT NULL COMMENT '名称',
  category VARCHAR(64) NOT NULL COMMENT '类别',
  danger_level VARCHAR(32) NOT NULL DEFAULT 'normal' COMMENT '危险等级',
  unit VARCHAR(32) NOT NULL COMMENT '单位',
  warning_stock DECIMAL(12,2) NOT NULL DEFAULT 0 COMMENT '预警库存',
  status VARCHAR(32) NOT NULL DEFAULT 'enabled' COMMENT '状态',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  CONSTRAINT uk_material_code UNIQUE (material_code),
  INDEX idx_material_category (category, danger_level, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='耗材药剂表';

CREATE TABLE material_batch (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '批次ID',
  material_id BIGINT NOT NULL COMMENT '物品ID',
  batch_no VARCHAR(64) NOT NULL COMMENT '批次号',
  quantity DECIMAL(12,2) NOT NULL DEFAULT 0 COMMENT '当前数量',
  expire_date DATE NULL COMMENT '有效期',
  storage_location VARCHAR(128) NULL COMMENT '存放位置',
  status VARCHAR(32) NOT NULL DEFAULT 'normal' COMMENT '状态',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  CONSTRAINT uk_material_batch UNIQUE (material_id, batch_no),
  INDEX idx_material_batch_expire (expire_date, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='耗材批次表';

CREATE TABLE material_apply (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '领用申请ID',
  apply_no VARCHAR(64) NOT NULL COMMENT '申请编号',
  material_id BIGINT NOT NULL COMMENT '物品ID',
  applicant_id BIGINT NOT NULL COMMENT '申请人',
  quantity DECIMAL(12,2) NOT NULL COMMENT '申请数量',
  purpose VARCHAR(500) NOT NULL COMMENT '用途',
  status VARCHAR(32) NOT NULL DEFAULT 'pending' COMMENT '状态',
  approve_user_id BIGINT NULL COMMENT '审批人',
  approve_time DATETIME NULL COMMENT '审批时间',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  CONSTRAINT uk_material_apply_no UNIQUE (apply_no),
  INDEX idx_material_apply_applicant (applicant_id, status),
  INDEX idx_material_apply_material (material_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='耗材领用申请表';

CREATE TABLE stock_flow (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '库存流水ID',
  material_id BIGINT NOT NULL COMMENT '物品ID',
  batch_id BIGINT NULL COMMENT '批次ID',
  flow_type VARCHAR(32) NOT NULL COMMENT '流水类型',
  quantity DECIMAL(12,2) NOT NULL COMMENT '变动数量',
  related_id BIGINT NULL COMMENT '关联业务ID',
  remark VARCHAR(500) NULL COMMENT '备注',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  created_by BIGINT NULL COMMENT '操作人',
  INDEX idx_stock_flow_material (material_id, created_at),
  INDEX idx_stock_flow_batch (batch_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存流水表';

CREATE TABLE efficiency_metric (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '指标ID',
  metric_code VARCHAR(64) NOT NULL COMMENT '指标编码',
  name VARCHAR(128) NOT NULL COMMENT '指标名称',
  formula VARCHAR(500) NULL COMMENT '计算口径',
  period VARCHAR(32) NOT NULL COMMENT '周期',
  enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  CONSTRAINT uk_efficiency_metric_code UNIQUE (metric_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='效能指标表';

CREATE TABLE metric_snapshot (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '指标快照ID',
  metric_id BIGINT NOT NULL COMMENT '指标ID',
  target_type VARCHAR(32) NOT NULL COMMENT '对象类型',
  target_id BIGINT NOT NULL DEFAULT 0 COMMENT '对象ID，0表示整体',
  metric_value DECIMAL(12,4) NOT NULL COMMENT '指标值',
  snapshot_date DATE NOT NULL COMMENT '统计日期',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  CONSTRAINT uk_metric_snapshot UNIQUE (metric_id, target_type, target_id, snapshot_date),
  INDEX idx_metric_snapshot_date (snapshot_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='指标快照表';

CREATE TABLE file_resource (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '文件ID',
  file_name VARCHAR(255) NOT NULL COMMENT '文件名',
  file_type VARCHAR(64) NOT NULL COMMENT '文件类型',
  file_size BIGINT NOT NULL COMMENT '文件大小',
  file_path VARCHAR(500) NOT NULL COMMENT '文件路径',
  uploader_id BIGINT NULL COMMENT '上传人',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  INDEX idx_file_uploader (uploader_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件资源表';

CREATE TABLE operation_log (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '操作日志ID',
  module VARCHAR(64) NOT NULL COMMENT '模块',
  biz_id BIGINT NULL COMMENT '业务ID',
  action VARCHAR(64) NOT NULL COMMENT '操作',
  operator_id BIGINT NULL COMMENT '操作人',
  detail VARCHAR(1000) NULL COMMENT '详情',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  INDEX idx_operation_module_biz (module, biz_id),
  INDEX idx_operation_operator (operator_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志表';

CREATE TABLE message_notice (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '消息ID',
  receiver_id BIGINT NOT NULL COMMENT '接收人',
  title VARCHAR(128) NOT NULL COMMENT '标题',
  content VARCHAR(1000) NOT NULL COMMENT '内容',
  notice_type VARCHAR(64) NOT NULL COMMENT '消息类型',
  read_flag TINYINT NOT NULL DEFAULT 0 COMMENT '是否已读',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  INDEX idx_notice_receiver (receiver_id, read_flag, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息通知表';

CREATE TABLE data_dictionary (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '字典ID',
  dict_type VARCHAR(64) NOT NULL COMMENT '字典类型',
  dict_code VARCHAR(64) NOT NULL COMMENT '字典编码',
  dict_label VARCHAR(128) NOT NULL COMMENT '字典标签',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '排序',
  enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用',
  CONSTRAINT uk_data_dictionary UNIQUE (dict_type, dict_code),
  INDEX idx_data_dictionary_type (dict_type, enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据字典表';

CREATE TABLE api_client (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '客户端ID',
  client_code VARCHAR(64) NOT NULL COMMENT '客户端编码',
  client_name VARCHAR(128) NOT NULL COMMENT '客户端名称',
  client_secret VARCHAR(128) NOT NULL COMMENT '客户端密钥',
  status VARCHAR(32) NOT NULL DEFAULT 'enabled' COMMENT '状态',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  CONSTRAINT uk_api_client_code UNIQUE (client_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='开放接口客户端表';

CREATE TABLE api_log (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '接口日志ID',
  client_id BIGINT NULL COMMENT '客户端ID',
  path VARCHAR(255) NOT NULL COMMENT '接口路径',
  method VARCHAR(16) NOT NULL COMMENT '请求方法',
  status_code INT NOT NULL COMMENT '状态码',
  cost_ms INT NOT NULL COMMENT '耗时毫秒',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  INDEX idx_api_log_client_time (client_id, created_at),
  INDEX idx_api_log_path_time (path, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='接口日志表';

CREATE TABLE sample (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '样品ID',
  sample_no VARCHAR(64) NOT NULL COMMENT '样品编号',
  owner_id BIGINT NOT NULL COMMENT '所属人',
  name VARCHAR(128) NOT NULL COMMENT '样品名称',
  type VARCHAR(64) NOT NULL COMMENT '样品类型',
  secrecy_level VARCHAR(32) NOT NULL DEFAULT 'normal' COMMENT '涉密等级',
  status VARCHAR(32) NOT NULL DEFAULT 'registered' COMMENT '状态',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  CONSTRAINT uk_sample_no UNIQUE (sample_no),
  INDEX idx_sample_owner (owner_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='样品表';

CREATE TABLE inspection_application (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '送检申请ID',
  sample_id BIGINT NOT NULL COMMENT '样品ID',
  applicant_id BIGINT NOT NULL COMMENT '申请人',
  test_item VARCHAR(255) NOT NULL COMMENT '检测项目',
  status VARCHAR(32) NOT NULL DEFAULT 'pending' COMMENT '状态',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  INDEX idx_inspection_sample (sample_id),
  INDEX idx_inspection_applicant (applicant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='送检申请表';

CREATE TABLE inspection_report (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '检测报告ID',
  application_id BIGINT NOT NULL COMMENT '送检申请ID',
  report_no VARCHAR(64) NOT NULL COMMENT '报告编号',
  file_id BIGINT NULL COMMENT '报告文件ID',
  version INT NOT NULL DEFAULT 1 COMMENT '版本',
  status VARCHAR(32) NOT NULL DEFAULT 'archived' COMMENT '状态',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  CONSTRAINT uk_inspection_report_no UNIQUE (report_no),
  INDEX idx_inspection_report_application (application_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='检测报告表';

CREATE TABLE eln_notebook (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '记录本ID',
  owner_id BIGINT NOT NULL COMMENT '拥有者',
  title VARCHAR(128) NOT NULL COMMENT '标题',
  template_id BIGINT NULL COMMENT '模板ID',
  status VARCHAR(32) NOT NULL DEFAULT 'active' COMMENT '状态',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  INDEX idx_eln_notebook_owner (owner_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='电子实验记录本表';

CREATE TABLE eln_entry (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '记录条目ID',
  notebook_id BIGINT NOT NULL COMMENT '记录本ID',
  author_id BIGINT NOT NULL COMMENT '作者',
  title VARCHAR(128) NOT NULL COMMENT '标题',
  content TEXT NULL COMMENT '内容',
  version INT NOT NULL DEFAULT 1 COMMENT '版本',
  status VARCHAR(32) NOT NULL DEFAULT 'draft' COMMENT '状态',
  submitted_at DATETIME NULL COMMENT '提交时间',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  INDEX idx_eln_entry_notebook (notebook_id, version),
  INDEX idx_eln_entry_author (author_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='电子实验记录条目表';

CREATE TABLE research_project (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '科研项目ID',
  project_no VARCHAR(64) NOT NULL COMMENT '项目编号',
  name VARCHAR(128) NOT NULL COMMENT '项目名称',
  leader_id BIGINT NOT NULL COMMENT '负责人',
  start_date DATE NULL COMMENT '开始日期',
  end_date DATE NULL COMMENT '结束日期',
  status VARCHAR(32) NOT NULL DEFAULT 'active' COMMENT '状态',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  CONSTRAINT uk_research_project_no UNIQUE (project_no),
  INDEX idx_research_project_leader (leader_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='科研项目表';

CREATE TABLE research_activity (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '科研活动ID',
  project_id BIGINT NOT NULL COMMENT '项目ID',
  title VARCHAR(128) NOT NULL COMMENT '活动标题',
  start_time DATETIME NOT NULL COMMENT '开始时间',
  end_time DATETIME NOT NULL COMMENT '结束时间',
  status VARCHAR(32) NOT NULL DEFAULT 'pending' COMMENT '状态',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  INDEX idx_research_activity_project (project_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='科研活动表';

CREATE TABLE panorama_scene (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '全景场景ID',
  room_id BIGINT NOT NULL COMMENT '房间ID',
  title VARCHAR(128) NOT NULL COMMENT '标题',
  resource_url VARCHAR(500) NOT NULL COMMENT '资源地址',
  visibility VARCHAR(32) NOT NULL DEFAULT 'private' COMMENT '可见范围',
  status VARCHAR(32) NOT NULL DEFAULT 'enabled' COMMENT '状态',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  INDEX idx_panorama_room (room_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='全景场景表';

CREATE TABLE panorama_hotspot (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '热点ID',
  scene_id BIGINT NOT NULL COMMENT '场景ID',
  name VARCHAR(128) NOT NULL COMMENT '热点名称',
  x DECIMAL(10,4) NOT NULL COMMENT 'X坐标',
  y DECIMAL(10,4) NOT NULL COMMENT 'Y坐标',
  target_type VARCHAR(32) NOT NULL COMMENT '关联类型',
  target_id BIGINT NULL COMMENT '关联ID',
  object_name VARCHAR(255) NULL COMMENT 'GLB模型中的Three.js Object名称',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  INDEX idx_panorama_hotspot_scene (scene_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='全景热点表';

CREATE TABLE server_node (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '服务器节点ID',
  host_name VARCHAR(128) NOT NULL COMMENT '主机名',
  ip VARCHAR(64) NOT NULL COMMENT 'IP地址',
  role VARCHAR(64) NOT NULL COMMENT '节点角色',
  status VARCHAR(32) NOT NULL DEFAULT 'normal' COMMENT '状态',
  last_check_at DATETIME NULL COMMENT '最近检查时间',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  INDEX idx_server_node_role (role, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='服务器节点表';

CREATE TABLE backup_record (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '备份记录ID',
  backup_type VARCHAR(64) NOT NULL COMMENT '备份类型',
  file_path VARCHAR(500) NOT NULL COMMENT '文件路径',
  status VARCHAR(32) NOT NULL DEFAULT 'success' COMMENT '状态',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  created_by BIGINT NULL COMMENT '创建人',
  INDEX idx_backup_record_type_time (backup_type, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='备份记录表';
