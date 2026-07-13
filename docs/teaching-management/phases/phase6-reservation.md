# 教学管理 Phase 6 实验预约排课后端

## 1. 实现范围

本阶段只实现教学实验预约的申请、本人安排查询、详情、待审批列表、审批、驳回、取消、资源冲突检测和并发保护。没有开发前端、实验过程记录、二维码、3D 全景或数据分析。

## 2. 数据库变化

迁移脚本：`database/migration/2026-07-13-teaching-phase6-reservation.sql`。

- 新增 `experiment_reservation`：保存预约编号、任务、教师、实验室、时间、人数、状态、申请原因和审批信息。
- 新增 `reservation_equipment`：按设备资产 ID 保存预约数量。
- 新增权限 `teaching:reservation:view/create/approve`。
- 表包含标准创建/更新时间、创建/更新人、逻辑删除字段；预约表增加 `version` 支持条件更新。

迁移在本地 MySQL 连续执行两次成功。执行前后 `experiment_task/lab_room/lab_equipment` 行数均为 `1/10/36`，未修改已有任务或资源主数据；测试结束后没有残留 `P6-T-*` 预约数据。

数据库详细说明见 `docs/teaching-management/phases/history/phase6-database.md`。

## 3. 新增后端文件

- `backend/src/main/java/com/hd/lab/teaching/controller/TeachingReservationController.java`
- `backend/src/main/java/com/hd/lab/teaching/service/TeachingReservationService.java`
- `backend/src/main/java/com/hd/lab/teaching/mapper/TeachingReservationMapper.java`
- Entity：`TeachingReservationEntity`
- Enum：`ReservationStatus`
- DTO：`ReservationCreateDTO`、`ReservationQueryDTO`、`ReservationApproveDTO`、`ReservationEquipmentDTO`
- VO：`ReservationVO`、`ReservationDetailVO`、`ReservationEquipmentVO`
- 测试：`backend/src/test/java/com/hd/lab/teaching/TeachingReservationServiceTest.java`

未修改 `MemberCController`、`MemberCService` 或任何前端文件。

## 4. API

| 方法 | URL | 权限 | 返回 |
|---|---|---|---|
| POST | `/api/teaching/reservations` | `teaching:reservation:create` | `ApiResponse<ReservationDetailVO>` |
| GET | `/api/teaching/reservations/my` | `teaching:reservation:view` | `ApiResponse<PageResult<ReservationVO>>` |
| GET | `/api/teaching/reservations/{id}` | `teaching:reservation:view` | `ApiResponse<ReservationDetailVO>` |
| GET | `/api/teaching/reservations/pending` | `teaching:reservation:approve` | `ApiResponse<PageResult<ReservationVO>>` |
| POST | `/api/teaching/reservations/{id}/approve` | `teaching:reservation:approve` | `ApiResponse<ReservationDetailVO>` |
| POST | `/api/teaching/reservations/{id}/reject` | `teaching:reservation:approve` | `ApiResponse<ReservationDetailVO>` |
| POST | `/api/teaching/reservations/{id}/cancel` | 创建或审批权限 | `ApiResponse<ReservationDetailVO>` |

创建、审批、驳回和取消均接入现有 `@OperationAudit`。

## 5. 状态流转

```text
pending -> approved -> in_use -> completed
   |          
   +-> rejected
   +-> cancelled
```

- 本阶段公开命令实现 `pending -> approved/rejected/cancelled`。
- `in_use/completed` 已在 `ReservationStatus` 和数据库状态模型中定义，但按本阶段接口清单不新增“开始使用/完成使用”端点；它们应由后续获授权的实际使用编排推进，不能由客户端通用更新状态。
- 审批、驳回、取消都只接受 `pending`；重复审批或已批准后取消返回业务码 `40000`。

## 6. 服务端冲突检测

`TeachingReservationService.validateConflicts()` 在创建时检查已批准或使用中的记录，审批时 `validateApprovalConflicts()` 在锁定读后再次检查：

1. 同一实验室时间重叠。
2. 同一教师时间重叠。
3. 两个任务关联同一有效教学班级且时间重叠。
4. 指定设备状态不是 `available`。
5. 同一设备资产在时间段内已被批准占用或请求数量超过 1。

当前设备台账一行代表一个唯一资产，没有库存数量字段，所以单个 `equipment_id` 的容量为 1。多件同型号设备应提交多个资产 ID。

## 7. 权限与数据范围

- 教师：只能为 `course.teacher_id` 属于自己的任务创建预约，只能查看和取消自己的待审批预约。
- 实验室管理员：只能查看和审批 `lab_room.manager_id` 属于自己的实验室预约。
- 管理员：可以查看、审批和取消全部预约。
- 学生：只读自己有效班级课程对应的预约安排，不能创建、审批或取消。

Controller 使用 `@PreAuthorize`；Service 继续校验任务教师、实验室负责人、学生班级和预约所有者。

## 8. 事务和并发

审批方法使用 `@Transactional`。锁顺序固定为：

```text
教师用户行 -> 教学班级行 -> 实验室行 -> 设备资产行 -> 预约行
```

随后使用 `SELECT ... FOR UPDATE` 当前读重新检查房间、教师、班级和设备占用，再以 `WHERE status='pending'` 条件更新为 `approved`。真实双线程测试中，两个待审批预约竞争最后一件设备时，恰好一个成功，另一个返回 `40000`，没有双占用、死锁或 500。

## 9. 测试结果

采用 RED-GREEN 流程，`TeachingReservationServiceTest` 共 9 项：

1. 教师创建预约成功。
2. 实验室时间冲突。
3. 设备数量不足。
4. 设备状态不可用。
5. 管理员审批。
6. 教师不能审批。
7. 教师取消自己的待审批预约。
8. 非法重复状态转换。
9. 双线程并发资源占用。

执行结果：

- `mvn.cmd -Dtest=TeachingReservationServiceTest test`：9/9 通过。
- `mvn.cmd test`：96/96 通过，0 failure，0 error。
- Phase 1–5、Spring Boot 上下文和 Mapper 扫描回归全部通过。

## 10. 风险

1. 既有设计把 `room_reservation` 定义为预约权威表，而 Phase 6 新增了 `experiment_reservation`。当前两表没有统一日历，非教学预约与教学预约可能出现跨表冲突；正式上线前必须确定统一查询或适配方案。
2. 当前设备数量按资产行计算，无法表达“某设备记录本身包含多件库存”；若有此业务，需要设备模块建立正式库存模型。
3. `in_use/completed` 没有公开状态命令，需由后续实际使用编排在明确权限和时间窗口下推进。
4. 课程仍采用单一 `teacher_id`，暂不支持协作教师排课。
5. 创建阶段的 pending 申请不占用资源，多个申请可以同时等待；最终资源所有权以事务审批结果为准。
