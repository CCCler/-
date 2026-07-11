CREATE TABLE IF NOT EXISTS lab_room (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '房间ID',
  room_code VARCHAR(64) NOT NULL COMMENT '房间编号',
  name VARCHAR(128) NOT NULL COMMENT '房间名称',
  location VARCHAR(255) NULL COMMENT '位置',
  capacity INT NULL COMMENT '容量',
  risk_level VARCHAR(32) NOT NULL DEFAULT 'normal' COMMENT '风险等级',
  manager_id BIGINT NULL COMMENT '管理员ID',
  open_status VARCHAR(32) NOT NULL DEFAULT 'open' COMMENT '开放状态',
  remark VARCHAR(500) NULL COMMENT '备注',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  UNIQUE KEY uk_lab_room_code (room_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验室房间表';

CREATE TABLE IF NOT EXISTS lab_equipment (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '设备ID',
  room_id BIGINT NOT NULL COMMENT '所属房间ID',
  asset_no VARCHAR(64) NOT NULL COMMENT '资产编号',
  name VARCHAR(128) NOT NULL COMMENT '设备名称',
  equipment_type VARCHAR(64) NOT NULL COMMENT '设备类型',
  model VARCHAR(128) NULL COMMENT '型号',
  status VARCHAR(32) NOT NULL DEFAULT 'available' COMMENT '状态',
  purchase_date DATE NULL COMMENT '购置日期',
  price DECIMAL(12,2) NULL COMMENT '价格',
  high_value TINYINT NOT NULL DEFAULT 0 COMMENT '是否高值设备',
  manager_id BIGINT NULL COMMENT '管理员ID',
  qrcode_url VARCHAR(255) NULL COMMENT '二维码地址',
  image_file_id BIGINT NULL COMMENT '图片文件ID',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  UNIQUE KEY uk_equipment_asset_no (asset_no),
  KEY idx_equipment_room_status (room_id, status),
  KEY idx_equipment_type (equipment_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验室设备表';

CREATE TABLE IF NOT EXISTS panorama_scene (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '全景场景ID',
  room_id BIGINT NOT NULL COMMENT '房间ID',
  title VARCHAR(128) NOT NULL COMMENT '标题',
  resource_url VARCHAR(500) NOT NULL COMMENT '资源地址',
  visibility VARCHAR(32) NOT NULL DEFAULT 'private' COMMENT '可见范围',
  status VARCHAR(32) NOT NULL DEFAULT 'enabled' COMMENT '状态',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  KEY idx_panorama_room (room_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='全景场景表';

CREATE TABLE IF NOT EXISTS panorama_hotspot (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '热点ID',
  scene_id BIGINT NOT NULL COMMENT '场景ID',
  name VARCHAR(128) NOT NULL COMMENT '热点名称',
  x DECIMAL(10,4) NOT NULL COMMENT 'X坐标',
  y DECIMAL(10,4) NOT NULL COMMENT 'Y坐标',
  z DECIMAL(10,4) NOT NULL DEFAULT 0.0000 COMMENT 'Z坐标',
  target_type VARCHAR(32) NOT NULL COMMENT '关联类型',
  target_id BIGINT NULL COMMENT '关联ID',
  description VARCHAR(500) NULL COMMENT '热点说明',
  model_type VARCHAR(64) NULL COMMENT '模型类型',
  object_name VARCHAR(255) NULL COMMENT 'GLB模型中的Three.js Object名称',
  position_json JSON NULL COMMENT '三维坐标与展示参数',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  KEY idx_panorama_hotspot_scene (scene_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='全景热点表';

CREATE TABLE IF NOT EXISTS visit_log (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '访问日志ID',
  scene_no VARCHAR(64) NOT NULL COMMENT '场景编号',
  visitor_type VARCHAR(64) NOT NULL COMMENT '访问者类型',
  source VARCHAR(255) NULL COMMENT '访问来源',
  visited_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '访问时间',
  created_by BIGINT NULL COMMENT '创建人',
  KEY idx_visit_log_scene (scene_no, visited_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='全景访问日志表';

DROP PROCEDURE IF EXISTS add_panorama_hotspot_column_if_missing;
DELIMITER //
CREATE PROCEDURE add_panorama_hotspot_column_if_missing(
  IN column_name_value VARCHAR(64),
  IN alter_sql_value TEXT
)
BEGIN
  IF NOT EXISTS (
    SELECT 1
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'panorama_hotspot'
      AND COLUMN_NAME = column_name_value
  ) THEN
    SET @alter_sql = alter_sql_value;
    PREPARE stmt FROM @alter_sql;
    EXECUTE stmt;
    DEALLOCATE PREPARE stmt;
  END IF;
END//
DELIMITER ;

CALL add_panorama_hotspot_column_if_missing('z', 'ALTER TABLE panorama_hotspot ADD COLUMN z DECIMAL(10,4) NOT NULL DEFAULT 0.0000 COMMENT ''Z坐标'' AFTER y');
CALL add_panorama_hotspot_column_if_missing('description', 'ALTER TABLE panorama_hotspot ADD COLUMN description VARCHAR(500) NULL COMMENT ''热点说明'' AFTER target_id');
CALL add_panorama_hotspot_column_if_missing('model_type', 'ALTER TABLE panorama_hotspot ADD COLUMN model_type VARCHAR(64) NULL COMMENT ''模型类型'' AFTER description');
CALL add_panorama_hotspot_column_if_missing('object_name', 'ALTER TABLE panorama_hotspot ADD COLUMN object_name VARCHAR(255) NULL COMMENT ''GLB模型中的Three.js Object名称'' AFTER model_type');
CALL add_panorama_hotspot_column_if_missing('position_json', 'ALTER TABLE panorama_hotspot ADD COLUMN position_json JSON NULL COMMENT ''三维坐标与展示参数'' AFTER model_type');

DROP PROCEDURE IF EXISTS add_panorama_hotspot_column_if_missing;

INSERT INTO lab_room
(id, room_code, name, location, capacity, risk_level, manager_id, open_status, remark, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(1, 'A301', 'A301 GLB Laboratory', '实验教学楼', 40, 'normal', 1, 'open', '3D GLB 全景展示场景', NOW(), NOW(), 1, 1, 0)
ON DUPLICATE KEY UPDATE
  room_code = VALUES(room_code),
  name = VALUES(name),
  location = VALUES(location),
  capacity = VALUES(capacity),
  risk_level = VALUES(risk_level),
  manager_id = VALUES(manager_id),
  open_status = VALUES(open_status),
  remark = VALUES(remark),
  updated_at = NOW(),
  updated_by = VALUES(updated_by),
  deleted = 0;

INSERT INTO lab_equipment
(id, room_id, asset_no, name, equipment_type, model, status, purchase_date, price, high_value, manager_id, qrcode_url, image_file_id, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(25, 1, 'EQ-LAB-FH-001', '化学通风柜01', 'chemical-fume-hood', 'lab.glb', 'available', NULL, NULL, 1, 1, NULL, NULL, NOW(), NOW(), 1, 1, 0),
(26, 1, 'EQ-LAB-FH-002', '化学通风柜02', 'chemical-fume-hood', 'lab.glb', 'available', NULL, NULL, 1, 1, NULL, NULL, NOW(), NOW(), 1, 1, 0),
(27, 1, 'EQ-LAB-EXH-001', '万向排风罩01', 'exhaust-arm', 'lab.glb', 'available', NULL, NULL, 0, 1, NULL, NULL, NOW(), NOW(), 1, 1, 0),
(28, 1, 'EQ-LAB-EXH-002', '万向排风罩02', 'exhaust-arm', 'lab.glb', 'available', NULL, NULL, 0, 1, NULL, NULL, NOW(), NOW(), 1, 1, 0),
(29, 1, 'EQ-LAB-EXH-003', '万向排风罩03', 'exhaust-arm', 'lab.glb', 'available', NULL, NULL, 0, 1, NULL, NULL, NOW(), NOW(), 1, 1, 0),
(30, 1, 'EQ-LAB-EXH-004', '万象排风罩04', 'exhaust-arm', 'lab.glb', 'available', NULL, NULL, 0, 1, NULL, NULL, NOW(), NOW(), 1, 1, 0),
(31, 1, 'EQ-LAB-BENCH-001', '中央岛式实验台', 'laboratory-bench', 'lab.glb', 'available', NULL, NULL, 1, 1, NULL, NULL, NOW(), NOW(), 1, 1, 0),
(32, 1, 'EQ-LAB-FAN-001', '实验室排风扇', 'exhaust-fan', 'lab.glb', 'available', NULL, NULL, 0, 1, NULL, NULL, NOW(), NOW(), 1, 1, 0),
(33, 1, 'EQ-LAB-DUCT-001', '实验室排风主管道', 'exhaust-duct', 'lab.glb', 'available', NULL, NULL, 0, 1, NULL, NULL, NOW(), NOW(), 1, 1, 0)
ON DUPLICATE KEY UPDATE
  room_id = VALUES(room_id),
  asset_no = VALUES(asset_no),
  name = VALUES(name),
  equipment_type = VALUES(equipment_type),
  model = VALUES(model),
  status = VALUES(status),
  high_value = VALUES(high_value),
  updated_at = NOW(),
  updated_by = VALUES(updated_by),
  deleted = 0;

INSERT INTO panorama_scene
(id, room_id, title, resource_url, visibility, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(2, 1, 'A301 GLB Laboratory', '/models/lab.glb', 'public', 'enabled', NOW(), NOW(), 1, 1, 0)
ON DUPLICATE KEY UPDATE
  room_id = VALUES(room_id),
  title = VALUES(title),
  resource_url = VALUES(resource_url),
  visibility = VALUES(visibility),
  status = VALUES(status),
  updated_at = NOW(),
  updated_by = VALUES(updated_by),
  deleted = 0;

INSERT INTO panorama_hotspot
(id, scene_id, name, x, y, z, target_type, target_id, description, model_type, position_json, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(9, 2, '化学通风柜01', -2.2000, 1.3000, -1.4000, 'equipment', 25, '化学通风柜（Chemical Fume Hood）。用于实验过程中有害气体、挥发性化学物质的局部排风与安全防护。', 'chemical-fume-hood', JSON_OBJECT('x', -2.2, 'y', 1.3, 'z', -1.4), NOW(), NOW(), 1, 1, 0),
(10, 2, '化学通风柜02', -0.8000, 1.3000, -1.4000, 'equipment', 26, '化学通风柜（Chemical Fume Hood）。用于实验过程中有害气体、挥发性化学物质的局部排风与安全防护。', 'chemical-fume-hood', JSON_OBJECT('x', -0.8, 'y', 1.3, 'z', -1.4), NOW(), NOW(), 1, 1, 0),
(11, 2, '万向排风罩01', 0.2000, 1.6000, -0.7000, 'equipment', 27, '用于在实验台局部捕集实验过程中产生的烟雾、蒸汽和轻微粉尘；可调整罩口朝向以提高捕集效果。', 'exhaust-arm', JSON_OBJECT('x', 0.2, 'y', 1.6, 'z', -0.7), NOW(), NOW(), 1, 1, 0),
(12, 2, '万向排风罩02', 0.9000, 1.6000, -0.7000, 'equipment', 28, '用于在实验台局部捕集实验过程中产生的烟雾、蒸汽和轻微粉尘；可调整罩口朝向以提高捕集效果。', 'exhaust-arm', JSON_OBJECT('x', 0.9, 'y', 1.6, 'z', -0.7), NOW(), NOW(), 1, 1, 0),
(13, 2, '万向排风罩03', 1.6000, 1.6000, -0.7000, 'equipment', 29, '用于在实验台局部捕集实验过程中产生的烟雾、蒸汽和轻微粉尘；可调整罩口朝向以提高捕集效果。', 'exhaust-arm', JSON_OBJECT('x', 1.6, 'y', 1.6, 'z', -0.7), NOW(), NOW(), 1, 1, 0),
(14, 2, '万象排风罩04', 2.3000, 1.6000, -0.7000, 'equipment', 30, '用于在实验台局部捕集实验过程中产生的烟雾、蒸汽和轻微粉尘；可调整罩口朝向以提高捕集效果。', 'exhaust-arm', JSON_OBJECT('x', 2.3, 'y', 1.6, 'z', -0.7), NOW(), NOW(), 1, 1, 0),
(15, 2, '中央岛式实验台', 0.8000, 0.8500, 0.4500, 'equipment', 31, '供样品制备、常规化学操作和仪器放置使用的中央工作区域，配有耐腐蚀台面和下方储物柜。', 'laboratory-bench', JSON_OBJECT('x', 0.8, 'y', 0.85, 'z', 0.45), NOW(), NOW(), 1, 1, 0),
(16, 2, '实验室排风扇', -3.0000, 2.2000, -1.9000, 'equipment', 32, '为实验室排风系统提供动力，持续将通风柜和局部排风罩捕集的空气排出实验区域。', 'exhaust-fan', JSON_OBJECT('x', -3.0, 'y', 2.2, 'z', -1.9), NOW(), NOW(), 1, 1, 0),
(17, 2, '实验室排风主管道', 0.2000, 2.3500, -1.6500, 'equipment', 33, '连接通风柜、万向排风罩和排风设备的主管网络，用于汇集并输送实验过程中产生的废气。', 'exhaust-duct', JSON_OBJECT('x', 0.2, 'y', 2.35, 'z', -1.65), NOW(), NOW(), 1, 1, 0)
ON DUPLICATE KEY UPDATE
  scene_id = VALUES(scene_id),
  name = VALUES(name),
  x = VALUES(x),
  y = VALUES(y),
  z = VALUES(z),
  target_type = VALUES(target_type),
  target_id = VALUES(target_id),
  description = VALUES(description),
  model_type = VALUES(model_type),
  position_json = VALUES(position_json),
  updated_at = NOW(),
  updated_by = VALUES(updated_by),
  deleted = 0;

-- Preserve confirmed Three.js Object names when this seed migration is rerun.
UPDATE panorama_hotspot
SET object_name = 'Object_130', updated_at = NOW()
WHERE id = 9 AND scene_id = 2 AND target_id = 25 AND deleted = 0;

UPDATE panorama_hotspot
SET object_name = 'Object_156', updated_at = NOW()
WHERE id = 10 AND scene_id = 2 AND target_id = 26 AND deleted = 0;

UPDATE panorama_hotspot
SET object_name = 'Object_639', updated_at = NOW()
WHERE id = 11 AND scene_id = 2 AND target_id = 27 AND deleted = 0;

UPDATE panorama_hotspot
SET object_name = 'Object_597', updated_at = NOW()
WHERE id = 12 AND scene_id = 2 AND target_id = 28 AND deleted = 0;

UPDATE panorama_hotspot
SET object_name = 'Object_555', updated_at = NOW()
WHERE id = 13 AND scene_id = 2 AND target_id = 29 AND deleted = 0;

UPDATE panorama_hotspot
SET object_name = 'Object_429', updated_at = NOW()
WHERE id = 14 AND scene_id = 2 AND target_id = 30 AND deleted = 0;

UPDATE panorama_hotspot
SET object_name = 'Object_4', updated_at = NOW()
WHERE id = 16 AND scene_id = 2 AND target_id = 32 AND deleted = 0;

UPDATE panorama_hotspot
SET object_name = 'Object_106', updated_at = NOW()
WHERE id = 17 AND scene_id = 2 AND target_id = 33 AND deleted = 0;
