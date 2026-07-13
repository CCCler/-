# Phase 9A 核心教学业务前端实施说明

> 完成日期：2026-07-13

## 1. 实施范围

Phase 9A 在不修改后端业务规则、数据库、二维码和 3D 渲染器的前提下，完成实验任务、提交、批阅、预约和实验过程六个核心页面。旧 `frontend/src/views/TeachingView.vue` 与 `frontend/src/api/modules.ts` 保持不变。

## 2. 页面与路由

| 页面 | 文件 | 路由 |
| --- | --- | --- |
| 实验任务管理 | `frontend/src/views/teaching/TeachingTaskManagementView.vue` | `/teaching/tasks` |
| 实验任务详情 | `frontend/src/views/teaching/TeachingTaskDetailView.vue` | `/teaching/tasks/:id` |
| 实验报告提交 | `frontend/src/views/teaching/TeachingSubmissionManagementView.vue` | `/teaching/submissions` |
| 教师批阅 | `frontend/src/views/teaching/TeachingReviewView.vue` | `/teaching/reviews/:id` |
| 实验预约排课 | `frontend/src/views/teaching/TeachingReservationView.vue` | `/teaching/reservations` |
| 实验过程记录 | `frontend/src/views/teaching/TeachingProcessView.vue` | `/teaching/process/:id` |

`frontend/src/router/index.ts` 将视图扫描改为 `import.meta.glob('../views/**/*.vue')`，并在守卫中增加 `meta.permissions` 任一权限通过的兼容能力；原 `meta.permission` 行为不变。

## 3. API 与类型

- `frontend/src/api/teaching.ts` 扩展任务、提交、批阅、成绩、预约、过程接口，全部通过 `frontend/src/api/client.ts` 的 Axios JWT 拦截器及 `unwrapApiResponse()`。
- `frontend/src/types/teaching.ts` 增加与 `TaskListVO`、`TaskDetailVO`、`SubmissionVO`、`SubmissionDetailVO`、`ReviewDetailVO`、`ReservationVO`、`ProcessDetailVO` 对应的 TypeScript 类型。
- 页面不直接处理 `ApiResponse<T>`，分页继续使用 `PageResult<T>`。

## 4. 组件

新增 `frontend/src/components/teaching/`：

- `TeachingStatusTag.vue`：任务、预约与过程通用中文状态。
- `SubmissionStatusTag.vue`：提交状态及迟交标记。
- `ProcessTimeline.vue`：实验过程审计日志时间线。
- `TeachingTaskCard.vue`：实验任务卡片。
- `TeachingStatCard.vue`：教学轻量指标卡，为 Phase 9B 复用。

继续复用 `PermissionButton`、`SearchPanel` 和现有 Element Plus 组件；公共页面样式集中在 `frontend/src/styles/teaching.css`，颜色、字体和页面头沿用 `frontend/src/styles/theme.css`。

## 5. 权限实现

- 路由：`frontend/src/router/index.ts` 使用 `useAuthStore().can()` 对页面所需权限集合做任一匹配。
- 按钮：创建、编辑、发布、退回、批阅、审批、签到、设备操作均使用 `frontend/src/components/PermissionButton.vue`。
- 角色化页面：`TeachingSubmissionManagementView.vue` 使用 `auth.hasRole('student')` 和 `auth.user.userType` 区分本人提交工作台与教师提交列表。
- 后端 `@PreAuthorize` 与 Service 数据范围仍是最终边界，前端没有替代或绕过权限。

## 6. 既有模块复用

- 文件：提交与任务只关联已有文件中心产生的 `fileId`，未新增上传存储。
- 预约：页面调用 `TeachingReservationController`，由后端继续执行 Phase 7.5 的场地权威记录和冲突检测。
- 二维码/全景：实验过程页只跳转 `/extensions/panorama?processId={id}`，未修改扫码逻辑和 `PanoramaExplorer.vue` 渲染器。

## 7. 测试

- `frontend/src/api/teaching.test.ts`：覆盖任务查询/发布、提交、完成批阅、预约查询和开始实验 API 路径。
- `frontend/src/router/router.test.ts`：覆盖六条 Phase 9A 路由注册。
- `frontend/src/components/teaching/TeachingPhase9A.test.ts`：覆盖状态中文映射、过程日志和权限按钮隐藏/展示。
- 生产构建通过 `npm.cmd run build`（包含 `vue-tsc --noEmit`）。

Phase 9A 门禁时前端全量 33 个测试文件、127 个用例通过，`npm.cmd run build` 通过（包含 `vue-tsc --noEmit`）。Phase 9B 完成后的最终全量回归见 Phase 9B 文档。

## 8. 已知限制

1. 通用文件中心尚未提供独立的教学上传选择器，页面按兼容方案接收已上传文件 ID。
2. 新建预约暂以实验室 ID、班级 ID 输入对接真实后端，后续可复用实验室和班级下拉查询，但不得复制资源主数据。
3. Phase 9A 不包含 Dashboard、统计分析和图表，它们仅在 Phase 9B 实现。
