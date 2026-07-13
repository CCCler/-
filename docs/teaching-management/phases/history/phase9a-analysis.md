# Phase 9A 教学核心业务前端现状分析

> 扫描日期：2026-07-13  
> 范围：仅分析 Phase 9A 核心教学业务前端；不包含 Dashboard、统计分析和后端业务改造。

## 1. 当前页面与路由

- 当前教学入口是 `frontend/src/views/TeachingView.vue`，路由定义在 `frontend/src/router/index.ts` 的 `MainLayout` 子路由中，路径为 `/teaching`，权限为 `teaching:view`。
- `TeachingView.vue` 仍是旧教学聚合页，调用 `frontend/src/api/modules.ts` 中的旧 `/courses`、`/experiment-tasks`、`/experiment-submissions` 接口。Phase 9A 不修改该文件和旧 API，以保留兼容入口。
- `frontend/src/router/index.ts` 的 `viewModules` 当前仅使用 `import.meta.glob('../views/*.vue')`，无法加载 `frontend/src/views/teaching/` 下的页面。Phase 9A 必须将扫描范围扩展为嵌套视图，并注册：
  - `/teaching/tasks`
  - `/teaching/tasks/:id`
  - `/teaching/submissions`
  - `/teaching/reviews/:id`
  - `/teaching/reservations`
  - `/teaching/process/:id`
- 路由守卫位于 `frontend/src/router/index.ts` 的 `router.beforeEach()`，通过 `useAuthStore().restoreSession()` 恢复 JWT 会话，并调用 `auth.can(permission)` 校验权限。

## 2. 当前 API 能力

统一请求封装位于 `frontend/src/api/client.ts`：Axios 实例 `http` 以 `/api` 为 `baseURL`，请求拦截器添加 `Authorization: Bearer <token>`，`unwrapApiResponse()` 解包 `ApiResponse<T>` 并将业务失败转为 `ApiBusinessError`。

`frontend/src/api/teaching.ts` 当前只封装 Phase 8B 的实验过程详情和全景设备联动：

- `getProcessDetail(processId)` → `GET /api/teaching/process/{id}`
- `getPanoramaEquipmentContext()` → `GET /api/teaching/process/{processId}/equipment/{equipmentId}/context`
- `startPanoramaEquipment()` / `endPanoramaEquipment()` → 全景设备使用开始、结束接口

Phase 9A 需要在同一文件中补充下列既有后端接口，不复制旧 `frontend/src/api/modules.ts` 逻辑：

| 领域 | 后端控制器 | 已存在接口 |
| --- | --- | --- |
| 课程查询 | `TeachingQueryController` | `GET /api/teaching/courses` |
| 任务 | `TeachingTaskController` | 任务分页、详情、创建、编辑、发布、关闭、归档 |
| 提交 | `TeachingSubmissionController` | 创建、本人提交、任务提交列表、详情、重提、退回 |
| 批阅 | `TeachingReviewController` | 任务批阅列表、批阅详情、开始批阅、完成批阅、成绩查询 |
| 预约 | `TeachingReservationController` | 创建、我的预约、详情、待审批、通过、驳回、取消 |
| 过程 | `TeachingProcessController` | 开始、本人列表、详情、签到、结束、设备使用、任务学生过程列表 |

## 3. 当前类型能力

- 统一响应和分页类型在 `frontend/src/types/api.ts`：`ApiResponse<T>` 与 `PageResult<T>`。
- 教学专用类型文件 `frontend/src/types/teaching.ts` 当前仅包含 `TeachingProcessBrief`、`PanoramaEquipmentContext`、`ProcessEquipmentUsage`，字段只覆盖 Phase 8B。
- Phase 9A 类型必须严格映射后端真实记录类：
  - 任务：`TaskListVO`、`TaskDetailVO`、`CreateTaskDTO`、`UpdateTaskDTO`
  - 提交：`SubmissionVO`、`SubmissionDetailVO`、`SubmissionCreateDTO`、`SubmissionResubmitDTO`
  - 批阅：`ReviewListVO`、`ReviewDetailVO`、`ReviewCompleteDTO`、`GradeVO`
  - 预约：`ReservationVO`、`ReservationDetailVO`、`ReservationCreateDTO`
  - 过程：`ProcessVO`、`ProcessDetailVO`、`ProcessStartDTO`、`ProcessEquipmentDTO`
