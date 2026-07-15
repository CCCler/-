-- 教师工作台演示数据
-- 用途：填充“发布任务 → 学生过程查看 → 报告批阅 → 成绩反馈 → 教学统计 → 签到跟踪”的页面效果。
-- 安全性：仅 INSERT/ON DUPLICATE UPDATE 或 NOT EXISTS 追加，不删除、不清空，可重复执行。
-- 前置：
--   1. database/migration/teaching-management-v1.sql
--   2. database/migration/2026-07-15-message-notice-action-fields.sql

SET NAMES utf8mb4;

SET @demo_password := '$2a$10$YJtHrFDZQR5hJTsHA.wUIOaCyrTRZPgwpLaKDbb/dKtFxmtBtd6zW';
SET @demo_teacher_id := COALESCE(
  (SELECT id FROM sys_user WHERE username='teacher01' AND deleted=0 LIMIT 1),
  (SELECT id FROM sys_user WHERE user_type='teacher' AND deleted=0 ORDER BY id LIMIT 1),
  (SELECT id FROM sys_user WHERE username='admin' AND deleted=0 LIMIT 1),
  1
);
SET @demo_operator_id := @demo_teacher_id;
SET @demo_room_id := (SELECT id FROM lab_room WHERE deleted=0 ORDER BY id LIMIT 1);
SET @demo_now := NOW();

INSERT INTO sys_user
  (username,password,real_name,phone,email,dept,user_type,status,created_at,updated_at,created_by,updated_by,deleted)
VALUES
  ('student02',@demo_password,'学生李四','13800001002','student02@example.com','软件工程2401','student','enabled',NOW(),NOW(),@demo_operator_id,@demo_operator_id,0),
  ('student03',@demo_password,'学生王五','13800001003','student03@example.com','软件工程2402','student','enabled',NOW(),NOW(),@demo_operator_id,@demo_operator_id,0),
  ('student04',@demo_password,'学生赵六','13800001004','student04@example.com','数据科学2301','student','enabled',NOW(),NOW(),@demo_operator_id,@demo_operator_id,0)
ON DUPLICATE KEY UPDATE
  real_name=VALUES(real_name),
  user_type='student',
  status='enabled',
  deleted=0,
  updated_at=NOW(),
  updated_by=VALUES(updated_by);

INSERT INTO sys_user_role (user_id,role_id,created_at)
SELECT u.id,r.id,NOW()
FROM sys_user u
JOIN sys_role r ON r.role_code='ROLE_STUDENT' AND r.deleted=0
WHERE u.username IN ('student02','student03','student04') AND u.deleted=0
  AND NOT EXISTS (
    SELECT 1 FROM sys_user_role ur
    WHERE ur.user_id=u.id AND ur.role_id=r.id
  );

INSERT INTO teaching_class
  (class_code,class_name,grade,major,status,created_at,updated_at,created_by,updated_by,deleted)
VALUES
  ('TEACH-CLASS-2401','软件工程2401班','2024级','软件工程','enabled',NOW(),NOW(),@demo_operator_id,@demo_operator_id,0),
  ('TEACH-CLASS-2402','软件工程2402班','2024级','软件工程','enabled',NOW(),NOW(),@demo_operator_id,@demo_operator_id,0)
ON DUPLICATE KEY UPDATE
  class_name=VALUES(class_name),
  status='enabled',
  deleted=0,
  updated_at=NOW(),
  updated_by=VALUES(updated_by);

SET @class_2401_id := (SELECT id FROM teaching_class WHERE class_code='TEACH-CLASS-2401' AND deleted=0 LIMIT 1);
SET @class_2402_id := (SELECT id FROM teaching_class WHERE class_code='TEACH-CLASS-2402' AND deleted=0 LIMIT 1);
SET @student01_id := (SELECT id FROM sys_user WHERE username='student01' AND deleted=0 LIMIT 1);
SET @student02_id := (SELECT id FROM sys_user WHERE username='student02' AND deleted=0 LIMIT 1);
SET @student03_id := (SELECT id FROM sys_user WHERE username='student03' AND deleted=0 LIMIT 1);
SET @student04_id := (SELECT id FROM sys_user WHERE username='student04' AND deleted=0 LIMIT 1);

