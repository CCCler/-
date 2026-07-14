-- 本地演示环境监控数据刷新脚本。
-- 将已有实时监测点刷新到当前时间，并且每分钟最多补一组历史快照，可重复执行。
-- 本脚本不创建虚构监测点，也不修改告警、设备运行记录或业务配置。
SET NAMES utf8mb4;

START TRANSACTION;

INSERT INTO monitor_history_data (
    point_id,
    laboratory_id,
    device_id,
    metric_code,
    metric_value,
    data_status,
    collect_time
)
SELECT
    realtime.point_id,
    point.laboratory_id,
    point.device_id,
    realtime.metric_code,
    realtime.metric_value,
    realtime.data_status,
    NOW()
FROM monitor_realtime_data realtime
JOIN monitor_point point ON point.id = realtime.point_id
WHERE NOT EXISTS (
    SELECT 1
    FROM monitor_history_data history
    WHERE history.point_id = realtime.point_id
      AND history.metric_code = realtime.metric_code
      AND history.collect_time >= DATE_FORMAT(NOW(), '%Y-%m-%d %H:%i:00')
);

UPDATE monitor_realtime_data
SET collect_time = NOW();

UPDATE monitor_point
SET last_report_time = NOW()
WHERE status = 'ENABLED';

-- 旧版演示种子没有把日期偏移量用于采集时间，导致全部能耗落在同一天。
-- 对已有电能实验室补齐近 7 天的每日快照；同实验室同一天已有数据时不会重复插入。
INSERT INTO energy_record (
    laboratory_id,
    device_id,
    energy_type,
    current_value,
    consume_value,
    unit,
    collect_time
)
SELECT
    profile.laboratory_id,
    NULL,
    'ELECTRICITY',
    profile.average_current,
    profile.average_consume,
    profile.unit,
    TIMESTAMP(DATE_SUB(CURRENT_DATE, INTERVAL offsets.day_offset DAY), '12:00:00')
FROM (
    SELECT
        laboratory_id,
        ROUND(AVG(current_value), 4) AS average_current,
        ROUND(AVG(consume_value), 4) AS average_consume,
        MAX(unit) AS unit
    FROM energy_record
    WHERE energy_type = 'ELECTRICITY'
    GROUP BY laboratory_id
) profile
CROSS JOIN (
    SELECT 0 AS day_offset UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL
    SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5 UNION ALL SELECT 6
) offsets
WHERE NOT EXISTS (
    SELECT 1
    FROM energy_record existing
    WHERE existing.laboratory_id = profile.laboratory_id
      AND existing.device_id IS NULL
      AND existing.energy_type = 'ELECTRICITY'
      AND DATE(existing.collect_time) = DATE_SUB(CURRENT_DATE, INTERVAL offsets.day_offset DAY)
);

COMMIT;

SELECT COUNT(*) AS realtime_count, MAX(collect_time) AS latest_realtime_time
FROM monitor_realtime_data;

SELECT COUNT(*) AS enabled_point_count, MAX(last_report_time) AS latest_point_report_time
FROM monitor_point
WHERE status = 'ENABLED';

SELECT DATE(collect_time) AS energy_date, ROUND(SUM(consume_value), 4) AS total_consume
FROM energy_record
WHERE energy_type = 'ELECTRICITY'
  AND collect_time >= DATE_SUB(CURRENT_DATE, INTERVAL 6 DAY)
GROUP BY DATE(collect_time)
ORDER BY energy_date;
