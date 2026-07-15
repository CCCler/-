-- 安全培训学习记录与承诺确认：资料发布、阅读确认、准入状态留痕。
SET NAMES utf8mb4;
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

CREATE TABLE IF NOT EXISTS safety_training_commitment (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  material_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  pledge_text VARCHAR(1000) NOT NULL,
  confirmed_at DATETIME NOT NULL,
  expires_at DATE NOT NULL,
  status VARCHAR(32) NOT NULL DEFAULT 'confirmed',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_by BIGINT NULL,
  updated_by BIGINT NULL,
  deleted TINYINT NOT NULL DEFAULT 0,
  UNIQUE KEY uk_safety_commitment_user_material (material_id, user_id),
  INDEX idx_safety_commitment_user (user_id, status),
  INDEX idx_safety_commitment_expires (expires_at, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='安全培训承诺确认记录表';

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
  ('SAFE-TPL-ACCESS-FLOW', '本科生实验室安全准入流程说明', '准入流程', 'general', '本科生',
   '根据《本科生实验室安全准入资格取得流程》：先完成实验室安全与环境保护知识教育（在线学习及学院教育，其中在线学习时间须达到 6 个小时），再参加在线考试；考试合格后签订安全责任承诺书并取得学分，之后方可准入实验室。本系统仅记录学习确认与承诺签收，不替代外部在线考试。',
   NULL, '参考用户提供的《本科生实验室安全准入资格取得流程.pdf》', 0, 180, 'published', NOW(), 1, 1),
  ('SAFE-TPL-CSU-STUDY', '实验室安全学习中心入口说明', '学习入口', 'general', '需完成安全学习的学生',
   '请通过学校实验室安全学习中心完成规定学习与考试。安全知识库可作为学习参考。本系统只保存学习材料阅读确认、承诺文本和准入状态展示，不复制外部题库、不判定考试成绩。',
   'https://aqks.csu.edu.cn/lab-study-front/home', '参考中南大学实验室安全学习中心入口', 0, 180, 'published', NOW(), 1, 1),
  ('SAFE-TPL-CSU-KNOWLEDGE', '安全知识库入口说明', '学习入口', 'general', '需完成安全学习的学生',
   '安全知识库入口：https://aqks.csu.edu.cn/lab-study-front/security/safetyknowledgeList/-1/4/0。本系统只保留权威学习入口和学习时长留痕，不内置或仿造题库。',
   'https://aqks.csu.edu.cn/lab-study-front/security/safetyknowledgeList/-1/4/0', '参考中南大学实验室安全学习中心安全知识库入口', 0, 180, 'published', NOW(), 1, 1),
  ('SAFE-TPL-ONLINE-STUDY', '在线学习总时长要求（6小时）', '准入学习', 'general', '本科生',
   '根据本科生实验室安全准入流程，在线学习时间须达到 6 个小时。本项用于累计学生在安全学习中心/安全知识库相关学习入口的学习时长；达到要求后，方可进行安全责任承诺确认。本系统不替代外部在线考试成绩。',
   'https://aqks.csu.edu.cn/lab-study-front/home', '参考用户提供的《本科生实验室安全准入资格取得流程.pdf》及中南大学实验室安全学习中心入口', 360, 180, 'published', NOW(), 1, 1)
ON DUPLICATE KEY UPDATE
  title = VALUES(title), content = VALUES(content), source_url = VALUES(source_url),
  source_note = VALUES(source_note), required_minutes = VALUES(required_minutes),
  valid_days = VALUES(valid_days), status = VALUES(status), updated_by = VALUES(updated_by);

DELETE FROM extension_module_endpoint WHERE module_key = 'safety_training';
DELETE FROM extension_module WHERE module_key = 'safety_training';

INSERT INTO sys_permission
  (permission_code, permission_name, resource, action, permission_type, parent_id, sort_order, status, created_at, updated_at, created_by, updated_by, deleted)
SELECT 'teaching:safety-access:view', '安全准入资格查看', '/teaching/safety-access', 'view', 'menu',
       (SELECT id FROM sys_permission WHERE permission_code = 'teaching:view' AND deleted = 0 LIMIT 1),
       61, 'enabled', NOW(), NOW(), 1, 1, 0
WHERE NOT EXISTS (
  SELECT 1 FROM sys_permission WHERE permission_code = 'teaching:safety-access:view' AND deleted = 0
);

INSERT IGNORE INTO sys_role_permission (role_id, permission_id, created_at)
SELECT r.id, p.id, NOW()
FROM sys_role r
JOIN sys_permission p ON p.permission_code = 'teaching:safety-access:view' AND p.deleted = 0
WHERE r.status = 'enabled'
  AND r.deleted = 0
  AND r.role_code IN ('ROLE_ADMIN','ROLE_LAB_MANAGER','ROLE_TEACHER','ROLE_STUDENT','ROLE_SAFETY');
