SET @object_name_exists = (
  SELECT COUNT(1)
  FROM INFORMATION_SCHEMA.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'panorama_hotspot'
    AND COLUMN_NAME = 'object_name'
);

SET @object_name_sql = IF(
  @object_name_exists = 0,
  'ALTER TABLE panorama_hotspot ADD COLUMN object_name VARCHAR(255) NULL COMMENT ''GLB模型中的Three.js Object名称'' AFTER model_type',
  'SELECT 1'
);

PREPARE object_name_stmt FROM @object_name_sql;
EXECUTE object_name_stmt;
DEALLOCATE PREPARE object_name_stmt;
