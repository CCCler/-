-- Teaching management Phase 8A: QR-origin metadata for process equipment usage.
-- Incremental and idempotent. Existing equipment usage rows remain unchanged.

SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='experiment_process_equipment' AND COLUMN_NAME='usage_source'),
  'SELECT 1',
  'ALTER TABLE experiment_process_equipment ADD COLUMN usage_source VARCHAR(32) NULL COMMENT ''使用登记来源：manual/qr'' AFTER status'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='experiment_process_equipment' AND INDEX_NAME='idx_process_equipment_idempotent'),
  'SELECT 1',
  'CREATE INDEX idx_process_equipment_idempotent ON experiment_process_equipment(process_id,user_id,equipment_id,status,deleted)'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
