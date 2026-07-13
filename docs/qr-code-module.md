# 二维码模块

## 概述

二维码模块围绕**设备身份识别**设计，包含三个核心环节：**生成** → **扫码** → **交互**。

```
┌─────────────┐     ┌──────────────┐     ┌─────────────────┐
│  生成二维码   │ ──▶ │   贴到设备上   │ ──▶ │  手机/平板扫码    │
│  (管理端)     │     │              │     │  /device/scan/:t │
└─────────────┘     └──────────────┘     └────────┬────────┘
                                                   │
                                                   ▼
                                         ┌─────────────────┐
                                         │  扫码落地页       │
                                         │  查看信息/借/修   │
                                         └─────────────────┘
```

---

## 1. 二维码生成

**触发**：[BusinessService.java](backend/src/main/java/com/hd/lab/business/service/BusinessService.java) → `generateEquipmentQrcode(id)` 方法

**流程**：

1. 为设备生成唯一 UUID token → 存到 `lab_equipment` 表的 `qr_token` 字段
2. 编码内容 = 设备扫码落地页 URL：`http://{frontend}/device/scan/{token}`
   - 前端地址由 `application.yml` 中的 `app.qrcode.frontend-base-url` 配置
3. 使用 **ZXing**（Google 开源二维码库）生成 360×360 PNG
4. API — `GET /api/equipment/{id}/qrcode` 直接返回图片字节流

**关键代码**：

```java
// BusinessService.java
public byte[] generateEquipmentQrcode(Long id) {
    // 1. 获取设备详情，检查是否已有 token
    // 2. 没有则生成新 UUID token
    // 3. token 存入数据库（qr_token, qr_url, qr_image 字段）
    // 4. 调用 createQrcodePng(qrUrl) 生成 PNG
}

private byte[] createQrcodePng(String content) {
    QRCodeWriter writer = new QRCodeWriter();
    BitMatrix matrix = writer.encode(content, BarcodeFormat.QR_CODE, 360, 360, hints);
    // 写入 PNG 字节流
}
```

**访问方式**：

- 后端图片 API：`GET /api/equipment/{id}/qrcode`（返回 `image/png`）
- 前端入口：设备管理页面 → 设备详情 → 查看/下载二维码

---

## 2. 扫码落地页

`EquipmentScanView.vue`，路由 `/device/scan/:token`，**公开访问无需登录**。

**页面展示**：

- 设备名称、型号、资产编号
- 当前状态（正常/维保中/借用中/已报废）→ 彩色标签
- 所属实验室、设备类型等基本信息
- 维保历史记录列表

---

## 3. 扫码后操作

| 功能 | 接口 | 说明 |
|------|------|------|
| **设备借用** | `POST /api/equipment/borrow` | 选择日期 + 时段 + 填写用途 → 提交申请等待审批 |
| **设备报修** | 跳转 `/device/repair/:id` | 提交故障描述 |
| **查看维护历史** | `GET /api/equipment/{id}/maintenance-history` | 维修工单列表，含故障描述、处理人、状态 |

> 借用时需要登录（未登录会跳转到登录页后再回来）。

---

## 4. 前端 API

| 方法 | 路径 | 说明 |
|------|------|------|
| `equipmentApi.scanEquipment(token)` | `GET /api/equipment/scan/{token}` | 扫码获取设备信息 |
| `equipmentApi.maintenanceHistory(id)` | `GET /api/equipment/{id}/maintenance-history` | 获取维护历史列表 |
| `equipmentApi.createBorrow(body)` | `POST /api/equipment/borrow` | 提交设备借用申请 |

---

## 5. 核心依赖

| 技术 | 用途 |
|------|------|
| ZXing (`com.google.zxing:core`) | 二维码编码生成 |
| `QRCodeWriter` → `BitMatrix` → `MatrixToImageWriter` | 二维码图像渲染管线 |
| UUID | 每台设备唯一扫码 token |
| `app.qrcode.frontend-base-url` | `application.yml` 配置，决定二维码内容中的前端地址 |

---

## 6. 数据库字段

`lab_equipment` 表中的二维码相关字段：

| 字段 | 类型 | 说明 |
|------|------|------|
| `qrcode_url` | VARCHAR(255) | 扫描落地页 URL |
| `qr_token` | VARCHAR(128) | 设备唯一扫码 token（UUID） |

---

## 7. 典型使用场景

1. 管理员在**设备管理**后台为每台设备生成二维码
2. 将二维码打印后贴在设备机身上
3. 学生/教师用手机扫描设备二维码 → 进入落地页
4. 查看设备状态 → 直接提交借用申请或报修

---

## 8. 相关文件

| 文件 | 职责 |
|------|------|
| [BusinessController.java](backend/src/main/java/com/hd/lab/business/controller/BusinessController.java) | 二维码生成 + 扫码 + 借用 API 端点 |
| [BusinessService.java](backend/src/main/java/com/hd/lab/business/service/BusinessService.java) | 核心业务逻辑：生成/扫码/借用 |
| [BusinessMapper.java](backend/src/main/java/com/hd/lab/business/mapper/BusinessMapper.java) | 数据库操作 |
| [EquipmentScanView.vue](frontend/src/views/EquipmentScanView.vue) | 扫码落地页 |
| [BusinessListView.vue](frontend/src/views/BusinessListView.vue) | 设备管理列表（含二维码入口） |
| [modules.ts](frontend/src/api/modules.ts) | 前端 API 封装 |
| [application.yml](backend/src/main/resources/application.yml) | 二维码前端地址配置 |
