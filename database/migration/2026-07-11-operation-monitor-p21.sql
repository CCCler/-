CREATE TABLE IF NOT EXISTS device_risk_analysis (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, device_id BIGINT NOT NULL, risk_score INT NOT NULL,
 risk_level VARCHAR(20) NOT NULL, risk_reason VARCHAR(1000) NOT NULL, analysis_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 INDEX idx_risk_device_time(device_id,analysis_time), INDEX idx_risk_level_score(risk_level,risk_score)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备风险分析结果';
CREATE TABLE IF NOT EXISTS recommendation (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, target_type VARCHAR(32) NOT NULL, target_id BIGINT NOT NULL DEFAULT 0,
 problem VARCHAR(1000) NOT NULL, suggestion VARCHAR(1000) NOT NULL, priority VARCHAR(20) NOT NULL, status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
 create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, INDEX idx_recommendation_target(target_type,target_id,status), INDEX idx_recommendation_priority(priority,status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='规则化优化建议';
INSERT IGNORE INTO sys_permission(permission_code,permission_name,resource,action,permission_type) VALUES
('monitor:risk:view','设备风险分析','monitor:risk','view','button'),('monitor:prediction:view','趋势预测','monitor:prediction','view','button'),('monitor:recommendation:view','智能建议','monitor:recommendation','view','button');
INSERT IGNORE INTO sys_role_permission(role_id,permission_id)
SELECT r.id,p.id FROM sys_role r JOIN sys_permission p ON p.permission_code IN('monitor:risk:view','monitor:prediction:view','monitor:recommendation:view') WHERE r.status='enabled';
