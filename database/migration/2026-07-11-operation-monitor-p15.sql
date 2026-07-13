-- P1.5 运行监控生产能力补齐。
ALTER TABLE lab_room ADD COLUMN laboratory_type VARCHAR(32) NOT NULL DEFAULT 'OTHER' COMMENT '实验室类型';
CREATE INDEX idx_lab_room_type ON lab_room(laboratory_type,deleted);
CREATE TABLE IF NOT EXISTS laboratory_map(
 id BIGINT PRIMARY KEY AUTO_INCREMENT,building_id VARCHAR(64) NOT NULL,floor VARCHAR(32) NOT NULL,laboratory_id BIGINT NOT NULL,
 coordinate_x DECIMAL(8,2) NOT NULL,coordinate_y DECIMAL(8,2) NOT NULL,width DECIMAL(8,2) NOT NULL,height DECIMAL(8,2) NOT NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'ENABLED',create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 UNIQUE KEY uk_map_lab(laboratory_id),INDEX idx_map_building_floor(building_id,floor,status)
)ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验室二维地图坐标';
CREATE TABLE IF NOT EXISTS laboratory_occupancy_record(
 id BIGINT PRIMARY KEY AUTO_INCREMENT,laboratory_id BIGINT NOT NULL,occupancy_status VARCHAR(20) NOT NULL,
 source VARCHAR(20) NOT NULL,people_count INT,record_time DATETIME NOT NULL,INDEX idx_occupancy_lab_time(laboratory_id,record_time)
)ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验室占用状态事实记录';
CREATE TABLE IF NOT EXISTS device_health_snapshot(
 id BIGINT PRIMARY KEY AUTO_INCREMENT,device_id BIGINT NOT NULL,health_score INT NOT NULL,record_date DATE NOT NULL,
 reason VARCHAR(1000) NOT NULL,create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE KEY uk_health_snapshot(device_id,record_date),INDEX idx_health_snapshot_date(record_date,health_score)
)ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备每日健康快照';
CREATE TABLE IF NOT EXISTS monitor_task_log(
 id BIGINT PRIMARY KEY AUTO_INCREMENT,task_name VARCHAR(128) NOT NULL,status VARCHAR(20) NOT NULL,start_time DATETIME NOT NULL,
 end_time DATETIME,error_message VARCHAR(2000),INDEX idx_task_log_name_time(task_name,start_time)
)ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='监控定时任务日志';
CREATE TABLE IF NOT EXISTS monitor_maintenance_reminder(
 id BIGINT PRIMARY KEY AUTO_INCREMENT,device_id BIGINT NOT NULL,laboratory_id BIGINT NOT NULL,health_score INT,
 reason VARCHAR(500) NOT NULL,suggested_date DATE NOT NULL,priority VARCHAR(20) NOT NULL,status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
 create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 UNIQUE KEY uk_reminder_open(device_id,reason,status),INDEX idx_reminder_status_priority(status,priority)
)ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='监控维护提醒';
CREATE TABLE IF NOT EXISTS monitor_setting(
 setting_key VARCHAR(128) PRIMARY KEY,setting_value VARCHAR(500) NOT NULL,description VARCHAR(500),
 update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
)ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='监控任务配置';
INSERT IGNORE INTO monitor_setting VALUES('health.snapshot.enabled','true','每日02:00设备健康快照开关',NOW()),('device.offline.enabled','true','设备离线检测开关',NOW()),('energy.empty.threshold','0.1','空置持续耗能阈值',NOW()),('energy.empty.minutes','30','空置持续耗能分钟数',NOW());
INSERT INTO alarm_rule(rule_name,alarm_type,target_type,metric_code,operator,threshold_value,duration_seconds,alarm_level,enabled,description)
SELECT '空置持续耗能','EMPTY_ENERGY_CONSUMPTION','GLOBAL','ENERGY','GT',CAST((SELECT setting_value FROM monitor_setting WHERE setting_key='energy.empty.threshold')AS DECIMAL(14,4)),CAST((SELECT setting_value FROM monitor_setting WHERE setting_key='energy.empty.minutes')AS UNSIGNED)*60,3,1,'基于真实空置记录和能耗记录判定'
WHERE NOT EXISTS(SELECT 1 FROM alarm_rule WHERE alarm_type='EMPTY_ENERGY_CONSUMPTION');
INSERT IGNORE INTO sys_permission(permission_code,permission_name,resource,action,permission_type) VALUES
('monitor:dashboard:view','监控大屏','monitor:dashboard','view','button'),('monitor:map:view','实验室地图','monitor:map','view','button'),
('monitor:energy:analysis','能耗异常分析','monitor:energy','analysis','button'),('monitor:health:view','设备健康分析','monitor:health','view','button'),
('monitor:occupancy:view','占用状态查看','monitor:occupancy','view','button');
INSERT IGNORE INTO sys_role_permission(role_id,permission_id) SELECT r.id,p.id FROM sys_role r JOIN sys_permission p ON p.permission_code IN('monitor:dashboard:view','monitor:map:view','monitor:energy:analysis','monitor:health:view','monitor:occupancy:view') WHERE r.status='enabled';
