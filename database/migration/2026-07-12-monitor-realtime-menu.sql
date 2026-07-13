-- Unified display entry for environment, device runtime and efficiency monitoring.
INSERT IGNORE INTO sys_permission(permission_code,permission_name,resource,action,permission_type)
VALUES('monitor:realtime:view','运行监控','monitor:realtime','view','button');

-- Preserve access for every role that already had at least one of the three legacy view permissions.
INSERT IGNORE INTO sys_role_permission(role_id,permission_id)
SELECT DISTINCT legacy.role_id,realtime.id
FROM sys_role_permission legacy
JOIN sys_permission old_permission ON old_permission.id=legacy.permission_id
JOIN sys_permission realtime ON realtime.permission_code='monitor:realtime:view'
WHERE old_permission.permission_code IN('monitor:environment:view','monitor:device:view','monitor:efficiency:view');
