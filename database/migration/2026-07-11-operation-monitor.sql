-- 运行监控一期：配置数据可初始化，实时和历史数据只能由上报接口产生。
CREATE TABLE IF NOT EXISTS monitor_metric (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, metric_code VARCHAR(64) NOT NULL UNIQUE, metric_name VARCHAR(128) NOT NULL,
 metric_unit VARCHAR(32) NOT NULL, metric_type VARCHAR(32) NOT NULL DEFAULT 'ENVIRONMENT', normal_min DECIMAL(14,4), normal_max DECIMAL(14,4),
 description VARCHAR(500), status VARCHAR(20) NOT NULL DEFAULT 'ENABLED', create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='监测指标定义';
CREATE TABLE IF NOT EXISTS monitor_point (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, point_code VARCHAR(64) NOT NULL UNIQUE, point_name VARCHAR(128) NOT NULL,
 laboratory_id BIGINT NOT NULL, device_id BIGINT, metric_id BIGINT NOT NULL, collection_interval INT NOT NULL DEFAULT 10,
 offline_timeout INT NOT NULL DEFAULT 120, status VARCHAR(20) NOT NULL DEFAULT 'ENABLED', last_report_time DATETIME,
 create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 INDEX idx_mp_lab(laboratory_id,status), INDEX idx_mp_device(device_id,status), INDEX idx_mp_metric(metric_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='监测点';
CREATE TABLE IF NOT EXISTS monitor_realtime_data (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, point_id BIGINT NOT NULL, metric_code VARCHAR(64) NOT NULL, metric_value DECIMAL(14,4) NOT NULL,
 data_status VARCHAR(20) NOT NULL, collect_time DATETIME NOT NULL, update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 UNIQUE KEY uk_realtime_point_metric(point_id,metric_code), INDEX idx_realtime_collect(collect_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实时监测最新值';
CREATE TABLE IF NOT EXISTS monitor_history_data (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, point_id BIGINT NOT NULL, laboratory_id BIGINT NOT NULL, device_id BIGINT,
 metric_code VARCHAR(64) NOT NULL, metric_value DECIMAL(14,4) NOT NULL, data_status VARCHAR(20) NOT NULL,
 collect_time DATETIME NOT NULL, create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 INDEX idx_history_point_metric_time(point_id,metric_code,collect_time), INDEX idx_history_lab_time(laboratory_id,collect_time),
 INDEX idx_history_device_time(device_id,collect_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='历史监测数据';
CREATE TABLE IF NOT EXISTS device_runtime_record (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, device_id BIGINT NOT NULL, laboratory_id BIGINT NOT NULL, runtime_status VARCHAR(20) NOT NULL,
 start_time DATETIME NOT NULL, end_time DATETIME, duration_seconds BIGINT, operator_id BIGINT, source VARCHAR(32) NOT NULL DEFAULT 'MANUAL', remark VARCHAR(500),
 create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 INDEX idx_runtime_device_time(device_id,start_time), INDEX idx_runtime_lab_time(laboratory_id,start_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备运行记录';
CREATE TABLE IF NOT EXISTS alarm_rule (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, rule_name VARCHAR(128) NOT NULL, alarm_type VARCHAR(32) NOT NULL DEFAULT 'ENVIRONMENT',
 target_type VARCHAR(32) NOT NULL, target_id BIGINT, metric_code VARCHAR(64) NOT NULL, operator VARCHAR(4) NOT NULL,
 threshold_value DECIMAL(14,4) NOT NULL, duration_seconds INT NOT NULL DEFAULT 0, alarm_level TINYINT NOT NULL, enabled TINYINT NOT NULL DEFAULT 1,
 description VARCHAR(500), create_user_id BIGINT, create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 INDEX idx_rule_match(metric_code,enabled,target_type,target_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='告警规则';
CREATE TABLE IF NOT EXISTS alarm_event (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, alarm_no VARCHAR(64) NOT NULL UNIQUE, rule_id BIGINT NOT NULL, alarm_type VARCHAR(32) NOT NULL,
 alarm_level TINYINT NOT NULL, laboratory_id BIGINT, device_id BIGINT, point_id BIGINT, metric_code VARCHAR(64), alarm_title VARCHAR(255) NOT NULL,
 alarm_content VARCHAR(1000), current_value DECIMAL(14,4), threshold_value DECIMAL(14,4), first_alarm_time DATETIME NOT NULL,
 last_alarm_time DATETIME NOT NULL, recover_time DATETIME, close_time DATETIME, status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
 handler_id BIGINT, handle_result VARCHAR(1000), create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 INDEX idx_alarm_status_level(status,alarm_level), INDEX idx_alarm_lab_time(laboratory_id,first_alarm_time),
 INDEX idx_alarm_dedupe(rule_id,point_id,metric_code,status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='告警事件';
CREATE TABLE IF NOT EXISTS alarm_handle_record (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, alarm_id BIGINT NOT NULL, operation_type VARCHAR(32) NOT NULL, operation_content VARCHAR(1000),
 operator_id BIGINT, operation_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 INDEX idx_handle_alarm_time(alarm_id,operation_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='告警处理记录';

INSERT IGNORE INTO monitor_metric(metric_code,metric_name,metric_unit,normal_min,normal_max) VALUES
('TEMPERATURE','温度','℃',18,26),('HUMIDITY','湿度','%',30,70),('CO2','二氧化碳','ppm',0,1000),
('VOC','VOC','mg/m³',0,0.6),('PM25','PM2.5','μg/m³',0,35),('NOISE','噪声','dB',0,60),
('ILLUMINANCE','光照','lx',300,750),('POWER','瞬时功率','kW',0,50),('ELECTRICITY','用电量','kWh',0,NULL);

INSERT IGNORE INTO sys_permission(permission_code,permission_name,resource,action,permission_type) VALUES
('monitor:overview:view','运行总览','monitor:overview','view','button'),('monitor:environment:view','环境监测','monitor:environment','view','button'),
('monitor:device:view','设备运行','monitor:device','view','button'),('monitor:efficiency:view','效能分析','monitor:efficiency','view','button'),
('monitor:alarm:view','告警查看','monitor:alarm','view','button'),('monitor:alarm:handle','告警处理','monitor:alarm','handle','button'),
('monitor:alarm:close','告警关闭','monitor:alarm','close','button'),('monitor:rule:view','规则查看','monitor:rule','view','button'),
('monitor:rule:create','规则新增','monitor:rule','create','button'),('monitor:rule:update','规则修改','monitor:rule','update','button'),
('monitor:rule:delete','规则删除','monitor:rule','delete','button');

-- 现有角色继承运行监控查看权限；管理员角色继承全部新增权限。
INSERT IGNORE INTO sys_role_permission(role_id,permission_id)
SELECT r.id,p.id FROM sys_role r JOIN sys_permission p ON p.permission_code IN
('monitor:overview:view','monitor:environment:view','monitor:device:view','monitor:efficiency:view','monitor:alarm:view','monitor:rule:view')
WHERE r.status='enabled';
INSERT IGNORE INTO sys_role_permission(role_id,permission_id)
SELECT r.id,p.id FROM sys_role r JOIN sys_permission p ON p.permission_code LIKE 'monitor:%'
WHERE r.role_code IN('admin','ADMIN','ROLE_ADMIN');
