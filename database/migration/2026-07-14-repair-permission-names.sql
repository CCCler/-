-- 修复早期导入时因客户端字符集不一致产生的教学权限名称乱码。
-- 仅更新展示名称，不改变权限编码、角色绑定或业务授权逻辑，可重复执行。
SET NAMES utf8mb4;

UPDATE sys_permission
SET permission_name = CASE permission_code
    WHEN 'teaching:task:view' THEN '查看实验任务'
    WHEN 'teaching:task:manage' THEN '管理实验任务'
    WHEN 'teaching:task:publish' THEN '发布实验任务'
    WHEN 'teaching:submission:view' THEN '查看实验提交'
    WHEN 'teaching:submission:submit' THEN '提交实验报告'
    WHEN 'teaching:submission:return' THEN '退回实验报告'
    WHEN 'teaching:review:view' THEN '查看批阅'
    WHEN 'teaching:review:manage' THEN '执行批阅'
    WHEN 'teaching:grade:view' THEN '查看成绩'
    WHEN 'teaching:reservation:view' THEN '查看教学预约'
    WHEN 'teaching:reservation:create' THEN '创建教学预约'
    WHEN 'teaching:reservation:approve' THEN '审批教学预约'
    WHEN 'teaching:process:view' THEN '查看实验过程'
    WHEN 'teaching:process:start' THEN '操作个人实验过程'
    WHEN 'teaching:process:manage' THEN '管理实验过程'
    WHEN 'teaching:statistics:view' THEN '查看教学统计'
    ELSE permission_name
END
WHERE permission_code IN (
    'teaching:task:view',
    'teaching:task:manage',
    'teaching:task:publish',
    'teaching:submission:view',
    'teaching:submission:submit',
    'teaching:submission:return',
    'teaching:review:view',
    'teaching:review:manage',
    'teaching:grade:view',
    'teaching:reservation:view',
    'teaching:reservation:create',
    'teaching:reservation:approve',
    'teaching:process:view',
    'teaching:process:start',
    'teaching:process:manage',
    'teaching:statistics:view'
);
