-- 智慧实验室运行及管理平台补充演示数据
-- 用于扩充设备、场地、耗材、药剂、预约和领用记录
-- 可重复执行：使用 INSERT IGNORE 避免唯一键冲突

USE lab_management;

SET NAMES utf8mb4;

INSERT IGNORE INTO lab_room
(id, room_code, name, location, capacity, risk_level, manager_id, open_status, remark, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(4, 'LAB-A302', '软件工程实验室A302', '信息楼3层A302', 50, 'normal', 2, 'open', '用于课程实验、项目实训和小组答辩', NOW(), NOW(), 1, 1, 0),
(5, 'LAB-A305', '算法与数据结构实验室A305', '信息楼3层A305', 42, 'normal', 2, 'open', '配备编程训练工作站和投影设备', NOW(), NOW(), 1, 1, 0),
(6, 'LAB-B401', '物联网综合实验室B401', '信息楼4层B401', 36, 'dangerous', 2, 'open', '涉及传感器、电路板和低压供电实验', NOW(), NOW(), 1, 1, 0),
(7, 'LAB-B403', '嵌入式开发实验室B403', '信息楼4层B403', 32, 'dangerous', 2, 'open', '用于单片机、开发板和边缘计算实验', NOW(), NOW(), 1, 1, 0),
(8, 'LAB-C202', '人工智能创新实验室C202', '实验楼2层C202', 28, 'normal', 2, 'open', '用于模型训练、数据标注和科研讨论', NOW(), NOW(), 1, 1, 0),
(9, 'LAB-D101', '危化品准备室D101', '实验楼1层D101', 12, 'dangerous', 5, 'limited', '用于危化品临时准备和领用登记', NOW(), NOW(), 1, 1, 0),
(10, 'LAB-E501', '开放创新工坊E501', '创新楼5层E501', 60, 'normal', 2, 'open', '支持开放实验、竞赛训练和设备共享', NOW(), NOW(), 1, 1, 0);

INSERT IGNORE INTO lab_station
(room_id, station_code, status, remark, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(4, 'A302-01', 'available', '教师演示工位', NOW(), NOW(), 2, 2, 0),
(4, 'A302-02', 'available', '学生实验工位', NOW(), NOW(), 2, 2, 0),
(4, 'A302-03', 'reserved', '项目答辩预留工位', NOW(), NOW(), 2, 2, 0),
(5, 'A305-01', 'available', '算法训练工位', NOW(), NOW(), 2, 2, 0),
(5, 'A305-02', 'available', '程序调试工位', NOW(), NOW(), 2, 2, 0),
(6, 'B401-01', 'available', '传感器实验工位', NOW(), NOW(), 2, 2, 0),
(6, 'B401-02', 'maintenance', '电源模块检修中', NOW(), NOW(), 2, 2, 0),
(7, 'B403-01', 'available', '嵌入式开发工位', NOW(), NOW(), 2, 2, 0),
(7, 'B403-02', 'available', '边缘网关调试工位', NOW(), NOW(), 2, 2, 0),
(8, 'C202-01', 'available', '模型训练工位', NOW(), NOW(), 2, 2, 0),
(8, 'C202-02', 'available', '数据标注工位', NOW(), NOW(), 2, 2, 0),
(9, 'D101-01', 'limited', '危化品领用台', NOW(), NOW(), 5, 5, 0),
(9, 'D101-02', 'limited', '试剂称量台', NOW(), NOW(), 5, 5, 0),
(10, 'E501-01', 'available', '开放工坊工位', NOW(), NOW(), 2, 2, 0),
(10, 'E501-02', 'available', '竞赛训练工位', NOW(), NOW(), 2, 2, 0),
(10, 'E501-03', 'available', '共享设备工位', NOW(), NOW(), 2, 2, 0);

INSERT IGNORE INTO room_schedule
(id, room_id, weekday, start_time, end_time, enabled, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(5, 4, 1, '08:00:00', '18:00:00', 1, NOW(), NOW(), 2, 2, 0),
(6, 4, 3, '08:00:00', '18:00:00', 1, NOW(), NOW(), 2, 2, 0),
(7, 5, 2, '08:00:00', '18:00:00', 1, NOW(), NOW(), 2, 2, 0),
(8, 5, 4, '08:00:00', '18:00:00', 1, NOW(), NOW(), 2, 2, 0),
(9, 6, 1, '09:00:00', '17:00:00', 1, NOW(), NOW(), 2, 2, 0),
(10, 6, 5, '09:00:00', '17:00:00', 1, NOW(), NOW(), 2, 2, 0),
(11, 7, 2, '09:00:00', '17:30:00', 1, NOW(), NOW(), 2, 2, 0),
(12, 8, 1, '08:30:00', '21:00:00', 1, NOW(), NOW(), 2, 2, 0),
(13, 8, 4, '08:30:00', '21:00:00', 1, NOW(), NOW(), 2, 2, 0),
(14, 9, 3, '10:00:00', '16:00:00', 1, NOW(), NOW(), 5, 5, 0),
(15, 10, 6, '09:00:00', '21:00:00', 1, NOW(), NOW(), 2, 2, 0);

INSERT IGNORE INTO lab_equipment
(id, room_id, asset_no, name, equipment_type, model, status, purchase_date, price, high_value, manager_id, qrcode_url, image_file_id, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(4, 4, 'EQ-2026-0004', '教师演示工作站', 'computer', 'Dell Precision 3660', 'available', '2025-08-15', 16500.00, 1, 2, '/qrcode/EQ-2026-0004.png', NULL, NOW(), NOW(), 2, 2, 0),
(5, 4, 'EQ-2026-0005', '学生高性能电脑01', 'computer', 'Lenovo ThinkCentre M90t', 'available', '2025-08-20', 8500.00, 0, 2, '/qrcode/EQ-2026-0005.png', NULL, NOW(), NOW(), 2, 2, 0),
(6, 5, 'EQ-2026-0006', '算法训练服务器', 'server', 'Inspur NF5280M6', 'available', '2024-11-03', 78000.00, 1, 2, '/qrcode/EQ-2026-0006.png', NULL, NOW(), NOW(), 2, 2, 0),
(7, 5, 'EQ-2026-0007', '投影互动一体机', 'display', 'MAXHUB V6', 'borrowed', '2025-03-14', 22000.00, 1, 2, '/qrcode/EQ-2026-0007.png', NULL, NOW(), NOW(), 2, 2, 0),
(8, 6, 'EQ-2026-0008', '温湿度采集套件02', 'iot', 'DHT22-Kit-Pro', 'available', '2025-10-12', 1500.00, 0, 2, '/qrcode/EQ-2026-0008.png', NULL, NOW(), NOW(), 2, 2, 0),
(9, 6, 'EQ-2026-0009', '烟雾传感器套件', 'iot', 'MQ-2-Lab', 'available', '2025-10-20', 980.00, 0, 2, '/qrcode/EQ-2026-0009.png', NULL, NOW(), NOW(), 2, 2, 0),
(10, 6, 'EQ-2026-0010', '多通道数据采集仪', 'iot', 'NI USB-6009', 'maintenance', '2024-05-16', 16800.00, 1, 2, '/qrcode/EQ-2026-0010.png', NULL, NOW(), NOW(), 2, 2, 0),
(11, 7, 'EQ-2026-0011', 'STM32开发板套装', 'embedded', 'STM32F407-DevKit', 'available', '2025-09-01', 2600.00, 0, 2, '/qrcode/EQ-2026-0011.png', NULL, NOW(), NOW(), 2, 2, 0),
(12, 7, 'EQ-2026-0012', '边缘计算网关', 'embedded', 'Jetson Orin Nano', 'available', '2025-12-05', 6200.00, 0, 2, '/qrcode/EQ-2026-0012.png', NULL, NOW(), NOW(), 2, 2, 0),
(13, 8, 'EQ-2026-0013', 'AI训练工作站', 'computer', 'RTX 4090 Workstation', 'available', '2025-04-22', 42000.00, 1, 2, '/qrcode/EQ-2026-0013.png', NULL, NOW(), NOW(), 2, 2, 0),
(14, 8, 'EQ-2026-0014', '数据标注显示终端', 'display', 'Dell U2723QE', 'available', '2025-06-18', 4200.00, 0, 2, '/qrcode/EQ-2026-0014.png', NULL, NOW(), NOW(), 2, 2, 0),
(15, 9, 'EQ-2026-0015', '电子天平', 'inspection', 'Sartorius BSA224S', 'available', '2024-09-10', 13800.00, 1, 5, '/qrcode/EQ-2026-0015.png', NULL, NOW(), NOW(), 5, 5, 0),
(16, 9, 'EQ-2026-0016', '防爆试剂柜', 'safety', 'LabSafe-90', 'available', '2024-03-11', 9500.00, 1, 5, '/qrcode/EQ-2026-0016.png', NULL, NOW(), NOW(), 5, 5, 0),
(17, 10, 'EQ-2026-0017', '3D打印机', 'maker', 'Bambu Lab X1C', 'available', '2025-07-05', 9800.00, 0, 2, '/qrcode/EQ-2026-0017.png', NULL, NOW(), NOW(), 2, 2, 0),
(18, 10, 'EQ-2026-0018', '激光切割机', 'maker', 'Thunder Laser Nova24', 'available', '2024-12-20', 36000.00, 1, 2, '/qrcode/EQ-2026-0018.png', NULL, NOW(), NOW(), 2, 2, 0),
(19, 10, 'EQ-2026-0019', '移动录播设备', 'media', 'Sony PXW-Z90', 'scrapped', '2020-06-01', 21000.00, 1, 2, '/qrcode/EQ-2026-0019.png', NULL, NOW(), NOW(), 2, 2, 0),
(20, 4, 'EQ-2026-0020', '网络交换机', 'network', 'H3C S5130S', 'available', '2025-01-18', 5300.00, 0, 2, '/qrcode/EQ-2026-0020.png', NULL, NOW(), NOW(), 2, 2, 0);

INSERT IGNORE INTO room_reservation
(id, reservation_no, room_id, applicant_id, purpose, start_time, end_time, participant_count, status, approve_user_id, approve_time, reject_reason, cancel_reason, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(3, 'RR-20260708-003', 4, 3, '软件工程课程项目演示', '2026-07-08 09:00:00', '2026-07-08 11:30:00', 48, 'approved', 2, NOW(), NULL, NULL, NOW(), NOW(), 3, 2, 0),
(4, 'RR-20260708-004', 6, 4, '物联网传感器采集实验', '2026-07-08 14:00:00', '2026-07-08 16:30:00', 8, 'pending', NULL, NULL, NULL, NULL, NOW(), NOW(), 4, 4, 0),
(5, 'RR-20260709-001', 8, 7, 'AI数据集标注与模型训练', '2026-07-09 09:00:00', '2026-07-09 18:00:00', 12, 'approved', 2, NOW(), NULL, NULL, NOW(), NOW(), 7, 2, 0),
(6, 'RR-20260709-002', 9, 4, '危化品清洗实验准备', '2026-07-09 10:00:00', '2026-07-09 11:00:00', 2, 'rejected', 5, NOW(), '学生暂无危化品领用资质', NULL, NOW(), NOW(), 4, 5, 0),
(7, 'RR-20260710-001', 10, 3, '创新工坊竞赛训练', '2026-07-10 18:00:00', '2026-07-10 21:00:00', 20, 'approved', 2, NOW(), NULL, NULL, NOW(), NOW(), 3, 2, 0),
(8, 'RR-20260711-001', 5, 6, '学院运行效能调研会议', '2026-07-11 15:00:00', '2026-07-11 17:00:00', 10, 'pending', NULL, NULL, NULL, NULL, NOW(), NOW(), 6, 6, 0);

INSERT IGNORE INTO material_item
(id, material_code, name, category, danger_level, unit, warning_stock, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(4, 'MAT-0004', '医用酒精湿巾', 'consumable', 'normal', '包', 20.00, 'enabled', NOW(), NOW(), 2, 2, 0),
(5, 'MAT-0005', 'N95防护口罩', 'consumable', 'normal', '只', 50.00, 'enabled', NOW(), NOW(), 2, 2, 0),
(6, 'MAT-0006', '一次性滴管', 'consumable', 'normal', '支', 100.00, 'enabled', NOW(), NOW(), 2, 2, 0),
(7, 'MAT-0007', '杜邦线', 'consumable', 'normal', '根', 80.00, 'enabled', NOW(), NOW(), 2, 2, 0),
(8, 'MAT-0008', '面包板', 'consumable', 'normal', '块', 15.00, 'enabled', NOW(), NOW(), 2, 2, 0),
(9, 'MAT-0009', '温湿度传感器模块', 'component', 'normal', '个', 10.00, 'enabled', NOW(), NOW(), 2, 2, 0),
(10, 'MAT-0010', 'PH试纸', 'consumable', 'normal', '盒', 8.00, 'enabled', NOW(), NOW(), 2, 2, 0),
(11, 'MAT-0011', '无水乙醇', 'chemical', 'dangerous', '瓶', 5.00, 'enabled', NOW(), NOW(), 5, 5, 0),
(12, 'MAT-0012', '稀盐酸', 'chemical', 'dangerous', '瓶', 3.00, 'enabled', NOW(), NOW(), 5, 5, 0),
(13, 'MAT-0013', '氢氧化钠溶液', 'chemical', 'dangerous', '瓶', 3.00, 'enabled', NOW(), NOW(), 5, 5, 0),
(14, 'MAT-0014', '硫酸铜溶液', 'chemical', 'dangerous', '瓶', 4.00, 'enabled', NOW(), NOW(), 5, 5, 0),
(15, 'MAT-0015', '实验记录本', 'office', 'normal', '本', 20.00, 'enabled', NOW(), NOW(), 2, 2, 0),
(16, 'MAT-0016', '标签贴纸', 'office', 'normal', '卷', 10.00, 'enabled', NOW(), NOW(), 2, 2, 0),
(17, 'MAT-0017', '3D打印PLA耗材', 'maker', 'normal', '卷', 5.00, 'enabled', NOW(), NOW(), 2, 2, 0),
(18, 'MAT-0018', '激光切割亚克力板', 'maker', 'normal', '张', 10.00, 'enabled', NOW(), NOW(), 2, 2, 0);

INSERT IGNORE INTO material_batch
(id, material_id, batch_no, quantity, expire_date, storage_location, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(4, 4, 'BATCH-WIPE-001', 120.00, '2027-05-31', 'A302耗材柜', 'normal', NOW(), NOW(), 2, 2, 0),
(5, 5, 'BATCH-MASK-001', 300.00, '2028-12-31', 'A302防护用品柜', 'normal', NOW(), NOW(), 2, 2, 0),
(6, 6, 'BATCH-DROPPER-001', 500.00, '2029-01-31', 'D101准备室', 'normal', NOW(), NOW(), 5, 5, 0),
(7, 7, 'BATCH-WIRE-002', 240.00, NULL, 'B401电子元件柜', 'normal', NOW(), NOW(), 2, 2, 0),
(8, 8, 'BATCH-BREADBOARD-001', 35.00, NULL, 'B403开发板柜', 'normal', NOW(), NOW(), 2, 2, 0),
(9, 9, 'BATCH-DHT-001', 22.00, NULL, 'B401传感器柜', 'normal', NOW(), NOW(), 2, 2, 0),
(10, 10, 'BATCH-PH-001', 12.00, '2027-06-30', 'D101试剂辅助柜', 'normal', NOW(), NOW(), 5, 5, 0),
(11, 11, 'BATCH-ETHANOL-002', 12.00, '2027-09-30', 'D101防爆试剂柜', 'normal', NOW(), NOW(), 5, 5, 0),
(12, 12, 'BATCH-HCL-001', 6.00, '2027-08-31', 'D101酸类试剂柜', 'normal', NOW(), NOW(), 5, 5, 0),
(13, 13, 'BATCH-NAOH-001', 5.00, '2027-10-31', 'D101碱类试剂柜', 'normal', NOW(), NOW(), 5, 5, 0),
(14, 14, 'BATCH-CUSO4-001', 8.00, '2028-01-31', 'D101普通试剂柜', 'normal', NOW(), NOW(), 5, 5, 0),
(15, 15, 'BATCH-NOTEBOOK-001', 80.00, NULL, 'A305资料柜', 'normal', NOW(), NOW(), 2, 2, 0),
(16, 16, 'BATCH-LABEL-001', 28.00, NULL, 'A302资料柜', 'normal', NOW(), NOW(), 2, 2, 0),
(17, 17, 'BATCH-PLA-001', 9.00, NULL, 'E501工坊耗材柜', 'low', NOW(), NOW(), 2, 2, 0),
(18, 18, 'BATCH-ACRYLIC-001', 26.00, NULL, 'E501板材架', 'normal', NOW(), NOW(), 2, 2, 0),
(19, 11, 'BATCH-ETHANOL-003', 2.00, '2026-12-31', 'D101防爆试剂柜', 'low', NOW(), NOW(), 5, 5, 0),
(20, 12, 'BATCH-HCL-002', 1.00, '2026-11-30', 'D101酸类试剂柜', 'low', NOW(), NOW(), 5, 5, 0),
(21, 5, 'BATCH-MASK-002', 40.00, '2027-03-31', 'A302防护用品柜', 'low', NOW(), NOW(), 2, 2, 0);

INSERT IGNORE INTO material_apply
(id, apply_no, material_id, applicant_id, quantity, purpose, status, approve_user_id, approve_time, created_at, updated_at, created_by, updated_by, deleted)
VALUES
(3, 'MA-20260708-003', 7, 3, 40.00, '物联网实验连接线准备', 'approved', 2, NOW(), NOW(), NOW(), 3, 2, 0),
(4, 'MA-20260708-004', 9, 4, 6.00, '温湿度采集实验', 'pending', NULL, NULL, NOW(), NOW(), 4, 4, 0),
(5, 'MA-20260708-005', 11, 4, 1.00, '样品清洗实验申请', 'rejected', 5, NOW(), NOW(), NOW(), 4, 5, 0),
(6, 'MA-20260709-001', 5, 3, 30.00, '课程实验防护用品', 'approved', 2, NOW(), NOW(), NOW(), 3, 2, 0),
(7, 'MA-20260709-002', 12, 7, 1.00, '材料耐腐蚀测试', 'approved', 5, NOW(), NOW(), NOW(), 7, 5, 0),
(8, 'MA-20260710-001', 17, 3, 2.00, '创新工坊原型制作', 'pending', NULL, NULL, NOW(), NOW(), 3, 3, 0),
(9, 'MA-20260710-002', 18, 3, 5.00, '激光切割展示板制作', 'approved', 2, NOW(), NOW(), NOW(), 3, 2, 0),
(10, 'MA-20260711-001', 15, 4, 12.00, '实验记录本发放', 'approved', 2, NOW(), NOW(), NOW(), 4, 2, 0);

INSERT IGNORE INTO stock_flow
(id, material_id, batch_id, flow_type, quantity, related_id, remark, created_at, created_by)
VALUES
(4, 4, 4, 'in', 120.00, NULL, '补充防护清洁用品库存', NOW(), 2),
(5, 5, 5, 'in', 300.00, NULL, '补充口罩库存', NOW(), 2),
(6, 7, 7, 'out', 40.00, 3, '物联网实验领用', NOW(), 2),
(7, 9, 9, 'out', 6.00, 4, '温湿度采集实验待审批占用', NOW(), 2),
(8, 11, 11, 'in', 12.00, NULL, '危化品补充入库', NOW(), 5),
(9, 11, 19, 'out', 1.00, 5, '学生申请被驳回，未实际出库记录保留', NOW(), 5),
(10, 12, 12, 'out', 1.00, 7, '科研材料测试领用', NOW(), 5),
(11, 17, 17, 'out', 2.00, 8, '创新工坊原型制作申请', NOW(), 2),
(12, 18, 18, 'out', 5.00, 9, '激光切割展示板制作', NOW(), 2),
(13, 15, 15, 'out', 12.00, 10, '实验记录本发放', NOW(), 2);
