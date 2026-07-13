# Phase 8A 设备二维码与实验过程联动现状分析

## 1. 扫描结论

当前项目已有完整的设备二维码生成和解析基础，无需也不得创建第二套二维码表或图片生成逻辑。`lab_equipment.qr_token` 是二维码识别设备的唯一服务端依据；教学模块应通过设备领域 Gateway 获得受控设备引用，不能解析二维码 URL 格式，也不能直接维护设备主状态。

当前 Phase 7 手动设备使用链路能记录过程设备开始/结束，但只校验过程状态、数据范围和 `lab_equipment.status='available'`。它没有统一校验设备房间、教学预约设备范围、场地预约状态、预约时间、其他过程活动占用或设备借用，且插入前没有锁定过程和设备，存在并发双占用风险。

## 2. 现有二维码字段和识别方式

### 2.1 数据库字段

`database/schema/init.sql` 的 `lab_equipment` 原始字段包含 `qrcode_url VARCHAR(255) NULL`。`database/migration/add-equipment-qrcode.sql` 幂等增加：

- `qr_token VARCHAR(64) NULL`：二维码唯一访问标识；索引 `uk_equipment_qr_token` 保证唯一。
- `qr_image VARCHAR(255) NULL`：二维码图片接口地址。

`qrcode_url` 保存二维码实际编码的前端扫描 URL；`qr_image` 当前保存 `/api/equipment/{id}/qrcode`；二维码 PNG 本身没有写入数据库。删除标记仍使用 `lab_equipment.deleted`。

### 2.2 生成链路

`BusinessController.equipmentQrcode(Long id)` 暴露 `GET /api/equipment/{id}/qrcode`，调用 `BusinessService.generateEquipmentQrcode()`：

1. `equipmentDetail(id)` 验证设备存在并读取现有 `qrToken`。
2. Token 为空时通过 `BusinessService.nextToken()` 生成 UUID 去连字符字符串。
3. `buildScanUrl()` 生成 `{app.qrcode.frontend-base-url}/device/scan/{token}`。
4. `BusinessMapper.updateEquipmentQrcode()` 更新 `qr_token/qrcode_url/qr_image`。
5. `BusinessService.createQrcodePng()` 使用 ZXing `QRCodeWriter` 和 `MatrixToImageWriter` 返回 PNG。

这套生成逻辑应完全保留。Phase 8A 不生成二维码图片、不复制 Token，也不写新的二维码表。

### 2.3 解析链路和 Token 校验

`BusinessController.scanEquipment(String token)` 暴露 `GET /api/equipment/scan/{token}`，调用 `BusinessService.scanEquipment()`。该方法只检查 Token 非空，然后调用 `BusinessMapper.selectEquipmentByQrToken()`，通过：

```sql
WHERE e.deleted = 0 AND e.qr_token = #{token}
```

精确识别 `equipment_id`。查询不到时返回统一业务异常。当前没有 Token 签名、过期时间或哈希；安全边界来自 64 字符随机 Token、唯一索引和设备未删除条件。

查询返回的展示状态不是单纯主表状态：`maintenance/scrapped` 保留原状态；当前时间存在 `approved equipment_borrow` 时返回 `borrowed`；否则返回 `available`。

## 3. 可直接复用的设备能力

- `BusinessService.generateEquipmentQrcode()`：唯一二维码图片生成入口。
- `BusinessMapper.updateEquipmentQrcode()`：唯一 Token/URL/图片地址持久化入口。
- `BusinessMapper.selectEquipmentByQrToken()` 的精确 Token 识别语义。
- `lab_equipment` 设备主数据和 `deleted/status/room_id`。
- `equipment_borrow` 的批准时间段，用于判断当前设备是否已被借用。

推荐新增 `business.service.EquipmentQrResolverGateway`。Gateway 只接受 `qrToken`，直接复用 `BusinessMapper.selectEquipmentByQrToken()` 这一份 Token 查询，返回 `equipmentId/assetNo/name/type/status/roomId/roomName` 等受控引用；配套 Mapper 只负责设备行锁和按 ID 查询。教学代码不读取或记录完整 Token。

## 4. 当前手动设备使用调用链

### 4.1 开始

`POST /api/teaching/process/{id}/equipment/start`

`TeachingProcessController.startEquipment()` 使用 `@PreAuthorize(hasAnyAuthority('teaching:process:start','teaching:process:manage'))` 和 `@OperationAudit`，随后调用 `TeachingProcessService.startEquipment()`：

1. `TeachingProcessMapper.detail()` 查询过程、学生、任务教师和实验室管理员。
2. `requireOperateScope()` 允许过程学生、任课教师、负责实验室管理员或管理员操作。
3. `requireRunning()` 要求过程为 `running`。
4. `TeachingProcessMapper.equipment()` 读取设备原始 `status`。
5. `TeachingProcessMapper.startEquipment()` 插入 `experiment_process_equipment`，状态 `in_use`，开始时间为 `allocated_at`。
6. `TeachingProcessMapper.insertLog()` 写 `equipment_start`。

### 4.2 结束

`POST /api/teaching/process/{id}/equipment/end`

