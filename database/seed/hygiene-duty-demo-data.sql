-- 卫生值日安排演示数据
-- 使用前请先执行：
--   1. database/schema/init.sql
--   2. database/seed/demo-data.sql
--   3. database/migration/2026-07-13-hygiene-duty-closure.sql
--
-- 可重复执行：固定演示编号使用 INSERT IGNORE，区域使用 ON DUPLICATE KEY UPDATE。

USE lab_management;

SET NAMES utf8mb4;

-- 1. 补充演示卫生区域
INSERT INTO duty_area (name, location, status)
VALUES
  ('A301 实验台区', '信息楼 3 层 A301', 'enabled'),
  ('B402 器材区', '信息楼 4 层 B402', 'enabled'),
  ('C201 公共操作台', '实验楼 2 层 C201', 'enabled'),
  ('走廊与废弃物暂存点', '信息楼 3-4 层公共区域', 'enabled')
ON DUPLICATE KEY UPDATE
  location = VALUES(location),
  status = VALUES(status);

-- 2. 排班演示：待打卡、待评分、已完成、待整改各放一点
INSERT IGNORE INTO duty_schedule
  (schedule_no, area_id, user_id, duty_date, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES
  ('DS-DEMO-20260713-001', (SELECT id FROM duty_area WHERE name = 'A301 实验台区' LIMIT 1), 4, CURDATE(), 'scheduled', NOW(), NOW(), 5, 5, 0),
  ('DS-DEMO-20260712-001', (SELECT id FROM duty_area WHERE name = 'B402 器材区' LIMIT 1), 4, DATE_SUB(CURDATE(), INTERVAL 1 DAY), 'checked_in', NOW(), NOW(), 5, 5, 0),
  ('DS-DEMO-20260711-001', (SELECT id FROM duty_area WHERE name = 'C201 公共操作台' LIMIT 1), 4, DATE_SUB(CURDATE(), INTERVAL 2 DAY), 'scored', NOW(), NOW(), 5, 5, 0),
  ('DS-DEMO-20260710-001', (SELECT id FROM duty_area WHERE name = '走廊与废弃物暂存点' LIMIT 1), 4, DATE_SUB(CURDATE(), INTERVAL 3 DAY), 'rectification', NOW(), NOW(), 5, 5, 0);

-- 3. 打卡照片占位：用 SVG data URL，避免额外准备图片文件
INSERT IGNORE INTO duty_checkin
  (schedule_id, photo_url, remark, checked_in_at, created_at, created_by, deleted)
VALUES
  (
    (SELECT id FROM duty_schedule WHERE schedule_no = 'DS-DEMO-20260712-001' LIMIT 1),
    '["data:image/svg+xml,%3Csvg xmlns=%22http://www.w3.org/2000/svg%22 width=%22160%22 height=%22160%22%3E%3Crect width=%22160%22 height=%22160%22 fill=%22%23e8f7ee%22/%3E%3Ctext x=%2220%22 y=%2285%22 font-size=%2218%22 fill=%22%232c7a4b%22%3EB402 CLEAN%3C/text%3E%3C/svg%3E"]',
    '已完成桌面整理、垃圾清理和器材归位，等待安全员评分。',
    DATE_SUB(NOW(), INTERVAL 1 DAY),
    NOW(),
    4,
    0
  ),
  (
    (SELECT id FROM duty_schedule WHERE schedule_no = 'DS-DEMO-20260711-001' LIMIT 1),
    '["data:image/svg+xml,%3Csvg xmlns=%22http://www.w3.org/2000/svg%22 width=%22160%22 height=%22160%22%3E%3Crect width=%22160%22 height=%22160%22 fill=%22%23eef4ff%22/%3E%3Ctext x=%2220%22 y=%2285%22 font-size=%2218%22 fill=%22%232f5fb3%22%3EC201 PASS%3C/text%3E%3C/svg%3E"]',
    '公共操作台已擦拭，试剂瓶标签朝外摆放。',
    DATE_SUB(NOW(), INTERVAL 2 DAY),
    NOW(),
    4,
    0
  ),
  (
    (SELECT id FROM duty_schedule WHERE schedule_no = 'DS-DEMO-20260710-001' LIMIT 1),
    '["data:image/svg+xml,%3Csvg xmlns=%22http://www.w3.org/2000/svg%22 width=%22160%22 height=%22160%22%3E%3Crect width=%22160%22 height=%22160%22 fill=%22%23fff1f0%22/%3E%3Ctext x=%2220%22 y=%2285%22 font-size=%2218%22 fill=%22%23b42318%22%3ERECHECK%3C/text%3E%3C/svg%3E"]',
    '已清理地面，但废弃物暂存点标签仍需补齐。',
    DATE_SUB(NOW(), INTERVAL 3 DAY),
    NOW(),
    4,
    0
  );

-- 4. 评分演示：一条合格、一条不合格
INSERT IGNORE INTO hygiene_score
  (schedule_id, inspector_id, score, comment, result, scored_at, created_at, created_by, deleted)
VALUES
  (
    (SELECT id FROM duty_schedule WHERE schedule_no = 'DS-DEMO-20260711-001' LIMIT 1),
    5,
    92.00,
    '台面干净，物品归位，记录完整。',
    'passed',
    DATE_SUB(NOW(), INTERVAL 2 DAY),
    NOW(),
    5,
    0
  ),
  (
    (SELECT id FROM duty_schedule WHERE schedule_no = 'DS-DEMO-20260710-001' LIMIT 1),
    5,
    55.00,
    '废弃物暂存点标识不完整，需要补贴分类标签并复查。',
    'rectification_required',
    DATE_SUB(NOW(), INTERVAL 3 DAY),
    NOW(),
    5,
    0
  );

-- 5. 整改任务演示
INSERT IGNORE INTO hygiene_rectification
  (task_no, schedule_id, owner_id, description, deadline, status, created_at, updated_at, created_by, deleted)
VALUES
  (
    'HR-DEMO-20260710-001',
    (SELECT id FROM duty_schedule WHERE schedule_no = 'DS-DEMO-20260710-001' LIMIT 1),
    4,
    '请补齐废弃物暂存点分类标签，并上传整改后照片等待复核。',
    DATE_ADD(CURDATE(), INTERVAL 2 DAY),
    'pending',
    NOW(),
    NOW(),
    5,
    0
  );
