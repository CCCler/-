-- 修复曾以非 UTF-8 客户端导入后被替换为问号的监测指标中文名称与单位。
-- 可重复执行：按稳定的 metric_code 更新，不修改数值阈值、状态或关联关系。
SET NAMES utf8mb4;

UPDATE monitor_metric
SET metric_name = CASE metric_code
    WHEN 'TEMPERATURE' THEN '温度'
    WHEN 'HUMIDITY' THEN '湿度'
    WHEN 'CO2' THEN '二氧化碳'
    WHEN 'PM25' THEN 'PM2.5'
    WHEN 'NOISE' THEN '噪声'
    WHEN 'ILLUMINANCE' THEN '光照度'
    WHEN 'POWER' THEN '瞬时功率'
    WHEN 'ELECTRICITY' THEN '用电量'
    ELSE metric_name
  END,
  metric_unit = CASE metric_code
    WHEN 'TEMPERATURE' THEN '℃'
    WHEN 'HUMIDITY' THEN '%'
    WHEN 'CO2' THEN 'ppm'
    WHEN 'VOC' THEN 'mg/m³'
    WHEN 'PM25' THEN 'μg/m³'
    WHEN 'NOISE' THEN 'dB'
    WHEN 'ILLUMINANCE' THEN 'lx'
    WHEN 'POWER' THEN 'kW'
    WHEN 'ELECTRICITY' THEN 'kWh'
    ELSE metric_unit
  END
WHERE metric_code IN ('TEMPERATURE', 'HUMIDITY', 'CO2', 'VOC', 'PM25', 'NOISE', 'ILLUMINANCE', 'POWER', 'ELECTRICITY');
