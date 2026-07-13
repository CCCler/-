# 教学管理数据库 ER 设计

> 依据：`docs/teaching-management/design/architecture.md`、Phase 1–7.5 迁移脚本及当前 Java 实现。Phase 7.5 后以本文标注的“已实现最终语义”为准。

## 1. 图例与约束

- **当前表**：仓库初始化脚本中已经存在。
- **已实现扩展表**：Phase 1–7 已落地的 `teaching_class/student_class/course_class/experiment_process/experiment_attendance/experiment_process_equipment/experiment_reservation` 等表。
- **建议表**：仍未落地的后续候选设计。
- **虚线/“缺失”说明**：业务上需要，但当前 schema 无法表达。
- 当前 `database/schema/init.sql` 没有声明 `FOREIGN KEY`，以下现状关系均为字段、索引和业务 SQL 形成的逻辑关联。
- 教师和学生身份继续复用 `sys_user.id`，不设计重复的教师账号表或学生账号表。

## 2. 当前教学相关关系

```mermaid
erDiagram
    SYS_USER ||--o{ COURSE : "teacher_id 任课教师"
    COURSE ||--o{ EXPERIMENT_TASK : "course_id"
    LAB_ROOM ||--o{ EXPERIMENT_TASK : "room_id 推荐实验室"
    EXPERIMENT_TASK ||--o{ EXPERIMENT_SUBMISSION : "task_id"
    SYS_USER ||--o{ EXPERIMENT_SUBMISSION : "student_id"
    FILE_RESOURCE ||--o{ EXPERIMENT_SUBMISSION : "file_id 设计逻辑"

    SYS_USER {
      BIGINT id PK
      VARCHAR username UK
      VARCHAR real_name
      VARCHAR dept
      VARCHAR user_type
      VARCHAR status
      TINYINT deleted
    }
    COURSE {
      BIGINT id PK
      VARCHAR course_code UK
      VARCHAR name
      BIGINT teacher_id
      VARCHAR semester
      VARCHAR status
      TINYINT deleted
    }
    EXPERIMENT_TASK {
      BIGINT id PK
      VARCHAR task_no UK
      BIGINT course_id
      BIGINT room_id
      VARCHAR title
      TEXT content
      DATETIME deadline
      VARCHAR status
      TINYINT deleted
    }
    EXPERIMENT_SUBMISSION {
      BIGINT id PK
      BIGINT task_id UK
      BIGINT student_id UK
      TEXT content
      BIGINT file_id
      DECIMAL score
      VARCHAR status
      DATETIME submitted_at
      VARCHAR review_comment
      TINYINT deleted
    }
    LAB_ROOM {
      BIGINT id PK
      VARCHAR room_code UK
      VARCHAR name
      INT capacity
      VARCHAR open_status
      TINYINT deleted
    }
    FILE_RESOURCE {
      BIGINT id PK
      VARCHAR file_name
      VARCHAR file_type
      BIGINT file_size
      VARCHAR file_path
      BIGINT uploader_id
    }
```

现状证据：

- `MemberCService.listCourses()`：`course.teacher_id -> sys_user.id`。
- `MemberCService.listExperimentTasks()`：`experiment_task.course_id -> course.id`，`room_id -> lab_room.id`。
- `MemberCService.listExperimentSubmissions()`：`experiment_submission.task_id -> experiment_task.id`，`student_id -> sys_user.id`。
- `experiment_submission` 在 `database/schema/init.sql` 中有唯一约束 `uk_submission_task_student(task_id, student_id)`，当前模型每名学生每个任务最多保留一条未删除提交。
- `file_id` 字段存在，但当前教学页面没有上传功能；现有 `ElnService.uploadFile()` 写 `eln_attachment` 而不是 `file_resource`，因此教学附件链路尚未闭合。

## 3. Phase 7.5 已实现关系与剩余缺口

```mermaid
flowchart LR
    C["course"] --> CC["course_class"] --> CL["teaching_class"]
    CL --> SC["student_class"] --> S["sys_user 学生"]
    T["experiment_task"] --> TR["experiment_reservation 班级教学安排"]
    TR --> RR["room_reservation 场地权威占用"]
    TR --> RE["reservation_equipment"] --> E["lab_equipment"]
    T --> P["experiment_process 学生执行实例"]
    P --> A["experiment_attendance 单学生签到/签退"]
    P --> PE["experiment_process_equipment"] --> E
```

