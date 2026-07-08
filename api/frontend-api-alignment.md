# 前端接口使用与需求说明书 API 对照

## 1. 结论

当前 Vue 前端已经预留统一请求层和 mock API 封装，但尚未真正调用后端 HTTP 接口。后端实现时应优先按照需求说明书中的 `/api` 路径提供真实接口，然后把 `frontend/src/api/modules.ts` 中的 mock 返回替换为 `http.get/post/put/delete` 调用。

前端当前实际使用的 API 封装只有三组：

- `authApi.login`
- `dashboardApi.metrics`
- `dashboardApi.trend`
- `businessApi.list`

其它页面目前是静态展示或直接引用 mock 数据，后端可以按本文档的“建议补齐接口”逐步实现。

## 2. 前端统一响应约定

前端当前类型定义位于 `frontend/src/types/api.ts`。

```ts
interface ApiResponse<T> {
  code: number
  message: string
  data: T
  traceId: string
}

interface PageResult<T> {
  records: T[]
  total: number
  page: number
  size: number
}
```

建议后端统一返回：

```json
{
  "code": 0,
  "message": "ok",
  "data": {},
  "traceId": "request-trace-id"
}
```

约定：

- `code = 0` 表示成功。
- 非 0 表示业务错误。
- `traceId` 用于联调和日志定位。
- 分页列表统一放在 `data.records / data.total / data.page / data.size`。

## 3. 当前前端封装与需求 API 对照

| 前端封装 | 当前 mock 行为 | 需求说明书 API | 对齐状态 | 后端建议 |
| --- | --- | --- | --- | --- |
| `authApi.login(request)` | 根据用户名返回 token、用户、权限、菜单 | `POST /api/auth/login` | 已对齐方向 | 必须优先实现 |
| `dashboardApi.metrics()` | 返回设备可用率、今日预约、环境告警、低库存 | `GET /api/efficiency/overview`、`GET /api/safety/dashboard`、`GET /api/iot/realtime` | 需求中无单独 dashboard 汇总接口 | 建议新增 `GET /api/dashboard/summary` 或由前端聚合多个接口 |
| `dashboardApi.trend()` | 返回近 7 日趋势点 | `GET /api/iot/history`、`GET /api/efficiency/overview` | 部分匹配 | 建议新增 `GET /api/dashboard/trends` 或复用 IoT/效能接口 |
| `businessApi.list('equipment')` | 返回设备列表 mock | `GET /api/equipment` | 已对齐 | 按需求实现分页、类型、状态、房间筛选 |
| `businessApi.list('rooms')` | 返回场地列表 mock | `GET /api/rooms/available` | 部分匹配 | 前端当前需要“场地管理列表”，建议后端补 `GET /api/rooms`，可用房间仍保留 `GET /api/rooms/available` |
| `businessApi.list('safety')` | 返回安全事件列表 mock | `POST /api/safety/events`、`GET /api/safety/dashboard` | 缺少列表接口 | 建议补 `GET /api/safety/events` |
| `businessApi.list('materials')` | 返回耗材药剂列表 mock | `GET /api/materials` | 已对齐 | 按需求实现库存、危化品、低库存筛选 |

## 4. 后端优先实现接口

### 4.1 认证与权限

#### POST `/api/auth/login`

需求来源：需求说明书接口总表。

请求：

```json
{
  "username": "admin",
  "password": "123456"
}
```

响应 `data`：

```json
{
  "token": "jwt-token",
  "user": {
    "id": 1,
    "username": "admin",
    "realName": "系统管理员",
    "userType": "admin",
    "dept": "计算机学院",
    "status": "enabled"
  },
  "permissions": ["dashboard:view", "equipment:view", "system:view"],
  "menus": [
    {
      "path": "/dashboard",
      "title": "工作台",
      "icon": "DataBoard",
      "permission": "dashboard:view"
    }
  ]
}
```

说明：

- `menus.path` 必须和前端路由一致。
- `menus.icon` 当前使用 Element Plus Icons 名称，例如 `DataBoard`、`Cpu`、`OfficeBuilding`、`Monitor`。
- 前端当前刷新恢复会再次调用登录 mock；真实后端建议补充 `GET /api/auth/me`。

