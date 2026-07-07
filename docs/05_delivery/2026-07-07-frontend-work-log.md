# 2026-07-07 前端构建工作日志

## 1. 工作范围

本次前端构建基于项目 README、需求说明书、接口概览和数据库演示数据，完成智慧实验室运行及管理平台的 Vue 前端原型。后端尚未实现，因此前端采用本地 mock API 层模拟接口返回，页面结构、路由、权限、数据模型和接口命名尽量贴近需求说明书，便于后续 Spring Boot 后端接入。

## 2. 环境与技术栈

- 前端框架：Vue 3 + Vite + TypeScript
- UI 组件：Element Plus
- 状态管理：Pinia
- 路由：Vue Router
- 图表：ECharts
- 请求层：Axios，当前保留 `/api` baseURL
- 测试：Vitest + Vue Test Utils
- 本地开发地址：`http://localhost:5173/`

## 3. 数据库准备

已根据项目 `database` 目录完成本地 MySQL 建库和测试数据导入。

- 数据库端口：`3306`
- 用户名：`root`
- 密码：`12341234`
- 导入顺序：先执行建表脚本，再执行 `database/seed/demo-data.sql`
- 验证结果：本地库已可用于后续后端开发和接口联调

## 4. 已完成前端能力

### 4.1 工程脚手架

- 创建 `frontend` Vue 3 工程。
- 配置 Vite、TypeScript、Vitest。
- 接入 Element Plus、Pinia、Vue Router、Axios、ECharts。
- 新增基础测试环境和入口测试。

相关提交：

- `6b47414 feat(frontend): scaffold vue app shell`
- `feb083c test(frontend): verify vue frontend build`

### 4.2 API mock 与数据模型

- 新增统一响应结构 `ApiResponse<T>`。
- 新增分页结构 `PageResult<T>`。
- 新增登录、用户、菜单、业务记录、指标、趋势等 TypeScript 类型。
- 新增 mock 数据：用户、权限、菜单、工作台指标、趋势、设备/场地/安全/耗材记录。
- 新增 API 封装：`authApi`、`dashboardApi`、`businessApi`。

相关提交：

- `e205193 feat(frontend): add api mock layer`

### 4.3 登录、权限与路由

- 完成登录页。
- 登录后保存 mock token。
- 支持刷新后根据 token 恢复用户、权限和菜单。
- 按路由 `meta.permission` 进行前端权限守卫。
- 配置主要页面路由：
  - `/dashboard`
  - `/equipment`
  - `/rooms`
  - `/iot`
  - `/safety`
  - `/teaching`
  - `/materials`
  - `/efficiency`
  - `/extensions`
  - `/system`

相关提交：

- `8729d8c feat(frontend): add auth store and guarded routes`
- `b982b23 feat(frontend): add themed layout and login`

### 4.4 通用组件

已实现并测试：

- `MetricCard`：指标卡片。
- `TrendChart`：趋势图。
- `StatusTag`：业务状态标签。
- `SearchPanel`：查询区。
- `PermissionButton`：权限按钮占位。
- `ApprovalDialog`：审批弹窗占位。

相关提交：

- `6c933b1 feat(frontend): add reusable management components`

### 4.5 业务页面

已完成：

- 工作台首页：运行摘要、指标卡、实时态势、趋势、待办流转。
- 核心业务列表：设备管理、场地预约、安全管理、耗材药剂共用列表页。
- IoT 环境看板：温湿度、烟雾、PM2.5、VOC、用电展示。
- 教学管理：实验任务表格占位。
- 效能管理：指标与趋势展示。
- 扩展模块：P2 模块入口占位。
- 系统管理：用户、角色权限、接口日志、系统健康标签页。

相关提交：

- `30ee668 feat(frontend): add dashboard and business list pages`
- `c34046b feat(frontend): add monitoring and remaining module pages`

### 4.6 视觉刷新

根据确认后的视觉方向，完成“高校科研管理台 + 局部运行指挥感”视觉重做。

- 左侧固定导航栏。
- 导航按核心业务、运行监控、教学科研、系统管理分组。
- 主视觉使用冷白灰背景、深墨绿侧栏、细线卡片、清晰中文字体栈。
- 首页保留深色监控面板，突出智能实验室运行态势。
- 表格、卡片、按钮、指标等统一为当前视觉语言。
- 修复入口未加载 `theme.css` 的问题。

相关提交：

- `87f03ba style(frontend): refresh lab console visuals`

### 4.7 操作栏优化

根据反馈调整核心业务列表操作栏：

- “查看 / 编辑 / 审批”强制同一行显示。
- 按钮由弱文本按钮改为小号描边按钮。
- “审批”使用更明显的琥珀色强调。
- 新增测试保障按钮组结构。

相关提交：

- `ee810a2 style(frontend): emphasize business row actions`

### 4.8 mock/API 切换改造

根据后端分模块开发进度，前端接口层已改造为“默认 mock、按模块切真实接口”的双模式方案，避免后端接口未全部完成时页面报错或空白。

已完成内容：

- 在 `frontend/src/api/client.ts` 新增 `isMockMode(moduleName?)`。
- 默认仍使用 mock 数据，保证前端页面可独立展示。
- 支持通过 `VITE_USE_MOCK=false` 将当前已封装接口全部切到真实后端。
- 支持通过 `VITE_REAL_API_MODULES` 只切换部分已完成模块。
- 在 `frontend/src/api/modules.ts` 为以下模块增加真实接口映射：
  - `auth` -> `POST /api/auth/login`
  - `dashboard` -> `GET /api/dashboard/summary`、`GET /api/dashboard/trends`
  - `equipment` -> `GET /api/equipment`
  - `rooms` -> `GET /api/rooms`
  - `safety` -> `GET /api/safety/events`
  - `materials` -> `GET /api/materials`
