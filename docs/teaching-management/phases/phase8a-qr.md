# Phase 8A 设备二维码与实验过程后端联动

## 1. 现有二维码复用方式

二维码的生成、Token 持久化和设备识别继续由设备模块负责：

- `BusinessController.equipmentQrcode()` -> `BusinessService.generateEquipmentQrcode()` -> ZXing 生成 PNG。
- `BusinessMapper.updateEquipmentQrcode()` 保存 `lab_equipment.qr_token/qrcode_url/qr_image`。
- `BusinessController.scanEquipment()` 和 `BusinessMapper.selectEquipmentByQrToken()` 保持原接口兼容。
- Phase 8A 没有创建二维码表、没有复制二维码图片、没有保存 Token 历史，也没有修改现有二维码图片生成代码。

新增 `EquipmentQrResolverGateway` 直接调用既有 `BusinessMapper.selectEquipmentByQrToken()`，项目中只保留这一份 Token 识别 SQL，并返回受控的 `EquipmentQrReference`。教学模块不解析二维码 URL，不把客户端 `equipmentId` 作为扫码接口可信输入，也不记录完整 Token。

## 2. Gateway 模块边界

设备模块新增：

- `business.mapper.EquipmentQrResolverMapper`
- `business.service.EquipmentQrResolverGateway`
- `business.dto.EquipmentQrReference`

Gateway 负责：

- 根据 `qrToken` 精确解析未删除设备。
- 根据 `equipmentId` 为旧手动接口返回同口径设备引用。
- 使用 `SELECT lab_equipment ... FOR UPDATE` 锁定设备。
- 综合 `lab_equipment.status` 和当前有效 `equipment_borrow`，输出 `available/borrowed/maintenance/scrapped/...` 状态。
- 返回设备资产编号、名称、类型、所属房间。

教学模块负责过程所有权、管理代操作权限、预约与时间窗口、设备分配范围、活动使用记录和过程日志。`TeachingProcessMapper` 没有更新 `lab_equipment.status`。

## 3. 新增接口

| 方法 | URL | 权限 | 返回/作用 |
| --- | --- | --- | --- |
| GET | `/api/teaching/process/{processId}/equipment/scan-context?qrToken=...` | `teaching:process:view` | 解析设备并返回是否允许使用，不创建使用记录 |
| POST | `/api/teaching/process/{processId}/equipment/scan/start` | `teaching:process:start` 或 `teaching:process:manage` | 服务端根据 `qrToken` 开始设备使用 |
| POST | `/api/teaching/process/{processId}/equipment/scan/end` | `teaching:process:start` 或 `teaching:process:manage` | 服务端根据 `qrToken` 结束设备使用 |

扫码写接口请求体只有：

```json
{"qrToken":"设备二维码令牌"}
```

返回 `EquipmentScanContextVO`，字段包括 `processId/equipmentId/assetNo/equipmentName/equipmentType/equipmentStatus/roomId/roomName/allowed/deniedReason/activeUsageId/usageStatus`。

有效 Token 但业务条件不满足时，预览接口返回 `allowed=false` 和明确 `deniedReason`；无效 Token 返回统一业务异常。开始和结束接口的业务拒绝均返回项目现有业务错误码。

## 4. 统一开始与结束流程

原手动接口保持不变：

- `POST /api/teaching/process/{id}/equipment/start`
- `POST /api/teaching/process/{id}/equipment/end`

手动和扫码入口最终都调用 `TeachingProcessService.beginEquipmentUsage()`、`completeEquipmentUsage()`，共用同一套 Mapper SQL和规则；区别仅为设备引用来源和 `usage_source`：

- 手动：`EquipmentQrResolverGateway.resolveById()`，保存 `usage_source='manual'`。
- 扫码：`EquipmentQrResolverGateway.resolveQrToken()`，保存 `usage_source='qr'`。

开始使用依次校验：

