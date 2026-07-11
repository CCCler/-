SET NAMES utf8mb4;
START TRANSACTION;

-- Replace only the two current panorama scenes and their related records.
DELETE FROM panorama_hotspot WHERE scene_id IN (1, 2);

-- The snapshot owns these scene IDs. Do not depend on the previous room mapping,
-- otherwise an older local scene can survive and cause a duplicate primary key.
DELETE FROM panorama_scene WHERE id IN (1, 2);

DELETE FROM lab_equipment
WHERE id IN (1,25,26,27,28,29,30,31,32,33,34,35,36,37,38,39,40)
   OR asset_no IN (
     'EQ-2026-0001','EQ-LAB-FH-001','EQ-LAB-FH-002','EQ-LAB-EXH-001','EQ-LAB-EXH-002',
     'EQ-LAB-EXH-003','EQ-LAB-EXH-004','EQ-LAB-BENCH-001','EQ-LAB-FAN-001','EQ-LAB-DUCT-001',
     'EQ-C201-CF-001','EQ-C201-CF-002','EQ-C201-BAL-001','EQ-C201-MIC-001','EQ-C201-MIC-002',
     'EQ-C201-FH-001','EQ-C201-DST-001'
   );

DELETE FROM lab_room
WHERE id IN (1, 3)
   OR room_code IN ('LAB-A301', 'LAB-C201');

INSERT INTO lab_room
(id,room_code,name,location,capacity,risk_level,manager_id,open_status,remark,created_at,updated_at,created_by,updated_by,deleted)
VALUES
(1,'LAB-A301','化学实验室A301','实验楼3层A301',40,'normal',1,'open','3D GLB 全景展示场景','2026-07-07 20:44:54','2026-07-11 15:39:43',1,1,0),
(3,'LAB-C201','化学实验室C201','实验楼2层C201',24,'normal',2,'open','进行化学实验与药剂配置','2026-07-07 20:44:54','2026-07-11 15:49:03',1,1,0);

