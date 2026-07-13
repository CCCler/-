-- 卫生值日闭环：区域、排班、打卡、评分与自动整改。
CREATE TABLE IF NOT EXISTS duty_area (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(128) NOT NULL,
  location VARCHAR(255) NULL,
  status VARCHAR(32) NOT NULL DEFAULT 'enabled',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  UNIQUE KEY uk_duty_area_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='卫生值日区域';

CREATE TABLE IF NOT EXISTS duty_schedule (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  schedule_no VARCHAR(64) NOT NULL,
  area_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  duty_date DATE NOT NULL,
  status VARCHAR(32) NOT NULL DEFAULT 'scheduled',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_by BIGINT NULL, updated_by BIGINT NULL, deleted TINYINT NOT NULL DEFAULT 0,
  UNIQUE KEY uk_duty_schedule_no (schedule_no),
  UNIQUE KEY uk_duty_area_user_date (area_id, user_id, duty_date),
  INDEX idx_duty_schedule_date_status (duty_date, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='卫生值日排班';

CREATE TABLE IF NOT EXISTS duty_checkin (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  schedule_id BIGINT NOT NULL,
  photo_url VARCHAR(500) NOT NULL,
  remark VARCHAR(500) NULL,
  checked_in_at DATETIME NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  created_by BIGINT NULL, deleted TINYINT NOT NULL DEFAULT 0,
  UNIQUE KEY uk_duty_checkin_schedule (schedule_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='卫生值日打卡';

CREATE TABLE IF NOT EXISTS hygiene_score (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  schedule_id BIGINT NOT NULL,
  inspector_id BIGINT NOT NULL,
  score DECIMAL(5,2) NOT NULL,
  comment VARCHAR(1000) NULL,
  result VARCHAR(32) NOT NULL,
  scored_at DATETIME NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  created_by BIGINT NULL, deleted TINYINT NOT NULL DEFAULT 0,
  UNIQUE KEY uk_hygiene_score_schedule (schedule_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='卫生检查评分';

CREATE TABLE IF NOT EXISTS hygiene_rectification (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  task_no VARCHAR(64) NOT NULL,
  schedule_id BIGINT NOT NULL,
  owner_id BIGINT NOT NULL,
  description VARCHAR(1000) NOT NULL,
  deadline DATE NOT NULL,
  status VARCHAR(32) NOT NULL DEFAULT 'pending',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_by BIGINT NULL, deleted TINYINT NOT NULL DEFAULT 0,
  UNIQUE KEY uk_hygiene_rectification_no (task_no),
  INDEX idx_hygiene_rectification_owner (owner_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='卫生整改任务';

INSERT INTO duty_area (name, location, status)
VALUES ('A301 实验台区', '信息楼 3 层 A301', 'enabled'), ('B402 器材区', '信息楼 4 层 B402', 'enabled')
ON DUPLICATE KEY UPDATE location = VALUES(location), status = VALUES(status);

INSERT INTO extension_module (module_key, module_name, subsystem, description, roles_json, statuses_json, features_json, flow_json, tables_json, sort_order)
VALUES ('duty', '卫生值日', '实验室卫生值日管理子系统', '管理卫生区域、排班、照片打卡、检查评分与整改任务。',
  JSON_ARRAY('学生','安全员','实验室管理员'), JSON_ARRAY('待打卡','已打卡','已评分','待整改'),
  JSON_ARRAY(JSON_OBJECT('title','值日排班','description','按区域和日期安排值日人员。'), JSON_OBJECT('title','卫生闭环','description','照片打卡、评分不合格自动生成整改任务。')),
  JSON_ARRAY('配置区域','安排值日','照片打卡','检查评分','整改跟踪'), JSON_ARRAY('duty_area','duty_schedule','duty_checkin','hygiene_score','hygiene_rectification'), 35)
ON DUPLICATE KEY UPDATE module_name=VALUES(module_name), description=VALUES(description), roles_json=VALUES(roles_json), statuses_json=VALUES(statuses_json), features_json=VALUES(features_json), flow_json=VALUES(flow_json), tables_json=VALUES(tables_json), sort_order=VALUES(sort_order), enabled=1;

INSERT INTO extension_module_endpoint (module_key, feature, method, path, request_text, response_text, permission_text, status_text, sort_order)
VALUES
 ('duty','值日排班','POST','/api/duty/schedules','区域、人员、日期','排班编号','安全员/管理员','已接入',10),
 ('duty','照片打卡','POST','/api/duty/checkins','排班、照片地址、备注','打卡状态','本人','已接入',20),
 ('duty','卫生评分','POST','/api/hygiene/scores','排班、分数、评语','评分结果/整改状态','安全员/管理员','已接入',30)
ON DUPLICATE KEY UPDATE feature=VALUES(feature), request_text=VALUES(request_text), response_text=VALUES(response_text), permission_text=VALUES(permission_text), status_text=VALUES(status_text), sort_order=VALUES(sort_order);
