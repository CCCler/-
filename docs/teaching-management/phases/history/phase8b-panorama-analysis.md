# Phase 8B 3D 全景与教学实验过程联动现状分析

## 1. 扫描范围与结论

本阶段以现有全景路由和教学过程设备使用能力为唯一扩展点，不新建全景路由、不修改 Three.js/GLB 渲染主体、不复制设备占用模型，也不需要数据库迁移。

- 前端全景页面：`frontend/src/views/PanoramaExplorer.vue`。
- 前端路由：`frontend/src/router/index.ts` 中的 `/extensions/panorama`。
- 全景 API：`frontend/src/api/modules.ts` 中的 `extensionApi.panoramas()`、`extensionApi.panoramaScene()`。
- 二维码 API：`frontend/src/api/modules.ts` 中的 `equipmentApi.generateQRCode()`。
- 全景后端：`MemberBExtensionController`、`MemberBExtensionService`、`MemberBExtensionMapper`。
- 教学过程设备能力：`TeachingProcessController`、`TeachingProcessService`、`TeachingProcessMapper`。

## 2. 当前全景页面实现

### 2.1 场景与 GLB 加载

`PanoramaExplorer.loadScenes()` 调用 `extensionApi.panoramas()`，默认选中第一条场景；`loadScene()` 调用 `extensionApi.panoramaScene(id)`，随后执行 `rebuildLabScene()`。

`rebuildLabScene()` 使用 `sceneDetail.coverUrl`，为空时回退到 `panoramaModels.ts` 的 `labModelUrl`。`GLTFLoader.loadAsync()` 加载模型，`SkeletonUtils.clone()` 克隆后挂载到 Three.js 场景。相机、`OrbitControls`、射线点击与 GSAP 聚焦逻辑均集中在 `PanoramaExplorer.vue`，本阶段不重构。

### 2.2 热点点击、对象与选择状态

- `sceneDetail.hotspots` 是热点数据源。
- `selectedHotspotId` 控制下拉选择，`selectedHotspot` 保存当前热点。
- `focusHotspot()` 优先通过 `hotspot.objectName` 调用 `threeScene.getObjectByName()`；找不到时才解析 `positionJson`。
- `onCanvasClick()` 从 Three.js 对象的 `userData.hotspot` 取得热点。
- 本阶段不得修改 `panorama_hotspot.object_name/position_json/x/y/z` 或 GLB 资源。

### 2.3 设备卡片的数据来源

`MemberBExtensionMapper.selectHotspotsBySceneId()` 将 `panorama_hotspot.target_id` 关联到 `lab_equipment.id`，并返回：

- `targetType/targetId`
- `equipmentAssetNo`
- `equipmentName`
- `equipmentType`
- `equipmentModel`
- `equipmentStatus`
- `equipmentQrcodeUrl`

因此设备热点通过 `target_type='equipment'` 和 `target_id` 获得 `equipmentId`。非设备热点、`target_id` 为空的热点不具备教学设备操作能力，必须继续保持可浏览。

当前卡片只展示设备静态信息和二维码，不包含教学过程设备使用状态。

## 3. 全景后端与数据库

### 3.1 调用链

- `GET /api/panoramas` -> `MemberBExtensionController.panoramas()` -> `MemberBExtensionService.panoramas()` -> `MemberBExtensionMapper.selectPanoramas()` -> `panorama_scene`。
- `GET /api/panoramas/{id}/scene` -> `MemberBExtensionController.panoramaScene()` -> `MemberBExtensionService.panoramaScene()` -> `selectPanoramaScene()` + `selectHotspotsBySceneId()` -> `panorama_scene/panorama_hotspot/lab_equipment`。

### 3.2 场景实验室字段缺口

`panorama_scene.room_id` 已存在，`MemberBExtensionMapper.selectPanoramas()` 可按 `roomId` 筛选，但 `selectPanoramaScene()` 当前只返回 `roomName/location`，没有返回 `roomId`。

最小兼容改造是在原场景详情 SELECT 中增加 `ps.room_id AS roomId`。这是兼容性响应字段扩展，不新增表、不修改历史数据。前端据此提示场景与过程实验室是否一致；真正授权仍由教学后端重新校验。

## 4. 二维码能力复用

`PanoramaExplorer.openEquipmentQrcode()` 已调用 `equipmentApi.generateQRCode(hotspot.targetId)`。该方法请求设备模块 `/equipment/{id}/qrcode` 的 Blob，并使用 `URL.createObjectURL()` 显示；热点切换、对话框关闭和组件卸载时调用 `URL.revokeObjectURL()`。