INSERT INTO lab_equipment
(id,room_id,asset_no,name,equipment_type,model,status,purchase_date,price,high_value,manager_id,qr_token,qrcode_url,qr_image,image_file_id,created_at,updated_at,created_by,updated_by,deleted)
VALUES
(1,1,'EQ-2026-0001','高性能工作站','computer','ThinkStation P3','maintenance','2025-09-01',18000.00,1,2,NULL,'/qrcode/EQ-2026-0001.png',NULL,NULL,'2026-07-07 20:44:54','2026-07-09 16:10:46',2,1,0),
(25,1,'EQ-LAB-FH-001','化学通风柜01','chemical-fume-hood','lab.glb','available','2026-07-10',32000.00,1,2,NULL,'/qrcode/EQ-2026-0025.png',NULL,NULL,'2026-07-10 16:26:28','2026-07-11 15:44:57',2,1,0),
(26,1,'EQ-LAB-FH-002','化学通风柜02','chemical-fume-hood','lab.glb','available','2026-07-10',32000.00,1,2,NULL,'/qrcode/EQ-2026-0026.png',NULL,NULL,'2026-07-10 16:26:28','2026-07-11 15:45:06',2,1,0),
(27,1,'EQ-LAB-EXH-001','万向排风罩01','exhaust-arm','lab.glb','available','2026-07-10',6800.00,0,2,NULL,'/qrcode/EQ-2026-0027.png',NULL,NULL,'2026-07-10 16:26:28','2026-07-11 15:45:19',2,1,0),
(28,1,'EQ-LAB-EXH-002','万向排风罩02','exhaust-arm','lab.glb','available','2026-07-10',6800.00,0,2,NULL,'/qrcode/EQ-2026-0028.png',NULL,NULL,'2026-07-10 16:26:28','2026-07-11 15:45:30',2,1,0),
(29,1,'EQ-LAB-EXH-003','万向排风罩03','exhaust-arm','lab.glb','available','2026-07-10',6800.00,0,2,NULL,'/qrcode/EQ-2026-0029.png',NULL,NULL,'2026-07-10 16:26:28','2026-07-11 15:45:37',2,1,0),
(30,1,'EQ-LAB-EXH-004','万象排风罩04','exhaust-arm','lab.glb','available','2026-07-10',6800.00,0,2,'36d81654c8ae4901bb2c547811a3ad23','http://192.168.60.176:5173/device/scan/36d81654c8ae4901bb2c547811a3ad23','/api/equipment/30/qrcode',NULL,'2026-07-10 16:26:28','2026-07-11 16:31:58',2,1,0),
(31,1,'EQ-LAB-BENCH-001','中央岛式实验台','laboratory-bench','lab.glb','available','2026-07-10',24000.00,1,2,NULL,'/qrcode/EQ-2026-0031.png',NULL,NULL,'2026-07-10 16:28:45','2026-07-11 15:45:54',2,1,0),
(32,1,'EQ-LAB-FAN-001','实验室排风扇','exhaust-fan','lab.glb','available','2026-07-10',5200.00,0,2,NULL,'/qrcode/EQ-2026-0032.png',NULL,NULL,'2026-07-10 16:28:45','2026-07-11 15:46:00',2,1,0),
(33,1,'EQ-LAB-DUCT-001','实验室排风主管道','exhaust-duct','lab.glb','available','2026-07-10',12000.00,0,2,NULL,'/qrcode/EQ-2026-0033.png',NULL,NULL,'2026-07-10 16:28:45','2026-07-11 15:46:16',2,1,0),
(34,3,'EQ-C201-CF-001','台式离心机01','centrifuge',NULL,'available',NULL,NULL,0,2,NULL,'/qrcode/EQ-2026-0034.png',NULL,NULL,'2026-07-11 16:28:00','2026-07-11 16:32:14',2,2,0),
(35,3,'EQ-C201-CF-002','台式离心机02','centrifuge',NULL,'available',NULL,NULL,0,2,NULL,'/qrcode/EQ-2026-0035.png',NULL,NULL,'2026-07-11 16:28:00','2026-07-11 16:32:39',2,2,0),
(36,3,'EQ-C201-BAL-001','高精度电子秤','electronic-balance',NULL,'available',NULL,NULL,0,2,NULL,'/qrcode/EQ-2026-0036.png',NULL,NULL,'2026-07-11 16:28:00','2026-07-11 16:32:45',2,2,0),
(37,3,'EQ-C201-MIC-001','显微镜01','microscope',NULL,'available',NULL,NULL,0,2,NULL,'/qrcode/EQ-2026-0037.png',NULL,NULL,'2026-07-11 16:28:00','2026-07-11 16:32:51',2,2,0),
(38,3,'EQ-C201-MIC-002','显微镜02','microscope',NULL,'available',NULL,NULL,0,2,NULL,'/qrcode/EQ-2026-0038.png',NULL,NULL,'2026-07-11 16:28:00','2026-07-11 16:32:57',2,2,0),
(39,3,'EQ-C201-FH-001','通风柜','chemical-fume-hood',NULL,'available',NULL,NULL,0,2,NULL,'/qrcode/EQ-2026-0039.png',NULL,NULL,'2026-07-11 16:28:00','2026-07-11 16:33:11',2,2,0),
(40,3,'EQ-C201-DST-001','蒸馏装置','distillation-apparatus',NULL,'available',NULL,NULL,0,2,NULL,'/qrcode/EQ-2026-0040.png',NULL,NULL,'2026-07-11 16:28:00','2026-07-11 16:33:18',2,2,0);

INSERT INTO panorama_scene
(id,room_id,title,resource_url,visibility,status,created_at,updated_at,created_by,updated_by,deleted)
VALUES
(1,3,'C201 实验室全景','/models/hemical_laboratory.glb','public','enabled','2026-07-07 20:44:54','2026-07-11 15:48:27',2,2,0),
(2,1,'A301 GLB Laboratory','/models/lab.glb','public','enabled','2026-07-10 15:47:52','2026-07-10 21:01:03',2,1,0);

