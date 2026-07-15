-- 智慧实验室教学管理模块演示数据
-- 适用范围：本地演示、答辩展示、功能验收。
-- 安全约束：仅 INSERT；不删除、不清空、不修改既有业务记录；可重复执行。
-- 前置条件见 database/demo/README.md。
SET NAMES utf8mb4;

SET NAMES utf8mb4;
START TRANSACTION;

-- ============================================================
-- 1. 依赖解析：标准角色、教学权限、开放实验室和三台同室可用设备
-- ============================================================

SET @demo_required_role_count := (
  SELECT COUNT(DISTINCT role_code)
  FROM sys_role
  WHERE role_code IN ('ROLE_ADMIN','ROLE_TEACHER','ROLE_STUDENT','ROLE_LAB_MANAGER')
    AND status='enabled' AND deleted=0
);

SET @demo_required_permission_count := (
  SELECT COUNT(DISTINCT permission_code)
  FROM sys_permission
  WHERE permission_code IN (
    'teaching:view','teaching:task:view','teaching:task:manage',
    'teaching:submission:view','teaching:submission:submit',
    'teaching:review:manage','teaching:reservation:approve',
    'teaching:process:view','teaching:process:start','teaching:statistics:view'
  ) AND status='enabled' AND deleted=0
);

SET @demo_required_role_binding_count := (
  SELECT COUNT(DISTINCT CONCAT(r.role_code,':',p.permission_code))
  FROM sys_role_permission rp
  JOIN sys_role r ON r.id=rp.role_id AND r.deleted=0
  JOIN sys_permission p ON p.id=rp.permission_id AND p.deleted=0
  WHERE (r.role_code='ROLE_ADMIN' AND p.permission_code='teaching:statistics:view')
     OR (r.role_code='ROLE_TEACHER' AND p.permission_code='teaching:task:manage')
     OR (r.role_code='ROLE_STUDENT' AND p.permission_code='teaching:submission:submit')
     OR (r.role_code='ROLE_LAB_MANAGER' AND p.permission_code='teaching:reservation:approve')
);

SET @demo_room_id := (
  SELECT r.id
  FROM lab_room r
  JOIN sys_user manager_user
    ON manager_user.id=r.manager_id
   AND manager_user.status='enabled'
   AND manager_user.deleted=0
  JOIN sys_user_role manager_user_role ON manager_user_role.user_id=manager_user.id
  JOIN sys_role manager_role
    ON manager_role.id=manager_user_role.role_id
   AND manager_role.role_code IN ('ROLE_LAB_MANAGER','ROLE_ADMIN')
   AND manager_role.status='enabled'
   AND manager_role.deleted=0
  JOIN lab_equipment e
    ON e.room_id=r.id
   AND e.status='available'
   AND e.deleted=0
  WHERE r.open_status='open' AND r.capacity>=3 AND r.deleted=0
  GROUP BY r.id
  HAVING COUNT(e.id)>=3
  ORDER BY
    MAX(e.equipment_type='microscope' OR e.name LIKE '%显微镜%') DESC,
    MAX(e.equipment_type='centrifuge' OR e.name LIKE '%离心机%') DESC,
    MAX(e.equipment_type='computer' OR e.name LIKE '%工作站%') DESC,
    r.id
  LIMIT 1
);

SET @demo_room_manager_id := (
  SELECT manager_id FROM lab_room WHERE id=@demo_room_id AND deleted=0
);

SET @demo_panorama_equipment_id := COALESCE(
  (
    SELECT id FROM lab_equipment
    WHERE room_id=@demo_room_id AND status='available' AND deleted=0
      AND (equipment_type='microscope' OR name LIKE '%显微镜%')
    ORDER BY (qr_token IS NOT NULL) DESC,id LIMIT 1
  ),
  (
    SELECT id FROM lab_equipment
    WHERE room_id=@demo_room_id AND status='available' AND deleted=0
    ORDER BY id LIMIT 1
  )
);

SET @demo_qr_equipment_id := COALESCE(
  (
    SELECT id FROM lab_equipment
    WHERE room_id=@demo_room_id AND status='available' AND deleted=0
      AND id<>@demo_panorama_equipment_id
      AND qr_token IS NOT NULL
      AND (equipment_type='centrifuge' OR name LIKE '%离心机%')
    ORDER BY id LIMIT 1
  ),
  (
    SELECT id FROM lab_equipment
    WHERE room_id=@demo_room_id AND status='available' AND deleted=0
      AND id<>@demo_panorama_equipment_id
    ORDER BY (qr_token IS NOT NULL) DESC,id LIMIT 1
  )
);

