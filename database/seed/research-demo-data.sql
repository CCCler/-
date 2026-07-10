-- Research activity demo data.
-- Run after demo-data.sql, extra-demo-data.sql, and the research migration when upgrading an existing database.

USE lab_management;

SET NAMES utf8mb4;

INSERT IGNORE INTO research_project
(id, project_no, name, leader_id, start_date, end_date, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(2, 'RP-2026-002', 'AI equipment operation prediction model', 7, '2026-05-01', '2027-04-30', 'active', NOW(), NOW(), 7, 7, 0),
(3, 'RP-2026-003', 'Smart lab safety data analysis', 6, '2026-06-01', '2026-12-31', 'active', NOW(), NOW(), 6, 6, 0);

INSERT IGNORE INTO research_activity
(id, activity_no, project_id, title, start_time, end_time, status, approve_user_id, approve_time, approve_comment, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(2, 'RA-2026-002', 1, 'Environment sensing phase review', '2026-07-12 14:00:00', '2026-07-12 16:00:00', 'pending', NULL, NULL, NULL, NOW(), NOW(), 7, 7, 0),
(3, 'RA-2026-003', 1, 'Sensor data replay meeting', '2026-07-15 09:30:00', '2026-07-15 11:00:00', 'approved', 6, NOW(), 'Approved for demo', NOW(), NOW(), 7, 6, 0),
(4, 'RA-2026-004', 2, 'Model training output archive', '2026-07-18 16:00:00', '2026-07-18 17:30:00', 'archived', 6, NOW(), 'Archived after review', NOW(), NOW(), 7, 6, 0);

INSERT IGNORE INTO activity_resource
(id, activity_id, resource_name, resource_type, occupied_at, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(1, 2, 'LAB-A302', 'room', '2026-07-12 14:00:00', NOW(), NOW(), 7, 7, 0),
(2, 2, 'AI training workstation', 'equipment', '2026-07-12 14:00:00', NOW(), NOW(), 7, 7, 0),
(3, 3, 'LAB-B401', 'room', '2026-07-15 09:30:00', NOW(), NOW(), 7, 7, 0),
(4, 4, 'GPU server', 'equipment', '2026-07-18 16:00:00', NOW(), NOW(), 7, 7, 0);

INSERT IGNORE INTO research_output
(id, output_no, project_id, title, output_type, file_id, status, archived_at, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(1, 'RO-2026-001', 1, 'Environment sensing phase report', 'report', NULL, 'archived', NOW(), NOW(), NOW(), 7, 7, 0),
(2, 'RO-2026-002', 2, 'Device fault prediction dataset', 'dataset', NULL, 'draft', NOW(), NOW(), NOW(), 7, 7, 0);