`TeachingProcessController.endEquipment()` 调用 `TeachingProcessService.endEquipment()`，按过程范围和 `running` 状态校验后，`TeachingProcessMapper.endEquipment()` 仅更新当前 `process_id/equipment_id/user_id/status='in_use'` 的记录为 `completed` 并写 `actual_return_at=NOW()`，然后记录 `equipment_end` 日志。它不修改 `lab_equipment.status`，这一边界正确，应保留。

### 4.3 当前幂等问题

`experiment_process_equipment` 的唯一键为 `(process_id,equipment_id)`。重复开始会触发 `DuplicateKeyException` 并返回失败，不是幂等成功；重复结束更新 0 行并返回失败。扫码需求要求重复开始返回现有活动记录、重复结束返回已完成记录且不重复写结束时间，因此必须在统一 Service 中显式处理。

## 5. 当前设备占用检查矩阵

| 检查来源 | 设备展示/扫码现状 | Phase 7 手动开始现状 | 缺口 |
| --- | --- | --- | --- |
| `lab_equipment.status` | 扫码查询识别 `maintenance/scrapped` | 只接受原始 `available` | 需在锁内统一校验 |
| `reservation_equipment` | 不检查 | 不检查 | 无法确认设备是否分配给当前教学预约 |
| `experiment_process_equipment` 活动记录 | 不检查 | 只依赖当前过程唯一键 | 两个学生不同过程可同时占用同一设备 |
| `equipment_borrow` | `selectEquipmentByQrToken()` 将当前批准借用显示为 `borrowed` | 不检查 | 手动入口可能使用已借出设备 |
| 教学预约时间 | 不检查 | 不检查 | 过程仍运行但预约窗口结束后仍可开始设备使用 |
| `room_reservation` 状态 | 不检查 | 不检查 | 场地预约取消或终止后仍可登记设备 |
| 设备房间 | 返回房间名称 | 不与 `experiment_process.room_id` 对比 | 可登记其他实验室设备 |

## 6. 二维码与手动操作的统一方案

扫码预览通过 `EquipmentQrResolverGateway` 解析 Token，再调用教学 Service 的只读规则评估。扫码开始/结束先解析 Token 得到服务端可信 `equipmentId`，然后与现有手动入口共同进入 `TeachingProcessService` 的统一设备使用内部方法。Mapper 只保留一套活动记录插入、查询和结束 SQL。

手动接口继续接受 `equipmentId` 以保持 Phase 7 兼容，但必须执行与扫码相同的过程、预约、房间、分配、借用和并发规则。扫码接口绝不接受客户端传入的 `equipmentId`。

## 7. 权限与代操作边界

- 扫码预览：Controller 使用 `teaching:process:view`；Service 允许过程学生、任课教师、负责实验室管理员和管理员按现有查看范围访问。
- 扫码开始/结束：Controller 使用 `teaching:process:start` 或 `teaching:process:manage`；学生只能操作自己的过程。
- 教师/管理员代操作只有具备 `teaching:process:manage` 时允许，并必须使用目标过程的学生作为设备使用人、当前登录人作为审计操作者，避免把教师保存为学生使用人。
- 实验室管理员可以查看负责实验室的扫码上下文；即使拥有当前角色，也不默认代替学生开始或结束设备使用。

## 8. 并发风险与锁策略

当前 `startEquipment()` 是普通查询后直接插入。两个学生的不同过程同时扫描同一设备时，唯一键 `(process_id,equipment_id)` 无法阻止双占用。

最小兼容锁顺序为：

1. `SELECT experiment_process ... FOR UPDATE` 锁定单个过程；
2. `SELECT lab_equipment ... FOR UPDATE` 锁定单个设备；
3. 在设备锁内重新检查全部 `experiment_process_equipment.status='in_use'`；
4. 重新检查主状态、当前借用、预约设备范围和预约窗口；
5. 插入或返回当前过程的既有活动记录。

不同过程竞争同一设备时最终在设备行串行化，保证同一设备最多一个活动使用记录。该顺序只发生在学生过程已经存在之后，不改变 Phase 6 预约审批的教师 -> 班级 -> 房间 -> 设备 -> 教学预约锁顺序，也不参与 Phase 7 创建过程时的学生锁。

## 9. 兼容策略和数据库需求

需要新增幂等迁移 `database/migration/2026-07-13-teaching-phase8a-qr.sql`：

- 为 `experiment_process_equipment` 增加可空 `usage_source VARCHAR(32) NULL`；新手动记录写 `manual`，扫码记录写 `qr`。不写 Token 快照。
- 增加活动设备查询索引，例如 `(equipment_id,status,deleted)` 已存在于 Phase 1 的 `idx_process_equipment_equipment`，因此无需重复；可补充 `(process_id,user_id,equipment_id,status,deleted)` 以支持幂等查询。

预约设备范围兼容规则：

- 关联教学预约存在至少一条有效 `reservation_equipment` 时，设备必须在该分配列表中。
- 历史教学预约完全没有设备分配时，不静默全放开；仅允许过程实际实验室内、主状态可用、无当前借用且无其他活动过程占用的设备，并在扫码上下文中标识为历史房间范围兼容。
- 新预约已有分配但扫码设备不在列表时明确拒绝。

不新建二维码表，不新增图片或 Token 历史字段，不修改已有设备使用记录，不更新 `lab_equipment.status`。
