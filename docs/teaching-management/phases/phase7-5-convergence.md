# Phase 7.5 教学过程与资源预约口径收敛实施说明

## 1. 最终预约权威口径

本阶段正式采用“双业务实体、单一场地占用权威”模型：

- `experiment_reservation`：班级级教学安排和资源申请，拥有 `task_id/teacher_id/class_id`、教学时间、学生人数、设备需求和教学审批展示。
- `room_reservation`：实验室真实时间占用权威表，普通预约和教学预约必须进入同一张场地日历。
- `experiment_reservation.room_reservation_id`：教学预约到权威场地预约的可空兼容引用。所有新批准教学预约必须非空；历史空值不批量回填。

教学批准由 `TeachingReservationService.approve()` 编排，但通过实验室模块 `RoomAvailabilityGateway.createTeachingOccupancy()` 创建场地记录；`TeachingReservationMapper` 只修改教学表，不直接插入或更新 `room_reservation`。

## 2. 两张预约表职责与状态同步

| 事件 | 教学预约 | 场地预约 | 规则 |
| --- | --- | --- | --- |
| 教师申请 | `pending` | 尚未创建 | 教学模块保存班级安排和设备需求 |
| 审批通过 | `approved` | 创建为 `approved` | 同一事务完成场地冲突复检、创建和关联，任一步失败全部回滚 |
| 审批驳回 | `rejected` | 不创建 | 保留教学驳回原因 |
| 使用前取消 | `cancelled` | `pending/approved -> cancelled` | 通过 Gateway 同步取消并记录原因 |
| 学生开始 | `approved -> in_use` | 必须仍为 `approved` | 创建学生级 `RUNNING` 过程后禁止普通取消 |
| 使用中/已结束 | `in_use/completed` | `in_use/completed/terminated` | 不允许普通取消；异常终止必须走带原因和审计的后续专用能力 |

`RoomAvailabilityMapper` 对 `lab_room` 加锁，然后按照 `existing.start_time < new_end_time AND existing.end_time > new_start_time` 检查 `room_reservation`；同时检查 `room_reservation_id IS NULL` 的历史有效教学预约，避免兼容期跨表漏冲突。

教学审批继续保留 Phase 6 的固定资源锁顺序：教师 -> 任务班级 -> 实验室 -> 按 ID 排序设备 -> 教学预约；实验室已锁定后再由 Gateway 锁定统一场地日历。原设备并发审批测试未被破坏。

## 3. 实验过程最终粒度

`experiment_process` 是学生级实际执行实例：

- `student_id` 是当前 JWT 学生；请求不能替他人指定。
- `class_id` 是该学生在任务课程中的有效班级。
- `reservation_id` 指向班级级 `experiment_reservation.id`，不是直接指向 `room_reservation`。
- 场地权威记录通过 `experiment_reservation.room_reservation_id` 间接取得。
- 同一学生、同一任务最多一个 `RUNNING` 过程；同一班级预约可产生多个学生过程。
- `experiment_attendance` 是该学生过程实例的签到/签退记录，唯一约束为 `(process_id,student_id)`。

`TeachingProcessService.start()` 现在校验任务、学生班级、教学预约任务/班级/状态/时间，以及已关联场地预约状态。新关联场地必须为 `approved`；历史空关联教学预约保留 Phase 7 的兼容启动规则。

教师通过 `TeachingProcessService.taskProcesses()` 按任务获得多个学生过程；实验室管理员仍通过 `experiment_process.room_id -> lab_room.manager_id` 查看负责实验室内的学生过程。

## 4. 数据库变化

迁移文件：`database/migration/2026-07-13-teaching-phase7-5-convergence.sql`。

仅对 `experiment_reservation` 新增：

| 字段/索引 | 定义 | 用途 |
| --- | --- | --- |
| `class_id` | `BIGINT NULL` | 新教学预约的明确班级；历史空值按任务课程全部有效班级兼容 |
| `room_reservation_id` | `BIGINT NULL` | 关联实验室模块权威场地预约 |
| `idx_experiment_reservation_class_time` | `(class_id,start_time,end_time,status,deleted)` | 班级冲突和排课查询 |
| `idx_experiment_reservation_room_link` | `(room_reservation_id,deleted)` | 关联查询和同步状态 |

未删除表、字段或记录，未更新任何历史业务数据。本地 MySQL 执行迁移前后，`experiment_reservation/room_reservation/experiment_process` 行数均为 `0/15/0`。迁移连续执行两次成功，字段保持可空且两个索引均唯一存在。

## 5. 新增文件