SET @demo_manual_equipment_id := COALESCE(
  (
    SELECT id FROM lab_equipment
    WHERE room_id=@demo_room_id AND status='available' AND deleted=0
      AND id NOT IN (@demo_panorama_equipment_id,@demo_qr_equipment_id)
      AND (equipment_type='computer' OR name LIKE '%工作站%')
    ORDER BY id LIMIT 1
  ),
  (
    SELECT id FROM lab_equipment
    WHERE room_id=@demo_room_id AND status='available' AND deleted=0
      AND id NOT IN (@demo_panorama_equipment_id,@demo_qr_equipment_id)
    ORDER BY id LIMIT 1
  )
);

SET @demo_base_ready := IF(
  @demo_required_role_count=4
  AND @demo_required_permission_count=10
  AND @demo_required_role_binding_count=4
  AND @demo_room_id IS NOT NULL
  AND @demo_room_manager_id IS NOT NULL
  AND @demo_panorama_equipment_id IS NOT NULL
  AND @demo_qr_equipment_id IS NOT NULL
  AND @demo_manual_equipment_id IS NOT NULL,
  1,0
);

SELECT
  IF(@demo_base_ready=1,'READY','NOT_READY') AS dependency_status,
  @demo_required_role_count AS standard_role_count,
  @demo_required_permission_count AS teaching_permission_count,
  @demo_required_role_binding_count AS role_permission_check_count,
  @demo_room_id AS selected_room_id,
  @demo_room_manager_id AS selected_room_manager_id,
  @demo_panorama_equipment_id AS panorama_equipment_id,
  @demo_qr_equipment_id AS qr_equipment_id,
  @demo_manual_equipment_id AS manual_equipment_id;

-- ============================================================
-- 2. 演示账号：字段和 BCrypt 哈希来自项目现有用户体系及标准 seed
--    本地演示密码统一为 123456；生产环境禁止执行本文件。
-- ============================================================

SET @demo_password_hash := '$2a$10$YJtHrFDZQR5hJTsHA.wUIOaCyrTRZPgwpLaKDbb/dKtFxmtBtd6zW';

INSERT IGNORE INTO sys_user
  (username,password,real_name,phone,email,dept,user_type,status,
   created_at,updated_at,created_by,updated_by,deleted)
SELECT account.username,@demo_password_hash,account.real_name,NULL,account.email,
       '智慧实验教学演示中心',account.user_type,'enabled',NOW(),NOW(),NULL,NULL,0
FROM (
  SELECT 'teaching_demo_admin' username,'演示管理员' real_name,'teaching-demo-admin@example.invalid' email,'admin' user_type
  UNION ALL SELECT 'teaching_demo_teacher','演示教师','teaching-demo-teacher@example.invalid','teacher'
  UNION ALL SELECT 'teaching_demo_student01','演示学生01','teaching-demo-student01@example.invalid','student'
  UNION ALL SELECT 'teaching_demo_student02','演示学生02','teaching-demo-student02@example.invalid','student'
  UNION ALL SELECT 'teaching_demo_student03','演示学生03','teaching-demo-student03@example.invalid','student'
  UNION ALL SELECT 'teaching_demo_lab_manager','演示实验室管理员','teaching-demo-lab-manager@example.invalid','manager'
) account
WHERE @demo_base_ready=1;

INSERT IGNORE INTO sys_user_role(user_id,role_id,created_at)
SELECT u.id,r.id,NOW()
FROM (
  SELECT 'teaching_demo_admin' username,'ROLE_ADMIN' role_code
  UNION ALL SELECT 'teaching_demo_teacher','ROLE_TEACHER'
  UNION ALL SELECT 'teaching_demo_student01','ROLE_STUDENT'
  UNION ALL SELECT 'teaching_demo_student02','ROLE_STUDENT'
  UNION ALL SELECT 'teaching_demo_student03','ROLE_STUDENT'
  UNION ALL SELECT 'teaching_demo_lab_manager','ROLE_LAB_MANAGER'
) mapping
JOIN sys_user u ON u.username=mapping.username AND u.status='enabled' AND u.deleted=0
JOIN sys_role r ON r.role_code=mapping.role_code AND r.status='enabled' AND r.deleted=0
WHERE @demo_base_ready=1;

SET @demo_admin_id := (SELECT id FROM sys_user WHERE username='teaching_demo_admin' AND deleted=0 LIMIT 1);
SET @demo_teacher_id := (SELECT id FROM sys_user WHERE username='teaching_demo_teacher' AND deleted=0 LIMIT 1);
SET @demo_student01_id := (SELECT id FROM sys_user WHERE username='teaching_demo_student01' AND deleted=0 LIMIT 1);
SET @demo_student02_id := (SELECT id FROM sys_user WHERE username='teaching_demo_student02' AND deleted=0 LIMIT 1);
SET @demo_student03_id := (SELECT id FROM sys_user WHERE username='teaching_demo_student03' AND deleted=0 LIMIT 1);
SET @demo_lab_manager_id := (SELECT id FROM sys_user WHERE username='teaching_demo_lab_manager' AND deleted=0 LIMIT 1);

