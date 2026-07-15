-- 运行监控模块演示数据
-- 前提：已导入 demo-data.sql（lab_room/lab_equipment/iot_device 基础数据）
--     已导入所有 operation-monitor*.sql 建表脚本

SET NAMES utf8mb4;
USE lab_management;
SET NAMES utf8mb4;

-- ============================================================
-- 1. 创建监测点（关联 lab_room + iot_device + monitor_metric）
-- ============================================================
INSERT INTO monitor_point (point_code, point_name, laboratory_id, device_id, metric_id, collection_interval, offline_timeout, status, last_report_time)
SELECT 'TEMP-A301', 'A301 温度传感器', 1, 3, m.id, 10, 120, 'ENABLED', NOW()
FROM monitor_metric m WHERE m.metric_code = 'TEMPERATURE';

INSERT INTO monitor_point (point_code, point_name, laboratory_id, device_id, metric_id, collection_interval, offline_timeout, status, last_report_time)
SELECT 'HUMIDITY-A301', 'A301 湿度传感器', 1, 3, m.id, 10, 120, 'ENABLED', NOW()
FROM monitor_metric m WHERE m.metric_code = 'HUMIDITY';

INSERT INTO monitor_point (point_code, point_name, laboratory_id, device_id, metric_id, collection_interval, offline_timeout, status, last_report_time)
SELECT 'PM25-A301', 'A301 PM2.5传感器', 1, 3, m.id, 10, 120, 'ENABLED', NOW()
FROM monitor_metric m WHERE m.metric_code = 'PM25';

INSERT INTO monitor_point (point_code, point_name, laboratory_id, device_id, metric_id, collection_interval, offline_timeout, status, last_report_time)
SELECT 'NOISE-A301', 'A301 噪声传感器', 1, NULL, m.id, 30, 300, 'ENABLED', NOW()
FROM monitor_metric m WHERE m.metric_code = 'NOISE';

INSERT INTO monitor_point (point_code, point_name, laboratory_id, device_id, metric_id, collection_interval, offline_timeout, status, last_report_time)
SELECT 'CO2-A301', 'A301 CO2传感器', 1, NULL, m.id, 10, 120, 'ENABLED', NOW()
FROM monitor_metric m WHERE m.metric_code = 'CO2';

INSERT INTO monitor_point (point_code, point_name, laboratory_id, device_id, metric_id, collection_interval, offline_timeout, status, last_report_time)
SELECT 'ILLUMINANCE-A301', 'A301 光照传感器', 1, NULL, m.id, 30, 300, 'ENABLED', NOW()
FROM monitor_metric m WHERE m.metric_code = 'ILLUMINANCE';

-- LAB-B402 物联网安全实验室
INSERT INTO monitor_point (point_code, point_name, laboratory_id, device_id, metric_id, collection_interval, offline_timeout, status, last_report_time)
SELECT 'TEMP-B402', 'B402 温度传感器', 2, 1, m.id, 10, 120, 'ENABLED', NOW()
FROM monitor_metric m WHERE m.metric_code = 'TEMPERATURE';

INSERT INTO monitor_point (point_code, point_name, laboratory_id, device_id, metric_id, collection_interval, offline_timeout, status, last_report_time)
SELECT 'HUMIDITY-B402', 'B402 湿度传感器', 2, 1, m.id, 10, 120, 'ENABLED', NOW()
FROM monitor_metric m WHERE m.metric_code = 'HUMIDITY';

INSERT INTO monitor_point (point_code, point_name, laboratory_id, device_id, metric_id, collection_interval, offline_timeout, status, last_report_time)
SELECT 'VOC-B402', 'B402 VOC传感器', 2, 2, m.id, 10, 120, 'ENABLED', NOW()
FROM monitor_metric m WHERE m.metric_code = 'VOC';

INSERT INTO monitor_point (point_code, point_name, laboratory_id, device_id, metric_id, collection_interval, offline_timeout, status, last_report_time)
SELECT 'POWER-B402', 'B402 功率传感器', 2, NULL, m.id, 30, 300, 'ENABLED', NOW()
FROM monitor_metric m WHERE m.metric_code = 'POWER';

-- LAB-C201 科研创新实验室
INSERT INTO monitor_point (point_code, point_name, laboratory_id, device_id, metric_id, collection_interval, offline_timeout, status, last_report_time)
SELECT 'TEMP-C201', 'C201 温度传感器', 3, NULL, m.id, 10, 120, 'ENABLED', NOW()
FROM monitor_metric m WHERE m.metric_code = 'TEMPERATURE';