- 不在 Phase 9A 类型中预置 Phase 9B 统计字段。

## 4. 可复用组件

| 现有组件 | 路径 | Phase 9A 用法 |
| --- | --- | --- |
| `PermissionButton` | `frontend/src/components/PermissionButton.vue` | 创建、编辑、发布、退回、批阅、审批等按钮权限裁剪 |
| `SearchPanel` | `frontend/src/components/SearchPanel.vue` | 任务、提交、预约列表筛选 |
| `StatusTag` | `frontend/src/components/StatusTag.vue` | 保留通用状态；教学状态由领域组件做中文映射 |
| `MetricCard` | `frontend/src/components/MetricCard.vue` | Phase 9B 复用，Phase 9A 的小型业务指标由 `TeachingStatCard` 承载 |
| `TrendChart` | `frontend/src/components/TrendChart.vue` | Phase 9B 趋势图复用，Phase 9A 不引入图表 |

Phase 9A 新增的 `TeachingStatusTag`、`SubmissionStatusTag`、`ProcessTimeline`、`TeachingTaskCard`、`TeachingStatCard` 只负责教学领域展示，不替代上述通用组件。

## 5. 页面与状态拆分

| 页面 | 文件 | 主要状态 | 数据来源 |
| --- | --- | --- | --- |
| 任务管理 | `frontend/src/views/teaching/TeachingTaskManagementView.vue` | 查询条件、分页、任务表单、操作加载 | `TeachingTaskController`、`TeachingQueryController` |
| 任务详情 | `TeachingTaskDetailView.vue` | 任务详情、提交、过程、预约 Tab | 任务详情和任务维度子资源接口 |
| 提交管理 | `TeachingSubmissionManagementView.vue` | 角色化列表、提交/重提表单、详情 | `TeachingSubmissionController` |
| 教师批阅 | `TeachingReviewView.vue` | 提交详情、批阅状态、评分表单 | `TeachingReviewController` |
| 预约排课 | `TeachingReservationView.vue` | 我的预约、待审批、预约表单 | `TeachingReservationController` |
| 实验过程 | `TeachingProcessView.vue` | 过程详情、签到、设备使用、过程日志 | `TeachingProcessController` |

页面请求状态保留在各 Vue 页面内；JWT 用户、角色和权限继续由 `frontend/src/stores/auth.ts` 的 `useAuthStore` 统一维护。Phase 9A 不新增教学 Pinia Store，避免缓存报告正文、评分等敏感数据。

## 6. 权限映射

后端仍是最终权限和数据范围边界；前端只做路由可达性与操作展示裁剪。

| 能力 | 权限 |
| --- | --- |
| 查看任务 | `teaching:task:view`、兼容 `teaching:view` 或实验室只读 `room:view` |
| 管理任务 | `teaching:task:manage` |
| 发布任务 | `teaching:task:publish` |
| 提交/重提 | `teaching:submission:submit` |
| 查看提交 | `teaching:submission:view` |
| 退回提交 | `teaching:submission:return` |
| 查看/执行批阅 | `teaching:review:view`、`teaching:review:manage` |
| 查看成绩 | `teaching:grade:view` |
| 创建/查看/审批预约 | `teaching:reservation:create`、`teaching:reservation:view`、`teaching:reservation:approve` |
| 查看/操作实验过程 | `teaching:process:view`、`teaching:process:start`、`teaching:process:manage` |

## 7. 主要风险与实施约束

1. 后端不同查询接口的权限名称并不完全一致，路由需要支持“任一权限可进入”，不能只使用单个 `meta.permission`。
2. 学生提交列表没有独立的“我的全部提交”新接口；页面应以任务列表结合 `GET /tasks/{taskId}/my-submission` 展示本人数据，不绕过后端数据范围。
3. 文件上传是通用文件模块能力，Phase 9A 只传递已有 `fileId`，不新增教学文件存储。
4. 实验过程设备二维码与全景联动已经由 Phase 8A/8B 实现；本阶段只提供已有过程入口和跳转，不改写扫描或 Three.js 渲染逻辑。
5. 前端视觉继续使用 `frontend/src/styles/theme.css`、`lab-page-header` 和 Element Plus，不引入新的 UI 或 CSS 体系。
