-- P1 能耗、健康趋势。只初始化结构和权限，不插入采集数据。
CREATE TABLE IF NOT EXISTS energy_record (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, laboratory_id BIGINT NOT NULL, device_id BIGINT,
 energy_type VARCHAR(20) NOT NULL, current_value DECIMAL(16,4), consume_value DECIMAL(16,4) NOT NULL,
 unit VARCHAR(20) NOT NULL, collect_time DATETIME NOT NULL, create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 INDEX idx_energy_lab_type_time(laboratory_id,energy_type,collect_time),
 INDEX idx_energy_device_type_time(device_id,energy_type,collect_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='真实能耗采集记录';
CREATE TABLE IF NOT EXISTS energy_statistics (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, target_type VARCHAR(20) NOT NULL, target_id BIGINT NOT NULL,
 energy_type VARCHAR(20) NOT NULL, statistics_date DATE NOT NULL, total_consume DECIMAL(18,4) NOT NULL,
 average_consume DECIMAL(18,4) NOT NULL, peak_consume DECIMAL(18,4) NOT NULL, create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE KEY uk_energy_statistics(target_type,target_id,energy_type,statistics_date), INDEX idx_energy_statistics_date(statistics_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='能耗日统计缓存';
CREATE TABLE IF NOT EXISTS device_health_record (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, device_id BIGINT NOT NULL, health_score INT NOT NULL,
 health_level VARCHAR(20) NOT NULL, reason VARCHAR(1000) NOT NULL, create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 INDEX idx_health_device_time(device_id,create_time), INDEX idx_health_level_time(health_level,create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备健康评分趋势';

INSERT IGNORE INTO sys_permission(permission_code,permission_name,resource,action,permission_type) VALUES
('monitor:energy:view','能耗分析','monitor:energy','view','button'),('monitor:report:view','运行报表','monitor:report','view','button'),
('monitor:report:export','运行数据导出','monitor:report','export','button'),('monitor:websocket:view','监控实时消息','monitor:websocket','view','button'),
('monitor:maintenance:view','维护提醒','monitor:maintenance','view','button');
INSERT IGNORE INTO sys_role_permission(role_id,permission_id)
SELECT r.id,p.id FROM sys_role r JOIN sys_permission p ON p.permission_code IN('monitor:energy:view','monitor:report:view','monitor:websocket:view','monitor:maintenance:view') WHERE r.status='enabled';
INSERT IGNORE INTO sys_role_permission(role_id,permission_id)
SELECT r.id,p.id FROM sys_role r JOIN sys_permission p ON p.permission_code='monitor:report:export' WHERE r.role_code IN('admin','ADMIN','ROLE_ADMIN');