- 新增 `frontend/.env.example`，记录环境变量示例。
- 更新 `frontend/README.md` 与 `api/frontend-api-alignment.md`，说明后端完成某个模块后如何局部联调。

切换方式：

```env
# 默认 mock
VITE_USE_MOCK=true
VITE_REAL_API_MODULES=
```

```env
# 只测试登录和设备模块真实接口
VITE_USE_MOCK=true
VITE_REAL_API_MODULES=auth,equipment
```

```env
# 全部切真实接口
VITE_USE_MOCK=false
```

每次修改 `frontend/.env.local` 后需要重启前端服务：

```bash
npm run dev
```

验证结果：

- `npm.cmd test`：12 个测试文件、27 个测试通过。
- `npm.cmd run build`：构建通过。

### 4.9 场地预约时间选择优化

根据测试反馈，场地预约原先需要用户手动填写 `startTime` 和 `endTime`，格式类似 `2026-07-12T09:00:00`，存在输入成本高、格式容易错误、可能提交非法时间段的问题。

本次已完成以下调整：

- 将场地预约申请表单中的手写开始时间、结束时间，改为“月份 + 日期 + 固定时段”的选择式交互。
- 固定时段包括：
  - `08:00-09:40`
  - `10:00-11:40`
  - `14:00-15:40`
  - `16:00-17:40`
  - `19:00-20:40`
- 前端根据选择结果自动生成后端接口仍然需要的 `startTime` 和 `endTime` 字段，保持 `POST /api/reservations` 接口入参不变。
- 新增 `frontend/src/utils/reservationTime.ts`，集中处理预约日期、可选日期、固定时段和时间字符串转换逻辑。
- 新增 `frontend/src/utils/reservationTime.test.ts`，验证时间段转换和当前月份不可选择过去日期的规则。
- 更新 `frontend/src/views/BusinessListView.vue`，完成预约弹窗 UI 和提交逻辑调整。
- 更新 `frontend/src/views/BusinessListView.test.ts`，补充场地预约表单使用选择器和时段按钮的测试。

验证结果：

```bash
npm.cmd run test -- src/utils/reservationTime.test.ts src/views/BusinessListView.test.ts
npm.cmd run build
```

结果均通过。

### 4.10 业务模块切换状态串页修复

在真实 API 联调 rooms 和 equipment 时发现，快速切换业务模块后，不同模块的状态可能串页显示。例如设备管理中的“借用中 / 可用 / 可用”可能被场地预约接口返回的“开放 / 开放 / 开放”覆盖；安全管理中的“已分派”也可能出现在场地预约列表中。

根因分析：

- `equipment`、`rooms`、`safety`、`materials` 共用同一个 `BusinessListView.vue`。
- Vue Router 在多个路由指向同一个组件时会复用组件实例。
- 列表请求是异步的，旧模块请求如果晚于新模块请求返回，就会覆盖当前页面的 `page.records`。
- 因此该问题不是 mock 数据问题，也不是后端状态字段错误，而是前端页面复用和异步请求乱序导致的状态污染。

本次已完成以下修复：

- 在 `frontend/src/layouts/MainLayout.vue` 中，为 `<RouterView>` 增加 `:key="route.fullPath"`，切换业务路由时强制重建页面实例，减少跨模块状态残留。
- 在 `frontend/src/views/BusinessListView.vue` 的 `load()` 中增加请求编号 `loadRequestId`。
- 只有“最后一次请求”且“请求发起时的模块仍等于当前模块”时，才允许写入 `page.records`。
- 切换业务模块时立即清空旧表格数据和当前选中行，避免加载期间继续展示上一个模块的数据。
- 在 `frontend/src/views/BusinessListView.test.ts` 中新增测试，复现并验证旧模块响应晚返回时不会覆盖当前模块列表。

验证结果：

```bash
npm.cmd run test -- src/views/BusinessListView.test.ts src/layouts/MainLayout.test.ts src/utils/reservationTime.test.ts
npm.cmd run build
```

结果均通过。

## 5. 测试与构建

已执行：

```bash
npm.cmd test
npm.cmd run build
```

当前结果：

- 测试：12 个测试文件，27 个测试全部通过。
- 构建：通过。
- 浏览器验证：登录、首页、设备管理、IoT、效能、扩展模块、系统管理等页面可访问。
- 响应式验证：窄屏下侧栏隐藏、顶部栏纵向排列、无横向溢出。

已知非阻塞提示：

- 构建时 Element Plus 依赖中的 `@vueuse/core` 存在 Rollup pure annotation 警告。
- ECharts 和 Element Plus 导致部分 chunk 超过 500 KB，后续可按需做动态导入或 manualChunks。

## 6. 当前限制

- 前端默认仍使用 mock API；后端完成模块后可通过 `VITE_REAL_API_MODULES` 局部切换真实接口。
- 查询、查看、编辑、审批按钮目前只完成视觉与入口，未接入真实业务动作。
- IoT、教学、效能、系统管理页面部分数据仍为页面内静态数据或直接引用 mock 数据。
- 文件上传、报表导出、审批流、字典、接口日志等深层功能待后端接口完成后联调。

## 7. 后续建议

1. 后端优先实现认证登录、当前用户、菜单权限接口。
2. 再实现设备、场地、耗材、安全四个核心业务列表接口，保证前端主路径能跑通。
3. 然后实现工作台指标、IoT 实时数据、效能概览接口，替换首页和看板 mock。
4. 最后补齐审批、导出、导入、日志、系统健康等操作型接口。
