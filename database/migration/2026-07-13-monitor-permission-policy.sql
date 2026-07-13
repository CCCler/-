-- 运行监控权限收敛：只读能力由“已登录”统一控制，敏感操作仅管理员持有。
-- 数据上报使用独立权限，部署时可将其授予专用设备/服务角色。
INSERT IGNORE INTO sys_permission
  (permission_code, permission_name, resource, action, permission_type, sort_order, status, created_at, updated_at, deleted)
VALUES
  ('monitor:data:report', '监测数据上报', 'monitor:data', 'report', 'button', 210, 'enabled', NOW(), NOW(), 0),
  ('monitor:device:runtime:report', '设备运行状态上报', 'monitor:device', 'runtime-report', 'button', 211, 'enabled', NOW(), NOW(), 0);

-- 管理员保留告警处置、规则维护、导出和管理分析能力。
INSERT IGNORE INTO sys_role_permission(role_id, permission_id)
SELECT r.id, p.id
FROM sys_role r
JOIN sys_permission p ON p.permission_code IN (
  'monitor:alarm:handle', 'monitor:alarm:close',
  'monitor:rule:create', 'monitor:rule:update', 'monitor:rule:delete',
  'monitor:report:export', 'monitor:energy:analysis', 'monitor:maintenance:view'
)
WHERE r.role_code IN ('admin', 'ADMIN', 'ROLE_ADMIN')
  AND r.status='enabled' AND r.deleted=0 AND p.status='enabled' AND p.deleted=0;

-- 清理由旧迁移授予普通角色的敏感操作权限；只读旧权限保留以兼容其他调用方。
DELETE rp
FROM sys_role_permission rp
JOIN sys_role r ON r.id=rp.role_id
JOIN sys_permission p ON p.id=rp.permission_id
WHERE r.role_code NOT IN ('admin', 'ADMIN', 'ROLE_ADMIN')
  AND p.permission_code IN (
    'monitor:alarm:handle', 'monitor:alarm:close',
    'monitor:rule:create', 'monitor:rule:update', 'monitor:rule:delete',
    'monitor:report:export', 'monitor:energy:analysis', 'monitor:maintenance:view',
    'monitor:data:report', 'monitor:device:runtime:report'
  );
