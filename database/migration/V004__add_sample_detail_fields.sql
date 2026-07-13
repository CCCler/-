ALTER TABLE sample
  ADD COLUMN danger_level        VARCHAR(32)  NULL COMMENT '危险等级' AFTER inspection_item,
  ADD COLUMN storage_condition   VARCHAR(500) NULL COMMENT '保存条件' AFTER danger_level,
  ADD COLUMN experiment          VARCHAR(255) NULL COMMENT '所属实验' AFTER storage_condition,
  ADD COLUMN experiment_personnel VARCHAR(128) NULL COMMENT '实验人员' AFTER experiment,
  ADD COLUMN lab_room            VARCHAR(32)  NULL COMMENT '实验室' AFTER experiment_personnel,
  ADD COLUMN experiment_date     VARCHAR(32)  NULL COMMENT '实验日期' AFTER lab_room,
  ADD COLUMN image_url           VARCHAR(1000) NULL COMMENT '样品图片路径' AFTER experiment_date;