SET @demo_ready := IF(
  @demo_base_ready=1
  AND @demo_admin_id IS NOT NULL
  AND @demo_teacher_id IS NOT NULL
  AND @demo_student01_id IS NOT NULL
  AND @demo_student02_id IS NOT NULL
  AND @demo_student03_id IS NOT NULL
  AND @demo_lab_manager_id IS NOT NULL,
  1,0
);

-- 演示时间轴：预约日取执行脚本前一天，保证 14:00-16:00 已经发生。
SET @demo_day := DATE_SUB(CURDATE(),INTERVAL 1 DAY);
SET @demo_created_at := TIMESTAMP(DATE_SUB(@demo_day,INTERVAL 14 DAY),'09:00:00');
SET @demo_reservation_start := TIMESTAMP(@demo_day,'14:00:00');
SET @demo_process_start := TIMESTAMP(@demo_day,'14:10:00');
SET @demo_attendance_time := TIMESTAMP(@demo_day,'14:12:00');
SET @demo_equipment_start := TIMESTAMP(@demo_day,'14:20:00');
SET @demo_process_end := TIMESTAMP(@demo_day,'15:40:00');
SET @demo_reservation_end := TIMESTAMP(@demo_day,'16:00:00');
SET @demo_review_time := TIMESTAMP(@demo_day,'17:00:00');

-- ============================================================
-- 3. 课程、班级和学生关系
-- ============================================================

INSERT IGNORE INTO course
  (course_code,name,teacher_id,semester,status,created_at,updated_at,created_by,updated_by,deleted)
SELECT 'TEACH-DEMO-COURSE-001','智慧实验教学演示课程',@demo_teacher_id,
       '智慧实验教学演示学期','active',@demo_created_at,@demo_created_at,@demo_teacher_id,@demo_teacher_id,0
WHERE @demo_ready=1;

INSERT IGNORE INTO teaching_class
  (class_code,class_name,grade,major,status,created_at,updated_at,created_by,updated_by,deleted)
SELECT 'TEACH-DEMO-CLASS-2401','软件工程2401演示班','2024级','软件工程（演示）','enabled',
       @demo_created_at,@demo_created_at,@demo_teacher_id,@demo_teacher_id,0
WHERE @demo_ready=1;

SET @demo_course_id := (SELECT id FROM course WHERE course_code='TEACH-DEMO-COURSE-001' AND deleted=0 LIMIT 1);
SET @demo_class_id := (SELECT id FROM teaching_class WHERE class_code='TEACH-DEMO-CLASS-2401' AND deleted=0 LIMIT 1);

INSERT IGNORE INTO course_class
  (course_id,class_id,status,created_at,updated_at,created_by,updated_by,deleted)
SELECT @demo_course_id,@demo_class_id,'active',@demo_created_at,@demo_created_at,@demo_teacher_id,@demo_teacher_id,0
WHERE @demo_ready=1 AND @demo_course_id IS NOT NULL AND @demo_class_id IS NOT NULL;

INSERT IGNORE INTO student_class
  (class_id,student_id,joined_at,left_at,status,created_at,updated_at,created_by,updated_by,deleted)
SELECT @demo_class_id,student.id,DATE_SUB(@demo_day,INTERVAL 30 DAY),NULL,'active',
       @demo_created_at,@demo_created_at,@demo_teacher_id,@demo_teacher_id,0
FROM (
  SELECT @demo_student01_id id
  UNION ALL SELECT @demo_student02_id
  UNION ALL SELECT @demo_student03_id
) student
WHERE @demo_ready=1
  AND NOT EXISTS (
    SELECT 1 FROM student_class existing
    WHERE existing.class_id=@demo_class_id
      AND existing.student_id=student.id
      AND existing.deleted=0
  );

-- ============================================================
-- 4. 两个实验任务：进行中、已关闭
-- ============================================================

INSERT IGNORE INTO experiment_task
  (task_no,course_id,title,room_id,content,deadline,total_score,status,
   published_at,closed_at,archived_at,version,created_at,updated_at,created_by,updated_by,deleted)
SELECT task.task_no,@demo_course_id,task.title,@demo_room_id,task.content,task.deadline,100.00,
       task.status,task.published_at,task.closed_at,NULL,0,@demo_created_at,@demo_created_at,
       @demo_teacher_id,@demo_teacher_id,0