- `database/migration/2026-07-13-teaching-phase7-5-convergence.sql`
- `backend/src/main/java/com/hd/lab/business/mapper/RoomAvailabilityMapper.java`
- `backend/src/main/java/com/hd/lab/business/service/RoomAvailabilityGateway.java`
- `backend/src/test/java/com/hd/lab/teaching/TeachingReservationConvergenceTest.java`
- `docs/teaching-management/phases/history/phase7-5-convergence-analysis.md`
- `docs/teaching-management/phases/phase7-5-convergence.md`

## 6. 修改文件

- `backend/src/main/java/com/hd/lab/business/service/BusinessService.java`
- `backend/src/main/java/com/hd/lab/teaching/dto/ReservationCreateDTO.java`
- `backend/src/main/java/com/hd/lab/teaching/entity/TeachingReservationEntity.java`
- `backend/src/main/java/com/hd/lab/teaching/mapper/TeachingReservationMapper.java`
- `backend/src/main/java/com/hd/lab/teaching/mapper/TeachingProcessMapper.java`
- `backend/src/main/java/com/hd/lab/teaching/service/TeachingReservationService.java`
- `backend/src/main/java/com/hd/lab/teaching/service/TeachingProcessService.java`
- `backend/src/main/java/com/hd/lab/teaching/vo/ReservationVO.java`
- `backend/src/main/java/com/hd/lab/teaching/vo/ReservationDetailVO.java`
- `docs/teaching-management/design/database-er.md`
- `docs/teaching-management/design/state-machine.md`
- `docs/teaching-management/design/module-boundary.md`

没有修改前端、二维码、3D 全景、数据分析、AI、`MemberCController` 或 `MemberCService`。

## 7. 兼容策略

1. 旧 `experiment_reservation.class_id IS NULL`：继续可查询；数据范围和班级冲突按任务课程的全部有效班级解释，不回填历史。
2. 旧 `room_reservation_id IS NULL`：继续可查询；若原教学预约为 `approved/in_use` 且学生、任务、班级和时间均有效，允许沿用 Phase 7 启动规则。
3. 新建教学预约：请求可传 `classId`；为兼容 Phase 6 客户端，课程仅有一个有效班级时自动推导，存在多个班级时必须明确选择。
4. 新批准教学预约：必须通过 Gateway 创建 `approved room_reservation` 并写入关联；不允许产生新的空关联批准记录。
5. 普通预约：`BusinessService.createReservation()` 进入统一 Gateway 检查场地记录和历史未关联教学记录；旧 URL 和响应结构保持不变。

## 8. 测试结果

- TDD RED：`TeachingReservationConvergenceTest` 首次因 Phase 7.5 迁移不存在而失败。
- 收敛目标测试：`TeachingReservationConvergenceTest`，8/8 通过。
- Phase 6/7 回归：`TeachingReservationServiceTest` 9/9、`TeachingProcessServiceTest` 10/10，共 19/19 通过。
- Phase 6 并发设备审批：原测试继续通过，两个预约竞争最后一台设备时仍恰好一个批准。
- Phase 1–7.5 后端全量回归：114/114 通过，0 failure，0 error，Spring Boot 启动与 Mapper 扫描正常。
- 数据库迁移：真实 MySQL 连续执行两次成功，行数不变。

## 9. 后续 Phase 8 接入约束

- 二维码只能解析并携带已有 `taskId/experimentReservationId/processId/roomId/equipmentId` 上下文，不得创建第三套预约或过程主记录。
- 扫码开始实验必须继续调用 `TeachingProcessService.start()`，不得绕过教学预约、班级、场地状态和时间窗口校验。
- 3D 全景只能按 `room_id/equipment_id` 查询或导航，不得修改 `room_reservation`、`experiment_reservation` 或 `experiment_process`。
- 场地状态变化必须由实验室模块提供 Service/Gateway；教学 Mapper 不跨模块写表。
- 若 Phase 8 需要异常终止，必须另行设计带原因、操作者和操作日志的接口；不得复用普通取消，也不得在本阶段预留接口上直接扩展。

## 10. 剩余风险

- 历史空关联教学预约没有自动生成场地占用，统一日历依靠 Gateway 的兼容双读；应在上线观察期统计并人工治理，而不是无依据批量回填。
- `room_reservation` 普通审批仍采用原有状态更新流程；当前通过“创建时即占用 pending 时间段”和教学审批检查 pending/approved 场地记录避免冲突。若未来允许编辑普通预约时间，编辑入口也必须接入 Gateway 和相同锁顺序。
- `experiment_attendance.check_out_at` 尚未在 Phase 7 自动签退，本阶段只固定其语义，没有扩展功能。
- 场地 `in_use/completed/terminated` 的完整操作接口仍属于实验室模块后续能力，本阶段只在取消和启动时尊重这些状态。
