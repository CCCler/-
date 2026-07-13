-- Teaching management Phase 7.5: converge teaching reservations with authoritative room occupancy.
-- Incremental and idempotent. No existing reservation or process data is updated.

SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='experiment_reservation' AND COLUMN_NAME='class_id'),
  'SELECT 1',
  'ALTER TABLE experiment_reservation ADD COLUMN class_id BIGINT NULL COMMENT ''教学班级ID；历史空值按任务课程全部有效班级兼容'' AFTER teacher_id'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='experiment_reservation' AND COLUMN_NAME='room_reservation_id'),
  'SELECT 1',
  'ALTER TABLE experiment_reservation ADD COLUMN room_reservation_id BIGINT NULL COMMENT ''权威场地预约ID；历史记录允许为空'' AFTER room_id'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='experiment_reservation' AND INDEX_NAME='idx_experiment_reservation_class_time'),
  'SELECT 1',
  'CREATE INDEX idx_experiment_reservation_class_time ON experiment_reservation(class_id,start_time,end_time,status,deleted)'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='experiment_reservation' AND INDEX_NAME='idx_experiment_reservation_room_link'),
  'SELECT 1',
  'CREATE INDEX idx_experiment_reservation_room_link ON experiment_reservation(room_reservation_id,deleted)'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
