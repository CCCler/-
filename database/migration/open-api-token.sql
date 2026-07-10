CREATE TABLE IF NOT EXISTS api_token (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '开放接口Token ID',
  client_id BIGINT NOT NULL COMMENT '客户端ID',
  access_token VARCHAR(255) NOT NULL COMMENT '访问Token',
  token_type VARCHAR(32) NOT NULL DEFAULT 'Bearer' COMMENT 'Token类型',
  scope VARCHAR(255) NOT NULL DEFAULT '' COMMENT '授权范围',
  expires_at DATETIME NOT NULL COMMENT '过期时间',
  revoked TINYINT NOT NULL DEFAULT 0 COMMENT '是否吊销',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  CONSTRAINT uk_api_token UNIQUE (access_token),
  INDEX idx_api_token_client_time (client_id, expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='开放接口Token表';
