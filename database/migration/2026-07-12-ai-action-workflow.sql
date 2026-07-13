-- AI V3/V4：确认执行审计与实验活动筹备流程。可重复执行，不修改已有业务表。

CREATE TABLE IF NOT EXISTS ai_workflow_instance (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  workflow_no VARCHAR(64) NOT NULL,
  title VARCHAR(160) NOT NULL,
  owner_id BIGINT NOT NULL,
  status VARCHAR(32) NOT NULL DEFAULT 'in_progress',
  current_step VARCHAR(64) NOT NULL DEFAULT 'room_reservation',
  input_json JSON NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_ai_workflow_no (workflow_no),
  INDEX idx_ai_workflow_owner_status (owner_id, status, updated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI workflow instances';

CREATE TABLE IF NOT EXISTS ai_workflow_step (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  workflow_id BIGINT NOT NULL,
  step_key VARCHAR(64) NOT NULL,
  step_order INT NOT NULL,
  status VARCHAR(32) NOT NULL DEFAULT 'locked',
  draft_json JSON NULL,
  action_audit_id BIGINT NULL,
  business_ref VARCHAR(128) NULL,
  result_json JSON NULL,
  error_message VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_ai_workflow_step (workflow_id, step_key),
  INDEX idx_ai_workflow_step_status (workflow_id, step_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI workflow steps';

CREATE TABLE IF NOT EXISTS ai_action_audit (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  action_no VARCHAR(64) NOT NULL,
  user_id BIGINT NOT NULL,
  action_type VARCHAR(64) NOT NULL,
  workflow_id BIGINT NULL,
  workflow_step_id BIGINT NULL,
  request_json JSON NOT NULL,
  summary VARCHAR(500) NOT NULL,
  status VARCHAR(32) NOT NULL DEFAULT 'pending_confirmation',
  expires_at DATETIME NOT NULL,
  confirmed_at DATETIME NULL,
  executed_at DATETIME NULL,
  result_json JSON NULL,
  failure_reason VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_ai_action_no (action_no),
  INDEX idx_ai_action_user_status (user_id, status, created_at),
  INDEX idx_ai_action_workflow (workflow_id, workflow_step_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI action audit';

ALTER TABLE ai_workflow_instance COMMENT = 'AI workflow instances';
ALTER TABLE ai_workflow_step COMMENT = 'AI workflow steps';
ALTER TABLE ai_action_audit COMMENT = 'AI action audit';