INSERT INTO monitor_point (point_code, point_name, laboratory_id, device_id, metric_id, collection_interval, offline_timeout, status, last_report_time)
SELECT 'HUMIDITY-C201', 'C201 湿度传感器', 3, NULL, m.id, 10, 120, 'ENABLED', NOW()
FROM monitor_metric m WHERE m.metric_code = 'HUMIDITY';

INSERT INTO monitor_point (point_code, point_name, laboratory_id, device_id, metric_id, collection_interval, offline_timeout, status, last_report_time)
SELECT 'ELECTRICITY-C201', 'C201 用电量', 3, NULL, m.id, 60, 600, 'ENABLED', NOW()
FROM monitor_metric m WHERE m.metric_code = 'ELECTRICITY';

-- ============================================================
-- 2. 模拟最近 7 天历史监测数据
-- ============================================================
-- 使用存储过程批量插入历史数据
DELIMITER $$
DROP PROCEDURE IF EXISTS generate_monitor_history$$
CREATE PROCEDURE generate_monitor_history()
BEGIN
  DECLARE i INT DEFAULT 0;
  DECLARE t DATETIME;
  DECLARE done INT DEFAULT FALSE;
  DECLARE pid BIGINT;
  DECLARE mcode VARCHAR(64);
  DECLARE lid BIGINT;
  DECLARE did BIGINT;
  DECLARE base_val DECIMAL(14,4);
  DECLARE cur CURSOR FOR SELECT p.id, p.laboratory_id, p.device_id, m.metric_code FROM monitor_point p JOIN monitor_metric m ON m.id = p.metric_id WHERE p.status = 'ENABLED';
  DECLARE CONTINUE HANDLER FOR NOT FOUND SET done = TRUE;

  OPEN cur;
  read_loop: LOOP
    FETCH cur INTO pid, lid, did, mcode;
    IF done THEN LEAVE read_loop; END IF;

    -- 每个监测点生成 7 天数据，每10分钟一条 = 6*24*7 = 1008 条
    SET i = 0;
    WHILE i < 1008 DO
      SET t = DATE_SUB(NOW(), INTERVAL 10080 MINUTE) + INTERVAL i*10 MINUTE;
      -- 根据指标设置基础值 + 随机波动
      SET base_val = CASE mcode
        WHEN 'TEMPERATURE' THEN 23 + RAND()*8            -- 23-31°C
        WHEN 'HUMIDITY' THEN 45 + RAND()*25               -- 45-70%
        WHEN 'CO2' THEN 400 + RAND()*600                  -- 400-1000 ppm
        WHEN 'VOC' THEN RAND()*0.5                        -- 0-0.5 mg/m³
        WHEN 'PM25' THEN 15 + RAND()*30                   -- 15-45 μg/m³
        WHEN 'NOISE' THEN 35 + RAND()*30                  -- 35-65 dB
        WHEN 'ILLUMINANCE' THEN 400 + RAND()*400          -- 400-800 lx
        WHEN 'POWER' THEN RAND()*15                       -- 0-15 kW
        WHEN 'ELECTRICITY' THEN RAND()*5                  -- 0-5 kWh
        ELSE RAND()*10
      END;

      INSERT INTO monitor_history_data (point_id, laboratory_id, device_id, metric_code, metric_value, data_status, collect_time)
      VALUES (pid, lid, did, mcode, ROUND(base_val, 4), 'NORMAL', t);
      SET i = i + 1;
    END WHILE;

    -- 更新实时表为最新值
    INSERT INTO monitor_realtime_data (point_id, metric_code, metric_value, data_status, collect_time)
    SELECT pid, mcode, ROUND(base_val, 4), 'NORMAL', t
    ON DUPLICATE KEY UPDATE metric_value = VALUES(metric_value), data_status = VALUES(data_status), collect_time = VALUES(collect_time);
  END LOOP;
  CLOSE cur;
END$$
DELIMITER ;

CALL generate_monitor_history();
DROP PROCEDURE IF EXISTS generate_monitor_history;

