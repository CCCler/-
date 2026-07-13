-- Remove the P2.2 AI-facing feature set. P2.1 deterministic analysis remains available.
DELETE rp FROM sys_role_permission rp
JOIN sys_permission p ON p.id = rp.permission_id
WHERE p.permission_code IN ('monitor:ai:view', 'monitor:ai:analysis', 'monitor:ai:prediction');

DELETE FROM sys_permission
WHERE permission_code IN ('monitor:ai:view', 'monitor:ai:analysis', 'monitor:ai:prediction');

DROP TABLE IF EXISTS ai_analysis_explanation;
DROP TABLE IF EXISTS energy_prediction_record;
DROP TABLE IF EXISTS device_failure_prediction;
DROP TABLE IF EXISTS ai_anomaly_result;
DROP TABLE IF EXISTS monitor_feature_record;
