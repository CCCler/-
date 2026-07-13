-- 补齐运行监控演示告警；可重复执行。
INSERT IGNORE INTO alarm_event
  (alarm_no, rule_id, alarm_type, alarm_level, laboratory_id, device_id, point_id, metric_code,
   alarm_title, alarm_content, current_value, threshold_value, first_alarm_time, last_alarm_time, status)
SELECT 'ALM-DEMO-001', r.id, 'ENVIRONMENT', 2, 2, 1, p.id, 'TEMPERATURE',
       'B402 温度过高', '物联网安全实验室温度超出阈值', 36.5, 32,
       DATE_SUB(NOW(), INTERVAL 2 HOUR), DATE_SUB(NOW(), INTERVAL 1 HOUR), 'CONFIRMED'
FROM alarm_rule r
JOIN monitor_point p ON p.point_code = 'TEMP-B402'
WHERE r.metric_code = 'TEMPERATURE' AND r.enabled = 1;

INSERT IGNORE INTO alarm_event
  (alarm_no, rule_id, alarm_type, alarm_level, laboratory_id, device_id, point_id, metric_code,
   alarm_title, alarm_content, current_value, threshold_value, first_alarm_time, last_alarm_time, status)
SELECT 'ALM-DEMO-002', r.id, 'ENVIRONMENT', 1, 1, 3, p.id, 'PM25',
       'A301 PM2.5 超标', '软件工程实验室 A301 PM2.5 浓度超标', 85.2, 75,
       DATE_SUB(NOW(), INTERVAL 5 HOUR), NOW(), 'PENDING'
FROM alarm_rule r
JOIN monitor_point p ON p.point_code = 'PM25-A301'
WHERE r.metric_code = 'PM25' AND r.enabled = 1;

INSERT IGNORE INTO alarm_event
  (alarm_no, rule_id, alarm_type, alarm_level, laboratory_id, device_id, point_id, metric_code,
   alarm_title, alarm_content, current_value, threshold_value, first_alarm_time, last_alarm_time, status)
SELECT 'ALM-DEMO-003', r.id, 'ENVIRONMENT', 3, 3, NULL, p.id, 'HUMIDITY',
       'C201 湿度过低', '科研创新实验室 C201 湿度低于正常范围', 25.3, 30,
       DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY), 'PROCESSING'
FROM alarm_rule r
JOIN monitor_point p ON p.point_code = 'HUMIDITY-C201'
WHERE r.metric_code = 'HUMIDITY' AND r.enabled = 1;