#### 建议新增 GET `/api/auth/me`

用途：根据 token 获取当前用户、权限、菜单，支持刷新恢复。

响应 `data` 同登录接口去掉 `token` 也可以，或保留 token 均可。

### 4.2 工作台

需求说明书中未定义单独工作台接口，但前端首页需要聚合数据。建议后端新增两个 BFF 风格接口，降低前端多接口聚合成本。

#### 建议新增 GET `/api/dashboard/summary`

响应 `data`：

```json
[
  {
    "label": "设备可用率",
    "value": "86%",
    "delta": "+4.2%",
    "tone": "good"
  },
  {
    "label": "今日预约",
    "value": 18,
    "delta": "6 待审批",
    "tone": "neutral"
  }
]
```

`tone` 枚举：`good`、`warn`、`risk`、`neutral`。

#### 建议新增 GET `/api/dashboard/trends`

响应 `data`：

```json
[
  { "label": "07-01", "value": 12 },
  { "label": "07-02", "value": 18 }
]
```

可选替代方案：

- 前端分别调用 `GET /api/efficiency/overview`
- `GET /api/iot/history`
- `GET /api/safety/dashboard`

如果采用替代方案，需要前端后续改造聚合逻辑。

### 4.3 设备管理

#### GET `/api/equipment`

需求来源：需求说明书 5.1 和接口总表。

请求参数建议：

| 参数 | 类型 | 说明 |
| --- | --- | --- |
| `page` | number | 页码 |
| `size` | number | 每页条数 |
| `keyword` | string | 编号、名称、负责人 |
| `status` | string | 设备状态 |
| `roomId` | number | 所属房间 |
| `equipmentType` | string | 设备类型 |

响应 `data.records[]`：

```json
{
  "id": 1,
  "code": "EQ-A301-001",
  "name": "边缘计算实验箱",
  "status": "available",
  "owner": "实验室管理员",
  "updatedAt": "2026-07-06 09:20"
}
```

前端当前列表通用字段：`id`、`code`、`name`、`status`、`owner`、`updatedAt`。

需求中还包含：

- `POST /api/equipment/borrow`
- `PUT /api/equipment/{id}/status`
- `POST /api/maintenance-orders`

这些接口对应前端后续“借用 / 状态修改 / 维保”操作。

### 4.4 场地预约

需求已有：

- `GET /api/rooms/available`
- `POST /api/reservations`
- `PUT /api/reservations/{id}/approve`
- `GET /api/rooms/{id}/calendar`

前端当前 `/rooms` 页面是“场地预约列表/场地管理列表”，建议后端额外提供：

#### 建议新增 GET `/api/rooms`

响应字段可复用通用业务列表：

```json
{
  "id": 1,
  "code": "LAB-A301",
  "name": "软件工程实验室A301",
  "status": "open",
  "owner": "实验室管理员",
  "updatedAt": "2026-07-06 08:30"
}
```

### 4.5 安全管理

需求已有：

- `POST /api/safety/events`
- `PUT /api/safety/events/{id}/assign`
- `POST /api/safety/rectifications`
- `GET /api/safety/dashboard`

前端当前 `/safety` 页面需要安全事件列表，建议补充：

#### 建议新增 GET `/api/safety/events`

响应字段可复用通用业务列表：

```json
{
  "id": 1,
  "code": "SAFE-20260706-01",
  "name": "B402 VOC 超阈值",
  "status": "assigned",
  "owner": "安全员",
  "updatedAt": "2026-07-06 11:05"
}
```

### 4.6 耗材药剂

需求已有：

- `GET /api/materials`
- `POST /api/material-applications`
- `PUT /api/material-applications/{id}/approve`
- `GET /api/materials/alerts`

前端当前 `/materials` 页面可直接对接 `GET /api/materials`。

响应字段当前按通用列表：

```json
{
  "id": 1,
  "code": "MAT-001",
  "name": "无水乙醇",
  "status": "warning",
  "owner": "实验中心",
  "updatedAt": "2026-07-06 09:00"
}
```

### 4.7 IoT 环境监测

需求已有：

- `POST /api/iot/readings`
- `GET /api/iot/realtime`
- `POST /api/iot/rules`
- `GET /api/iot/history`

