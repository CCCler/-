-- 管理员人脸档案与认证日志。不保存原始照片。
CREATE TABLE IF NOT EXISTS admin_face_profile (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  face_embedding MEDIUMTEXT NOT NULL COMMENT '加密后的人脸特征向量',
  model_name VARCHAR(128) NOT NULL,
  model_version VARCHAR(64) NOT NULL,
  enabled TINYINT NOT NULL DEFAULT 1,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT uk_admin_face_profile_user UNIQUE (user_id),
  INDEX idx_admin_face_profile_user_enabled (user_id, enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='管理员人脸特征档案';

CREATE TABLE IF NOT EXISTS face_auth_log (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  success TINYINT NOT NULL,
  similarity_score DECIMAL(8,6) NULL,
  liveness_passed TINYINT NULL,
  failure_reason VARCHAR(255) NULL,
  ip_address VARCHAR(64) NULL,
  user_agent VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_face_auth_log_user_time (user_id, created_at),
  INDEX idx_face_auth_log_success_time (success, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='管理员人脸认证日志';
