# 全景热点设备二维码设计

## 目标

在3D全景热点卡片中提供设备二维码按钮和弹窗。二维码必须复用现有设备二维码接口，手机扫码后进入既有设备扫码详情与借用页面，不新增二维码生成方式，不改变原设备借用业务规则。

## 现有链路

- 二维码图片接口为 `GET /api/equipment/{id}/qrcode`。
- `BusinessService.generateEquipmentQrcode` 复用已有 `qr_token`，缺失时生成 token，并把二维码内容设置为 `{frontendBaseUrl}/device/scan/{token}`。
- 前端公开路由 `/device/scan/:token` 加载 `EquipmentScanView.vue`。
- 扫码页通过 `GET /api/equipment/scan/{token}` 获取设备，并通过现有 `POST /api/equipment/borrow` 提交借用申请。

本功能不修改上述生成、扫码和借用链路。

## 数据关联

继续使用现有多态关联：

```text
panorama_hotspot.target_type = 'equipment'
panorama_hotspot.target_id = lab_equipment.id
```

不新增 `equipment_id` 等重复字段。实施前查询两个场景的热点关联状态；已关联且设备存在的记录保持不变。仅当发现未关联热点，且能通过当前场景内的确定设备名称唯一匹配时，才使用受保护 SQL 补齐 `target_type` 和 `target_id`。无法唯一匹配的记录不自动猜测。

## 后端返回

`MemberBExtensionMapper.selectHotspotsBySceneId` 已联查 `lab_equipment`。在该查询中增加：

```text
equipmentQrcodeUrl = /api/equipment/{设备ID}/qrcode
```

仅当热点关联到未删除设备时返回该地址。地址指向现有接口，不在热点服务中生成二维码，也不读取或复制二维码图片内容。

## 前端交互

`PanoramaHotspot` 增加可选 `equipmentQrcodeUrl` 字段。

热点设备卡片在 `targetId` 与 `equipmentQrcodeUrl` 都存在时显示“设备二维码”按钮。点击后：

1. 打开 Element Plus 弹窗并显示加载状态。
2. 复用 `equipmentApi.generateQRCode(targetId)` 请求现有二维码 Blob。
3. 显示设备名称、资产编号和二维码图片。
4. 请求失败时沿用统一错误消息提示。
5. 关闭弹窗、切换二维码或组件卸载时调用 `URL.revokeObjectURL`，避免 Blob URL 泄漏。

二维码图片本身包含既有扫码路由，因此手机扫码后直接进入原设备扫码借用页面。

## 原借用模块兼容

不修改二维码内容、token规则、扫码接口、借用接口、借用状态校验或审批逻辑。

`BusinessListView.vue` 当前存在未清理的 Git 冲突标记。实现前置修复只移除冲突标记并合并保留双方需要的分页、二维码弹窗和设备借用界面行为，不重构该模块。

## 测试

- 后端 mapper/service 测试验证有关联设备的热点包含现有二维码接口地址。
- 前端 `PanoramaExplorer` 测试验证二维码按钮可见、点击调用现有 `equipmentApi.generateQRCode`、弹窗展示图片及无关联设备时不显示按钮。
- 验证 Blob URL 在替换和卸载时释放。
- 运行热点后端测试、二维码/借用后端测试、`PanoramaExplorer`、设备列表和扫码借用相关前端测试。
- 运行前后端构建，确认冲突标记已清除且原借用页面仍可编译。

## 范围边界

本次不创建新的二维码端点、不引入新的二维码库、不改变二维码落地页、不改造借用流程，也不为无法唯一匹配的热点自动关联设备。