前端当前 `/iot` 页面尚未走 API，后续建议：

- 页面顶部实验室选择后调用 `GET /api/iot/realtime?roomCode=LAB-B402`
- 趋势图调用 `GET /api/iot/history?roomCode=LAB-B402&metric=voc&period=7d`

建议 `GET /api/iot/realtime` 响应 `data`：

```json
{
  "roomCode": "LAB-B402",
  "metrics": [
    { "label": "温度", "value": "24.8°C", "status": "normal" },
    { "label": "VOC", "value": "预警", "status": "warning" }
  ]
}
```

### 4.8 教学管理

需求已有：

- `POST /api/courses`
- `POST /api/experiment-tasks`
- `POST /api/attendance/check-in`
- `PUT /api/grades/{id}`

前端当前 `/teaching` 是静态实验任务表。后续建议补：

- `GET /api/experiment-tasks`
- `GET /api/courses`

用于任务列表和课程筛选。

### 4.9 效能管理

需求已有：

- `GET /api/efficiency/overview`
- `GET /api/efficiency/equipment`
- `GET /api/efficiency/rooms`
- `POST /api/reports/export`

前端当前 `/efficiency` 直接引用 mock 指标和趋势。后续可先对接：

- `GET /api/efficiency/overview`

### 4.10 系统管理

需求已有：

- `POST /api/users/import`
- `PUT /api/users/{id}/roles`
- `GET /api/users/{id}/qualifications`
- `POST /api/access-records`
- `GET /api/system/health`
- `GET /api/system/logs`
- `POST /api/system/backups`
- `GET /api/system/nodes`
- `GET /api/api-logs`

前端当前 `/system` 为标签页占位。后续建议优先补：

- `GET /api/users`
- `GET /api/roles`
- `GET /api/api-logs`
- `GET /api/system/health`

## 5. 需求说明书接口完整清单

以下接口来自 `docs/02_requirements/智慧实验室运行及管理平台-需求与设计说明书.md`。

| 模块 | 需求接口 |
| --- | --- |
| 认证与权限 | `POST /api/auth/login` |
| 人员管理 | `GET /api/users`、`POST /api/users/import`、`PUT /api/users/{id}/roles`、`GET /api/users/{id}/qualifications`、`POST /api/access-records` |
| 设备管理 | `GET /api/equipment`、`POST /api/equipment/borrow`、`PUT /api/equipment/{id}/status`、`POST /api/maintenance-orders` |
| 场地管理 | `GET /api/rooms/available`、`POST /api/reservations`、`PUT /api/reservations/{id}/approve`、`GET /api/rooms/{id}/calendar` |
| 物联网 | `POST /api/iot/readings`、`GET /api/iot/realtime`、`POST /api/iot/rules`、`GET /api/iot/history` |
| 教学 | `POST /api/courses`、`POST /api/experiment-tasks`、`POST /api/attendance/check-in`、`PUT /api/grades/{id}` |
| 数字实验 | `GET /api/digital-experiments`、`POST /api/experiment-submissions`、`GET /api/submissions/{id}`、`POST /api/files` |
| 耗材药剂 | `GET /api/materials`、`POST /api/material-applications`、`PUT /api/material-applications/{id}/approve`、`GET /api/materials/alerts` |
| 样品送检 | `POST /api/samples`、`POST /api/inspection-applications`、`PUT /api/inspection-tasks/{id}/assign`、`POST /api/inspection-reports` |
| 电子记录本 | `POST /api/eln/notebooks`、`POST /api/eln/entries`、`POST /api/eln/reviews`、`GET /api/eln/entries/{id}/versions` |
| 安全管理 | `POST /api/safety/events`、`PUT /api/safety/events/{id}/assign`、`POST /api/safety/rectifications`、`GET /api/safety/dashboard` |
| 卫生值日 | `POST /api/duty/schedules`、`POST /api/duty/checkins`、`POST /api/hygiene/scores`、`GET /api/duty/calendar` |
| 科研活动 | `POST /api/research/projects`、`POST /api/research/activities`、`PUT /api/research/activities/{id}/approve`、`POST /api/research/outputs` |
| 3D 全景展示 | `GET /api/panoramas`、`POST /api/panoramas/{id}/hotspots`、`GET /api/panoramas/{id}/scene`、`POST /api/visit-logs` |
| 效能管理 | `GET /api/efficiency/overview`、`GET /api/efficiency/equipment`、`GET /api/efficiency/rooms`、`POST /api/reports/export` |
| 开放接口服务 | `POST /api/open/auth/token`、`GET /api/open/labs`、`POST /api/open/iot/readings`、`GET /api/api-logs` |
| 系统配置 | `GET /api/system/health`、`GET /api/system/logs`、`POST /api/system/backups`、`GET /api/system/nodes` |

