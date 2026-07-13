ALTER TABLE inspection_report
  ADD COLUMN attachment_url VARCHAR(500) NULL COMMENT '附件路径' AFTER conclusion;