FROM (
  SELECT
    'TEACH-DEMO-TASK-001' task_no,
    '演示任务一：智能设备协同实验' title,
    '教学演示任务：完成签到、显微观察、离心处理、设备扫码和全景热点操作。' content,
    TIMESTAMP(DATE_ADD(CURDATE(),INTERVAL 7 DAY),'23:59:59') deadline,
    'in_progress' status,
    TIMESTAMP(DATE_SUB(@demo_day,INTERVAL 2 DAY),'09:00:00') published_at,
    NULL closed_at
  UNION ALL
  SELECT
    'TEACH-DEMO-TASK-002',
    '演示任务二：实验数据分析与报告',
    '教学演示任务：整理实验数据，形成规范报告并完成教师批阅。',
    TIMESTAMP(@demo_day,'16:00:00'),
    'closed',
    TIMESTAMP(DATE_SUB(@demo_day,INTERVAL 10 DAY),'09:00:00'),
    TIMESTAMP(@demo_day,'16:30:00')
) task
WHERE @demo_ready=1 AND @demo_course_id IS NOT NULL;

SET @demo_task_running_id := (SELECT id FROM experiment_task WHERE task_no='TEACH-DEMO-TASK-001' AND deleted=0 LIMIT 1);
SET @demo_task_closed_id := (SELECT id FROM experiment_task WHERE task_no='TEACH-DEMO-TASK-002' AND deleted=0 LIMIT 1);

INSERT IGNORE INTO experiment_task_equipment
  (task_id,equipment_id,equipment_type,required_quantity,remark,
   created_at,updated_at,created_by,updated_by,deleted)
SELECT @demo_task_running_id,e.id,e.equipment_type,1,
       CONCAT('教学演示设备需求：',e.name),@demo_created_at,@demo_created_at,@demo_teacher_id,@demo_teacher_id,0
FROM lab_equipment e
WHERE @demo_ready=1
  AND e.id IN (@demo_panorama_equipment_id,@demo_qr_equipment_id,@demo_manual_equipment_id)
  AND NOT EXISTS (
    SELECT 1 FROM experiment_task_equipment existing
    WHERE existing.task_id=@demo_task_running_id
      AND existing.equipment_id=e.id
      AND existing.deleted=0
  );

-- ============================================================
-- 5. 普通场地预约 + 教学预约 + 预约设备
-- ============================================================

INSERT IGNORE INTO room_reservation
  (reservation_no,room_id,applicant_id,purpose,start_time,end_time,participant_count,status,
   approve_user_id,approve_time,reject_reason,cancel_reason,
   created_at,updated_at,created_by,updated_by,deleted)
SELECT 'ROOM-TEACH-DEMO-001',@demo_room_id,@demo_teacher_id,
       '智慧实验教学演示课程场地预约',@demo_reservation_start,@demo_reservation_end,3,'approved',
       @demo_room_manager_id,TIMESTAMP(DATE_SUB(@demo_day,INTERVAL 2 DAY),'10:00:00'),NULL,NULL,
       @demo_created_at,@demo_created_at,@demo_teacher_id,@demo_teacher_id,0
WHERE @demo_ready=1;

SET @demo_room_reservation_id := (
  SELECT id FROM room_reservation WHERE reservation_no='ROOM-TEACH-DEMO-001' AND deleted=0 LIMIT 1
);

INSERT IGNORE INTO experiment_reservation
  (reservation_no,task_id,teacher_id,class_id,room_id,room_reservation_id,start_time,end_time,
   student_count,status,apply_reason,approve_user_id,approve_time,approve_comment,version,
   created_at,updated_at,created_by,updated_by,deleted)
SELECT 'TEACH-DEMO-RES-001',@demo_task_running_id,@demo_teacher_id,@demo_class_id,@demo_room_id,
       @demo_room_reservation_id,@demo_reservation_start,@demo_reservation_end,3,'approved',
       '智慧实验教学完整链路演示申请',@demo_room_manager_id,
       TIMESTAMP(DATE_SUB(@demo_day,INTERVAL 2 DAY),'10:05:00'),'演示预约审批通过',0,
       @demo_created_at,@demo_created_at,@demo_teacher_id,@demo_teacher_id,0
WHERE @demo_ready=1 AND @demo_room_reservation_id IS NOT NULL;

SET @demo_reservation_id := (
  SELECT id FROM experiment_reservation WHERE reservation_no='TEACH-DEMO-RES-001' AND deleted=0 LIMIT 1
);

INSERT IGNORE INTO reservation_equipment
  (reservation_id,equipment_id,quantity,created_at,updated_at,created_by,updated_by,deleted)
SELECT @demo_reservation_id,e.id,1,@demo_created_at,@demo_created_at,@demo_teacher_id,@demo_teacher_id,0
FROM lab_equipment e
WHERE @demo_ready=1
  AND e.id IN (@demo_panorama_equipment_id,@demo_qr_equipment_id,@demo_manual_equipment_id);

-- ============================================================
-- 6. 学生级实验过程：RUNNING、COMPLETED、NOT_STARTED
-- ============================================================

INSERT IGNORE INTO experiment_process
  (process_no,task_id,class_id,student_id,room_id,reservation_id,start_time,end_time,
   actual_start_time,actual_end_time,status,remark,version,
   created_at,updated_at,created_by,updated_by,deleted)
