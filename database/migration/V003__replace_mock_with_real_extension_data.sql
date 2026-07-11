-- 全站真实接口改造：扩展目录与部署支撑数据。
-- 本脚本只创建缺失对象并追加缺失的演示记录，可重复执行。

CREATE TABLE IF NOT EXISTS extension_module (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  module_key VARCHAR(32) NOT NULL,
  module_name VARCHAR(128) NOT NULL,
  subsystem VARCHAR(128) NOT NULL,
  description VARCHAR(500) NOT NULL,
  roles_json JSON NOT NULL,
  statuses_json JSON NOT NULL,
  features_json JSON NOT NULL,
  flow_json JSON NOT NULL,
  tables_json JSON NOT NULL,
  sort_order INT NOT NULL DEFAULT 0,
  enabled TINYINT NOT NULL DEFAULT 1,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_extension_module_key (module_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='扩展模块目录';

CREATE TABLE IF NOT EXISTS extension_module_endpoint (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  module_key VARCHAR(32) NOT NULL,
  feature VARCHAR(128) NOT NULL,
  method VARCHAR(16) NOT NULL,
  path VARCHAR(255) NOT NULL,
  request_text VARCHAR(500) NOT NULL,
  response_text VARCHAR(500) NOT NULL,
  permission_text VARCHAR(255) NOT NULL,
  status_text VARCHAR(64) NOT NULL,
  sort_order INT NOT NULL DEFAULT 0,
  UNIQUE KEY uk_extension_endpoint (module_key, method, path),
  INDEX idx_extension_endpoint_module (module_key, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='扩展模块接口清单';

CREATE TABLE IF NOT EXISTS system_log (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  level VARCHAR(16) NOT NULL,
  service_name VARCHAR(128) NOT NULL,
  message VARCHAR(500) NOT NULL,
  logged_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_system_log_time (logged_at),
  INDEX idx_system_log_level (level)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统运行日志';

CREATE TABLE IF NOT EXISTS deploy_config (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  config_key VARCHAR(128) NOT NULL,
  config_value VARCHAR(500) NOT NULL,
  environment VARCHAR(64) NOT NULL DEFAULT 'local',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_deploy_config_key_env (config_key, environment)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='部署配置记录';

INSERT INTO extension_module
  (module_key, module_name, subsystem, description, roles_json, statuses_json, features_json, flow_json, tables_json, sort_order)
VALUES
  ('sample', '样品送检', '样品送检子系统', '管理样品登记、送检申请、检测任务和报告归档。',
   JSON_ARRAY('科研人员','实验室管理员','检测人员','学院领导'), JSON_ARRAY('样品登记','送检审核','报告归档'),
   JSON_ARRAY(JSON_OBJECT('title','样品登记','description','登记样品信息和送检项目。'), JSON_OBJECT('title','检测任务','description','分派检测人员并维护排期。')),
   JSON_ARRAY('样品登记','送检申请','检测任务分派','报告归档'), JSON_ARRAY('sample','inspection_application','inspection_task','inspection_report'), 10),
  ('eln', '电子实验记录本', '电子实验记录本子系统', '记录实验过程、附件、批注和版本留痕。',
   JSON_ARRAY('学生','任课教师','科研人员','实验室管理员'), JSON_ARRAY('实验记录','教师批注','版本留痕'),
   JSON_ARRAY(JSON_OBJECT('title','记录本','description','创建和维护实验记录本。'), JSON_OBJECT('title','版本留痕','description','查看记录修改历史。')),
   JSON_ARRAY('选择模板','填写记录','上传附件','提交批注','版本留痕'), JSON_ARRAY('eln_notebook','eln_entry','eln_attachment','eln_review'), 20),
  ('research', '科研活动', '科研活动管理子系统', '统一管理科研项目、活动申请、会议纪要和成果归档。',
   JSON_ARRAY('科研人员','学院领导','实验室管理员','学生'), JSON_ARRAY('项目建档','活动审批','成果归档'),
   JSON_ARRAY(JSON_OBJECT('title','项目台账','description','维护科研项目及负责人。'), JSON_OBJECT('title','成果归档','description','归档论文、报告和阶段成果。')),
   JSON_ARRAY('项目建档','活动申请','资源占用','领导审批','成果归档'), JSON_ARRAY('research_project','research_activity','activity_resource','research_minutes','research_output'), 30),
  ('panorama', '3D 全景展示', '3D 全景展示子系统', '展示实验室全景资源、热点和访问记录。',
   JSON_ARRAY('访客','学生','实验室管理员','学院领导'), JSON_ARRAY('全景导览','热点标注','访问记录'),
   JSON_ARRAY(JSON_OBJECT('title','全景导览','description','浏览实验室全景场景。'), JSON_OBJECT('title','热点标注','description','关联设备和安全设施。')),
   JSON_ARRAY('配置资源','维护热点','访问导览','记录访问'), JSON_ARRAY('panorama_scene','panorama_hotspot','visit_log'), 40),
  ('integration', '数据对接', '数据对接子系统', '提供开放接口、数据字典、客户端和调用审计能力。',
   JSON_ARRAY('系统管理员','第三方系统管理员'), JSON_ARRAY('开放接口','令牌鉴权','接口审计'),
   JSON_ARRAY(JSON_OBJECT('title','开放接口','description','提供实验室与 IoT 数据访问。'), JSON_OBJECT('title','调用审计','description','查询客户端调用记录。')),
   JSON_ARRAY('注册客户端','签发令牌','调用开放接口','记录审计'), JSON_ARRAY('api_client','api_token','api_log','data_dictionary'), 50),
  ('deployment', '部署支撑', '部署支撑子系统', '维护节点、配置、日志和备份审计记录。',
   JSON_ARRAY('系统管理员','运维人员'), JSON_ARRAY('运行监控','备份恢复','节点管理'),
   JSON_ARRAY(JSON_OBJECT('title','节点管理','description','维护应用和数据库节点。'), JSON_OBJECT('title','备份审计','description','登记备份任务和结果。')),
   JSON_ARRAY('登记节点','配置服务','查看日志','创建备份记录'), JSON_ARRAY('server_node','deploy_config','system_log','backup_record'), 60)
ON DUPLICATE KEY UPDATE
  module_name = VALUES(module_name), subsystem = VALUES(subsystem), description = VALUES(description),
  roles_json = VALUES(roles_json), statuses_json = VALUES(statuses_json), features_json = VALUES(features_json),
  flow_json = VALUES(flow_json), tables_json = VALUES(tables_json), sort_order = VALUES(sort_order), enabled = VALUES(enabled);

INSERT INTO extension_module_endpoint
  (module_key, feature, method, path, request_text, response_text, permission_text, status_text, sort_order)
VALUES
  ('sample', '样品列表', 'GET', '/api/samples', '查询条件', '样品列表', '科研相关角色', '已接入', 10),
  ('eln', '记录列表', 'GET', '/api/eln/entries', '查询条件', '记录列表', '相关参与人', '已接入', 10),
  ('research', '科研项目', 'GET', '/api/research/projects', '查询条件', '项目列表', '科研相关角色', '已接入', 10),
  ('panorama', '全景场景', 'GET', '/api/panoramas', '可见范围', '场景列表', '公开/内部', '已接入', 10),
  ('integration', '接口日志', 'GET', '/api/api-logs', '查询条件', '调用日志', '系统管理员', '已接入', 10),
  ('deployment', '系统日志', 'GET', '/api/system/logs', '查询条件', '日志列表', '系统管理员', '已接入', 10),
  ('deployment', '备份记录', 'POST', '/api/system/backups', '备份类型、目标路径', '备份记录', '运维人员', '已接入', 20),
  ('deployment', '节点列表', 'GET', '/api/system/nodes', '查询条件', '节点列表', '系统管理员', '已接入', 30)
ON DUPLICATE KEY UPDATE
  feature = VALUES(feature), request_text = VALUES(request_text), response_text = VALUES(response_text),
  permission_text = VALUES(permission_text), status_text = VALUES(status_text), sort_order = VALUES(sort_order);

INSERT INTO system_log (level, service_name, message)
SELECT 'INFO', 'backend-api', 'Application started'
WHERE NOT EXISTS (SELECT 1 FROM system_log);

INSERT INTO deploy_config (config_key, config_value, environment)
VALUES ('application.port', '8080', 'local'), ('database.name', 'lab_management', 'local')
ON DUPLICATE KEY UPDATE config_value = VALUES(config_value), updated_at = CURRENT_TIMESTAMP;
