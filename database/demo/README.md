# 教学管理模块演示数据

## 1. 用途

`teaching-demo-data.sql` 用于智慧实验室教学管理模块的本地演示、课程答辩和功能验收。它构造以下可查询链路：

`演示课程 → 演示班级 → 两个实验任务 → 场地/教学预约 → 学生实验过程 → 三种设备来源 → 报告提交 → 教师评分 → Dashboard 统计`

本目录不是生产数据迁移方案，禁止在生产数据库执行。

## 2. 执行顺序

目标数据库必须先具备平台基础结构。这里的“基础结构”就是已存在的用户、角色、权限、课程、实验室、设备和普通场地预约等平台表；本演示包不会重建这些表。

1. 初始化基础系统表和基础数据，包括用户、角色、权限、实验室和设备；允许保留任务开始前已有的旧版 `experiment_task`、`experiment_submission`。
2. 推荐直接执行 `database/schema/teaching-management-v1.sql`。该单文件会创建教学专属表，并通过条件 DDL 为旧教学表补齐最终字段和索引，执行效果覆盖以下 9 个教学增量迁移。
3. 若部署系统要求保留逐阶段升级，则改为按下面的明确顺序执行 migration；不要在同一次部署中再重复执行基线：
   1. `database/migration/2026-07-13-teaching-phase1.sql`
   2. `database/migration/2026-07-13-teaching-phase3-task.sql`
   3. `database/migration/2026-07-13-teaching-phase4-submission.sql`
   4. `database/migration/2026-07-13-teaching-phase5-review.sql`
   5. `database/migration/2026-07-13-teaching-phase6-reservation.sql`
   6. `database/migration/2026-07-13-teaching-phase7-process.sql`
   7. `database/migration/2026-07-13-teaching-phase7-5-convergence.sql`
   8. `database/migration/2026-07-13-teaching-phase8a-qr.sql`
   9. `database/migration/2026-07-13-teaching-phase10b-permission-alignment.sql`
4. 确认四种标准角色已经获得教学权限。
5. 最后人工执行 `database/demo/teaching-demo-data.sql`。

`database/schema/teaching-management-v1.sql` 面向“基础平台和旧教学表已经存在”的环境。最终 `CREATE TABLE IF NOT EXISTS` 负责缺失表，基于 `information_schema` 的条件 `ALTER TABLE` 和 `CREATE INDEX` 负责旧表补列、补索引；连续执行不会重复修改。

演示 SQL 必须保持在 `database/demo/` 并由人工执行，不能放入自动迁移目录。

## 3. 依赖环境

- MySQL 8.x，目标数据库字符集建议为 `utf8mb4`。
- 教学基线中的 18 张教学表已经存在。
- 基础表必须真实存在：
  - `sys_user`
  - `sys_role`
  - `sys_permission`
  - `sys_user_role`
  - `sys_role_permission`
  - `course`
  - `lab_room`
  - `lab_equipment`
  - `room_reservation`
- 标准角色必须存在并启用：
  - `ROLE_ADMIN`
  - `ROLE_TEACHER`
  - `ROLE_STUDENT`
  - `ROLE_LAB_MANAGER`
- `teaching:*` 权限及标准角色绑定必须已经由教学基线或 Phase 10B 权限迁移初始化。

脚本开始时会输出 `dependency_status`。只有结果为 `READY` 时才写入演示账号和教学业务数据；否则业务插入会被跳过。

## 4. 需要已有的数据

脚本不会新增或修改 `lab_room`、`lab_equipment`，而是动态选择：

- 一个 `open`、容量不少于 3、负责人具有 `ROLE_LAB_MANAGER` 的实验室。
- 该实验室内至少三台 `available` 设备。
- 第一台优先选择显微镜，作为 `panorama` 来源。
- 第二台优先选择带二维码的离心机，作为 `qr` 来源。
- 第三台优先选择工作站，作为 `manual` 来源；同一实验室没有工作站时回退到另一台可用设备。

当前项目基础数据中，化学实验室 C201 同时具备显微镜、离心机和其他可用设备，但没有同室工作站，因此第三台通常回退为电子秤或其他设备。若答辩必须展示“工作站”，请在执行前由设备模块准备一台与显微镜、离心机同室的可用工作站；不要修改本演示 SQL 去伪造 `lab_equipment`。

`usage_source='panorama'` 可以展示教学过程来源。若需要真实点击 3D 热点完成操作，还必须由全景模块准备与所选设备和实验室一致的 `panorama_scene`、`panorama_hotspot` 及 `object_name` 数据；本脚本不会修改全景表。