INSERT INTO student_class
  (class_id,student_id,joined_at,left_at,status,created_at,updated_at,created_by,updated_by,deleted)
SELECT mapping.class_id,mapping.student_id,DATE_SUB(NOW(),INTERVAL 60 DAY),NULL,'active',NOW(),NOW(),@demo_operator_id,@demo_operator_id,0
FROM (
  SELECT @class_2401_id class_id,@student01_id student_id
  UNION ALL SELECT @class_2401_id,@student02_id
  UNION ALL SELECT @class_2402_id,@student03_id
  UNION ALL SELECT @class_2402_id,@student04_id
) mapping
WHERE mapping.class_id IS NOT NULL AND mapping.student_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM student_class existing
    WHERE existing.class_id=mapping.class_id AND existing.student_id=mapping.student_id AND existing.deleted=0
  );

INSERT INTO course
  (course_code,name,teacher_id,semester,status,created_at,updated_at,created_by,updated_by,deleted)
VALUES
  ('TEACH-WORKFLOW-2026','智慧实验教学综合实践',@demo_teacher_id,'2026夏季实训','active',NOW(),NOW(),@demo_operator_id,@demo_operator_id,0)
ON DUPLICATE KEY UPDATE
  name=VALUES(name),
  teacher_id=VALUES(teacher_id),
  semester=VALUES(semester),
  status='active',
  deleted=0,
  updated_at=NOW(),
  updated_by=VALUES(updated_by);

SET @course_id := (SELECT id FROM course WHERE course_code='TEACH-WORKFLOW-2026' AND deleted=0 LIMIT 1);

INSERT INTO course_class
  (course_id,class_id,status,created_at,updated_at,created_by,updated_by,deleted)
SELECT @course_id,class_id,'active',NOW(),NOW(),@demo_operator_id,@demo_operator_id,0
FROM (
  SELECT @class_2401_id class_id
  UNION ALL SELECT @class_2402_id
) classes
WHERE @course_id IS NOT NULL AND class_id IS NOT NULL
ON DUPLICATE KEY UPDATE
  status='active',
  deleted=0,
  updated_at=NOW(),
  updated_by=VALUES(updated_by);

INSERT INTO experiment_task
  (task_no,course_id,title,room_id,content,deadline,total_score,status,published_at,closed_at,archived_at,version,created_at,updated_at,created_by,updated_by,deleted)
VALUES
  ('TWF-20260715-001',@course_id,'定位签到与实验准备检查',@demo_room_id,'教师发起签到，学生完成定位签到后进入实验准备。',DATE_ADD(NOW(),INTERVAL 2 DAY),100.00,'in_progress',DATE_SUB(NOW(),INTERVAL 1 DAY),NULL,NULL,1,NOW(),NOW(),@demo_operator_id,@demo_operator_id,0),
  ('TWF-20260715-002',@course_id,'智慧实验室需求分析报告',@demo_room_id,'提交需求分析、角色流程线和原型说明。',DATE_ADD(NOW(),INTERVAL 1 DAY),100.00,'published',DATE_SUB(NOW(),INTERVAL 2 DAY),NULL,NULL,1,NOW(),NOW(),@demo_operator_id,@demo_operator_id,0),
  ('TWF-20260715-003',@course_id,'设备使用记录与数据采集',@demo_room_id,'完成设备扫码、过程日志和实验数据采集。',DATE_ADD(NOW(),INTERVAL 5 DAY),100.00,'published',DATE_SUB(NOW(),INTERVAL 3 HOUR),NULL,NULL,1,NOW(),NOW(),@demo_operator_id,@demo_operator_id,0),
  ('TWF-20260715-004',@course_id,'期末综合实验任务草稿',@demo_room_id,'待补充评分标准后发布。',DATE_ADD(NOW(),INTERVAL 10 DAY),100.00,'draft',NULL,NULL,NULL,0,NOW(),NOW(),@demo_operator_id,@demo_operator_id,0),
  ('TWF-20260715-005',@course_id,'显微观察实验报告归档',@demo_room_id,'已完成批阅归档，用于成绩反馈展示。',DATE_SUB(NOW(),INTERVAL 2 DAY),100.00,'closed',DATE_SUB(NOW(),INTERVAL 8 DAY),DATE_SUB(NOW(),INTERVAL 1 DAY),NULL,2,NOW(),NOW(),@demo_operator_id,@demo_operator_id,0)
