DELIMITER $$

DROP PROCEDURE IF EXISTS add_equipment_qrcode_columns $$
CREATE PROCEDURE add_equipment_qrcode_columns()
BEGIN
  IF NOT EXISTS (
    SELECT 1
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'lab_equipment'
      AND COLUMN_NAME = 'qr_token'
  ) THEN
    ALTER TABLE lab_equipment
      ADD COLUMN qr_token VARCHAR(64) NULL COMMENT '二维码唯一访问标识' AFTER manager_id;
  END IF;

  IF NOT EXISTS (
    SELECT 1
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'lab_equipment'
      AND COLUMN_NAME = 'qr_image'
  ) THEN
    ALTER TABLE lab_equipment
      ADD COLUMN qr_image VARCHAR(255) NULL COMMENT '二维码图片地址' AFTER qrcode_url;
  END IF;

  IF NOT EXISTS (
    SELECT 1
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'lab_equipment'
      AND INDEX_NAME = 'uk_equipment_qr_token'
  ) THEN
    CREATE UNIQUE INDEX uk_equipment_qr_token ON lab_equipment (qr_token);
  END IF;
END $$

CALL add_equipment_qrcode_columns() $$
DROP PROCEDURE IF EXISTS add_equipment_qrcode_columns $$

DELIMITER ;
