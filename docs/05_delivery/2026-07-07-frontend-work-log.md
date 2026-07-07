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

## 5. 测试与构建

已执行：

```bash
npm.cmd test
npm.cmd run build
```

当前结果：

- 测试：12 个测试文件，24 个测试全部通过。
- 构建：通过。
- 浏览器验证：登录、首页、设备管理、IoT、效能、扩展模块、系统管理等页面可访问。
- 响应式验证：窄屏下侧栏隐藏、顶部栏纵向排列、无横向溢出。

已知非阻塞提示：

- 构建时 Element Plus 依赖中的 `@vueuse/core` 存在 Rollup pure annotation 警告。
- ECharts 和 Element Plus 导致部分 chunk 超过 500 KB，后续可按需做动态导入或 manualChunks。

## 6. 当前限制

- 后端接口尚未实现，前端当前使用 mock API。
- 查询、查看、编辑、审批按钮目前只完成视觉与入口，未接入真实业务动作。
- IoT、教学、效能、系统管理页面部分数据仍为页面内静态数据或直接引用 mock 数据。
- 文件上传、报表导出、审批流、字典、接口日志等深层功能待后端接口完成后联调。

## 7. 后续建议

1. 后端优先实现认证登录、当前用户、菜单权限接口。
2. 再实现设备、场地、耗材、安全四个核心业务列表接口，保证前端主路径能跑通。
3. 然后实现工作台指标、IoT 实时数据、效能概览接口，替换首页和看板 mock。
4. 最后补齐审批、导出、导入、日志、系统健康等操作型接口。
