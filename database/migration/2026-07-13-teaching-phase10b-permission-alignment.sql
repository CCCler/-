-- Teaching management Phase 10B: expose the new teaching entry and statistics pages.
-- Incremental and idempotent. Role bindings use codes rather than fixed primary keys.

INSERT INTO sys_permission
  (permission_code,permission_name,resource,action,permission_type,parent_id,sort_order,status,created_at,updated_at,created_by,updated_by,deleted)
SELECT 'teaching:statistics:view','查看教学统计','/teaching/dashboard','view','button',NULL,670,'enabled',NOW(),NOW(),NULL,NULL,0
WHERE NOT EXISTS (
  SELECT 1 FROM sys_permission
  WHERE permission_code='teaching:statistics:view' AND deleted=0
);

INSERT IGNORE INTO sys_role_permission(role_id,permission_id)
SELECT r.id,p.id
FROM sys_role r
JOIN sys_permission p
  ON p.permission_code IN ('teaching:view','teaching:statistics:view')
 AND p.deleted=0
WHERE r.role_code IN ('ROLE_ADMIN','ROLE_TEACHER','ROLE_STUDENT','ROLE_LAB_MANAGER')
  AND r.deleted=0;