1. 设备存在且未删除；
2. 当前用户拥有学生过程或具备明确管理代操作权限；
3. 过程为 `running`；
4. 教学预约为 `approved/in_use`；
5. 已关联场地预约为 `approved/in_use`；历史空场地关联沿用 Phase 7.5 兼容规则；
6. 当前时间处于教学预约窗口；
7. 设备主状态可用且当前没有有效批准借用；
8. 设备所属房间等于过程 `room_id`；
9. 有 `reservation_equipment` 时必须在分配范围；
10. 其他过程没有活动占用；
11. 当前过程没有已结束的同设备历史记录。

结束使用按服务端解析设备、过程学生和活动记录定位，不修改设备主状态，并以 `allocated_at<=NOW()` 和 `actual_return_at IS NULL` 条件更新结束时间。

## 5. 历史设备范围兼容

- 教学预约存在至少一条 `reservation_equipment`：严格白名单，未分配设备明确拒绝。
- 历史教学预约没有任何设备分配：只允许过程实际实验室内、设备主状态可用、无当前有效借用且无其他过程活动占用的设备。
- 历史 `room_reservation_id IS NULL`：延续 Phase 7.5 的兼容口径，但仍要求教学预约有效且当前处于预约时间窗口。

该策略没有静默跳过全部校验，也没有修改或回填历史数据。

## 6. 并发策略

扫码和手动开始均处于事务中，锁顺序固定为：

1. `experiment_process` 行锁；
2. `lab_equipment` 行锁；
3. 在设备锁内使用 `SELECT experiment_process_equipment ... FOR UPDATE` 当前读重新检查活动占用；
4. 校验预约、房间、分配和借用状态；
5. 插入活动记录或返回本过程已有活动记录。

初次并发测试暴露了 MySQL `REPEATABLE READ` 快照读问题：第二线程等待设备锁后，普通 SELECT 仍读取锁前快照，导致两次成功。最终将活动占用复检改为 `FOR UPDATE` 当前读；真实双线程测试验证两个学生同时扫码同一设备时恰好一个成功、一个返回业务拒绝，数据库只有一条 `in_use` 记录。

该锁链不参与 Phase 6 教学预约审批，不改变其教师 -> 班级 -> 房间 -> 设备 -> 教学预约顺序；Phase 6 并发审批测试继续通过。

## 7. 幂等策略

- 重复扫码开始：如果同一过程、同一学生、同一设备已有 `in_use` 记录，返回原 `activeUsageId`，不重复插入。
- 重复扫码结束：如果同一记录已为 `completed`，直接返回原记录，不再次更新 `actual_return_at`。
- 不同过程竞争：即使学生和过程不同，也只能存在一条活动记录。
- 当前表唯一键 `(process_id,equipment_id)` 意味着同一过程里已经完成的同一设备不能再次创建第二段使用历史；当前实现明确拒绝，而不是覆盖旧记录。

## 8. 权限、日志和审计

- 预览接口使用 Controller `@PreAuthorize("hasAuthority('teaching:process:view')")`，Service 继续执行学生本人、任课教师、负责实验室管理员或管理员的数据范围检查。
- 开始/结束使用 Controller 使用 `teaching:process:start` 或 `teaching:process:manage`。
- 学生只能操作自己的过程。
- 教师只有具备 `teaching:process:manage` 且任务属于本人时才能代操作。
- 管理员代操作需要明确 `teaching:process:manage`。
- 实验室管理员可以查看负责实验室的扫码上下文，但默认不能代替学生开始或结束设备使用。
- 代操作时 `experiment_process_equipment.user_id` 仍保存过程学生，`created_by/updated_by` 和日志保存实际操作者。

过程日志动作包括：

- `QR_EQUIPMENT_SCAN`
- `QR_EQUIPMENT_START`
- `QR_EQUIPMENT_END`
- `QR_EQUIPMENT_DENIED`

