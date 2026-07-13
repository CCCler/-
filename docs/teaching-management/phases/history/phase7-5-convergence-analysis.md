# Phase 7.5 教学过程与资源预约口径收敛分析

## 1. 分析范围与结论

本分析基于当前真实代码和迁移脚本，不以早期设计假设代替实现。结论是：现有 `room_reservation` 已具备房间、申请人、用途、时间、人数、审批状态和审计字段，能够作为实验室真实时间占用的权威记录；`experiment_reservation` 应保留为教学任务、教师、班级、设备需求和教学审批的业务单据，并通过新增可空 `room_reservation_id` 关联场地预约。无需第三套预约表。

当前主要缺口是两张预约表完全独立：普通预约只检查 `room_reservation`，教学预约只检查 `experiment_reservation`；因此同一实验室可能在两张表中出现重叠时间。Phase 7 的学生过程启动也只读取 `experiment_reservation`，没有验证权威场地预约状态。

## 2. `room_reservation` 当前实现

### 2.1 表结构与职责

表定义位于 `database/schema/init.sql` 的 `CREATE TABLE room_reservation`。主键为 `id`，核心字段为 `reservation_no`、`room_id`、`applicant_id`、`purpose`、`start_time`、`end_time`、`participant_count`、`status`、审批/驳回/取消字段及审计字段。索引 `idx_reservation_room_time(room_id,start_time,end_time,status)` 支持房间时间查询。

当前职责是普通场地预约和实验室日历：

- `BusinessController.createReservation()` -> `BusinessService.createReservation()` -> `BusinessMapper.insertReservation()` 创建 `pending` 预约。
- `BusinessController.approveReservation()` -> `BusinessService.approveReservation()` -> `BusinessMapper.approveReservation()` 将 `pending` 更新为 `approved/rejected`。
- `BusinessService.availableRooms()`、`roomCalendar()` 和 `pendingReservations()` 分别调用 `BusinessMapper.selectAvailableRooms()`、`selectRoomCalendar()`、`selectPendingReservations()`。

### 2.2 状态、冲突与缺口

`BusinessMapper.countReservationConflict()` 使用正确的半开区间交集规则：`existing.start_time < new_end_time AND existing.end_time > new_start_time`，检查状态为 `pending/approved` 的普通预约。`BusinessService.createReservation()` 在插入前调用该方法，但当前没有锁定 `lab_room`，并发创建仍存在检查后插入竞态。

`BusinessService.approveReservation()` 只做条件状态更新，不在审批时重新检查冲突。当前普通场地模块没有公开取消接口，也没有可供教学模块安全创建、关联或取消场地占用的专用 Service 契约。

最重要的缺口是上述查询完全不读取 `experiment_reservation`，所以无法发现尚未收敛的教学预约占用。

## 3. `experiment_reservation` 当前实现

### 3.1 表结构与职责

表由 `database/migration/2026-07-13-teaching-phase6-reservation.sql` 创建。主键为 `id`，核心字段为 `reservation_no`、`task_id`、`teacher_id`、`room_id`、时间、人数、`status`、申请/审批信息、`version` 和审计字段。`reservation_equipment` 保存教学设备需求。

当前 `TeachingReservationController` 提供创建、本人列表、详情、待审批、批准、驳回和取消接口。`TeachingReservationService.approve()` 使用事务，锁顺序为教师、任务关联班级、实验室、按 ID 排序的设备、教学预约，并通过 `TeachingReservationMapper.lockRoomConflicts()`、`lockTeacherConflicts()`、`lockClassConflicts()` 和 `lockEquipmentUsage()` 做审批时复检。

当前取消只允许 `pending -> cancelled`，由 `TeachingReservationMapper.cancel()` 直接更新教学预约。审批和取消都没有创建或同步 `room_reservation`。

### 3.2 班级语义缺口

当前 `experiment_reservation` 没有 `class_id`。`TeachingReservationMapper.classConflict()` 通过任务课程下所有有效 `course_class` 做集合交集，因此一条教学预约实际上代表课程下全部班级，而不是明确的某一个班级。这与“班级级教学安排”的最终语义不一致。

最小兼容方案是新增可空 `class_id`：新预约显式选择班级；为兼容 Phase 6 请求，课程只有一个有效班级时可自动推导；旧记录保持 `NULL`，继续按任务课程下全部有效班级解释，不回填历史数据。

## 4. 实验过程和签到的当前实际语义

`experiment_process` 由 `database/migration/2026-07-13-teaching-phase1.sql` 创建，Phase 7 迁移新增 `student_id`。`TeachingProcessService.start()` 使用 JWT 当前学生 ID，查询 `TeachingProcessMapper.studentClass()` 得到学生有效班级，并写入 `task_id/class_id/student_id/room_id/reservation_id`。`TeachingProcessMapper.runningCount()` 保证同一学生、同一任务至多一个 `running` 过程。因此当前实际粒度已经是“学生级实际实验执行实例”，不是班级级过程。

`experiment_process.reservation_id` 当前实际指向 `experiment_reservation.id`；Phase 1 字段注释“场地预约ID”已经过时。该字段继续保留为教学预约引用，权威场地预约通过 `experiment_reservation.room_reservation_id` 间接获得。