ON DUPLICATE KEY UPDATE
  title=VALUES(title),
  room_id=VALUES(room_id),
  content=VALUES(content),
  deadline=VALUES(deadline),
  total_score=VALUES(total_score),
  status=VALUES(status),
  published_at=VALUES(published_at),
  closed_at=VALUES(closed_at),
  version=VALUES(version),
  deleted=0,
  updated_at=NOW(),
  updated_by=VALUES(updated_by);

SET @task_attendance_id := (SELECT id FROM experiment_task WHERE task_no='TWF-20260715-001' AND deleted=0 LIMIT 1);
SET @task_report_id := (SELECT id FROM experiment_task WHERE task_no='TWF-20260715-002' AND deleted=0 LIMIT 1);
SET @task_device_id := (SELECT id FROM experiment_task WHERE task_no='TWF-20260715-003' AND deleted=0 LIMIT 1);
SET @task_closed_id := (SELECT id FROM experiment_task WHERE task_no='TWF-20260715-005' AND deleted=0 LIMIT 1);

INSERT INTO experiment_process
  (process_no,task_id,class_id,student_id,room_id,reservation_id,start_time,end_time,actual_start_time,actual_end_time,status,remark,version,created_at,updated_at,created_by,updated_by,deleted)
SELECT process_no,task_id,class_id,student_id,@demo_room_id,NULL,start_time,end_time,actual_start_time,actual_end_time,status,remark,version,NOW(),NOW(),@demo_operator_id,@demo_operator_id,0
FROM (
  SELECT 'TWF-PR-ATT-001' process_no,@task_attendance_id task_id,@class_2401_id class_id,@student01_id student_id,DATE_SUB(NOW(),INTERVAL 20 MINUTE) start_time,DATE_ADD(NOW(),INTERVAL 40 MINUTE) end_time,DATE_SUB(NOW(),INTERVAL 18 MINUTE) actual_start_time,NULL actual_end_time,'running' status,'演示：已完成定位签到' remark,1 version
  UNION ALL SELECT 'TWF-PR-ATT-002',@task_attendance_id,@class_2401_id,@student02_id,DATE_SUB(NOW(),INTERVAL 20 MINUTE),DATE_ADD(NOW(),INTERVAL 40 MINUTE),DATE_SUB(NOW(),INTERVAL 15 MINUTE),NULL,'running','演示：已完成手工签到',1
  UNION ALL SELECT 'TWF-PR-ATT-003',@task_attendance_id,@class_2402_id,@student03_id,DATE_SUB(NOW(),INTERVAL 20 MINUTE),DATE_ADD(NOW(),INTERVAL 40 MINUTE),DATE_SUB(NOW(),INTERVAL 10 MINUTE),NULL,'running','演示：已收到签到通知待完成',1
  UNION ALL SELECT 'TWF-PR-ATT-004',@task_attendance_id,@class_2402_id,@student04_id,DATE_SUB(NOW(),INTERVAL 20 MINUTE),DATE_ADD(NOW(),INTERVAL 40 MINUTE),DATE_SUB(NOW(),INTERVAL 6 MINUTE),NULL,'running','演示：未签到',1
  UNION ALL SELECT 'TWF-PR-DEV-001',@task_device_id,@class_2401_id,@student01_id,DATE_SUB(NOW(),INTERVAL 1 HOUR),DATE_ADD(NOW(),INTERVAL 2 HOUR),DATE_SUB(NOW(),INTERVAL 55 MINUTE),NULL,'running','演示：设备采集中',1
  UNION ALL SELECT 'TWF-PR-CLOSED-001',@task_closed_id,@class_2401_id,@student02_id,DATE_SUB(NOW(),INTERVAL 4 DAY),DATE_SUB(NOW(),INTERVAL 3 DAY),DATE_SUB(NOW(),INTERVAL 4 DAY),DATE_SUB(NOW(),INTERVAL 3 DAY),'completed','演示：已完成归档',2
) rows_to_insert
WHERE task_id IS NOT NULL AND class_id IS NOT NULL AND student_id IS NOT NULL
ON DUPLICATE KEY UPDATE
  status=VALUES(status),
  remark=VALUES(remark),
  start_time=VALUES(start_time),
  end_time=VALUES(end_time),
  actual_start_time=VALUES(actual_start_time),
  actual_end_time=VALUES(actual_end_time),
  deleted=0,
  updated_at=NOW(),
  updated_by=VALUES(updated_by);