日志只记录 `processId/equipmentId/operatorId/result/reason`，不记录完整 Token。拒绝日志使用 `TeachingProcessLogService` 的独立事务保存，避免业务事务回滚时丢失。扫码开始和结束使用现有 `@OperationAudit`，并设置 `recordRequest=false`，防止请求体 Token 进入操作日志。

## 9. 数据库变化

迁移：`database/migration/2026-07-13-teaching-phase8a-qr.sql`。

仅新增：

- `experiment_process_equipment.usage_source VARCHAR(32) NULL`
- 索引 `idx_process_equipment_idempotent(process_id,user_id,equipment_id,status,deleted)`

没有新增二维码表，没有保存 Token，没有更新历史设备使用记录。真实 MySQL 迁移连续执行两次成功，迁移前后 `experiment_process_equipment/experiment_process_log` 均为 `0/0`。

## 10. 文件变化

新增：

- `database/migration/2026-07-13-teaching-phase8a-qr.sql`
- `backend/src/main/java/com/hd/lab/business/dto/EquipmentQrReference.java`
- `backend/src/main/java/com/hd/lab/business/mapper/EquipmentQrResolverMapper.java`
- `backend/src/main/java/com/hd/lab/business/service/EquipmentQrResolverGateway.java`
- `backend/src/main/java/com/hd/lab/teaching/dto/EquipmentQrScanDTO.java`
- `backend/src/main/java/com/hd/lab/teaching/vo/EquipmentScanContextVO.java`
- `backend/src/main/java/com/hd/lab/teaching/service/TeachingProcessLogService.java`
- `backend/src/test/java/com/hd/lab/teaching/TeachingEquipmentQrServiceTest.java`
- `docs/teaching-management/phases/history/phase8a-qr-analysis.md`
- `docs/teaching-management/phases/phase8a-qr.md`

修改：

- `backend/src/main/java/com/hd/lab/teaching/controller/TeachingProcessController.java`
- `backend/src/main/java/com/hd/lab/teaching/service/TeachingProcessService.java`
- `backend/src/main/java/com/hd/lab/teaching/mapper/TeachingProcessMapper.java`
- `backend/src/main/java/com/hd/lab/business/mapper/BusinessMapper.java`

未修改任何前端、`PanoramaExplorer.vue` 或 3D 全景代码。

## 11. 测试结果

- TDD RED：首次运行因 Phase 8A 迁移不存在而失败。
- Phase 8A 目标测试：`TeachingEquipmentQrServiceTest` 15/15 通过。
- Phase 6、7、7.5 和 8A 联合回归：42/42 通过。
- 后端全量测试：129/129 通过，0 failure，0 error。
- Spring Boot 启动、Controller 参数绑定和 Mapper 扫描正常。
- 真实 MySQL 迁移连续执行两次成功。

## 12. Phase 8B 复用约束

Phase 8B 如果从全景热点发起设备使用，只能把全景模块已有 `equipment_id` 交给教学过程 Service，并复用本阶段相同的 `beginEquipmentUsage()/completeEquipmentUsage()` 规则；不得复制使用 SQL、修改设备主状态或建立全景设备使用表。届时可将 `usage_source` 写为另行批准的来源值，但本阶段只产生 `manual/qr`，没有实现任何全景接口。

## 13. 剩余风险

- `qr_token` 当前是长期随机 Token，没有过期或轮换机制；如设备标签泄露，需要由设备模块设计重新生成和失效策略。
- 表唯一键限制同一过程对同一设备只能保存一段使用记录；若未来需要多次取用，必须先设计新的版本/时段模型，不能删除旧唯一键后直接放开。
- 历史无 `reservation_equipment` 数据使用房间范围兼容，仍弱于明确设备分配；应逐步补齐新预约设备清单。
- 设备借用和教学过程使用现在能互斥“开始”，但设备借用审批端尚未反向查询教学活动占用；后续设备模块审批也应接入统一设备可用性 Gateway。
