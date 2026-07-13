-- 修复因错误字符编码导入导致的卫生值日模块中文问号。
UPDATE duty_area
SET name = 'A301 实验台区', location = '信息楼 3 层 A301'
WHERE name LIKE 'A301%';

UPDATE duty_area
SET name = 'B402 器材区', location = '信息楼 4 层 B402'
WHERE name LIKE 'B402%';

UPDATE extension_module
SET module_name = '卫生值日',
    subsystem = '实验室卫生值日管理子系统',
    description = '管理卫生区域、排班、照片打卡、检查评分与整改任务。',
    roles_json = JSON_ARRAY('学生', '安全员', '实验室管理员'),
    statuses_json = JSON_ARRAY('待打卡', '已打卡', '已评分', '待整改'),
    features_json = JSON_ARRAY(
      JSON_OBJECT('title', '值日排班', 'description', '按区域和日期安排值日人员。'),
      JSON_OBJECT('title', '卫生闭环', 'description', '照片打卡、评分不合格自动生成整改任务。')
    ),
    flow_json = JSON_ARRAY('配置区域', '安排值日', '照片打卡', '检查评分', '整改跟踪')
WHERE module_key = 'duty';

UPDATE extension_module_endpoint
SET feature = CASE path
      WHEN '/api/duty/schedules' THEN '值日排班'
      WHEN '/api/duty/checkins' THEN '照片打卡'
      WHEN '/api/hygiene/scores' THEN '卫生评分'
    END,
    request_text = CASE path
      WHEN '/api/duty/schedules' THEN '区域、人员、日期'
      WHEN '/api/duty/checkins' THEN '排班、照片地址、备注'
      WHEN '/api/hygiene/scores' THEN '排班、分数、评语'
    END,
    response_text = CASE path
      WHEN '/api/duty/schedules' THEN '排班编号'
      WHEN '/api/duty/checkins' THEN '打卡状态'
      WHEN '/api/hygiene/scores' THEN '评分结果/整改状态'
    END,
    permission_text = CASE path
      WHEN '/api/duty/schedules' THEN '安全员/管理员'
      WHEN '/api/duty/checkins' THEN '本人'
      WHEN '/api/hygiene/scores' THEN '安全员/管理员'
    END,
    status_text = '已接入'
WHERE module_key = 'duty'
  AND path IN ('/api/duty/schedules', '/api/duty/checkins', '/api/hygiene/scores');