SELECT process.process_no,@demo_task_running_id,@demo_class_id,process.student_id,@demo_room_id,
       @demo_reservation_id,@demo_reservation_start,@demo_reservation_end,
       process.actual_start_time,process.actual_end_time,process.status,process.remark,0,
       @demo_created_at,@demo_created_at,process.student_id,process.student_id,0
FROM (
  SELECT 'TEACH-DEMO-PROCESS-001' process_no,@demo_student01_id student_id,
         @demo_process_start actual_start_time,NULL actual_end_time,'running' status,
         '演示学生01正在进行实验' remark
  UNION ALL
  SELECT 'TEACH-DEMO-PROCESS-002',@demo_student02_id,@demo_process_start,@demo_process_end,
         'completed','演示学生02已完成实验'
  UNION ALL
  SELECT 'TEACH-DEMO-PROCESS-003',@demo_student03_id,NULL,NULL,
         'not_started','演示学生03尚未开始实验，设备仅人工预分配'
) process
WHERE @demo_ready=1 AND @demo_reservation_id IS NOT NULL;

SET @demo_process_running_id := (SELECT id FROM experiment_process WHERE process_no='TEACH-DEMO-PROCESS-001' AND deleted=0 LIMIT 1);
SET @demo_process_completed_id := (SELECT id FROM experiment_process WHERE process_no='TEACH-DEMO-PROCESS-002' AND deleted=0 LIMIT 1);
SET @demo_process_not_started_id := (SELECT id FROM experiment_process WHERE process_no='TEACH-DEMO-PROCESS-003' AND deleted=0 LIMIT 1);

INSERT IGNORE INTO experiment_attendance
  (process_id,student_id,check_in_at,check_out_at,status,source,managed_reason,
   created_at,updated_at,created_by,updated_by,deleted)
SELECT attendance.process_id,attendance.student_id,attendance.check_in_at,attendance.check_out_at,
       attendance.status,attendance.source,attendance.managed_reason,
       @demo_created_at,@demo_created_at,attendance.student_id,attendance.student_id,0
FROM (
  SELECT @demo_process_running_id process_id,@demo_student01_id student_id,
         @demo_attendance_time check_in_at,NULL check_out_at,'present' status,'manual' source,
         '教学演示签到' managed_reason
  UNION ALL
  SELECT @demo_process_completed_id,@demo_student02_id,@demo_attendance_time,@demo_process_end,
         'present','qr','教学演示扫码签到与签退'
  UNION ALL
  SELECT @demo_process_not_started_id,@demo_student03_id,NULL,NULL,
         'pending','manual','教学演示待签到'
) attendance
WHERE @demo_ready=1
  AND NOT EXISTS (
    SELECT 1 FROM experiment_attendance existing
    WHERE existing.process_id=attendance.process_id
      AND existing.student_id=attendance.student_id
      AND existing.deleted=0
  );

INSERT IGNORE INTO experiment_process_equipment
  (process_id,equipment_id,user_id,borrow_id,quantity,status,usage_source,
   allocated_at,actual_return_at,remark,created_at,updated_at,created_by,updated_by,deleted)
SELECT equipment_usage.process_id,equipment_usage.equipment_id,equipment_usage.user_id,NULL,1,
       equipment_usage.status,equipment_usage.usage_source,
       equipment_usage.allocated_at,equipment_usage.actual_return_at,equipment_usage.remark,
       @demo_created_at,@demo_created_at,equipment_usage.user_id,equipment_usage.user_id,0
FROM (
  SELECT @demo_process_running_id process_id,@demo_panorama_equipment_id equipment_id,
         @demo_student01_id user_id,'in_use' status,'panorama' usage_source,
         @demo_equipment_start allocated_at,NULL actual_return_at,
         '演示学生01通过3D全景热点开始使用设备' remark
  UNION ALL
  SELECT @demo_process_completed_id,@demo_qr_equipment_id,@demo_student02_id,
         'completed','qr',@demo_equipment_start,@demo_process_end,
         '演示学生02通过二维码完成设备使用'
  UNION ALL
  SELECT @demo_process_not_started_id,@demo_manual_equipment_id,@demo_student03_id,
         'allocated','manual',NULL,NULL,
         '演示学生03人工预分配设备；实验未开始，不计实际使用时间'
) equipment_usage
WHERE @demo_ready=1;

-- ============================================================
-- 7. 过程日志：开始、签到、二维码、全景、完成
-- ============================================================

INSERT IGNORE INTO experiment_process_log
  (process_id,operator_id,action_type,content,created_at,updated_at,created_by,updated_by,deleted)
SELECT log.process_id,log.operator_id,log.action_type,log.content,log.event_time,log.event_time,
       log.operator_id,log.operator_id,0