SET @process_att_01 := (SELECT id FROM experiment_process WHERE process_no='TWF-PR-ATT-001' AND deleted=0 LIMIT 1);
SET @process_att_02 := (SELECT id FROM experiment_process WHERE process_no='TWF-PR-ATT-002' AND deleted=0 LIMIT 1);
SET @process_att_03 := (SELECT id FROM experiment_process WHERE process_no='TWF-PR-ATT-003' AND deleted=0 LIMIT 1);
SET @process_att_04 := (SELECT id FROM experiment_process WHERE process_no='TWF-PR-ATT-004' AND deleted=0 LIMIT 1);

INSERT INTO experiment_attendance
  (process_id,student_id,check_in_at,check_out_at,status,source,managed_reason,created_at,updated_at,created_by,updated_by,deleted)
SELECT process_id,student_id,check_in_at,NULL,'present',source,managed_reason,NOW(),NOW(),student_id,@demo_operator_id,0
FROM (
  SELECT @process_att_01 process_id,@student01_id student_id,DATE_SUB(NOW(),INTERVAL 12 MINUTE) check_in_at,'geo' source,'演示定位签到' managed_reason
  UNION ALL SELECT @process_att_02,@student02_id,DATE_SUB(NOW(),INTERVAL 9 MINUTE),'manual','演示教师确认签到'
) rows_to_insert
WHERE process_id IS NOT NULL AND student_id IS NOT NULL
ON DUPLICATE KEY UPDATE
  check_in_at=VALUES(check_in_at),
  status='present',
  source=VALUES(source),
  managed_reason=VALUES(managed_reason),
  deleted=0,
  updated_at=NOW(),
  updated_by=VALUES(updated_by);

INSERT INTO message_notice
  (receiver_id,title,content,notice_type,related_biz_type,related_biz_id,action_url,start_time,end_time,status,read_flag,created_at)
SELECT receiver_id,'实验定位签到通知',
       CONCAT('请在 ',DATE_FORMAT(DATE_SUB(NOW(),INTERVAL 20 MINUTE),'%Y-%m-%d %H:%i'),' 至 ',DATE_FORMAT(DATE_ADD(NOW(),INTERVAL 40 MINUTE),'%H:%i'),' 完成《定位签到与实验准备检查》定位签到'),
       'teaching_attendance','experiment_process',process_id,CONCAT('/teaching/process/',process_id),
       DATE_SUB(NOW(),INTERVAL 20 MINUTE),DATE_ADD(NOW(),INTERVAL 40 MINUTE),'active',read_flag,NOW()
FROM (
  SELECT @student01_id receiver_id,@process_att_01 process_id,1 read_flag
  UNION ALL SELECT @student02_id,@process_att_02,1
  UNION ALL SELECT @student03_id,@process_att_03,0
  UNION ALL SELECT @student04_id,@process_att_04,0
) rows_to_insert
WHERE receiver_id IS NOT NULL AND process_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM message_notice existing
    WHERE existing.receiver_id=rows_to_insert.receiver_id
      AND existing.notice_type='teaching_attendance'
      AND existing.related_biz_type='experiment_process'
      AND existing.related_biz_id=rows_to_insert.process_id
      AND existing.status='active'
  );

INSERT INTO experiment_submission
  (task_id,student_id,content,file_id,score,status,submitted_at,current_version,is_late,returned_at,returned_by,return_comment,review_comment,created_at,updated_at,created_by,updated_by,deleted)
