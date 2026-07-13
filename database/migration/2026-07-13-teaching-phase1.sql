-- Teaching management Phase 1 domain schema.
-- Incremental and idempotent: creates new tables only and does not change existing data.

CREATE TABLE IF NOT EXISTS teaching_class (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '教学班级ID',
  class_code VARCHAR(64) NOT NULL COMMENT '班级编码',
  class_name VARCHAR(128) NOT NULL COMMENT '班级名称',
  grade VARCHAR(32) NULL COMMENT '年级',
  major VARCHAR(128) NULL COMMENT '专业',
  status VARCHAR(32) NOT NULL DEFAULT 'enabled' COMMENT '状态',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  UNIQUE KEY uk_teaching_class_code (class_code),
  INDEX idx_teaching_class_grade_major_status (grade, major, status, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='教学班级表';

CREATE TABLE IF NOT EXISTS student_class (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '学生班级关系ID',
  class_id BIGINT NOT NULL COMMENT '教学班级ID',
  student_id BIGINT NOT NULL COMMENT '学生用户ID',
  joined_at DATETIME NULL COMMENT '加入时间',
  left_at DATETIME NULL COMMENT '离开时间',
  status VARCHAR(32) NOT NULL DEFAULT 'active' COMMENT '成员状态',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  INDEX idx_student_class_class (class_id, status, deleted),
  INDEX idx_student_class_student (student_id, status, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学生班级关系表';

CREATE TABLE IF NOT EXISTS course_class (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '课程班级关系ID',
  course_id BIGINT NOT NULL COMMENT '课程ID',
  class_id BIGINT NOT NULL COMMENT '教学班级ID',
  status VARCHAR(32) NOT NULL DEFAULT 'active' COMMENT '关系状态',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  UNIQUE KEY uk_course_class (course_id, class_id),
  INDEX idx_course_class_class (class_id, status, deleted),
  INDEX idx_course_class_course (course_id, status, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程班级关系表';

CREATE TABLE IF NOT EXISTS experiment_process (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '实验过程ID',
  process_no VARCHAR(64) NOT NULL COMMENT '实验过程编号',
  task_id BIGINT NOT NULL COMMENT '实验任务ID',
  class_id BIGINT NOT NULL COMMENT '教学班级ID',
  room_id BIGINT NULL COMMENT '实际实验室ID',
  reservation_id BIGINT NULL COMMENT '场地预约ID',
  start_time DATETIME NOT NULL COMMENT '计划开始时间',
  end_time DATETIME NOT NULL COMMENT '计划结束时间',
  actual_start_time DATETIME NULL COMMENT '实际开始时间',
  actual_end_time DATETIME NULL COMMENT '实际结束时间',
  status VARCHAR(32) NOT NULL DEFAULT 'planned' COMMENT '过程状态',
  remark VARCHAR(1000) NULL COMMENT '过程说明',
  version INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  UNIQUE KEY uk_experiment_process_no (process_no),
  INDEX idx_process_task_status (task_id, status, deleted),
  INDEX idx_process_class_time (class_id, start_time, end_time),
  INDEX idx_process_room_time (room_id, start_time, end_time, status),
  INDEX idx_process_reservation (reservation_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验过程表';

CREATE TABLE IF NOT EXISTS experiment_attendance (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '实验签到ID',
  process_id BIGINT NOT NULL COMMENT '实验过程ID',
  student_id BIGINT NOT NULL COMMENT '学生用户ID',
  check_in_at DATETIME NULL COMMENT '签到时间',
  check_out_at DATETIME NULL COMMENT '签退时间',
  status VARCHAR(32) NOT NULL DEFAULT 'pending' COMMENT '签到状态',
  source VARCHAR(32) NULL COMMENT '签到来源',
  managed_reason VARCHAR(500) NULL COMMENT '教师补录或更正原因',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  UNIQUE KEY uk_attendance_process_student (process_id, student_id),
  INDEX idx_attendance_student (student_id, status),
  INDEX idx_attendance_process_status (process_id, status, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验签到表';

CREATE TABLE IF NOT EXISTS experiment_process_equipment (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '实验过程设备记录ID',
  process_id BIGINT NOT NULL COMMENT '实验过程ID',
  equipment_id BIGINT NOT NULL COMMENT '设备ID',
  borrow_id BIGINT NULL COMMENT '设备借用记录ID',
  quantity INT NOT NULL DEFAULT 1 COMMENT '使用数量',
  status VARCHAR(32) NOT NULL DEFAULT 'allocated' COMMENT '使用状态',
  allocated_at DATETIME NULL COMMENT '分配时间',
  actual_return_at DATETIME NULL COMMENT '实际归还时间',
  remark VARCHAR(500) NULL COMMENT '使用说明',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  UNIQUE KEY uk_process_equipment (process_id, equipment_id),
  INDEX idx_process_equipment_equipment (equipment_id, status, deleted),
  INDEX idx_process_equipment_borrow (borrow_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实验过程设备使用记录表';

CREATE TABLE IF NOT EXISTS score_history (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '成绩修改历史ID',
  submission_id BIGINT NOT NULL COMMENT '实验提交ID',
  task_id BIGINT NOT NULL COMMENT '实验任务ID',
  student_id BIGINT NOT NULL COMMENT '学生用户ID',
  old_score DECIMAL(5,2) NULL COMMENT '原成绩',
  new_score DECIMAL(5,2) NULL COMMENT '新成绩',
  old_review_comment VARCHAR(1000) NULL COMMENT '原评语',
  new_review_comment VARCHAR(1000) NULL COMMENT '新评语',
  reason VARCHAR(500) NOT NULL COMMENT '修改原因',
  grade_version INT NOT NULL DEFAULT 1 COMMENT '成绩版本',
  changed_by BIGINT NOT NULL COMMENT '修改人',
  changed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '修改时间',
  audit_no VARCHAR(64) NULL COMMENT '操作审计编号',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT NULL COMMENT '创建人',
  updated_by BIGINT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  INDEX idx_score_history_submission (submission_id, changed_at),
  INDEX idx_score_history_task_student (task_id, student_id),
  INDEX idx_score_history_changed_by (changed_by, changed_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='成绩修改历史表';