FROM (
  SELECT @demo_process_running_id process_id,@demo_student01_id operator_id,'start' action_type,
         '演示学生01开始实验' content,@demo_process_start event_time
  UNION ALL
  SELECT @demo_process_running_id,@demo_student01_id,'attendance','演示学生01完成签到',@demo_attendance_time
  UNION ALL
  SELECT @demo_process_running_id,@demo_student01_id,'PANORAMA_EQUIPMENT_START',
         '演示学生01通过3D全景热点使用显微设备',@demo_equipment_start
  UNION ALL
  SELECT @demo_process_completed_id,@demo_student02_id,'start','演示学生02开始实验',@demo_process_start
  UNION ALL
  SELECT @demo_process_completed_id,@demo_student02_id,'attendance','演示学生02完成扫码签到',@demo_attendance_time
  UNION ALL
  SELECT @demo_process_completed_id,@demo_student02_id,'QR_EQUIPMENT_START',
         '演示学生02通过二维码开始使用离心设备',@demo_equipment_start
  UNION ALL
  SELECT @demo_process_completed_id,@demo_student02_id,'finish','演示学生02完成实验',@demo_process_end
  UNION ALL
  SELECT @demo_process_not_started_id,@demo_teacher_id,'equipment_allocated',
         '演示教师为学生03人工预分配设备',TIMESTAMP(@demo_day,'13:50:00')
) log
WHERE @demo_ready=1
  AND NOT EXISTS (
    SELECT 1 FROM experiment_process_log existing
    WHERE existing.process_id=log.process_id
      AND existing.action_type=log.action_type
      AND existing.content=log.content
      AND existing.deleted=0
  );

-- ============================================================
-- 8. 报告提交：当前状态覆盖 submitted、returned、resubmitted；
--    已关闭任务中的三份报告进入 reviewed 并产生 85、92、78 分。
-- ============================================================

INSERT IGNORE INTO experiment_submission
  (task_id,student_id,content,file_id,score,status,submitted_at,current_version,is_late,
   returned_at,returned_by,return_comment,review_comment,
   created_at,updated_at,created_by,updated_by,deleted)
SELECT submission.task_id,submission.student_id,submission.content,NULL,submission.score,
       submission.status,submission.submitted_at,submission.current_version,submission.is_late,
       submission.returned_at,submission.returned_by,submission.return_comment,submission.review_comment,
       @demo_created_at,@demo_created_at,submission.student_id,submission.updated_by,0
FROM (
  SELECT @demo_task_running_id task_id,@demo_student01_id student_id,
         '演示学生01实验报告：已完成显微观察和全景设备操作。' content,
         NULL score,'submitted' status,TIMESTAMP(@demo_day,'16:20:00') submitted_at,
         1 current_version,0 is_late,NULL returned_at,NULL returned_by,NULL return_comment,
         NULL review_comment,@demo_student01_id updated_by
  UNION ALL
  SELECT @demo_task_running_id,@demo_student02_id,
         '演示学生02实验报告初稿：离心实验数据尚需补充。',
         NULL,'returned',TIMESTAMP(@demo_day,'16:22:00'),1,0,
         TIMESTAMP(@demo_day,'16:45:00'),@demo_teacher_id,'演示退回：请补充离心参数和结果分析。',
         NULL,@demo_teacher_id
  UNION ALL
  SELECT @demo_task_running_id,@demo_student03_id,
         '演示学生03实验报告第二版：已根据意见补充实验准备说明。',
         NULL,'resubmitted',TIMESTAMP(CURDATE(),'10:00:00'),2,0,
         NULL,NULL,NULL,NULL,@demo_student03_id
  UNION ALL
  SELECT @demo_task_closed_id,@demo_student01_id,
         '演示学生01已完成任务二数据分析报告。',
         85.00,'reviewed',TIMESTAMP(@demo_day,'16:10:00'),1,0,
         NULL,NULL,NULL,'结构完整，分析较充分。',@demo_teacher_id
  UNION ALL
  SELECT @demo_task_closed_id,@demo_student02_id,
         '演示学生02已完成任务二数据分析报告。',
         92.00,'reviewed',TIMESTAMP(@demo_day,'16:12:00'),1,0,
         NULL,NULL,NULL,'数据准确，结论清晰。',@demo_teacher_id
  UNION ALL
  SELECT @demo_task_closed_id,@demo_student03_id,
         '演示学生03已完成任务二数据分析报告。',
         78.00,'reviewed',TIMESTAMP(@demo_day,'16:14:00'),1,0,
         NULL,NULL,NULL,'基本完成要求，建议加强讨论。',@demo_teacher_id
) submission
WHERE @demo_ready=1;

