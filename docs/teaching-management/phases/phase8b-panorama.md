# Phase 8B 3D 全景热点与教学实验过程联动

## 1. 实施范围

Phase 8B 在现有 `/extensions/panorama` 页面上增加教学实验上下文，没有新建路由，没有开发完整教学管理前端、Dashboard 或数据分析，也没有修改 Three.js 渲染引擎、GLB 文件、热点坐标、`object_name`、`position_json` 或场景资源 URL。

实施前现状与决策见 `docs/teaching-management/phases/history/phase8b-panorama-analysis.md`。

## 2. 普通全景模式

URL 不含有效 `processId` 时保持原行为：

- `PanoramaExplorer.loadScenes()` 和 `loadScene()` 继续加载场景及热点。
- `GLTFLoader`、`SkeletonUtils.clone()`、相机、OrbitControls、射线点击和 GSAP 聚焦逻辑不变。
- 设备卡片继续显示热点关联的设备信息。
- 二维码按钮继续调用设备模块。
- 不调用教学过程 API，不显示开始使用或结束使用按钮。
- 非 `equipment` 类型热点以及没有 `target_id` 的热点不会调用教学设备接口。

## 3. 教学实验模式与路由上下文

继续使用现有路由：

```text
/extensions/panorama?processId=123&taskId=45
```

- `processId` 由 `PanoramaExplorer` 解析为正整数，并调用 `teachingApi.getProcessDetail()`。
- `taskId` 只展示为导航上下文，不发送到设备操作接口，不参与授权。
- 页面显示过程任务、学生、实验室和状态。
- 教师或管理员代理学生操作时显示“教师/管理员代操作”。
- 过程不是 `running` 时保留全景浏览，禁用设备操作并展示原因。

## 4. 场景与实验室一致性

`MemberBExtensionMapper.selectPanoramaScene()` 在既有响应中增加 `ps.room_id AS roomId`。前端比较：

```text
teachingProcess.roomId == panoramaScene.roomId
```

不一致时仍保留 GLB、热点和二维码浏览，显示“当前实验过程不属于该实验室，无法操作设备。”并禁用教学命令。

后端不信任前端结果。三个 Phase 8B 接口都接收当前 `sceneId`，`TeachingProcessMapper.panoramaSceneRoom()` 读取启用场景的真实 `room_id`，`TeachingProcessService.validatePanoramaScene()` 再次与过程 `room_id` 比较；开始和结束还继续检查设备 `room_id`。

## 5. 全景设备上下文接口

### GET `/api/teaching/process/{processId}/equipment/{equipmentId}/context?sceneId={sceneId}`

Controller 权限：`teaching:process:view`。

返回 `PanoramaEquipmentContextVO`：

- `processId/equipmentId`
- `assetNo/equipmentName/equipmentType/equipmentStatus`
- `equipmentRoomId/processRoomId`
- `allowed/deniedReason`
- `activeUsageId/usageStatus/usageSource`
- `canStart/canEnd`

`TeachingProcessService.panoramaContext()` 通过 `EquipmentQrResolverGateway.resolveById()` 获取设备，并复用 `validateEquipmentPolicy()` 检查设备状态、实验室、教学预约、场地预约、时间窗口和预约设备范围。活动占用仍由 `TeachingProcessMapper.activeEquipmentUsage()` 统一查询。

## 6. 开始和结束使用流程

### POST `/api/teaching/process/{processId}/equipment/{equipmentId}/panorama/start?sceneId={sceneId}`

- Controller 固定调用 `TeachingProcessService.panoramaStart()`，客户端不能提交来源。
- 最终调用 Phase 8A 已有 `beginEquipmentUsage()`。
- 写入 `experiment_process_equipment.usage_source='panorama'`。
- 使用相同的过程行锁、设备行锁和活动占用 `FOR UPDATE` 当前读。
- 同过程、学生、设备重复开始返回原 `activeUsageId`。
- 写入 `PANORAMA_EQUIPMENT_START` 过程日志并接入 `@OperationAudit`。

### POST `/api/teaching/process/{processId}/equipment/{equipmentId}/panorama/end?sceneId={sceneId}`

- 最终调用 Phase 8A 已有 `completeEquipmentUsage()`。
- 重复结束返回已完成记录，不重复更新 `actual_return_at`。
- 写入 `PANORAMA_EQUIPMENT_END` 过程日志并接入 `@OperationAudit`。

上下文成功记录 `PANORAMA_EQUIPMENT_CONTEXT`；业务拒绝通过 `TeachingProcessLogService.panoramaDenied()` 的独立事务记录 `PANORAMA_EQUIPMENT_DENIED`。日志包含过程、设备、操作者、结果和原因，不包含二维码 Token。

## 7. 并发与幂等复用

全景、二维码和人工入口共用同一套 `TeachingProcessService.beginEquipmentUsage()/completeEquipmentUsage()` 和 Mapper SQL：

1. 锁定 `experiment_process`。
2. 锁定 `lab_equipment`。
3. 使用 `experiment_process_equipment ... FOR UPDATE` 当前读复检活动占用。
4. 校验过程、房间、预约、设备范围和资源状态。
5. 插入一条活动记录，或幂等返回当前过程已有记录。

真实并发测试让全景入口与二维码入口同时竞争同一设备，验证恰好一个成功、一个返回业务拒绝。全景记录存在时，原人工入口也不能产生第二条活动占用。

## 8. 前端 API 与类型

新增 `frontend/src/api/teaching.ts`：

- `getProcessDetail(processId)`
- `getPanoramaEquipmentContext(processId, equipmentId, sceneId)`
- `startPanoramaEquipment(processId, equipmentId, sceneId)`
- `endPanoramaEquipment(processId, equipmentId, sceneId)`