## 6. 前端后续改造点

后端接口完成后，前端建议按以下顺序替换 mock：

1. `authApi.login` 改为 `http.post('/auth/login', request)`。
2. 增加 `authApi.me`，刷新恢复时调用 `http.get('/auth/me')`。
3. `businessApi.list` 按模块映射真实 GET 接口：
   - equipment -> `/equipment`
   - rooms -> `/rooms` 或 `/rooms/available`
   - safety -> `/safety/events`
   - materials -> `/materials`
4. `dashboardApi.metrics` 和 `dashboardApi.trend` 改为 dashboard 聚合接口，或拆分调用 IoT/效能/安全接口。
5. IoT、教学、效能、系统管理页面由静态数据改为 API 数据。

## 7. 前端 mock/真实接口切换方式

当前前端已经支持 mock 和真实接口双模式，默认仍走 mock，因此后端接口没写完时页面不会坏。

在 `frontend/.env.local` 中配置：

```env
VITE_USE_MOCK=true
VITE_REAL_API_MODULES=
```

### 7.1 只测试某个已完成模块

如果后端只完成了登录和设备模块：

```env
VITE_USE_MOCK=true
VITE_REAL_API_MODULES=auth,equipment
```

然后重启前端：

```bash
npm run dev
```

效果：

- `auth` 走真实 `POST /api/auth/login`
- `equipment` 走真实 `GET /api/equipment`
- 其它模块继续使用 mock，不影响页面展示

### 7.2 测试全部真实接口

所有模块接口都完成后：

```env
VITE_USE_MOCK=false
```

然后重启前端。此时当前已封装的 API 都会走真实后端。

### 7.3 当前已支持模块名

```text
auth
dashboard
equipment
rooms
safety
materials
system
iot
teaching
efficiency
```

### 7.4 当前真实接口映射

| 模块名 | 前端方法 | 真实接口 |
| --- | --- | --- |
| `auth` | `authApi.login` | `POST /api/auth/login` |
| `dashboard` | `dashboardApi.metrics` | `GET /api/dashboard/summary` |
| `dashboard` | `dashboardApi.trend` | `GET /api/dashboard/trends` |
| `equipment` | `businessApi.list('equipment')` | `GET /api/equipment` |
| `rooms` | `businessApi.list('rooms')` | `GET /api/rooms` |
| `safety` | `businessApi.list('safety')` | `GET /api/safety/events` |
| `materials` | `businessApi.list('materials')` | `GET /api/materials` |
| `system` | `systemApi.users` | `GET /api/users` |
| `system` | `systemApi.roles` | `GET /api/roles` |
| `system` | `systemApi.permissions` | `GET /api/permissions` |
| `system` | `systemApi.apiLogs` | `GET /api/api-logs` |
| `system` | `systemApi.health` | `GET /api/system/health` |
| `iot` | `iotApi.devices` | `GET /api/iot/devices` |
| `iot` | `memberCApi.iotRealtime` | `GET /api/iot/realtime` |
| `iot` | `memberCApi.iotHistory` | `GET /api/iot/history` |
| `teaching` | `memberCApi.experimentTasks` | `GET /api/experiment-tasks` |
| `teaching` | `memberCApi.submitExperiment` | `POST /api/experiment-submissions` |
| `efficiency` | `memberCApi.efficiencyOverview` | `GET /api/efficiency/overview` |
| `efficiency` | `memberCApi.efficiencyTrend` | `GET /api/efficiency/equipment`、`GET /api/efficiency/rooms` |