SET @demo_submission_running_01 := (
  SELECT id FROM experiment_submission WHERE task_id=@demo_task_running_id AND student_id=@demo_student01_id AND deleted=0 LIMIT 1
);
SET @demo_submission_running_02 := (
  SELECT id FROM experiment_submission WHERE task_id=@demo_task_running_id AND student_id=@demo_student02_id AND deleted=0 LIMIT 1
);
SET @demo_submission_running_03 := (
  SELECT id FROM experiment_submission WHERE task_id=@demo_task_running_id AND student_id=@demo_student03_id AND deleted=0 LIMIT 1
);
SET @demo_submission_closed_01 := (
  SELECT id FROM experiment_submission WHERE task_id=@demo_task_closed_id AND student_id=@demo_student01_id AND deleted=0 LIMIT 1
);
SET @demo_submission_closed_02 := (
  SELECT id FROM experiment_submission WHERE task_id=@demo_task_closed_id AND student_id=@demo_student02_id AND deleted=0 LIMIT 1
);
SET @demo_submission_closed_03 := (
  SELECT id FROM experiment_submission WHERE task_id=@demo_task_closed_id AND student_id=@demo_student03_id AND deleted=0 LIMIT 1
);

INSERT IGNORE INTO submission_history
  (submission_id,version_no,content,status,submitted_at,is_late,
   created_at,updated_at,created_by,updated_by,deleted)
SELECT history.submission_id,history.version_no,history.content,history.status,
       history.submitted_at,history.is_late,@demo_created_at,@demo_created_at,
       history.student_id,history.student_id,0
FROM (
  SELECT @demo_submission_running_01 submission_id,1 version_no,
         '演示学生01实验报告：已完成显微观察和全景设备操作。' content,
         'submitted' status,TIMESTAMP(@demo_day,'16:20:00') submitted_at,0 is_late,@demo_student01_id student_id
  UNION ALL
  SELECT @demo_submission_running_02,1,'演示学生02实验报告初稿：离心实验数据尚需补充。',
         'submitted',TIMESTAMP(@demo_day,'16:22:00'),0,@demo_student02_id
  UNION ALL
  SELECT @demo_submission_running_03,1,'演示学生03实验报告第一版：实验准备说明不完整。',
         'submitted',TIMESTAMP(@demo_day,'16:24:00'),0,@demo_student03_id
  UNION ALL
  SELECT @demo_submission_running_03,2,'演示学生03实验报告第二版：已根据意见补充实验准备说明。',
         'resubmitted',TIMESTAMP(CURDATE(),'10:00:00'),0,@demo_student03_id
  UNION ALL
  SELECT @demo_submission_closed_01,1,'演示学生01已完成任务二数据分析报告。',
         'submitted',TIMESTAMP(@demo_day,'16:10:00'),0,@demo_student01_id
  UNION ALL
  SELECT @demo_submission_closed_02,1,'演示学生02已完成任务二数据分析报告。',
         'submitted',TIMESTAMP(@demo_day,'16:12:00'),0,@demo_student02_id
  UNION ALL
  SELECT @demo_submission_closed_03,1,'演示学生03已完成任务二数据分析报告。',
         'submitted',TIMESTAMP(@demo_day,'16:14:00'),0,@demo_student03_id
) history
WHERE @demo_ready=1;

-- ============================================================
-- 9. 教师批阅、分项评分和成绩历史
-- ============================================================

INSERT IGNORE INTO experiment_submission_review
  (submission_id,submission_version,reviewer_id,total_score,score,comment,review_status,review_time,
   created_at,updated_at,created_by,updated_by,deleted)
SELECT reviewed.submission_id,1,@demo_teacher_id,100.00,reviewed.score,reviewed.comment,
       'reviewed',@demo_review_time,@demo_review_time,@demo_review_time,@demo_teacher_id,@demo_teacher_id,0
FROM (
  SELECT @demo_submission_closed_01 submission_id,85.00 score,'结构完整，分析较充分。' comment
  UNION ALL SELECT @demo_submission_closed_02,92.00,'数据准确，结论清晰。'
  UNION ALL SELECT @demo_submission_closed_03,78.00,'基本完成要求，建议加强讨论。'
) reviewed
WHERE @demo_ready=1
  AND NOT EXISTS (
    SELECT 1 FROM experiment_submission_review existing
    WHERE existing.submission_id=reviewed.submission_id
      AND existing.submission_version=1
      AND existing.reviewer_id=@demo_teacher_id
      AND existing.review_status='reviewed'
      AND existing.deleted=0
  );

SET @demo_review_01 := (
  SELECT id FROM experiment_submission_review
  WHERE submission_id=@demo_submission_closed_01 AND reviewer_id=@demo_teacher_id
    AND review_status='reviewed' AND deleted=0 ORDER BY id DESC LIMIT 1
);
SET @demo_review_02 := (
  SELECT id FROM experiment_submission_review
  WHERE submission_id=@demo_submission_closed_02 AND reviewer_id=@demo_teacher_id
    AND review_status='reviewed' AND deleted=0 ORDER BY id DESC LIMIT 1
);
SET @demo_review_03 := (
  SELECT id FROM experiment_submission_review
  WHERE submission_id=@demo_submission_closed_03 AND reviewer_id=@demo_teacher_id
    AND review_status='reviewed' AND deleted=0 ORDER BY id DESC LIMIT 1
);