所有方法复用 `frontend/src/api/client.ts` 的 Axios 实例、Bearer Token 注入和 `unwrapApiResponse()`，`PanoramaExplorer.vue` 中没有散落 Axios 请求。

新增 `frontend/src/types/teaching.ts`：

- `TeachingProcessBrief`
- `PanoramaEquipmentContext`
- `ProcessEquipmentUsage`

已知教学结构使用明确 TypeScript 字段，没有以 `Record<string, unknown>` 替代。

## 9. 全景组件变化

`PanoramaExplorer.vue` 只扩展教学交互层：

- 加载过程详情并展示教学模式上下文。
- 当前设备热点按 `processId + equipmentId + sceneId` 加载使用上下文。
- 展示教学使用状态、登记来源和拒绝原因。
- 设备热点提供“查看设备详情”，导航到现有 `/equipment?equipmentId=...`，不新建设备详情页面。
- `canStart=true` 显示“开始使用”；`canEnd=true` 显示“结束使用”。
- 每个设备用独立 loading ID 防止重复点击。
- 操作成功只调用 `loadTeachingEquipmentContext()`，不调用 `loadScene()` 或 `rebuildLabScene()`。
- 教学 API 失败只更新教学错误提示，不释放 renderer、不清空模型缓存、不重置相机。
- 使用 `useAuthStore.auth.can()` 与 `PermissionButton` 控制命令显示。

## 10. 二维码复用

热点二维码仍调用 `equipmentApi.generateQRCode(equipmentId)`：

- 请求设备模块现有 Blob 接口。
- 使用 `URL.createObjectURL()` 展示。
- 热点切换、对话框关闭和组件卸载调用 `URL.revokeObjectURL()`。
- 前端不生成二维码，不读取 `qrToken`，教学后端的全景接口也不接收 `qrToken`。
- 二维码失败只显示错误，不影响热点详情或 GLB 浏览。

## 11. 权限与数据范围

- 学生：Controller 需要 `teaching:process:start`，Service 只允许过程学生本人操作 `running` 过程。
- 教师：需要 `teaching:process:manage`，且过程任务课程教师必须是本人；前端标识代操作。
- 管理员：需要明确 `teaching:process:manage`；前端标识代操作。
- 实验室管理员：可凭 `teaching:process:view` 查看负责实验室上下文，前端不显示命令；Service 即使收到命令也明确拒绝代操作。

前端隐藏和禁用不替代 `@PreAuthorize` 与 `TeachingProcessService.requireViewScope()/requireEquipmentOperator()`。

## 12. 数据库变化

本阶段没有数据库迁移。

Phase 8A 的 `experiment_process_equipment.usage_source VARCHAR(32)` 已支持 `panorama`。没有新增表、索引或兼容字段，没有修改历史记录，也没有更新 `lab_equipment.status`。

## 13. 新增和修改文件

新增：

- `backend/src/main/java/com/hd/lab/teaching/vo/PanoramaEquipmentContextVO.java`
- `backend/src/test/java/com/hd/lab/teaching/TeachingPanoramaEquipmentServiceTest.java`
- `frontend/src/api/teaching.ts`
- `frontend/src/api/teaching.test.ts`
- `frontend/src/types/teaching.ts`
- `docs/teaching-management/phases/history/phase8b-panorama-analysis.md`
- `docs/teaching-management/phases/phase8b-panorama.md`

修改：

- `backend/src/main/java/com/hd/lab/teaching/controller/TeachingProcessController.java`
- `backend/src/main/java/com/hd/lab/teaching/service/TeachingProcessService.java`
- `backend/src/main/java/com/hd/lab/teaching/service/TeachingProcessLogService.java`
- `backend/src/main/java/com/hd/lab/teaching/mapper/TeachingProcessMapper.java`
- `backend/src/main/java/com/hd/lab/extensions/mapper/MemberBExtensionMapper.java`
- `frontend/src/views/PanoramaExplorer.vue`
- `frontend/src/views/PanoramaExplorer.test.ts`
- `frontend/src/types/api.ts`

## 14. 测试与兼容性验证

- TDD RED：后端新接口请求未映射，前端教学模式元素不存在，测试按预期失败。
- `TeachingPanoramaEquipmentServiceTest`：14 项通过。
- `TeachingEquipmentQrServiceTest`：15 项通过。
- `TeachingProcessServiceTest`：10 项通过。
- `PanoramaExplorer.test.ts`：20 项通过。
- `frontend/src/api/teaching.test.ts`：4 项通过。
- `npm.cmd run build`：通过，命令已包含 `vue-tsc --noEmit` 与 Vite 生产构建。
- 后端全量 Maven 回归：143/143 通过，0 failure，0 error。
- 前端全量 Vitest 回归：122/122 通过，32 个测试文件全部成功。
- 独立 `vue-tsc --noEmit`：通过。

`LoginAuditServiceTest` 会按既有用例故意输出一次“database unavailable”模拟日志，但测试本身通过；这不是 Phase 8B 失败。

## 15. 剩余风险

- `experiment_process_equipment` 既有唯一键仍限制同一过程对同一设备只能保存一段使用历史，本阶段不改变 Phase 8A 决策。
- 历史无 `reservation_equipment` 的预约仍使用 Phase 8A 的同实验室兼容规则。
- 全景构建存在既有大 chunk 告警，属于 Three.js/Element Plus 资源体积问题；本阶段禁止重构渲染和构建分包，因此不处理。
- Vitest 的浅挂载环境对未全局注册的 Element Plus 组件输出既有解析告警，但断言、类型检查和生产构建均通过；不影响运行时由应用入口注册的 Element Plus。