SELECT task_id,student_id,content,NULL,score,status,submitted_at,1,is_late,NULL,NULL,NULL,review_comment,NOW(),NOW(),student_id,@demo_operator_id,0
FROM (
  SELECT @task_report_id task_id,@student01_id student_id,'已提交需求分析报告，包含学生端与教师端流程线。' content,NULL score,'submitted' status,DATE_SUB(NOW(),INTERVAL 30 HOUR) submitted_at,0 is_late,NULL review_comment
  UNION ALL SELECT @task_report_id,@student02_id,'补交版本：增加了签到与报告附件说明。',NULL,'late_submitted',DATE_SUB(NOW(),INTERVAL 5 HOUR),1,NULL
  UNION ALL SELECT @task_report_id,@student03_id,'已完成角色权限矩阵与页面截图说明。',NULL,'reviewing',DATE_SUB(NOW(),INTERVAL 3 HOUR),0,NULL
  UNION ALL SELECT @task_closed_id,@student01_id,'显微观察实验报告已完成。',92.00,'reviewed',DATE_SUB(NOW(),INTERVAL 3 DAY),0,'过程记录清晰，结论完整。'
  UNION ALL SELECT @task_closed_id,@student02_id,'显微观察实验报告已完成，附数据表。',86.00,'reviewed',DATE_SUB(NOW(),INTERVAL 3 DAY),0,'数据记录较完整，讨论部分可继续展开。'
) rows_to_insert
WHERE task_id IS NOT NULL AND student_id IS NOT NULL
ON DUPLICATE KEY UPDATE
  content=VALUES(content),
  score=VALUES(score),
  status=VALUES(status),
  submitted_at=VALUES(submitted_at),
  is_late=VALUES(is_late),
  review_comment=VALUES(review_comment),
  deleted=0,
  updated_at=NOW(),
  updated_by=VALUES(updated_by);

INSERT INTO experiment_process_log
  (process_id,operator_id,action_type,content,created_at,updated_at,created_by,updated_by,deleted)
SELECT process_id,@demo_operator_id,action_type,content,created_at,NOW(),@demo_operator_id,@demo_operator_id,0
FROM (
  SELECT @process_att_01 process_id,'attendance_request' action_type,'教师发起定位签到通知' content,DATE_SUB(NOW(),INTERVAL 20 MINUTE) created_at
  UNION ALL SELECT @process_att_01,'attendance','学生定位签到，经纬度=28.1780,112.9390，精度约35米',DATE_SUB(NOW(),INTERVAL 12 MINUTE)
  UNION ALL SELECT @process_att_02,'attendance_request','教师发起定位签到通知',DATE_SUB(NOW(),INTERVAL 20 MINUTE)
  UNION ALL SELECT @process_att_02,'attendance','教师确认学生已到场',DATE_SUB(NOW(),INTERVAL 9 MINUTE)
  UNION ALL SELECT @process_att_03,'attendance_request','教师发起定位签到通知',DATE_SUB(NOW(),INTERVAL 20 MINUTE)
  UNION ALL SELECT @process_att_04,'attendance_request','教师发起定位签到通知',DATE_SUB(NOW(),INTERVAL 20 MINUTE)
) rows_to_insert
WHERE process_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM experiment_process_log existing
    WHERE existing.process_id=rows_to_insert.process_id
      AND existing.action_type=rows_to_insert.action_type
      AND existing.content=rows_to_insert.content
      AND existing.deleted=0
  );

SELECT 'teacher_workflow_course' AS data_type,COUNT(*) AS row_count
FROM course WHERE course_code='TEACH-WORKFLOW-2026' AND deleted=0
UNION ALL
SELECT 'teacher_workflow_tasks',COUNT(*) FROM experiment_task WHERE task_no LIKE 'TWF-20260715-%' AND deleted=0
UNION ALL
SELECT 'teacher_workflow_processes',COUNT(*) FROM experiment_process WHERE process_no LIKE 'TWF-PR-%' AND deleted=0
UNION ALL
SELECT 'teacher_workflow_attendance',COUNT(*) FROM experiment_attendance WHERE process_id IN (@process_att_01,@process_att_02,@process_att_03,@process_att_04) AND deleted=0
UNION ALL
SELECT 'teacher_workflow_submissions',COUNT(*) FROM experiment_submission WHERE task_id IN (@task_report_id,@task_closed_id) AND deleted=0;