INSERT IGNORE INTO submission_review_item
  (review_id,item_name,max_score,score,comment,sort_order,
   created_at,updated_at,created_by,updated_by,deleted)
SELECT item.review_id,item.item_name,item.max_score,item.score,item.comment,item.sort_order,
       @demo_review_time,@demo_review_time,@demo_teacher_id,@demo_teacher_id,0
FROM (
  SELECT @demo_review_01 review_id,'实验过程与数据' item_name,60.00 max_score,50.00 score,'过程记录完整。' comment,1 sort_order
  UNION ALL SELECT @demo_review_01,'报告规范与分析',40.00,35.00,'分析较充分。',2
  UNION ALL SELECT @demo_review_02,'实验过程与数据',60.00,55.00,'数据准确。',1
  UNION ALL SELECT @demo_review_02,'报告规范与分析',40.00,37.00,'表达清晰。',2
  UNION ALL SELECT @demo_review_03,'实验过程与数据',60.00,45.00,'基本完成实验。',1
  UNION ALL SELECT @demo_review_03,'报告规范与分析',40.00,33.00,'讨论部分可加强。',2
) item
WHERE @demo_ready=1
  AND NOT EXISTS (
    SELECT 1 FROM submission_review_item existing
    WHERE existing.review_id=item.review_id
      AND existing.item_name=item.item_name
      AND existing.deleted=0
  );

INSERT IGNORE INTO score_history
  (submission_id,task_id,student_id,old_score,new_score,old_review_comment,new_review_comment,
   reason,grade_version,changed_by,changed_at,audit_no,
   created_at,updated_at,created_by,updated_by,deleted)
SELECT grade.submission_id,@demo_task_closed_id,grade.student_id,NULL,grade.score,NULL,grade.comment,
       '教学演示初次评分',1,@demo_teacher_id,@demo_review_time,grade.audit_no,
       @demo_review_time,@demo_review_time,@demo_teacher_id,@demo_teacher_id,0
FROM (
  SELECT @demo_submission_closed_01 submission_id,@demo_student01_id student_id,85.00 score,
         '结构完整，分析较充分。' comment,'TEACH-DEMO-SCORE-001' audit_no
  UNION ALL SELECT @demo_submission_closed_02,@demo_student02_id,92.00,
         '数据准确，结论清晰。','TEACH-DEMO-SCORE-002'
  UNION ALL SELECT @demo_submission_closed_03,@demo_student03_id,78.00,
         '基本完成要求，建议加强讨论。','TEACH-DEMO-SCORE-003'
) grade
WHERE @demo_ready=1
  AND NOT EXISTS (
    SELECT 1 FROM score_history existing
    WHERE existing.audit_no=grade.audit_no AND existing.deleted=0
  );

COMMIT;

-- ============================================================
-- 10. 执行结果摘要（只读）
-- ============================================================

SELECT IF(@demo_ready=1,'DEMO_DATA_READY','DEMO_DATA_SKIPPED_CHECK_DEPENDENCIES') AS result;

SELECT 'course' data_type,COUNT(*) row_count
FROM course WHERE course_code='TEACH-DEMO-COURSE-001' AND deleted=0
UNION ALL
SELECT 'class',COUNT(*) FROM teaching_class WHERE class_code='TEACH-DEMO-CLASS-2401' AND deleted=0
UNION ALL
SELECT 'task',COUNT(*) FROM experiment_task WHERE task_no LIKE 'TEACH-DEMO-TASK-%' AND deleted=0
UNION ALL
SELECT 'reservation',COUNT(*) FROM experiment_reservation WHERE reservation_no='TEACH-DEMO-RES-001' AND deleted=0
UNION ALL
SELECT 'process',COUNT(*) FROM experiment_process WHERE process_no LIKE 'TEACH-DEMO-PROCESS-%' AND deleted=0
UNION ALL
SELECT 'submission',COUNT(*) FROM experiment_submission
  WHERE task_id IN (@demo_task_running_id,@demo_task_closed_id) AND deleted=0
UNION ALL
SELECT 'review',COUNT(*) FROM experiment_submission_review
  WHERE submission_id IN (@demo_submission_closed_01,@demo_submission_closed_02,@demo_submission_closed_03) AND deleted=0
UNION ALL
SELECT 'score_history',COUNT(*) FROM score_history WHERE audit_no LIKE 'TEACH-DEMO-SCORE-%' AND deleted=0;
