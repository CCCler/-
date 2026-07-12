-- Enterprise RBAC management extensions. Safe to run after database/schema/init.sql.
SET @schema_name = DATABASE();

SET @sql = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=@schema_name AND table_name='sys_role' AND column_name='sort_order')=0,
  'ALTER TABLE sys_role ADD COLUMN sort_order INT NOT NULL DEFAULT 0 AFTER status', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=@schema_name AND table_name='sys_role' AND column_name='is_system')=0,
  'ALTER TABLE sys_role ADD COLUMN is_system TINYINT NOT NULL DEFAULT 0 AFTER sort_order', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=@schema_name AND table_name='sys_permission' AND column_name='is_system')=0,
  'ALTER TABLE sys_permission ADD COLUMN is_system TINYINT NOT NULL DEFAULT 0 AFTER status', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=@schema_name AND table_name='sys_user_role' AND column_name='created_by')=0,
  'ALTER TABLE sys_user_role ADD COLUMN created_by BIGINT NULL AFTER created_at', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=@schema_name AND table_name='sys_user_role' AND column_name='created_time')=0,
  'ALTER TABLE sys_user_role ADD COLUMN created_time DATETIME NULL AFTER created_by', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=@schema_name AND table_name='sys_role_permission' AND column_name='created_by')=0,
  'ALTER TABLE sys_role_permission ADD COLUMN created_by BIGINT NULL AFTER created_at', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=@schema_name AND table_name='sys_role_permission' AND column_name='created_time')=0,
  'ALTER TABLE sys_role_permission ADD COLUMN created_time DATETIME NULL AFTER created_by', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

UPDATE sys_user_role SET created_time = created_at WHERE created_time IS NULL;
UPDATE sys_role_permission SET created_time = created_at WHERE created_time IS NULL;
UPDATE sys_role SET is_system = 1 WHERE role_code IN ('ROLE_ADMIN','ROLE_LAB_MANAGER','ROLE_TEACHER','ROLE_STUDENT','ROLE_SAFETY','ROLE_LEADER','ROLE_RESEARCHER');

INSERT INTO sys_permission
(permission_code, permission_name, resource, action, permission_type, parent_id, sort_order, status, is_system, created_at, updated_at, deleted)
SELECT code, name, resource, action, 'button', parent_id, sort_order, 'enabled', is_system, NOW(), NOW(), 0
FROM (
  SELECT 'system:user:view' code, '用户查看' name, '/system/users' resource, 'view' action, 101 sort_order, 1 is_system,
         (SELECT id FROM sys_permission WHERE permission_code='system:view' AND deleted=0 LIMIT 1) parent_id
  UNION ALL SELECT 'system:user:create','用户新增','/system/users','create',102,0,(SELECT id FROM sys_permission WHERE permission_code='system:view' AND deleted=0 LIMIT 1)
  UNION ALL SELECT 'system:user:update','用户编辑','/system/users','update',103,0,(SELECT id FROM sys_permission WHERE permission_code='system:view' AND deleted=0 LIMIT 1)
  UNION ALL SELECT 'system:user:disable','用户启停','/system/users','disable',104,0,(SELECT id FROM sys_permission WHERE permission_code='system:view' AND deleted=0 LIMIT 1)
  UNION ALL SELECT 'system:user:delete','用户删除','/system/users','delete',105,0,(SELECT id FROM sys_permission WHERE permission_code='system:view' AND deleted=0 LIMIT 1)
  UNION ALL SELECT 'system:user:reset-password','重置密码','/system/users','reset-password',106,0,(SELECT id FROM sys_permission WHERE permission_code='system:view' AND deleted=0 LIMIT 1)
  UNION ALL SELECT 'system:user:assign-role','分配角色','/system/users','assign-role',107,0,(SELECT id FROM sys_permission WHERE permission_code='system:view' AND deleted=0 LIMIT 1)
  UNION ALL SELECT 'system:role:view','角色查看','/system/roles','view',111,1,(SELECT id FROM sys_permission WHERE permission_code='system:view' AND deleted=0 LIMIT 1)
  UNION ALL SELECT 'system:role:create','角色新增','/system/roles','create',112,0,(SELECT id FROM sys_permission WHERE permission_code='system:view' AND deleted=0 LIMIT 1)
  UNION ALL SELECT 'system:role:update','角色编辑','/system/roles','update',113,0,(SELECT id FROM sys_permission WHERE permission_code='system:view' AND deleted=0 LIMIT 1)
  UNION ALL SELECT 'system:role:disable','角色启停','/system/roles','disable',114,0,(SELECT id FROM sys_permission WHERE permission_code='system:view' AND deleted=0 LIMIT 1)
  UNION ALL SELECT 'system:role:delete','角色删除','/system/roles','delete',115,0,(SELECT id FROM sys_permission WHERE permission_code='system:view' AND deleted=0 LIMIT 1)
  UNION ALL SELECT 'system:role:assign-permission','角色授权','/system/roles','assign-permission',116,0,(SELECT id FROM sys_permission WHERE permission_code='system:view' AND deleted=0 LIMIT 1)
  UNION ALL SELECT 'system:permission:view','权限查看','/system/permissions','view',121,1,(SELECT id FROM sys_permission WHERE permission_code='system:view' AND deleted=0 LIMIT 1)
  UNION ALL SELECT 'system:permission:tree','权限树查看','/system/permissions','tree',122,1,(SELECT id FROM sys_permission WHERE permission_code='system:view' AND deleted=0 LIMIT 1)
) seed
WHERE NOT EXISTS (SELECT 1 FROM sys_permission p WHERE p.permission_code=seed.code);

UPDATE sys_permission SET is_system=1
WHERE permission_code IN ('system:view','system:user:view','system:role:view','system:permission:view','system:permission:tree');

INSERT IGNORE INTO sys_role_permission (role_id, permission_id, created_at, created_by, created_time)
SELECT r.id, p.id, NOW(), 1, NOW()
FROM sys_role r CROSS JOIN sys_permission p
WHERE r.role_code='ROLE_ADMIN' AND r.deleted=0
  AND p.permission_code LIKE 'system:%' AND p.deleted=0;
