-- 样品送检测试数据（使用 LAST_INSERT_ID 保证关联关系正确，不硬编码 id）
-- 生成时间: 2026-07-15

SET @op = 1;

-- === 第 1 组：不锈钢腐蚀试样 ===
INSERT INTO sample (sample_no, owner_id, name, type, inspection_item, danger_level, storage_condition, experiment, experiment_personnel, lab_room, experiment_date, image_url, secrecy_level, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES ('SMP-20260715104700-606305', 1, '不锈钢腐蚀试样', '固体样品 - 晶体样品', '常温中性盐雾耐腐蚀测试', '普通样品', '保存温度 - 常温保存（15～25℃）; 光照要求 - 避光保存; 密封要求 - 密封保存', '金属材料耐蚀性能对比实验', '张一', 'A301', '2026-07-12', '不锈钢.jpg', 'normal', 'registered', '2026-07-15 10:47:00', '2026-07-15 10:47:00', 1, 1, 0);
SET @s1 = LAST_INSERT_ID();

INSERT INTO inspection_application (application_no, sample_id, applicant_id, test_item, description, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES ('IA-20260715104725-7B3C47', @s1, @op, '常温中性盐雾耐腐蚀', '暂无', 'pending', '2026-07-15 10:47:25', '2026-07-15 10:47:25', @op, @op, 0);
SET @a1 = LAST_INSERT_ID();

INSERT INTO inspection_task (task_no, application_id, sample_id, assignee_id, schedule_date, result, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES ('IT-20260715104725-7B3C47', @a1, @s1, @op, '2026-07-17', NULL, 'completed', '2026-07-15 10:47:25', '2026-07-15 10:48:34', @op, @op, 0);

INSERT INTO inspection_report (application_id, report_no, conclusion, attachment_url, file_id, version, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES (@a1, 'IR-20260715104834-D9A5C5', '试样耐盐雾性能达标，无明显点蚀', '测试.pdf', NULL, 1, 'archived', '2026-07-15 10:48:34', '2026-07-15 10:48:34', @op, @op, 0);


-- === 第 2 组：高浓度盐酸标准试液 ===
INSERT INTO sample (sample_no, owner_id, name, type, inspection_item, danger_level, storage_condition, experiment, experiment_personnel, lab_room, experiment_date, image_url, secrecy_level, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES ('SMP-20260715105822-EBB924', 7, '高浓度盐酸标准试液', '液体样品 - 溶液样品', '酸度浓度标定、杂质含量检测', '腐蚀性', '保存温度 - 阴凉保存（≤20℃）; 光照要求 - 避光保存; 密封要求 - 密封保存', '酸碱滴定标准曲线标定实验', '张二', 'C201', '2026-07-13', '盐酸.jpg', 'normal', 'registered', '2026-07-15 10:58:22', '2026-07-15 10:58:22', 7, 7, 0);
SET @s2 = LAST_INSERT_ID();

INSERT INTO inspection_application (application_no, sample_id, applicant_id, test_item, description, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES ('IA-20260715105842-105A15', @s2, 7, '酸度浓度标定、杂质含量检测', '暂无', 'pending', '2026-07-15 10:58:42', '2026-07-15 10:58:42', 7, 7, 0);
SET @a2 = LAST_INSERT_ID();

INSERT INTO inspection_task (task_no, application_id, sample_id, assignee_id, schedule_date, result, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES ('IT-20260715105842-105A15', @a2, @s2, 7, '2026-07-19', NULL, 'completed', '2026-07-15 10:58:42', '2026-07-15 11:11:18', 7, 2, 0);

INSERT INTO inspection_report (application_id, report_no, conclusion, attachment_url, file_id, version, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES (@a2, 'IR-20260715111118-169BC2', '光照 120h 降解率达 62%，降解性能良好', '测试.pdf', NULL, 1, 'archived', '2026-07-15 11:11:18', '2026-07-15 11:11:18', 2, 2, 0);


-- === 第 3 组：聚丙烯塑料降解颗粒 ===
INSERT INTO sample (sample_no, owner_id, name, type, inspection_item, danger_level, storage_condition, experiment, experiment_personnel, lab_room, experiment_date, image_url, secrecy_level, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES ('SMP-20260715105958-D0609E', 3, '聚丙烯塑料降解颗粒', '固体样品 - 颗粒样品', '光催化降解速率检测', '普通样品', '保存温度 - 常温保存（15～25℃）; 光照要求 - 避光保存; 密封要求 - 密封保存', '可降解塑料环境降解研究', '张思', 'A301', '2026-07-09', '聚丙烯塑料.jpg', 'normal', 'registered', '2026-07-15 10:59:58', '2026-07-15 10:59:58', 3, 3, 0);
SET @s3 = LAST_INSERT_ID();

INSERT INTO inspection_application (application_no, sample_id, applicant_id, test_item, description, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES ('IA-20260715110014-81132D', @s3, 3, '光催化降解速率检测', '暂无', 'pending', '2026-07-15 11:00:14', '2026-07-15 11:00:14', 3, 3, 0);
SET @a3 = LAST_INSERT_ID();

INSERT INTO inspection_task (task_no, application_id, sample_id, assignee_id, schedule_date, result, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES ('IT-20260715110014-81132D', @a3, @s3, 3, '2026-07-20', NULL, 'completed', '2026-07-15 11:00:14', '2026-07-15 11:06:33', 3, 1, 0);

INSERT INTO inspection_report (application_id, report_no, conclusion, attachment_url, file_id, version, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES (@a3, 'IR-20260715110633-28F6B9', '浓度偏差 0.3%，杂质含量符合标定标准', '测试.pdf', NULL, 1, 'archived', '2026-07-15 11:06:33', '2026-07-15 11:06:33', 1, 1, 0);


-- === 第 4 组：乙醇-乙酸混合有机废液 ===
INSERT INTO sample (sample_no, owner_id, name, type, inspection_item, danger_level, storage_condition, experiment, experiment_personnel, lab_room, experiment_date, image_url, secrecy_level, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES ('SMP-20260715110148-163D9A', 2, '乙醇 - 乙酸混合有机废液', '液体样品 - 废液', 'COD、有机溶剂残留检测', '易燃', '保存温度 - 冷藏保存（2～8℃）; 光照要求 - 避光保存; 密封要求 - 密封保存', '有机废液无害化处理探究', '张五', 'A301', '2026-07-08', '乙醇乙酸.jpg', 'normal', 'registered', '2026-07-15 11:01:48', '2026-07-15 11:01:48', 2, 2, 0);
SET @s4 = LAST_INSERT_ID();

INSERT INTO inspection_application (application_no, sample_id, applicant_id, test_item, description, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES ('IA-20260715110208-56DD0E', @s4, 2, 'COD、有机溶剂残留检测', '暂无', 'pending', '2026-07-15 11:02:08', '2026-07-15 11:02:08', 2, 2, 0);
SET @a4 = LAST_INSERT_ID();

INSERT INTO inspection_task (task_no, application_id, sample_id, assignee_id, schedule_date, result, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES ('IT-20260715110208-56DD0E', @a4, @s4, 2, '2026-07-18', NULL, 'completed', '2026-07-15 11:02:08', '2026-07-15 11:04:18', 2, 2, 0);

INSERT INTO inspection_report (application_id, report_no, conclusion, attachment_url, file_id, version, status, created_at, updated_at, created_by, updated_by, deleted)
VALUES (@a4, 'IR-20260715110418-7D36F6', 'COD 数值超标，需预处理后再排放', '测试.pdf', NULL, 1, 'archived', '2026-07-15 11:04:18', '2026-07-15 11:04:18', 2, 2, 0);
