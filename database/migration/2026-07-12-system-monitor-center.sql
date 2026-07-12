-- Smart laboratory operations monitor center. Incremental and idempotent for the current schema.
CREATE TABLE IF NOT EXISTS system_monitor_snapshot (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  snapshot_batch_no VARCHAR(64) NOT NULL,
  node_key VARCHAR(128) NOT NULL,
  category VARCHAR(32) NOT NULL,
  metric_code VARCHAR(128) NOT NULL,
  metric_value DECIMAL(20,4) NULL,
  metric_text VARCHAR(500) NULL,
  unit VARCHAR(32) NULL,
  dimension_type VARCHAR(32) NOT NULL DEFAULT 'application',
  dimension_key VARCHAR(255) NOT NULL DEFAULT 'current',
  healthy TINYINT NULL,
  collected_at DATETIME(3) NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_monitor_snapshot_batch_metric_dimension (snapshot_batch_no, metric_code, dimension_type, dimension_key),
  INDEX idx_monitor_snapshot_trend (node_key, metric_code, dimension_type, dimension_key, collected_at),
  INDEX idx_monitor_snapshot_category_time (category, collected_at),
  INDEX idx_monitor_snapshot_time (collected_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='运维监控分钟快照';

CREATE TABLE IF NOT EXISTS system_monitor_rule (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  rule_code VARCHAR(64) NOT NULL,
  rule_name VARCHAR(128) NOT NULL,
  metric_code VARCHAR(128) NOT NULL,
  node_key VARCHAR(128) NOT NULL,
  dimension_type VARCHAR(32) NOT NULL,
  dimension_key VARCHAR(255) NOT NULL,
  rule_operator VARCHAR(16) NOT NULL,
  threshold_value DECIMAL(20,4) NOT NULL,
  severity VARCHAR(16) NOT NULL,
  consecutive_trigger_count INT NOT NULL DEFAULT 1,
  consecutive_recover_count INT NOT NULL DEFAULT 1,
  evaluation_interval_seconds INT NOT NULL DEFAULT 60,
  enabled TINYINT NOT NULL DEFAULT 0,
  current_trigger_count INT NOT NULL DEFAULT 0,
  current_recover_count INT NOT NULL DEFAULT 0,
  last_metric_value DECIMAL(20,4) NULL,
  last_evaluated_at DATETIME(3) NULL,
  version INT NOT NULL DEFAULT 0,
  created_by BIGINT NULL,
  updated_by BIGINT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  UNIQUE KEY uk_monitor_rule_code (rule_code),
  INDEX idx_monitor_rule_enabled_metric (enabled, deleted, metric_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='运维监控告警规则';

CREATE TABLE IF NOT EXISTS system_alert_event (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  alert_no VARCHAR(64) NOT NULL,
  rule_id BIGINT NOT NULL,
  rule_code VARCHAR(64) NOT NULL,
  rule_name VARCHAR(128) NOT NULL,
  node_key VARCHAR(128) NOT NULL,
  metric_code VARCHAR(128) NOT NULL,
  dimension_type VARCHAR(32) NOT NULL,
  dimension_key VARCHAR(255) NOT NULL,
  severity VARCHAR(16) NOT NULL,
  status VARCHAR(32) NOT NULL,
  trigger_value DECIMAL(20,4) NULL,
  latest_value DECIMAL(20,4) NULL,
  threshold_value DECIMAL(20,4) NOT NULL,
  trigger_count INT NOT NULL DEFAULT 1,
  alert_fingerprint CHAR(64) NOT NULL,
  open_fingerprint CHAR(64) NULL,
  first_triggered_at DATETIME(3) NOT NULL,
  last_triggered_at DATETIME(3) NOT NULL,
  acknowledged_at DATETIME(3) NULL,
  acknowledged_by BIGINT NULL,
  acknowledge_remark VARCHAR(500) NULL,
  recovered_at DATETIME(3) NULL,
  recovery_value DECIMAL(20,4) NULL,
  recovery_reason VARCHAR(32) NULL,
  recovery_remark VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_monitor_alert_no (alert_no),
  UNIQUE KEY uk_monitor_alert_open_fingerprint (open_fingerprint),
  INDEX idx_monitor_alert_status_time (status, first_triggered_at),
  INDEX idx_monitor_alert_rule (rule_id, first_triggered_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='运维监控告警事件';

INSERT INTO sys_permission
  (permission_code, permission_name, resource, action, permission_type, parent_id, sort_order, status, is_system, created_at, updated_at, deleted)
SELECT seed.code, seed.name, '/monitor', seed.action, 'button',
       (SELECT id FROM sys_permission WHERE permission_code='system:view' AND deleted=0 LIMIT 1), seed.sort_order,
       'enabled', 1, NOW(), NOW(), 0
FROM (
  SELECT 'system:monitor:view' code, '运维监控查看' name, 'view' action, 131 sort_order
  UNION ALL SELECT 'system:monitor:trend','监控趋势查看','trend',132
  UNION ALL SELECT 'system:monitor:alert:view','监控告警查看','alert-view',133
  UNION ALL SELECT 'system:monitor:alert:handle','监控告警处理','alert-handle',134
  UNION ALL SELECT 'system:monitor:rule:manage','监控规则管理','rule-manage',135
  UNION ALL SELECT 'system:monitor:log:view','系统日志查看','log-view',136
  UNION ALL SELECT 'system:monitor:backup:record','备份记录登记','backup-record',137
) seed
WHERE NOT EXISTS (SELECT 1 FROM sys_permission p WHERE p.permission_code=seed.code AND p.deleted=0);

INSERT IGNORE INTO sys_role_permission (role_id, permission_id, created_at, created_by, created_time)
SELECT r.id, p.id, NOW(), NULL, NOW()
FROM sys_role r CROSS JOIN sys_permission p
WHERE r.role_code='ROLE_ADMIN' AND r.deleted=0
  AND p.permission_code LIKE 'system:monitor:%' AND p.deleted=0;

-- Existing column is VARCHAR(32); preserve historical success/failed values and make new registrations explicit.
ALTER TABLE backup_record ALTER COLUMN status SET DEFAULT 'recorded';

INSERT INTO system_monitor_rule
  (rule_code,rule_name,metric_code,node_key,dimension_type,dimension_key,rule_operator,threshold_value,severity,
   consecutive_trigger_count,consecutive_recover_count,evaluation_interval_seconds,enabled,created_at,updated_at,deleted)
SELECT seed.rule_code,seed.rule_name,seed.metric_code,'lab-backend-local-01',seed.dimension_type,seed.dimension_key,
       seed.rule_operator,seed.threshold_value,seed.severity,seed.trigger_count,seed.recover_count,60,1,NOW(),NOW(),0
FROM (
  SELECT 'database-down' rule_code,'数据库探测失败' rule_name,'database.ping.success' metric_code,'application' dimension_type,'current' dimension_key,'EQ' rule_operator,0 threshold_value,'CRITICAL' severity,1 trigger_count,1 recover_count
  UNION ALL SELECT 'jvm-deadlock','JVM线程死锁','jvm.thread.deadlocked.count','application','current','GT',0,'CRITICAL',1,1
  UNION ALL SELECT 'hikari-awaiting','Hikari连接等待','datasource.connections.awaiting','pool','primary','GT',0,'WARNING',3,3
) seed
WHERE NOT EXISTS (SELECT 1 FROM system_monitor_rule r WHERE r.rule_code=seed.rule_code);