Phase 8B 继续复用这条链路，不在前端生成二维码，不读取或传递 `qrToken`，二维码展示不等于开始设备使用。

## 5. 教学过程与设备使用现状

### 5.1 既有接口

- 人工开始：`POST /api/teaching/process/{id}/equipment/start`。
- 人工结束：`POST /api/teaching/process/{id}/equipment/end`。
- 扫码预览：`GET /api/teaching/process/{id}/equipment/scan-context`。
- 扫码开始：`POST /api/teaching/process/{id}/equipment/scan/start`。
- 扫码结束：`POST /api/teaching/process/{id}/equipment/scan/end`。

### 5.2 统一规则与写入

`TeachingProcessService.beginEquipmentUsage()` 和 `completeEquipmentUsage()` 已统一处理：过程权限、RUNNING 状态、设备锁、设备状态、过程房间、教学预约、场地预约、预约时间、预约设备范围、活动占用、重复开始和重复结束。

`TeachingProcessMapper.startEquipment()` 写入 `experiment_process_equipment.usage_source`：人工入口为 `manual`，二维码入口为 `qr`。字段为 `VARCHAR(32)`，可直接写入 `panorama`，无需迁移。

## 6. 路由教学上下文

继续使用现有 `/extensions/panorama`，教学模式通过 query 传入：

```text
/extensions/panorama?processId=123&taskId=45
```

- `processId` 是唯一授权上下文，用于加载过程详情和所有设备操作。
- `taskId` 仅用于页面上下文和返回导航，不参与设备授权。
- 没有合法 `processId` 时进入普通模式，不调用教学 API、不显示开始/结束按钮。

## 7. 推荐新增后端接口

需要新增少量接口，但不新增 Mapper 写入模型：

- `GET /api/teaching/process/{processId}/equipment/{equipmentId}/context`
- `POST /api/teaching/process/{processId}/equipment/{equipmentId}/panorama/start`
- `POST /api/teaching/process/{processId}/equipment/{equipmentId}/panorama/end`

按 ID 的上下文入口必须通过 `EquipmentQrResolverGateway.resolveById()` 获取设备，并复用 `TeachingProcessService` 的统一策略。开始/结束必须继续调用现有统一内部方法，由 Controller 固定来源为 `panorama`，客户端不能提交 `usageSource`。

## 8. 双模式兼容方案

### 普通模式

- 不存在 `processId`。
- 现有场景、GLB、热点、设备详情和二维码行为不变。
- 非设备热点或无 `target_id` 热点不请求教学接口。
- 不显示教学开始/结束按钮。

### 教学实验模式

- 先通过教学 API 加载 `TeachingProcessService.detail()` 对应的过程详情。
- 过程数据范围仍由 Service 校验。
- 比较 `process.roomId` 与 `scene.roomId`；不一致时全景继续可看，仅禁用教学操作并展示原因。
- 设备热点选中时按 `processId + equipmentId` 加载统一上下文。
- 操作成功仅刷新当前热点上下文，不调用 `loadScene()`，不重建 GLB、不重置相机。
- API 失败只更新教学上下文错误，不销毁 Three.js 状态。

## 9. 权限边界

- Controller 使用 `@PreAuthorize` 做接口权限门槛。
- `TeachingProcessService.requireViewScope()` 控制学生本人、任课教师、负责实验室管理员和管理员的查看范围。
- `requireEquipmentOperator()` 控制学生本人、具备 `teaching:process:manage` 的任课教师或管理员；实验室管理员默认只能查看。
- 前端使用 `useAuthStore.auth.can()` 与 `PermissionButton` 控制按钮可见性和代操作提示，但不替代后端校验。

## 10. 风险与约束

- `panorama_scene` 详情缺少 `roomId` 是当前唯一必要的全景响应补充。
- `experiment_process_equipment` 当前唯一键限制同一过程对同一设备只能保存一段使用历史，本阶段保持 Phase 8A 口径。
- 页面初始化和热点切换存在异步竞争风险，需要只接纳当前 `processId/equipmentId` 对应的上下文响应。
- 教学 API 异常不能进入 `rebuildLabScene()` 错误路径，否则可能误伤现有相机和模型状态。
- 前端显示的 `taskId` 不可信，后端不得使用它决定授权。