INSERT INTO panorama_hotspot
(id,scene_id,name,x,y,z,target_type,target_id,description,model_type,object_name,position_json,created_at,updated_at,created_by,updated_by,deleted)
VALUES
(1,1,'台式离心机01',0.0000,0.0000,0.0000,'equipment',34,'用于利用高速旋转产生的离心力分离液体样品中密度不同的组分，适用于沉淀收集、细胞分离、悬浊液澄清及常规样品前处理。使用前应确认离心管完好并保持对称配平，运行过程中不得打开机盖，停机后须等待转子完全停止再取出样品。','centrifuge','polySurface742_lambert1_0',NULL,'2026-07-11 16:28:00','2026-07-11 16:40:37',2,2,0),
(2,1,'台式离心机02',0.0000,0.0000,0.0000,'equipment',35,'用于化学实验样品的快速离心分离，可与台式离心机01配合承担不同批次或不同实验组的样品处理任务。适用于固液分离、萃取后分层辅助、微量沉淀收集等操作。启动前必须检查转子、离心管和配平状态，禁止超速、超载运行或离心不适配的腐蚀性样品。','centrifuge','polySurface714_lambert1_0',NULL,'2026-07-11 16:28:00','2026-07-11 16:40:37',2,2,0),
(3,1,'高精度电子秤',0.0000,0.0000,0.0000,'equipment',36,'用于化学试剂、标准物质及实验样品的高精度质量测量，可支持溶液配制、定量分析、配方称量和实验数据记录。称量前应调平并执行归零或校准操作，使用洁净称量纸或称量容器，避免样品直接接触秤盘，同时应减少气流、振动、静电和温度变化对测量结果的影响。','electronic-balance','pCylinder238_lambert1_0',NULL,'2026-07-11 16:28:00','2026-07-11 16:40:37',2,2,0),
(4,1,'显微镜01',0.0000,0.0000,0.0000,'equipment',37,'用于观察肉眼无法清晰分辨的微小样品结构，适用于晶体形貌、颗粒分布、材料表面、沉淀物及实验样本的初步显微分析。使用时应从低倍物镜开始定位样品，规范调节焦距和光源，避免物镜碰撞载玻片；使用结束后应清洁镜头、降低载物台并做好防尘保护。','microscope','polySurface878_pasted__lambert3_0',NULL,'2026-07-11 16:28:00','2026-07-11 16:40:37',2,2,0),
(5,1,'显微镜02',0.0000,0.0000,0.0000,'equipment',38,'用于第二实验工位的微观样品观察和对照分析，可支持多个实验组同时开展晶体、粉末、纤维、颗粒或其他微小结构的形貌检查。操作时应正确放置和固定载玻片，按照低倍到高倍的顺序观察，不得使用普通纸张擦拭光学镜片，实验结束后应恢复设备初始状态并覆盖防尘罩。','microscope','pCylinder252_pasted__lambert3_0',NULL,'2026-07-11 16:28:00','2026-07-11 16:40:37',2,2,0),
(6,1,'高性能工作站',0.0000,0.0000,0.0000,'equipment',1,'用于实验数据处理、化学结构建模、图像分析、统计计算、实验报告编制及大型专业软件运行。可集中处理仪器导出的原始数据并生成可视化分析结果。使用人员应按项目目录规范保存数据，及时备份重要结果，不得擅自修改系统配置、安装未知软件或接入未经安全检查的存储设备。','workstation','polySurface473_lambert1_0',NULL,'2026-07-11 16:28:00','2026-07-11 16:40:37',2,2,0),
(7,1,'通风柜',0.0000,0.0000,0.0000,'equipment',39,'用于在产生有毒、有害、刺激性或挥发性气体的化学实验过程中提供局部排风和操作隔离，降低实验人员吸入危险气体及实验室污染的风险。操作前应确认排风系统正常，实验过程中保持视窗处于安全高度，柜内不得长期堆放无关物品；高风险反应应配合个人防护用品和相应应急措施。','chemical-fume-hood','pull_out_drobe_lambert1_0',NULL,'2026-07-11 16:28:00','2026-07-11 16:40:37',2,2,0),
(8,1,'蒸馏装置',0.0000,0.0000,0.0000,'equipment',40,'用于根据混合物中各组分沸点的差异完成液体分离、提纯和溶剂回收，通常由蒸馏烧瓶、冷凝管、接收容器、温度测量部件及加热装置组成。实验前应检查玻璃仪器是否完好、连接处是否密封以及冷却水是否正常流通；蒸馏烧瓶中必须加入沸石或采取防暴沸措施，严禁将体系蒸干，涉及易燃或有毒溶剂时应在通风柜内操作并避免使用明火加热。','distillation-apparatus','pCylinder165_lambert1_0',NULL,'2026-07-11 16:28:00','2026-07-11 16:40:37',2,2,0),
(9,2,'化学通风柜01',-2.2000,1.3000,-1.4000,'equipment',25,'化学通风柜（Chemical Fume Hood）。用于实验过程中有害气体、挥发性化学物质的局部排风与安全防护。','chemical-fume-hood','Object_130',JSON_OBJECT('x',-2.2,'y',1.3,'z',-1.4),'2026-07-10 16:28:45','2026-07-11 14:50:28',2,1,0),
(10,2,'化学通风柜02',-0.8000,1.3000,-1.4000,'equipment',26,'化学通风柜（Chemical Fume Hood）。用于实验过程中有害气体、挥发性化学物质的局部排风与安全防护。','chemical-fume-hood','Object_156',JSON_OBJECT('x',-0.8,'y',1.3,'z',-1.4),'2026-07-10 16:28:45','2026-07-11 14:50:28',2,1,0),
(11,2,'万向排风罩01',0.2000,1.6000,-0.7000,'equipment',27,'用于在实验台局部捕集实验过程中产生的烟雾、蒸汽和轻微粉尘；可调整罩口朝向以提高捕集效果。','exhaust-arm','Object_639',JSON_OBJECT('x',0.2,'y',1.6,'z',-0.7),'2026-07-10 16:28:45','2026-07-11 14:50:28',2,1,0),
(12,2,'万向排风罩02',0.9000,1.6000,-0.7000,'equipment',28,'用于在实验台局部捕集实验过程中产生的烟雾、蒸汽和轻微粉尘；可调整罩口朝向以提高捕集效果。','exhaust-arm','Object_597',JSON_OBJECT('x',0.9,'y',1.6,'z',-0.7),'2026-07-10 16:28:45','2026-07-11 14:50:28',2,1,0),
(13,2,'万向排风罩03',1.6000,1.6000,-0.7000,'equipment',29,'用于在实验台局部捕集实验过程中产生的烟雾、蒸汽和轻微粉尘；可调整罩口朝向以提高捕集效果。','exhaust-arm','Object_555',JSON_OBJECT('x',1.6,'y',1.6,'z',-0.7),'2026-07-10 16:28:45','2026-07-11 14:50:28',2,1,0),
(14,2,'万象排风罩04',2.3000,1.6000,-0.7000,'equipment',30,'用于在实验台局部捕集实验过程中产生的烟雾、蒸汽和轻微粉尘；可调整罩口朝向以提高捕集效果。','exhaust-arm','Object_429',JSON_OBJECT('x',2.3,'y',1.6,'z',-0.7),'2026-07-10 16:28:45','2026-07-11 14:50:28',2,1,0),
(15,2,'中央岛式实验台',0.8000,0.8500,0.4500,'equipment',31,'供样品制备、常规化学操作和仪器放置使用的中央工作区域，配有耐腐蚀台面和下方储物柜。','laboratory-bench',NULL,JSON_OBJECT('x',0.8,'y',0.85,'z',0.45),'2026-07-10 16:28:45','2026-07-10 21:01:03',2,1,0),
(16,2,'实验室排风扇',-3.0000,2.2000,-1.9000,'equipment',32,'为实验室排风系统提供动力，持续将通风柜和局部排风罩捕集的空气排出实验区域。','exhaust-fan','Object_4',JSON_OBJECT('x',-3.0,'y',2.2,'z',-1.9),'2026-07-10 16:28:45','2026-07-11 14:50:28',2,1,0),
(17,2,'实验室排风主管道',0.2000,2.3500,-1.6500,'equipment',33,'连接通风柜、万向排风罩和排风设备的主管网络，用于汇集并输送实验过程中产生的废气。','exhaust-duct','Object_106',JSON_OBJECT('x',0.2,'y',2.35,'z',-1.65),'2026-07-10 16:28:45','2026-07-11 14:50:28',2,1,0);