具体缺口：

已补齐课程班级、班级学生、教学预约、学生过程、过程设备和签到关系。仍需注意：`course.teacher_id` 仍是单主讲教师；提交仍直接关联任务；设备借用与过程设备只有可空 `borrow_id`；历史 `experiment_reservation.class_id/room_reservation_id` 允许为空且未批量回填。

## 4. 目标课程、班级、学生关系

### 4.1 建议实体

| 建议表 | 核心字段 | 约束与用途 |
| --- | --- | --- |
| `teaching_class` | `id,class_code,class_name,grade,major,status` + 通用审计字段 | 班级主数据；`class_code` 唯一；不复制学生资料 |
| `teaching_class_student` | `id,class_id,student_id,joined_at,left_at,status` + 审计字段 | 班级成员历史；唯一活动成员约束应防止同一学生在同一班重复加入 |
| `course_class` | `id,course_id,class_id,status` + 审计字段 | 一门课程面向多个班，一个班也可修多门课程；唯一键 `(course_id,class_id)` |
| `course_teacher`（可选） | `id,course_id,teacher_id,teacher_role,status` + 审计字段 | 仅在需要主讲/助教/多人授课时引入；第一阶段可保留 `course.teacher_id` 作为主讲教师 |

```mermaid
erDiagram
    SYS_USER ||--o{ COURSE : "teacher_id 主讲教师 保留"
    COURSE ||--o{ COURSE_CLASS : "课程授课范围"
    TEACHING_CLASS ||--o{ COURSE_CLASS : "班级所修课程"
    TEACHING_CLASS ||--o{ TEACHING_CLASS_STUDENT : "班级成员"
    SYS_USER ||--o{ TEACHING_CLASS_STUDENT : "student_id"
    COURSE ||--o{ COURSE_TEACHER : "可选：多人授课"
    SYS_USER ||--o{ COURSE_TEACHER : "teacher_id"

    TEACHING_CLASS {
      BIGINT id PK
      VARCHAR class_code UK
      VARCHAR class_name
      VARCHAR grade
      VARCHAR major
      VARCHAR status
      TINYINT deleted
    }
    TEACHING_CLASS_STUDENT {
      BIGINT id PK
      BIGINT class_id
      BIGINT student_id
      DATETIME joined_at
      DATETIME left_at
      VARCHAR status
      TINYINT deleted
    }
    COURSE_CLASS {
      BIGINT id PK
      BIGINT course_id
      BIGINT class_id
      VARCHAR status
      TINYINT deleted
    }
    COURSE_TEACHER {
      BIGINT id PK
      BIGINT course_id
      BIGINT teacher_id
      VARCHAR teacher_role
      VARCHAR status
      TINYINT deleted
    }
```

数据范围规则：学生可见课程 = 当前用户作为 `student_id` 的有效班级成员 → 有效 `course_class` → 有效课程；教师可管理课程 = `course.teacher_id` 为当前用户，或可选 `course_teacher` 中存在有效授权。

## 5. 目标任务、设备、实验过程关系

### 5.1 建议实体

| 建议表 | 核心字段 | 设计职责 |
| --- | --- | --- |
| `experiment_task_equipment_requirement` | `id,task_id,equipment_type,equipment_id,required_quantity,remark` | 只表达任务对设备或设备类型的需求，不保存设备实时状态和库存副本 |
| `experiment_reservation` | `id,task_id,teacher_id,class_id,room_id,room_reservation_id,start_time,end_time,status` + 审计字段 | 班级级教学安排和资源申请；`room_reservation_id` 指向场地权威占用，历史允许为空 |
| `experiment_process` | `id,process_no,task_id,class_id,student_id,room_id,reservation_id,start_time,end_time,status` + 审计字段 | 学生级实际执行实例；`reservation_id` 实际指向 `experiment_reservation.id` |
| `experiment_process_equipment` | `id,process_id,equipment_id,borrow_id,quantity,status` + 审计字段 | 记录一次过程实际分配/使用的设备，并可追溯现有借用单 |
| `experiment_attendance` | `id,process_id,student_id,check_in_at,check_out_at,status,source` + 审计字段 | 该学生执行实例的签到/签退；唯一键 `(process_id,student_id)` |

