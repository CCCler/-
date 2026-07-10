-- Research meeting minutes extension patch.
-- Run after 2026-07-09-research-activity-module.sql.

USE lab_management;

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS research_minutes (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'research minutes ID',
  activity_id BIGINT NOT NULL COMMENT 'research activity ID',
  title VARCHAR(128) NOT NULL COMMENT 'minutes title',
  content TEXT NOT NULL COMMENT 'minutes content',
  file_id BIGINT NULL COMMENT 'attachment file ID',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'created time',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'updated time',
  created_by BIGINT NULL COMMENT 'created by',
  updated_by BIGINT NULL COMMENT 'updated by',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT 'deleted',
  CONSTRAINT uk_research_minutes_activity UNIQUE (activity_id),
  INDEX idx_research_minutes_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='research meeting minutes table';