-- ============================================================
-- 3. 制造一些异常数据点（用于告警展示）
-- ============================================================
-- B402 温度异常（超过告警规则阈值）
UPDATE monitor_history_data SET data_status = 'ABNORMAL', metric_value = 36.5
WHERE point_id = (SELECT id FROM monitor_point WHERE point_code = 'TEMP-B402')
  AND collect_time >= DATE_SUB(NOW(), INTERVAL 2 HOUR)
  AND collect_time < DATE_SUB(NOW(), INTERVAL 1 HOUR)
LIMIT 6;

-- 插入几条告警事件
INSERT INTO alarm_event (alarm_no, rule_id, alarm_type, alarm_level, laboratory_id, device_id, point_id, metric_code,
  alarm_title, alarm_content, current_value, threshold_value, first_alarm_time, last_alarm_time, status)
SELECT 'ALM-DEMO-001', r.id, 'ENVIRONMENT', 2, 2, 1, p.id, 'TEMPERATURE',
  'B402 温度过高', '物联网安全实验室温度超出阈值', 36.5, 32, DATE_SUB(NOW(), INTERVAL 2 HOUR), DATE_SUB(NOW(), INTERVAL 1 HOUR), 'CONFIRMED'
FROM alarm_rule r, monitor_point p
WHERE r.metric_code = 'TEMPERATURE' AND r.enabled = 1 AND p.point_code = 'TEMP-B402'
LIMIT 1;

INSERT INTO alarm_event (alarm_no, rule_id, alarm_type, alarm_level, laboratory_id, device_id, point_id, metric_code,
  alarm_title, alarm_content, current_value, threshold_value, first_alarm_time, last_alarm_time, status)
SELECT 'ALM-DEMO-002', r.id, 'ENVIRONMENT', 1, 1, 3, p.id, 'PM25',
  'A301 PM2.5超标', '软件工程实验室PM2.5浓度超标', 85.2, 75, DATE_SUB(NOW(), INTERVAL 5 HOUR), NOW(), 'PENDING'
FROM alarm_rule r, monitor_point p
WHERE r.metric_code = 'PM25' AND r.enabled = 1 AND p.point_code = 'PM25-A301'
LIMIT 1;

INSERT INTO alarm_event (alarm_no, rule_id, alarm_type, alarm_level, laboratory_id, device_id, point_id, metric_code,
  alarm_title, alarm_content, current_value, threshold_value, first_alarm_time, last_alarm_time, status)
SELECT 'ALM-DEMO-003', r.id, 'ENVIRONMENT', 3, 3, NULL, p.id, 'HUMIDITY',
  'C201 湿度过低', '科研创新实验室湿度低于正常范围', 25.3, 30, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY), 'PROCESSING'
FROM alarm_rule r, monitor_point p
WHERE r.metric_code = 'HUMIDITY' AND r.enabled = 1 AND p.point_code = 'HUMIDITY-C201'
LIMIT 1;

-- ============================================================
-- 4. 能耗数据（最近 7 天）
-- ============================================================
INSERT INTO energy_record (laboratory_id, device_id, energy_type, current_value, consume_value, unit, collect_time)
SELECT 1, NULL, 'ELECTRICITY', 3.2 + RAND()*2, 2.5 + RAND()*3, 'kWh', DATE_ADD(DATE_SUB(CURRENT_DATE, INTERVAL 6 DAY), INTERVAL (d.d*24+t.n) HOUR)
FROM (SELECT 0 n UNION SELECT 4 UNION SELECT 8 UNION SELECT 12 UNION SELECT 16 UNION SELECT 20) t,
     (SELECT 0 d UNION SELECT 1 UNION SELECT 2 UNION SELECT 3 UNION SELECT 4 UNION SELECT 5 UNION SELECT 6) d;

INSERT INTO energy_record (laboratory_id, device_id, energy_type, current_value, consume_value, unit, collect_time)
SELECT 2, NULL, 'ELECTRICITY', 2.1 + RAND()*2, 1.8 + RAND()*2, 'kWh', DATE_ADD(DATE_SUB(CURRENT_DATE, INTERVAL 6 DAY), INTERVAL (d.d*24+t.n) HOUR)
FROM (SELECT 0 n UNION SELECT 4 UNION SELECT 8 UNION SELECT 12 UNION SELECT 16 UNION SELECT 20) t,
     (SELECT 0 d UNION SELECT 1 UNION SELECT 2 UNION SELECT 3 UNION SELECT 4 UNION SELECT 5 UNION SELECT 6) d;

