# 教学管理 Phase 6 数据库说明

## 1. 新增 `experiment_reservation`

迁移脚本 `database/migration/2026-07-13-teaching-phase6-reservation.sql` 新增教学实验预约表，包含用户指定的 `id`、`reservation_no`、`task_id`、`teacher_id`、`room_id`、起止时间、学生人数、状态、申请原因、审批人、审批时间、审批意见、创建/更新时间和逻辑删除字段。

额外增加 `version`、`created_by`、`updated_by`，用于条件更新和审计。房间、教师和任务时间索引支持冲突检测；业务关系均为逻辑关联，不改变 `lab_room`、`lab_equipment`、课程或任务数据。

## 2. 新增 `reservation_equipment`

保存 `reservation_id`、`equipment_id`、`quantity` 和标准审计字段。`(reservation_id,equipment_id)` 唯一键防止同一预约重复登记同一资产。

当前 `lab_equipment` 每行代表一件有唯一资产编号的设备，没有库存数量字段，因此单个 `equipment_id` 的可预约容量为 1。`quantity > 1` 会被判定数量不足；如未来需要同型号设备池，应按多个资产 ID 选择，不能给设备主表臆造库存。

## 3. 与既有 `room_reservation` 的关系

已有设计文档原本把 `room_reservation` 定义为场地预约权威表，但 Phase 6 明确要求新增 `experiment_reservation`。本阶段不修改或同步写入 `room_reservation`，避免破坏在线模块；`experiment_reservation` 只作为教学排课预约来源。上线前必须明确两个表的统一日历和冲突口径，否则非教学预约与教学预约之间可能形成双重占用风险。

## 4. 状态和资源占用

`pending` 仅表示申请，不占用资源；`approved/in_use` 参与房间、教师、班级和设备冲突计算；`completed/rejected/cancelled` 不再占用未来资源。审批事务使用 `SELECT ... FOR UPDATE` 锁定预约、房间和设备资产，再重新执行冲突检测，避免两个审批同时占用最后一件设备。

## 5. 权限与幂等

新增 `teaching:reservation:view/create/approve`。教师获得查看与创建，实验室管理员获得查看与审批，管理员获得全部，学生只读。脚本使用 `CREATE TABLE IF NOT EXISTS`、存在性查询和 `INSERT IGNORE`，可重复执行，不更新已有业务数据。

回滚前应先停用新接口。如果尚无预约数据，可先删除 `reservation_equipment`，再删除 `experiment_reservation` 和对应权限；已有审批记录时应保留表以维持审计链。