`experiment_attendance` 通过 `process_id + student_id` 唯一。由于一个过程只属于一个学生，`TeachingProcessService.attendance()` 仅允许过程所属学生签到，当前实际语义是“该学生执行实例的一次签到/签退记录”，而不是班级花名册。当前 Phase 7 只实现签到，`check_out_at` 尚未由结束过程自动填写。

教师按任务查询由 `TeachingProcessService.taskProcesses()` 和 `TeachingProcessMapper.page()` 返回多条学生过程；实验室管理员数据范围通过 `experiment_process.room_id -> lab_room.manager_id` 控制。

## 5. 开始实验时实际检查的预约

当前 `TeachingProcessService.start()` 调用 `TeachingProcessMapper.reservation()`，只查询 `experiment_reservation`。`validateReservation()` 只验证：

1. 预约属于当前任务；
2. 教学预约状态为 `approved/in_use`；
3. 当前时间处于教学预约窗口。

它没有验证学生过程的 `class_id` 与教学预约班级一致，也没有读取或验证 `room_reservation`。因此即使权威场地预约未批准、已取消或已终止，当前代码仍可能允许开始学生过程。

## 6. 跨表冲突缺口

当前确实可能发生跨表冲突：

- 普通场地预约创建只调用 `BusinessMapper.countReservationConflict()`，只看 `room_reservation`。
- 教学预约创建/审批只调用 `TeachingReservationMapper.roomConflict()/lockRoomConflicts()`，只看 `experiment_reservation`。
- 两边使用相同的时间交集公式，但数据集合互不相交。

此外，两边没有共同锁顺序。Phase 6 虽对教学设备审批进行了固定锁定和并发验证，但普通场地创建没有锁房间，无法为跨模块占用提供串行化边界。

## 7. 推荐最终权威数据来源

| 事实 | 权威来源 | 说明 |
| --- | --- | --- |
| 教学任务、任课教师、授课班级、学生人数、设备需求、教学审批展示 | `experiment_reservation`、`reservation_equipment` | 教学领域拥有 |
| 实验室真实时间占用、普通预约和教学预约统一日历 | `room_reservation` | 实验室/场地模块拥有 |
| 教学预约到场地占用的关联 | `experiment_reservation.room_reservation_id` | 可空兼容引用 |
| 学生实际实验执行 | `experiment_process` | 一条记录只代表一个学生的一次执行 |
| 学生执行实例的签到/签退 | `experiment_attendance` | `process_id + student_id` 唯一 |

新教学预约批准时，教学 Service 通过实验室模块 Service 创建一条 `approved` 的 `room_reservation`，随后只更新自身 `room_reservation_id` 和教学状态。`TeachingReservationMapper` 不得直接插入、更新或取消 `room_reservation`。

## 8. 最小兼容改造方案

1. 为 `experiment_reservation` 新增可空 `room_reservation_id` 和 `class_id`，只加索引，不回填历史。
2. 在 `business` 模块建立统一 `RoomAvailabilityGateway`/场地预约服务，由其拥有 `room_reservation` 的锁、冲突检查、教学占用创建和取消操作。
3. 普通预约创建通过该 Gateway 锁定实验室并检查 `room_reservation`，同时检查仍未关联的有效旧教学预约，避免历史兼容窗口产生跨表冲突。
4. 教学审批保持 Phase 6 的教师 -> 班级 -> 房间 -> 设备 -> 教学预约固定锁顺序；在房间锁内调用 Gateway 检查普通预约并创建权威场地占用，然后关联教学预约。整个操作处于同一事务。
5. 新批准教学预约必须有 `room_reservation_id`。旧 `approved/in_use` 且关联为空的记录仍可查询；启动过程时采用“历史未关联预约兼容”分支，只校验原教学状态、班级和时间，不批量制造或回填历史场地记录。
6. 教学预约取消允许 `pending`；对尚未开始的 `approved` 教学预约，通过 Gateway 同步取消其 `pending/approved` 场地预约。存在 `running/completed/interrupted` 学生过程，或教学/场地预约已进入使用或完成时，拒绝普通取消。
7. 学生启动过程必须匹配教学预约的任务、班级和时间；新关联记录还必须满足教学预约 `approved` 且场地预约 `approved`。取消、驳回或终止任一侧均禁止尚未开始的过程启动。

## 9. 是否需要数据库迁移

需要新增 `database/migration/2026-07-13-teaching-phase7-5-convergence.sql`。迁移只为 `experiment_reservation` 增加可空 `room_reservation_id BIGINT NULL`、`class_id BIGINT NULL` 及查询索引；不删除表或字段，不改变既有字段含义，不更新任何历史业务记录。迁移必须通过 `information_schema` 条件判断保证重复执行安全。

`room_reservation` 现有结构没有阻碍：`applicant_id` 可保存任课教师，`purpose` 可保存教学预约编号和任务用途，现有 `approved/cancelled` 字符串状态及取消原因字段能够支持关联和同步取消。因此无需降级为“双表永久并列”的方案。
