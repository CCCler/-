-- 该页面汇总实验室环境、设备、趋势、效能和异常，名称与功能保持一致。
SET NAMES utf8mb4;
UPDATE sys_permission
SET permission_name = '实验室运行总览'
WHERE permission_code = 'monitor:realtime:view';