教学预约审批人使用所选实验室当前的 `manager_id`，不修改既有实验室负责人。脚本会创建 `teaching_demo_lab_manager` 演示账号，但该账号不会自动取得某个既有实验室的数据范围；需要验收实验室管理员范围时，应使用该实验室原负责人账号，或通过系统管理界面显式调整负责人。

## 5. 演示账号

真实 `sys_user`、`sys_role`、`sys_user_role` 结构已经核对，可以安全插入带唯一前缀的本地演示账号。密码哈希复用项目标准 `database/seed/demo-data.sql`，不是明文或猜测字段。

| 账号 | 姓名 | 角色 | 本地演示密码 |
| --- | --- | --- | --- |
| `teaching_demo_admin` | 演示管理员 | `ROLE_ADMIN` | `123456` |
| `teaching_demo_teacher` | 演示教师 | `ROLE_TEACHER` | `123456` |
| `teaching_demo_student01` | 演示学生01 | `ROLE_STUDENT` | `123456` |
| `teaching_demo_student02` | 演示学生02 | `ROLE_STUDENT` | `123456` |
| `teaching_demo_student03` | 演示学生03 | `ROLE_STUDENT` | `123456` |
| `teaching_demo_lab_manager` | 演示实验室管理员 | `ROLE_LAB_MANAGER` | `123456` |

所有账号仅供本地演示。脚本只使用 `INSERT IGNORE`，不会覆盖同名账号或修改现有密码。

## 6. 数据内容

- 课程：`智慧实验教学演示课程`。
- 班级：`软件工程2401演示班`，包含三名演示学生。
- 任务：一个 `in_progress`，一个 `closed`。
- 预约：一条 `approved` 普通场地预约和一条关联的 `approved` 教学预约，时间为执行日前一天 14:00–16:00。
- 过程：学生01 `running`、学生02 `completed`、学生03 `not_started`。
- 设备：学生01 `panorama` 使用中；学生02 `qr` 已完成；学生03 `manual` 预分配但未开始，避免未开始过程产生虚假使用时间。
- 提交：进行中任务当前状态分别为 `submitted`、`returned`、`resubmitted`。
- 评分：已关闭任务的三份报告为 `reviewed`，成绩分别为 85、92、78，并包含分项评分和成绩历史。
- 日志：覆盖实验开始、签到、二维码设备使用、全景设备使用、实验完成和人工预分配。

## 7. 执行方式

在项目根目录执行，密码由 MySQL 客户端交互输入：

```powershell
mysql --default-character-set=utf8mb4 -u root -p lab_management -e "source database/demo/teaching-demo-data.sql"
```

脚本设计为可重复执行。重复执行不会删除数据，也不会覆盖已有同编码业务记录。

## 8. 验证方式

先检查脚本输出中的：

- `dependency_status = READY`
- `result = DEMO_DATA_READY`
- 课程 1、班级 1、任务 2、预约 1、过程 3、提交 6、批阅 3、成绩历史 3。

也可以执行以下只读检查：

```sql
SELECT id,course_code,name,status
FROM course
WHERE course_code='TEACH-DEMO-COURSE-001';

SELECT task_no,title,status,total_score
FROM experiment_task
WHERE task_no LIKE 'TEACH-DEMO-TASK-%'
ORDER BY task_no;

SELECT process_no,student_id,status,actual_start_time,actual_end_time
FROM experiment_process
WHERE process_no LIKE 'TEACH-DEMO-PROCESS-%'
ORDER BY process_no;

SELECT s.status,COUNT(*)
FROM experiment_submission s
JOIN experiment_task t ON t.id=s.task_id
WHERE t.task_no LIKE 'TEACH-DEMO-TASK-%'
GROUP BY s.status
ORDER BY s.status;

SELECT s.score,u.real_name
FROM experiment_submission s
JOIN experiment_task t ON t.id=s.task_id
JOIN sys_user u ON u.id=s.student_id
WHERE t.task_no='TEACH-DEMO-TASK-002'
ORDER BY s.score DESC;
```

前端验收入口：

- `/teaching/dashboard`
- `/teaching/tasks`
- `/teaching/submissions`
- `/teaching/reservations`
- `/teaching/analytics`

## 9. 安全说明

- 不含 `DROP`、`DELETE`、`TRUNCATE`。
- 不修改 migration、schema 或现有业务代码。
- 不新增或修改实验室、设备、全景热点和文件资源。
- 所有演示业务编码使用 `TEACH-DEMO-` 或 `ROOM-TEACH-DEMO-` 前缀。
- 本脚本不提供自动清理逻辑；如需清理，必须先设计独立、可审计的演示数据清理方案并人工确认范围。
