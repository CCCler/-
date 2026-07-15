-- 学生只保留任务、提交、成绩、预约和实验过程等个人教学业务权限。
SET NAMES utf8mb4;
-- 教学总览与教学数据分析属于教学统计页面，不向学生角色开放。
DELETE rp
FROM sys_role_permission rp
JOIN sys_role r ON r.id = rp.role_id
JOIN sys_permission p ON p.id = rp.permission_id
WHERE r.role_code = 'ROLE_STUDENT'
  AND p.permission_code = 'teaching:statistics:view';
