-- 智慧实验室运行及管理平台演示数据
-- Run after database/schema/init.sql

USE lab_management;

SET NAMES utf8mb4;

INSERT INTO sys_user
(id, username, password, real_name, phone, email, dept, user_type, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(1, 'admin', '$2a$10$YJtHrFDZQR5hJTsHA.wUIOaCyrTRZPgwpLaKDbb/dKtFxmtBtd6zW', '系统管理员', '13800000001', 'admin@example.com', '计算机学院', 'admin', 'enabled', NOW(), NOW(), NULL, NULL, 0),
(2, 'lab_manager', '$2a$10$YJtHrFDZQR5hJTsHA.wUIOaCyrTRZPgwpLaKDbb/dKtFxmtBtd6zW', '实验室管理员', '13800000002', 'lab@example.com', '实验中心', 'manager', 'enabled', NOW(), NOW(), 1, 1, 0),
(3, 'teacher01', '$2a$10$YJtHrFDZQR5hJTsHA.wUIOaCyrTRZPgwpLaKDbb/dKtFxmtBtd6zW', '任课教师', '13800000003', 'teacher@example.com', '软件工程系', 'teacher', 'enabled', NOW(), NOW(), 1, 1, 0),
(4, 'student01', '$2a$10$YJtHrFDZQR5hJTsHA.wUIOaCyrTRZPgwpLaKDbb/dKtFxmtBtd6zW', '学生张三', '13800000004', 'student@example.com', '软件工程2401', 'student', 'enabled', NOW(), NOW(), 1, 1, 0),
(5, 'safety01', '$2a$10$YJtHrFDZQR5hJTsHA.wUIOaCyrTRZPgwpLaKDbb/dKtFxmtBtd6zW', '安全员', '13800000005', 'safety@example.com', '实验中心', 'safety', 'enabled', NOW(), NOW(), 1, 1, 0),
(6, 'leader01', '$2a$10$YJtHrFDZQR5hJTsHA.wUIOaCyrTRZPgwpLaKDbb/dKtFxmtBtd6zW', '学院领导', '13800000006', 'leader@example.com', '计算机学院', 'leader', 'enabled', NOW(), NOW(), 1, 1, 0),
(7, 'researcher01', '$2a$10$YJtHrFDZQR5hJTsHA.wUIOaCyrTRZPgwpLaKDbb/dKtFxmtBtd6zW', '科研人员', '13800000007', 'researcher@example.com', '人工智能研究所', 'researcher', 'enabled', NOW(), NOW(), 1, 1, 0);

INSERT INTO sys_role
(id, role_code, role_name, description, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(1, 'ROLE_ADMIN', '系统管理员', '系统配置和用户权限管理', 'enabled', NOW(), NOW(), 1, 1, 0),
(2, 'ROLE_LAB_MANAGER', '实验室管理员', '实验室资源和审批管理', 'enabled', NOW(), NOW(), 1, 1, 0),
(3, 'ROLE_TEACHER', '任课教师', '教学任务和实验管理', 'enabled', NOW(), NOW(), 1, 1, 0),
(4, 'ROLE_STUDENT', '学生', '实验预约和任务提交', 'enabled', NOW(), NOW(), 1, 1, 0),
(5, 'ROLE_SAFETY', '安全员', '安全事件和整改闭环管理', 'enabled', NOW(), NOW(), 1, 1, 0),
(6, 'ROLE_LEADER', '学院领导', '效能看板和报表查看', 'enabled', NOW(), NOW(), 1, 1, 0),
(7, 'ROLE_RESEARCHER', '科研人员', '科研活动和样品送检', 'enabled', NOW(), NOW(), 1, 1, 0);

INSERT INTO sys_user_role (user_id, role_id, created_at)
VALUES
(1, 1, NOW()),
(2, 2, NOW()),
(3, 3, NOW()),
(4, 4, NOW()),
(5, 5, NOW()),
(6, 6, NOW()),
(7, 7, NOW());

INSERT INTO sys_permission
(id, permission_code, permission_name, resource, action, permission_type, parent_id, sort_order, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(1, 'dashboard:view', '工作台查看', '/dashboard', 'view', 'menu', NULL, 10, 'enabled', NOW(), NOW(), 1, 1, 0),
(2, 'equipment:view', '设备查看', '/equipment', 'view', 'menu', NULL, 20, 'enabled', NOW(), NOW(), 1, 1, 0),
(3, 'equipment:approve', '设备借用审批', '/equipment/borrow/approve', 'approve', 'button', 2, 21, 'enabled', NOW(), NOW(), 1, 1, 0),
(4, 'room:view', '场地预约查看', '/room', 'view', 'menu', NULL, 30, 'enabled', NOW(), NOW(), 1, 1, 0),
(5, 'room:approve', '场地预约审批', '/room/reservation/approve', 'approve', 'button', 4, 31, 'enabled', NOW(), NOW(), 1, 1, 0),
(6, 'iot:view', '环境监测查看', '/iot', 'view', 'menu', NULL, 40, 'enabled', NOW(), NOW(), 1, 1, 0),
(7, 'safety:view', '安全管理查看', '/safety', 'view', 'menu', NULL, 50, 'enabled', NOW(), NOW(), 1, 1, 0),
(8, 'teaching:view', '教学管理查看', '/teaching', 'view', 'menu', NULL, 60, 'enabled', NOW(), NOW(), 1, 1, 0),
(9, 'material:view', '耗材药剂查看', '/material', 'view', 'menu', NULL, 70, 'enabled', NOW(), NOW(), 1, 1, 0),
(10, 'efficiency:view', '效能看板查看', '/efficiency', 'view', 'menu', NULL, 80, 'enabled', NOW(), NOW(), 1, 1, 0),
(11, 'system:view', '系统管理查看', '/system', 'view', 'menu', NULL, 90, 'enabled', NOW(), NOW(), 1, 1, 0);

INSERT INTO sys_role_permission (role_id, permission_id, created_at)
VALUES
(1, 1, NOW()), (1, 2, NOW()), (1, 3, NOW()), (1, 4, NOW()), (1, 5, NOW()), (1, 6, NOW()), (1, 7, NOW()), (1, 8, NOW()), (1, 9, NOW()), (1, 10, NOW()), (1, 11, NOW()),
(2, 1, NOW()), (2, 2, NOW()), (2, 3, NOW()), (2, 4, NOW()), (2, 5, NOW()), (2, 6, NOW()), (2, 7, NOW()), (2, 9, NOW()), (2, 10, NOW()),
(3, 1, NOW()), (3, 2, NOW()), (3, 4, NOW()), (3, 8, NOW()), (3, 9, NOW()),
(4, 1, NOW()), (4, 2, NOW()), (4, 4, NOW()), (4, 8, NOW()), (4, 9, NOW()),
(5, 1, NOW()), (5, 6, NOW()), (5, 7, NOW()),
(6, 1, NOW()), (6, 6, NOW()), (6, 7, NOW()), (6, 10, NOW()),
(7, 1, NOW()), (7, 2, NOW()), (7, 4, NOW());

INSERT INTO lab_room
(id, room_code, name, location, capacity, risk_level, manager_id, open_status, remark, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(1, 'LAB-A301', '软件工程实验室A301', '信息楼3层A301', 48, 'normal', 2, 'open', '常规教学实验室', NOW(), NOW(), 1, 1, 0),
(2, 'LAB-B402', '物联网安全实验室B402', '信息楼4层B402', 30, 'dangerous', 2, 'open', '涉及传感器和用电安全实验', NOW(), NOW(), 1, 1, 0),
(3, 'LAB-C201', '科研创新实验室C201', '实验楼2层C201', 24, 'normal', 2, 'open', '科研活动和样品处理', NOW(), NOW(), 1, 1, 0);

INSERT INTO lab_station
(room_id, station_code, status, remark, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(1, 'A301-01', 'available', '靠窗工位', NOW(), NOW(), 2, 2, 0),
(1, 'A301-02', 'available', '普通工位', NOW(), NOW(), 2, 2, 0),
(2, 'B402-01', 'available', '传感器实验工位', NOW(), NOW(), 2, 2, 0);

INSERT INTO room_schedule
(room_id, weekday, start_time, end_time, enabled, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(1, 1, '08:00:00', '18:00:00', 1, NOW(), NOW(), 2, 2, 0),
(1, 2, '08:00:00', '18:00:00', 1, NOW(), NOW(), 2, 2, 0),
(2, 1, '09:00:00', '17:00:00', 1, NOW(), NOW(), 2, 2, 0),
(3, 3, '08:00:00', '21:00:00', 1, NOW(), NOW(), 2, 2, 0);

INSERT INTO lab_equipment
(id, room_id, asset_no, name, equipment_type, model, status, purchase_date, price, high_value, manager_id, qrcode_url, image_file_id, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(1, 1, 'EQ-2026-0001', '高性能工作站', 'computer', 'ThinkStation P3', 'available', '2025-09-01', 18000.00, 1, 2, '/qrcode/EQ-2026-0001.png', NULL, NOW(), NOW(), 2, 2, 0),
(2, 2, 'EQ-2026-0002', '温湿度采集套件', 'iot', 'DHT22-Kit', 'available', '2025-10-12', 1200.00, 0, 2, '/qrcode/EQ-2026-0002.png', NULL, NOW(), NOW(), 2, 2, 0),
(3, 3, 'EQ-2026-0003', '样品检测仪', 'inspection', 'LAB-INS-100', 'maintenance', '2024-06-20', 56000.00, 1, 2, '/qrcode/EQ-2026-0003.png', NULL, NOW(), NOW(), 2, 2, 0);

INSERT INTO equipment_borrow
(id, borrow_no, equipment_id, applicant_id, start_time, end_time, purpose, status, approve_user_id, approve_time, approve_comment, return_time, return_check, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(1, 'BR-20260706-001', 1, 3, '2026-07-07 09:00:00', '2026-07-07 12:00:00', '实验课程演示', 'approved', 2, NOW(), '同意借用', NULL, NULL, NOW(), NOW(), 3, 2, 0),
(2, 'BR-20260706-002', 2, 4, '2026-07-08 14:00:00', '2026-07-08 16:00:00', '物联网数据采集实验', 'pending', NULL, NULL, NULL, NULL, NULL, NOW(), NOW(), 4, 4, 0);

INSERT INTO maintenance_order
(order_no, equipment_id, fault_desc, priority, status, handler_id, closed_at, result, created_at, updated_at, created_by, updated_by, deleted)
VALUES
('MO-20260706-001', 3, '检测仪开机自检失败', 'high', 'processing', 2, NULL, NULL, NOW(), NOW(), 2, 2, 0);

INSERT INTO room_reservation
(id, reservation_no, room_id, applicant_id, purpose, start_time, end_time, participant_count, status, approve_user_id, approve_time, reject_reason, cancel_reason, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(1, 'RR-20260706-001', 1, 3, '软件工程案例分析实验课', '2026-07-07 09:00:00', '2026-07-07 11:00:00', 45, 'approved', 2, NOW(), NULL, NULL, NOW(), NOW(), 3, 2, 0),
(2, 'RR-20260706-002', 2, 4, '物联网环境数据采集练习', '2026-07-08 14:00:00', '2026-07-08 16:00:00', 6, 'pending', NULL, NULL, NULL, NULL, NOW(), NOW(), 4, 4, 0);

INSERT INTO iot_device
(id, room_id, device_code, device_secret, sensor_type, status, last_seen_at, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(1, 2, 'IOT-B402-TEMP-01', 'demo-secret-001', 'temperature', 'online', NOW(), NOW(), NOW(), 2, 2, 0),
(2, 2, 'IOT-B402-SMOKE-01', 'demo-secret-002', 'smoke', 'online', NOW(), NOW(), NOW(), 2, 2, 0),
(3, 1, 'IOT-A301-PM25-01', 'demo-secret-003', 'pm25', 'online', NOW(), NOW(), NOW(), 2, 2, 0);

INSERT INTO sensor_reading
(device_id, room_id, metric, value, unit, collected_at, alarm_flag)
VALUES
(1, 2, 'temperature', 26.500, 'C', '2026-07-06 09:00:00', 0),
(1, 2, 'temperature', 34.800, 'C', '2026-07-06 10:00:00', 1),
(2, 2, 'smoke', 0.120, 'ppm', '2026-07-06 10:00:00', 0),
(3, 1, 'pm25', 38.000, 'ug/m3', '2026-07-06 10:00:00', 0);

INSERT INTO threshold_rule
(room_id, metric, min_value, max_value, level, continuous_count, enabled, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(2, 'temperature', NULL, 32.000, 'warning', 1, 1, NOW(), NOW(), 5, 5, 0),
(2, 'smoke', NULL, 0.500, 'critical', 1, 1, NOW(), NOW(), 5, 5, 0),
(1, 'pm25', NULL, 75.000, 'warning', 2, 1, NOW(), NOW(), 5, 5, 0);

INSERT INTO safety_event
(id, event_no, room_id, event_type, level, source, description, status, reported_by, reported_at, closed_at, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(1, 'SE-20260706-001', 2, 'environment', 'important', 'iot', 'B402 温度超过阈值', 'assigned', NULL, '2026-07-06 10:00:00', NULL, NOW(), NOW(), 5, 5, 0),
(2, 'SE-20260706-002', 1, 'hidden_danger', 'normal', 'manual', 'A301 插排线缆摆放不规范', 'pending', 4, '2026-07-06 11:00:00', NULL, NOW(), NOW(), 4, 4, 0);

INSERT INTO rectification_task
(task_no, event_id, owner_id, deadline, result, evidence_file_id, status, review_user_id, review_comment, created_at, updated_at, created_by, updated_by, deleted)
VALUES
('RT-20260706-001', 1, 2, '2026-07-07 18:00:00', NULL, NULL, 'pending', NULL, NULL, NOW(), NOW(), 5, 5, 0);

INSERT INTO course
(id, course_code, name, teacher_id, semester, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(1, 'SE-CASE-2026', '软件工程案例分析与实践', 3, '2026夏季实训', 'active', NOW(), NOW(), 3, 3, 0);

INSERT INTO experiment_task
(id, task_no, course_id, title, room_id, content, deadline, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(1, 'ET-20260706-001', 1, '智慧实验室需求与设计评审', 1, '提交需求分析和概要设计材料。', '2026-07-09 18:00:00', 'published', NOW(), NOW(), 3, 3, 0);

INSERT INTO experiment_submission
(task_id, student_id, content, file_id, score, status, submitted_at, review_comment, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(1, 4, '已完成第三个项目需求分析初稿。', NULL, 88.00, 'reviewed', '2026-07-06 16:30:00', '内容完整，后续补充数据库和测试设计。', NOW(), NOW(), 4, 3, 0);

INSERT INTO material_item
(id, material_code, name, category, danger_level, unit, warning_stock, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(1, 'MAT-0001', '一次性手套', 'consumable', 'normal', '盒', 10.00, 'enabled', NOW(), NOW(), 2, 2, 0),
(2, 'MAT-0002', '无水乙醇', 'chemical', 'dangerous', '瓶', 5.00, 'enabled', NOW(), NOW(), 2, 2, 0),
(3, 'MAT-0003', '传感器连接线', 'consumable', 'normal', '根', 20.00, 'enabled', NOW(), NOW(), 2, 2, 0);

INSERT INTO material_batch
(id, material_id, batch_no, quantity, expire_date, storage_location, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(1, 1, 'BATCH-GLOVE-001', 30.00, '2027-12-31', 'A301储物柜', 'normal', NOW(), NOW(), 2, 2, 0),
(2, 2, 'BATCH-ETHANOL-001', 4.00, '2027-03-31', '危化品柜B402', 'normal', NOW(), NOW(), 2, 2, 0),
(3, 3, 'BATCH-WIRE-001', 80.00, NULL, 'B402工具柜', 'normal', NOW(), NOW(), 2, 2, 0);

INSERT INTO material_apply
(id, apply_no, material_id, applicant_id, quantity, purpose, status, approve_user_id, approve_time, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(1, 'MA-20260706-001', 1, 3, 2.00, '实验课程耗材准备', 'approved', 2, NOW(), NOW(), NOW(), 3, 2, 0),
(2, 'MA-20260706-002', 2, 4, 1.00, '样品清洗实验', 'pending', NULL, NULL, NOW(), NOW(), 4, 4, 0);

INSERT INTO stock_flow
(material_id, batch_id, flow_type, quantity, related_id, remark, created_at, created_by)
VALUES
(1, 1, 'out', 2.00, 1, '实验课程领用', NOW(), 2),
(2, 2, 'in', 4.00, NULL, '期初库存', NOW(), 2),
(3, 3, 'in', 80.00, NULL, '期初库存', NOW(), 2);

INSERT INTO efficiency_metric
(id, metric_code, name, formula, period, enabled, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(1, 'equipment_utilization', '设备利用率', '借用时长 / 可用时长', 'day', 1, NOW(), NOW(), 1, 1, 0),
(2, 'room_utilization', '场地利用率', '预约时长 / 开放时长', 'day', 1, NOW(), NOW(), 1, 1, 0),
(3, 'safety_close_rate', '安全事件闭环率', '已关闭事件 / 全部事件', 'day', 1, NOW(), NOW(), 1, 1, 0),
(4, 'low_stock_count', '低库存物品数', '库存低于预警值的物品数量', 'day', 1, NOW(), NOW(), 1, 1, 0);

INSERT INTO metric_snapshot
(metric_id, target_type, target_id, metric_value, snapshot_date, created_at)
VALUES
(1, 'overall', 0, 0.6500, '2026-07-06', NOW()),
(2, 'overall', 0, 0.7200, '2026-07-06', NOW()),
(3, 'overall', 0, 0.5000, '2026-07-06', NOW()),
(4, 'overall', 0, 1.0000, '2026-07-06', NOW());

INSERT INTO data_dictionary
(dict_type, dict_code, dict_label, sort_order, enabled)
VALUES
('equipment_status', 'available', '可用', 1, 1),
('equipment_status', 'borrowed', '借用中', 2, 1),
('equipment_status', 'maintenance', '维保中', 3, 1),
('equipment_status', 'scrapped', '已报废', 4, 1),
('reservation_status', 'pending', '待审批', 1, 1),
('reservation_status', 'approved', '已通过', 2, 1),
('reservation_status', 'rejected', '已驳回', 3, 1),
('safety_level', 'normal', '一般', 1, 1),
('safety_level', 'important', '重要', 2, 1),
('safety_level', 'major', '重大', 3, 1);

INSERT INTO message_notice
(receiver_id, title, content, notice_type, read_flag, created_at)
VALUES
(2, '设备借用待审批', '学生提交了温湿度采集套件借用申请。', 'borrow_approve', 0, NOW()),
(5, '安全事件待处理', 'B402 温度超过阈值，请及时处理。', 'safety_event', 0, NOW()),
(6, '运行看板日报', '今日设备利用率 65%，场地利用率 72%。', 'dashboard', 0, NOW());

INSERT INTO operation_log
(module, biz_id, action, operator_id, detail, created_at)
VALUES
('equipment_borrow', 1, 'approve', 2, '审批通过设备借用申请 BR-20260706-001', NOW()),
('room_reservation', 1, 'approve', 2, '审批通过场地预约 RR-20260706-001', NOW()),
('safety_event', 1, 'assign', 5, '分派安全事件 SE-20260706-001 给实验室管理员', NOW());

INSERT INTO file_resource
(id, file_name, file_type, file_size, file_path, uploader_id, created_at)
VALUES
(1, 'sample-report-demo.pdf', 'pdf', 102400, '/uploads/reports/sample-report-demo.pdf', 7, NOW()),
(2, 'panorama-a301.jpg', 'jpg', 2048000, '/uploads/panorama/panorama-a301.jpg', 2, NOW());

INSERT INTO sample
(id, sample_no, owner_id, name, type, secrecy_level, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(1, 'SAMPLE-20260706-001', 7, '传感器外壳材料样品', 'material', 'normal', 'registered', NOW(), NOW(), 7, 7, 0);

INSERT INTO inspection_application
(id, sample_id, applicant_id, test_item, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(1, 1, 7, '耐高温性能检测', 'pending', NOW(), NOW(), 7, 7, 0);

INSERT INTO inspection_report
(application_id, report_no, file_id, version, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(1, 'REPORT-20260706-001', 1, 1, 'archived', NOW(), NOW(), 7, 7, 0);

INSERT INTO eln_notebook
(id, owner_id, title, template_id, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(1, 4, '物联网环境采集实验记录本', NULL, 'active', NOW(), NOW(), 4, 4, 0);

INSERT INTO eln_entry
(notebook_id, author_id, title, content, version, status, submitted_at, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(1, 4, '第一次采集实验记录', '完成温湿度和PM2.5数据采集。', 1, 'submitted', NOW(), NOW(), NOW(), 4, 4, 0);

INSERT INTO research_project
(id, project_no, name, leader_id, start_date, end_date, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(1, 'RP-2026-001', '智慧实验室环境感知研究', 7, '2026-07-01', '2026-12-31', 'active', NOW(), NOW(), 7, 7, 0);

INSERT INTO research_activity
(project_id, title, start_time, end_time, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(1, '环境传感器数据采样活动', '2026-07-08 09:00:00', '2026-07-08 11:00:00', 'pending', NOW(), NOW(), 7, 7, 0);

INSERT INTO panorama_scene
(id, room_id, title, resource_url, visibility, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(1, 1, 'A301 实验室全景', '/uploads/panorama/panorama-a301.jpg', 'public', 'enabled', NOW(), NOW(), 2, 2, 0);

INSERT INTO panorama_hotspot
(scene_id, name, x, y, target_type, target_id, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(1, '高性能工作站', 0.3200, 0.4500, 'equipment', 1, NOW(), NOW(), 2, 2, 0),
(1, '安全出口', 0.8200, 0.2100, 'safety', NULL, NOW(), NOW(), 2, 2, 0);

INSERT INTO api_client
(id, client_code, client_name, client_secret, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(1, 'iot-simulator', 'IoT模拟器', 'open-api-demo-secret', 'enabled', NOW(), NOW(), 1, 1, 0);

INSERT INTO api_log
(client_id, path, method, status_code, cost_ms, created_at)
VALUES
(1, '/api/open/iot/readings', 'POST', 200, 35, NOW()),
(NULL, '/api/auth/login', 'POST', 200, 86, NOW());

INSERT INTO server_node
(id, host_name, ip, role, status, last_check_at, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(1, 'lab-demo-app', '127.0.0.1', 'app', 'normal', NOW(), NOW(), NOW(), 1, 1, 0),
(2, 'lab-demo-db', '127.0.0.1', 'database', 'normal', NOW(), NOW(), NOW(), 1, 1, 0);

INSERT INTO backup_record
(backup_type, file_path, status, created_at, created_by)
VALUES
('mysql', '/backup/lab_management_20260706.sql', 'success', NOW(), 1);