INSERT INTO energy_record (laboratory_id, device_id, energy_type, current_value, consume_value, unit, collect_time)
SELECT 3, NULL, 'ELECTRICITY', 1.5 + RAND()*1.5, 1.0 + RAND()*1.5, 'kWh', DATE_ADD(DATE_SUB(CURRENT_DATE, INTERVAL 6 DAY), INTERVAL (d.d*24+t.n) HOUR)
FROM (SELECT 0 n UNION SELECT 4 UNION SELECT 8 UNION SELECT 12 UNION SELECT 16 UNION SELECT 20) t,
     (SELECT 0 d UNION SELECT 1 UNION SELECT 2 UNION SELECT 3 UNION SELECT 4 UNION SELECT 5 UNION SELECT 6) d;

-- ============================================================
-- 5. 设备健康数据（最近 7 天）
-- ============================================================
INSERT INTO device_health_record (device_id, health_score, health_level, reason, create_time)
VALUES
(1, 75, 'NORMAL', '运行状态良好，性能正常', DATE_SUB(NOW(), INTERVAL 7 DAY)),
(1, 72, 'NORMAL', '运行状态良好，性能正常', DATE_SUB(NOW(), INTERVAL 6 DAY)),
(1, 70, 'NORMAL', '磁盘使用率略有上升', DATE_SUB(NOW(), INTERVAL 5 DAY)),
(1, 68, 'NORMAL', '磁盘使用率略有上升', DATE_SUB(NOW(), INTERVAL 4 DAY)),
(1, 65, 'NORMAL', 'CPU温度偏高', DATE_SUB(NOW(), INTERVAL 3 DAY)),
(1, 60, 'WARNING', 'CPU温度持续偏高，建议检查散热', DATE_SUB(NOW(), INTERVAL 2 DAY)),
(1, 55, 'WARNING', '出现间歇性网络中断', DATE_SUB(NOW(), INTERVAL 1 DAY)),
(1, 50, 'WARNING', '网络中断频率增加', NOW()),
(2, 95, 'NORMAL', '传感器工作正常', DATE_SUB(NOW(), INTERVAL 7 DAY)),
(2, 94, 'NORMAL', '传感器工作正常', DATE_SUB(NOW(), INTERVAL 6 DAY)),
(2, 93, 'NORMAL', '传感器工作正常', DATE_SUB(NOW(), INTERVAL 5 DAY)),
(2, 91, 'NORMAL', '传感器工作正常', DATE_SUB(NOW(), INTERVAL 4 DAY)),
(2, 90, 'NORMAL', '传感器精度略有下降', DATE_SUB(NOW(), INTERVAL 3 DAY)),
(2, 88, 'NORMAL', '传感器精度略有下降', DATE_SUB(NOW(), INTERVAL 2 DAY)),
(2, 85, 'NORMAL', '传感器精度略有下降', DATE_SUB(NOW(), INTERVAL 1 DAY)),
(2, 82, 'NORMAL', '需要校准', NOW()),
(3, 40, 'FAULT', '设备处于维护状态', DATE_SUB(NOW(), INTERVAL 7 DAY)),
(3, 40, 'FAULT', '设备处于维护状态', DATE_SUB(NOW(), INTERVAL 6 DAY)),
(3, 42, 'FAULT', '更换零件', DATE_SUB(NOW(), INTERVAL 5 DAY)),
(3, 45, 'FAULT', '零件更换完成，等待测试', DATE_SUB(NOW(), INTERVAL 4 DAY)),
(3, 50, 'WARNING', '测试中，仍有故障码', DATE_SUB(NOW(), INTERVAL 3 DAY)),
(3, 55, 'WARNING', '故障码排查中', DATE_SUB(NOW(), INTERVAL 2 DAY)),
(3, 60, 'WARNING', '修复确认中', DATE_SUB(NOW(), INTERVAL 1 DAY)),
(3, 70, 'NORMAL', '修复完成，运行正常', NOW());

-- 每日健康快照
INSERT INTO device_health_snapshot (device_id, health_score, record_date, reason)
SELECT device_id, MIN(health_score), DATE(create_time), MAX(reason)
FROM device_health_record WHERE create_time >= DATE_SUB(NOW(), INTERVAL 7 DAY)
GROUP BY device_id, DATE(create_time)
ON DUPLICATE KEY UPDATE health_score = VALUES(health_score), reason = VALUES(reason);

