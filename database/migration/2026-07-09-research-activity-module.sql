-- Research activity extension module schema patch.
-- Run once for databases created before this module was implemented.

USE lab_management;

SET NAMES utf8mb4;

ALTER TABLE research_activity
  ADD COLUMN activity_no VARCHAR(64) NULL COMMENT 'research activity no' AFTER id,
  ADD COLUMN approve_user_id BIGINT NULL COMMENT 'approve user' AFTER status,
  ADD COLUMN approve_time DATETIME NULL COMMENT 'approve time' AFTER approve_user_id,
  ADD COLUMN approve_comment VARCHAR(500) NULL COMMENT 'approve comment' AFTER approve_time;

UPDATE research_activity
SET activity_no = CONCAT('RA-MIG-', LPAD(id, 6, '0'))
WHERE activity_no IS NULL OR activity_no = '';

ALTER TABLE research_activity
  MODIFY activity_no VARCHAR(64) NOT NULL COMMENT 'research activity no',
  ADD UNIQUE KEY uk_research_activity_no (activity_no);

CREATE TABLE IF NOT EXISTS activity_resource (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'activity resource ID',
  activity_id BIGINT NOT NULL COMMENT 'research activity ID',
  resource_name VARCHAR(128) NOT NULL COMMENT 'resource name',
  resource_type VARCHAR(32) NOT NULL DEFAULT 'other' COMMENT 'resource type',
  occupied_at DATETIME NULL COMMENT 'occupied time',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'created time',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'updated time',
  created_by BIGINT NULL COMMENT 'created by',
  updated_by BIGINT NULL COMMENT 'updated by',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT 'deleted',
  INDEX idx_activity_resource_activity (activity_id),
  INDEX idx_activity_resource_type (resource_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='activity resource table';

CREATE TABLE IF NOT EXISTS research_output (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'research output ID',
  output_no VARCHAR(64) NOT NULL COMMENT 'output no',
  project_id BIGINT NOT NULL COMMENT 'project ID',
  title VARCHAR(128) NOT NULL COMMENT 'output title',
  output_type VARCHAR(64) NOT NULL DEFAULT 'report' COMMENT 'output type',
  file_id BIGINT NULL COMMENT 'file ID',
  status VARCHAR(32) NOT NULL DEFAULT 'archived' COMMENT 'status',
  archived_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'archived time',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'created time',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'updated time',
  created_by BIGINT NULL COMMENT 'created by',
  updated_by BIGINT NULL COMMENT 'updated by',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT 'deleted',
  CONSTRAINT uk_research_output_no UNIQUE (output_no),
  INDEX idx_research_output_project (project_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='research output table';
