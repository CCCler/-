-- 为消息通知补充业务跳转与时间窗口字段；幂等执行，不修改 schema/init.sql。

SET NAMES utf8mb4;

SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='message_notice' AND COLUMN_NAME='related_biz_type'),
  'SELECT 1',
  'ALTER TABLE message_notice ADD COLUMN related_biz_type VARCHAR(64) NULL COMMENT ''关联业务类型'' AFTER notice_type'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='message_notice' AND COLUMN_NAME='related_biz_id'),
  'SELECT 1',
  'ALTER TABLE message_notice ADD COLUMN related_biz_id BIGINT NULL COMMENT ''关联业务ID'' AFTER related_biz_type'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='message_notice' AND COLUMN_NAME='action_url'),
  'SELECT 1',
  'ALTER TABLE message_notice ADD COLUMN action_url VARCHAR(255) NULL COMMENT ''跳转地址'' AFTER related_biz_id'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='message_notice' AND COLUMN_NAME='start_time'),
  'SELECT 1',
  'ALTER TABLE message_notice ADD COLUMN start_time DATETIME NULL COMMENT ''生效开始时间'' AFTER action_url'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='message_notice' AND COLUMN_NAME='end_time'),
  'SELECT 1',
  'ALTER TABLE message_notice ADD COLUMN end_time DATETIME NULL COMMENT ''生效结束时间'' AFTER start_time'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='message_notice' AND COLUMN_NAME='status'),
  'SELECT 1',
  'ALTER TABLE message_notice ADD COLUMN status VARCHAR(32) NOT NULL DEFAULT ''active'' COMMENT ''通知状态'' AFTER end_time'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='message_notice' AND INDEX_NAME='idx_notice_biz'),
  'SELECT 1',
  'CREATE INDEX idx_notice_biz ON message_notice(notice_type,related_biz_type,related_biz_id,status)'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