-- ============================================================
-- 6. 实验室地图坐标
-- ============================================================
INSERT INTO laboratory_map (building_id, floor, laboratory_id, coordinate_x, coordinate_y, width, height, status)
VALUES
('BUILDING-INFO', '3F', 1, 15, 10, 30, 25, 'ENABLED'),
('BUILDING-INFO', '4F', 2, 50, 10, 25, 25, 'ENABLED'),
('BUILDING-LAB', '2F', 3, 35, 50, 20, 20, 'ENABLED');

-- ============================================================
-- 7. 实验室占用记录
-- ============================================================
INSERT INTO laboratory_occupancy_record (laboratory_id, occupancy_status, source, people_count, record_time)
VALUES
(1, 'OCCUPIED', 'RESERVATION', 42, DATE_SUB(NOW(), INTERVAL 6 HOUR)),
(2, 'OCCUPIED', 'IOT_SENSOR', 8, DATE_SUB(NOW(), INTERVAL 3 HOUR)),
(3, 'EMPTY', 'IOT_SENSOR', 0, DATE_SUB(NOW(), INTERVAL 2 HOUR));

-- ============================================================
-- 8. 告警规则补充（除 P15 中已创建的 EMPTY_ENERGY_CONSUMPTION）
-- ============================================================
INSERT IGNORE INTO alarm_rule (rule_name, alarm_type, target_type, target_id, metric_code, operator, threshold_value, duration_seconds, alarm_level, enabled, description)
VALUES
('温度过高告警', 'ENVIRONMENT', 'GLOBAL', NULL, 'TEMPERATURE', 'GT', 32, 0, 2, 1, '任意实验室温度超过32°C'),
('湿度异常告警', 'ENVIRONMENT', 'GLOBAL', NULL, 'HUMIDITY', 'LT', 30, 0, 3, 1, '湿度低于30%'),
('PM2.5超标告警', 'ENVIRONMENT', 'GLOBAL', NULL, 'PM25', 'GT', 75, 0, 1, 1, 'PM2.5浓度超过75μg/m³'),
('CO2超标告警', 'ENVIRONMENT', 'GLOBAL', NULL, 'CO2', 'GT', 1000, 0, 2, 1, '二氧化碳浓度超过1000ppm'),
('噪声超标告警', 'ENVIRONMENT', 'GLOBAL', NULL, 'NOISE', 'GT', 60, 0, 3, 1, '噪声超过60dB');

-- ============================================================
-- 9. 设备运行记录
-- ============================================================
INSERT INTO device_runtime_record (device_id, laboratory_id, runtime_status, start_time, end_time, duration_seconds, source, remark)
VALUES
(1, 1, 'RUNNING', DATE_SUB(NOW(), INTERVAL 7 DAY), DATE_SUB(NOW(), INTERVAL 7 DAY) + INTERVAL 8 HOUR, 28800, 'MANUAL', '正常使用'),
(2, 2, 'RUNNING', DATE_SUB(NOW(), INTERVAL 6 DAY), DATE_SUB(NOW(), INTERVAL 6 DAY) + INTERVAL 6 HOUR, 21600, 'MANUAL', '传感器采集'),
(3, 3, 'MAINTENANCE', DATE_SUB(NOW(), INTERVAL 5 DAY), NULL, NULL, 'MANUAL', '维修中'),
(1, 1, 'RUNNING', DATE_SUB(NOW(), INTERVAL 1 DAY), NOW(), NULL, 'MANUAL', '正在运行');

-- ============================================================
-- 10. 更新 monitor_point 的 last_report_time 为最新时间
-- ============================================================
UPDATE monitor_point SET last_report_time = NOW() WHERE status = 'ENABLED';

SELECT '>>> 监控模块演示数据导入完成！' AS result;
SELECT COUNT(*) AS 监测点数量 FROM monitor_point;
SELECT COUNT(*) AS 历史数据条数 FROM monitor_history_data;
SELECT COUNT(*) AS 实时数据条数 FROM monitor_realtime_data;
SELECT COUNT(*) AS 能耗记录条数 FROM energy_record;
SELECT COUNT(*) AS 告警事件数 FROM alarm_event;
SELECT COUNT(*) AS 告警规则数 FROM alarm_rule;
SELECT COUNT(*) AS 设备健康记录 FROM device_health_record;
SELECT COUNT(*) AS 实验室地图坐标 FROM laboratory_map;
