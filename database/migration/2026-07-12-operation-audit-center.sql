-- Operation audit center: compatible extension of operation_log.
DROP PROCEDURE IF EXISTS add_operation_audit_column;
DELIMITER $$
CREATE PROCEDURE add_operation_audit_column(IN p_column_name VARCHAR(64), IN definition_sql TEXT)
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM information_schema.COLUMNS c
    WHERE c.TABLE_SCHEMA = DATABASE() AND c.TABLE_NAME = 'operation_log' AND c.COLUMN_NAME = p_column_name
  ) THEN
    SET @ddl = definition_sql;
    PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
  END IF;
END$$
DELIMITER ;

CALL add_operation_audit_column('audit_no', 'ALTER TABLE operation_log ADD COLUMN audit_no VARCHAR(64) NULL AFTER id');
CALL add_operation_audit_column('operation_name', 'ALTER TABLE operation_log ADD COLUMN operation_name VARCHAR(128) NULL AFTER action');
CALL add_operation_audit_column('operation_type', 'ALTER TABLE operation_log ADD COLUMN operation_type VARCHAR(32) NULL AFTER operation_name');
CALL add_operation_audit_column('biz_type', 'ALTER TABLE operation_log ADD COLUMN biz_type VARCHAR(64) NULL AFTER module');
CALL add_operation_audit_column('operator_username', 'ALTER TABLE operation_log ADD COLUMN operator_username VARCHAR(64) NULL AFTER operator_id');
CALL add_operation_audit_column('operator_real_name', 'ALTER TABLE operation_log ADD COLUMN operator_real_name VARCHAR(128) NULL AFTER operator_username');
CALL add_operation_audit_column('operator_roles', 'ALTER TABLE operation_log ADD COLUMN operator_roles VARCHAR(1000) NULL AFTER operator_real_name');
CALL add_operation_audit_column('request_method', 'ALTER TABLE operation_log ADD COLUMN request_method VARCHAR(16) NULL AFTER detail');
CALL add_operation_audit_column('request_uri', 'ALTER TABLE operation_log ADD COLUMN request_uri VARCHAR(500) NULL AFTER request_method');
CALL add_operation_audit_column('controller_method', 'ALTER TABLE operation_log ADD COLUMN controller_method VARCHAR(255) NULL AFTER request_uri');
CALL add_operation_audit_column('request_params', 'ALTER TABLE operation_log ADD COLUMN request_params TEXT NULL AFTER controller_method');
CALL add_operation_audit_column('response_summary', 'ALTER TABLE operation_log ADD COLUMN response_summary TEXT NULL AFTER request_params');
CALL add_operation_audit_column('change_summary', 'ALTER TABLE operation_log ADD COLUMN change_summary TEXT NULL AFTER response_summary');
CALL add_operation_audit_column('client_ip', 'ALTER TABLE operation_log ADD COLUMN client_ip VARCHAR(64) NULL AFTER change_summary');
CALL add_operation_audit_column('user_agent', 'ALTER TABLE operation_log ADD COLUMN user_agent VARCHAR(500) NULL AFTER client_ip');
CALL add_operation_audit_column('trace_id', 'ALTER TABLE operation_log ADD COLUMN trace_id VARCHAR(64) NULL AFTER user_agent');
CALL add_operation_audit_column('success', 'ALTER TABLE operation_log ADD COLUMN success TINYINT NULL AFTER trace_id');
CALL add_operation_audit_column('http_status', 'ALTER TABLE operation_log ADD COLUMN http_status INT NULL AFTER success');
CALL add_operation_audit_column('business_code', 'ALTER TABLE operation_log ADD COLUMN business_code INT NULL AFTER http_status');
CALL add_operation_audit_column('error_type', 'ALTER TABLE operation_log ADD COLUMN error_type VARCHAR(255) NULL AFTER business_code');
CALL add_operation_audit_column('error_message', 'ALTER TABLE operation_log ADD COLUMN error_message VARCHAR(1000) NULL AFTER error_type');
CALL add_operation_audit_column('cost_ms', 'ALTER TABLE operation_log ADD COLUMN cost_ms INT NULL AFTER error_message');
CALL add_operation_audit_column('source', 'ALTER TABLE operation_log ADD COLUMN source VARCHAR(32) NULL AFTER cost_ms');
CALL add_operation_audit_column('service_name', 'ALTER TABLE operation_log ADD COLUMN service_name VARCHAR(128) NULL AFTER source');
DROP PROCEDURE add_operation_audit_column;

INSERT INTO sys_permission
  (permission_code,permission_name,resource,action,permission_type,parent_id,sort_order,status,created_at,updated_at,created_by,updated_by,deleted)
SELECT code,name,'/audit',action,'button',NULL,sort_order,'enabled',NOW(),NOW(),1,1,0
FROM (
  SELECT 'system:audit:view' code,'查看操作审计' name,'view' action,910 sort_order
  UNION ALL SELECT 'system:audit:statistics','查看审计统计','statistics',911
  UNION ALL SELECT 'system:audit:export','导出操作审计','export',912
) p WHERE NOT EXISTS (SELECT 1 FROM sys_permission x WHERE x.permission_code=p.code AND x.deleted=0);

INSERT IGNORE INTO sys_role_permission(role_id,permission_id)
SELECT r.id,p.id FROM sys_role r JOIN sys_permission p ON p.permission_code IN
 ('system:audit:view','system:audit:statistics','system:audit:export')
WHERE r.role_code='ROLE_ADMIN' AND r.deleted=0 AND p.deleted=0;