```mermaid
erDiagram
    COURSE ||--o{ EXPERIMENT_TASK : "包含任务"
    EXPERIMENT_TASK ||--o{ TASK_EQUIPMENT_REQUIREMENT : "设备需求"
    LAB_EQUIPMENT ||--o{ TASK_EQUIPMENT_REQUIREMENT : "可选指定设备"
    EXPERIMENT_TASK ||--o{ EXPERIMENT_RESERVATION : "班级教学安排"
    TEACHING_CLASS ||--o{ EXPERIMENT_RESERVATION : "授课班级"
    ROOM_RESERVATION o|--o| EXPERIMENT_RESERVATION : "场地权威占用"
    EXPERIMENT_TASK ||--o{ EXPERIMENT_PROCESS : "学生执行实例"
    TEACHING_CLASS ||--o{ EXPERIMENT_PROCESS : "学生所属班级"
    SYS_USER ||--o{ EXPERIMENT_PROCESS : "student_id"
    LAB_ROOM ||--o{ EXPERIMENT_PROCESS : "实际场地"
    EXPERIMENT_RESERVATION o|--o{ EXPERIMENT_PROCESS : "班级教学预约"
    EXPERIMENT_PROCESS ||--o{ PROCESS_EQUIPMENT : "实际设备"
    LAB_EQUIPMENT ||--o{ PROCESS_EQUIPMENT : "设备引用"
    EQUIPMENT_BORROW o|--o{ PROCESS_EQUIPMENT : "借用来源"
    EXPERIMENT_PROCESS ||--o{ EXPERIMENT_ATTENDANCE : "签到"
    SYS_USER ||--o{ EXPERIMENT_ATTENDANCE : "学生"
    EXPERIMENT_TASK ||--o{ EXPERIMENT_SUBMISSION : "任务提交"
    SYS_USER ||--o{ EXPERIMENT_SUBMISSION : "学生"

    EXPERIMENT_PROCESS {
      BIGINT id PK
      VARCHAR process_no UK
      BIGINT task_id
      BIGINT class_id
      BIGINT student_id
      BIGINT room_id
      BIGINT reservation_id
      DATETIME start_time
      DATETIME end_time
      VARCHAR status
      TINYINT deleted
    }
    TASK_EQUIPMENT_REQUIREMENT {
      BIGINT id PK
      BIGINT task_id
      VARCHAR equipment_type
      BIGINT equipment_id
      INT required_quantity
      VARCHAR remark
    }
    PROCESS_EQUIPMENT {
      BIGINT id PK
      BIGINT process_id
      BIGINT equipment_id
      BIGINT borrow_id
      INT quantity
      VARCHAR status
      TINYINT deleted
    }
    EXPERIMENT_ATTENDANCE {
      BIGINT id PK
      BIGINT process_id
      BIGINT student_id
      DATETIME check_in_at
      DATETIME check_out_at
      VARCHAR status
      VARCHAR source
      TINYINT deleted
    }
```

### 5.2 边界规则

- 教学模块只保存设备需求和实际使用引用；`lab_equipment.status`、数量口径、借用审批仍由设备管理维护。
- `room_reservation` 是实验室真实时间占用权威表；教学批准通过 `RoomAvailabilityGateway` 创建并关联，不允许 `TeachingReservationMapper` 直接写该表。
- `experiment_reservation` 是班级级教学安排；`experiment_process` 不替代任务或预约，而是一名学生的实际执行实例。
- 同一学生同一任务最多一个 `running` 过程；教师按任务获得多个学生过程，实验室管理员按 `process.room_id` 获得负责实验室内的学生过程。
- 第一阶段可继续让 `experiment_submission.task_id` 直接关联任务；如果明确支持分批提交、补做或分组，再增加可空 `process_id` 并重新评估 `(task_id,student_id)` 唯一约束。
- 所有建议表遵循现有 `BIGINT id`、状态、审计字段和 `deleted` 约定；是否使用真实外键应在全项目统一决定。

## 6. 推荐实施顺序

1. 先落 `teaching_class`、`teaching_class_student`、`course_class`，建立学生任务可见范围。
2. 再落任务设备需求关系，引用现有设备而不复制状态。
3. 建立 `experiment_process` 并关联现有房间和预约。
4. 建立过程设备与签到关系。
5. 最后根据补做、分组和多次提交规则决定是否扩展 `experiment_submission`。
