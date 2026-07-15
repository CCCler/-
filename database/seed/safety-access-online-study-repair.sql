-- 安全准入：补齐在线学习总时长任务。
SET NAMES utf8mb4;
-- 用途：如果学生端显示“未找到在线学习总时长任务”，单独执行本脚本即可。
-- 不修改 init.sql；可重复执行。

CREATE TABLE IF NOT EXISTS safety_training_material (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  training_no VARCHAR(64) NOT NULL,
  title VARCHAR(200) NOT NULL,
  category VARCHAR(64) NOT NULL,
  risk_level VARCHAR(32) NOT NULL DEFAULT 'general',
  applicable_scope VARCHAR(255) NULL,
  content TEXT NOT NULL,
  source_url VARCHAR(500) NULL,
  source_note VARCHAR(500) NULL,
  required_minutes INT NOT NULL DEFAULT 360,
  valid_days INT NOT NULL DEFAULT 180,
  deadline DATE NULL,
  status VARCHAR(32) NOT NULL DEFAULT 'published',
  published_at DATETIME NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_by BIGINT NULL,
  updated_by BIGINT NULL,
  deleted TINYINT NOT NULL DEFAULT 0,
  UNIQUE KEY uk_safety_training_no (training_no),
  INDEX idx_safety_training_status (status, published_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='安全培训资料表';

CREATE TABLE IF NOT EXISTS safety_training_progress (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  material_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  studied_minutes INT NOT NULL DEFAULT 0,
  last_studied_at DATETIME NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_by BIGINT NULL,
  updated_by BIGINT NULL,
  deleted TINYINT NOT NULL DEFAULT 0,
  UNIQUE KEY uk_safety_progress_user_material (material_id, user_id),
  INDEX idx_safety_progress_user (user_id, studied_minutes)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='安全学习时长进度表';

INSERT INTO safety_training_material
  (training_no, title, category, risk_level, applicable_scope, content, source_url, source_note,
   required_minutes, valid_days, status, published_at, created_by, updated_by)
VALUES
  ('SAFE-TPL-ONLINE-STUDY', '在线学习总时长要求（6小时）', '准入学习', 'general', '本科生',
   '根据本科生实验室安全准入流程，在线学习时间须达到 6 个小时。本项用于累计学生在安全学习中心/安全知识库相关学习入口的学习时长；达到要求后，方可进行安全责任承诺确认。本系统不替代外部在线考试成绩。',
   'https://aqks.csu.edu.cn/lab-study-front/home', '参考用户提供的《本科生实验室安全准入资格取得流程.pdf》及中南大学实验室安全学习中心入口',
   360, 180, 'published', NOW(), 1, 1)
ON DUPLICATE KEY UPDATE
  title = VALUES(title),
  category = VALUES(category),
  applicable_scope = VALUES(applicable_scope),
  content = VALUES(content),
  source_url = VALUES(source_url),
  source_note = VALUES(source_note),
  required_minutes = VALUES(required_minutes),
  valid_days = VALUES(valid_days),
  status = VALUES(status),
  deleted = 0,
  updated_by = VALUES(updated_by);
