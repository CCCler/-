-- Research meeting minutes demo data.
-- Run after the research activity and research minutes migration scripts.

USE lab_management;

SET NAMES utf8mb4;

INSERT IGNORE INTO research_minutes
(id, activity_id, title, content, file_id, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(1, 3, 'Sensor data replay conclusions', 'Reviewed the abnormal sensor data and confirmed the next validation schedule.', NULL, NOW(), NOW(), 6, 6, 0),
(2, 4, 'Model training archive summary', 'Archived the model training outputs and recorded the dataset delivery notes.', NULL, NOW(), NOW(), 6, 6, 0);
