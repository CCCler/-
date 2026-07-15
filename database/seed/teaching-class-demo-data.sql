-- 教学管理：最小演示班级数据
-- 用途：当 teaching_class 为空时，为“发布实验任务-关联有效班级”提供可选班级。
-- 安全性：仅 INSERT/ON DUPLICATE UPDATE，不删除、不清空，可重复执行。
-- 前置：已执行 database/migration/teaching-management-v1.sql。

SET NAMES utf8mb4;

SET @seed_operator_id := COALESCE(
  (SELECT id FROM sys_user WHERE username='teacher01' AND deleted=0 LIMIT 1),
  (SELECT id FROM sys_user WHERE user_type='teacher' AND deleted=0 ORDER BY id LIMIT 1),
  (SELECT id FROM sys_user WHERE username='admin' AND deleted=0 LIMIT 1),
  1
);

INSERT INTO teaching_class
  (class_code,class_name,grade,major,status,created_at,updated_at,created_by,updated_by,deleted)
VALUES
  ('TEACH-CLASS-2401','软件工程2401班','2024级','软件工程','enabled',NOW(),NOW(),@seed_operator_id,@seed_operator_id,0),
  ('TEACH-CLASS-2402','软件工程2402班','2024级','软件工程','enabled',NOW(),NOW(),@seed_operator_id,@seed_operator_id,0),
  ('TEACH-CLASS-2301','数据科学2301班','2023级','数据科学与大数据技术','enabled',NOW(),NOW(),@seed_operator_id,@seed_operator_id,0)
ON DUPLICATE KEY UPDATE
  class_name=VALUES(class_name),
  grade=VALUES(grade),
  major=VALUES(major),
  status='enabled',
  deleted=0,
  updated_by=VALUES(updated_by),
  updated_at=NOW();

SET @class_2401_id := (SELECT id FROM teaching_class WHERE class_code='TEACH-CLASS-2401' AND deleted=0 LIMIT 1);
SET @class_2402_id := (SELECT id FROM teaching_class WHERE class_code='TEACH-CLASS-2402' AND deleted=0 LIMIT 1);
SET @class_2301_id := (SELECT id FROM teaching_class WHERE class_code='TEACH-CLASS-2301' AND deleted=0 LIMIT 1);

INSERT INTO student_class
  (class_id,student_id,joined_at,left_at,status,created_at,updated_at,created_by,updated_by,deleted)
SELECT mapping.class_id,u.id,NOW(),NULL,'active',NOW(),NOW(),@seed_operator_id,@seed_operator_id,0
FROM (
  SELECT @class_2401_id class_id,'student01' username
  UNION ALL SELECT @class_2401_id,'student02'
  UNION ALL SELECT @class_2402_id,'student03'
  UNION ALL SELECT @class_2301_id,'student04'
) mapping
JOIN sys_user u ON u.username=mapping.username AND u.deleted=0
WHERE mapping.class_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1
    FROM student_class existing
    WHERE existing.class_id=mapping.class_id
      AND existing.student_id=u.id
      AND existing.deleted=0
  );

SELECT 'teaching_class' AS data_type,COUNT(*) AS enabled_count
FROM teaching_class
WHERE status='enabled' AND deleted=0
UNION ALL
SELECT 'student_class',COUNT(*)
FROM student_class
WHERE status='active' AND deleted=0;