-- Assertions use a temporary CHECK table so the transaction remains atomic.
CREATE TEMPORARY TABLE panorama_snapshot_assertion (
  ok TINYINT NOT NULL CHECK (ok = 1)
);

INSERT INTO panorama_snapshot_assertion VALUES
((SELECT COUNT(*) = 2 FROM lab_room WHERE id IN (1,3))),
((SELECT COUNT(*) = 17 FROM lab_equipment WHERE id IN (1,25,26,27,28,29,30,31,32,33,34,35,36,37,38,39,40))),
((SELECT COUNT(*) = 2 FROM panorama_scene WHERE id IN (1,2))),
((SELECT COUNT(*) = 17 FROM panorama_hotspot WHERE scene_id IN (1,2))),
((SELECT COUNT(*) = 0
  FROM panorama_hotspot ph
  LEFT JOIN panorama_scene ps ON ps.id = ph.scene_id
  WHERE ph.scene_id IN (1,2) AND ps.id IS NULL)),
((SELECT COUNT(*) = 0
  FROM panorama_hotspot ph
  LEFT JOIN lab_equipment le ON le.id = ph.target_id
  WHERE ph.scene_id IN (1,2)
    AND ph.target_type = 'equipment'
    AND le.id IS NULL));

DROP TEMPORARY TABLE panorama_snapshot_assertion;
COMMIT;

SELECT 'panorama related snapshot applied' AS migration_result;
