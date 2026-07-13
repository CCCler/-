# 教学管理前端 UI 设计

> 设计依据：`docs/teaching-management/design/architecture.md`、`docs/teaching-management/design/database-er.md`、`docs/teaching-management/design/state-machine.md`、`docs/teaching-management/design/module-boundary.md`，并与 `docs/teaching-management/design/api-design.md` 保持一致。Phase 9A/9B 已实现核心页面、Dashboard 和数据分析；实际文件与路由见 [Phase 9A](../phases/phase9a-ui.md) 和 [Phase 9B](../phases/phase9b-dashboard.md)。

## 1. 设计目标与原则

- 延续当前“沉静、学院型实验管理控制台”视觉方向：清晰、可信、信息密度适中，不做脱离现有系统的独立大屏皮肤。
- 只使用 Vue 3、TypeScript、Element Plus、Vue Router、Pinia、现有 Axios 封装和 ECharts；不引入新的 UI 框架、CSS 体系或路由体系。
- 复用 `lab-page-header`、`theme.css`、`PermissionButton`、`SearchPanel`、`StatusTag`、`MetricCard`、`TrendChart`。
- 权限同时作用于路由、页面区域和按钮；前端只负责可见性与交互提示，后端 `@PreAuthorize` 和数据范围仍是最终安全边界。
- 状态操作采用明确命令按钮，不提供可任意修改 `status` 的下拉框。
- 所有列表使用服务端分页；所有详情在刷新后可由 URL 独立恢复，不依赖上一个页面的内存对象。
- 教师、学生、实验室管理员看到的是同一信息架构下的角色化视图，不复制多套页面。

## 2. 整体页面结构

### 2.1 页面树、Vue 文件和路由

```text
教学管理 /teaching
├─ 教学总览 Dashboard              TeachingDashboardView.vue
├─ 课程班级管理                    CourseClassManagementView.vue
├─ 实验任务管理                    ExperimentTaskListView.vue
├─ 实验任务详情                    ExperimentTaskDetailView.vue
├─ 实验预约排课                    TeachingReservationView.vue
├─ 实验过程记录                    ExperimentProcessView.vue
├─ 实验报告提交                    ExperimentSubmissionView.vue
├─ 教师批阅                        SubmissionReviewView.vue
├─ 成绩管理                        GradeManagementView.vue
└─ 教学数据分析                    TeachingAnalyticsView.vue
```

| 页面 | 建议 Vue 文件 | 路由路径 | 路由权限 | 主要角色 |
| --- | --- | --- | --- | --- |
| 教学总览 | `frontend/src/views/teaching/TeachingDashboardView.vue` | `/teaching` | `teaching:view` | 管理员、教师、学生、实验室管理员（角色化指标） |
| 课程班级管理 | `CourseClassManagementView.vue` | `/teaching/courses` | `teaching:course:view` | 管理员、教师；实验室管理员只读不默认开放 |
| 实验任务管理 | `ExperimentTaskListView.vue` | `/teaching/tasks` | `teaching:task:view` | 管理员、教师、学生、实验室管理员只读资源需求 |
| 实验任务详情 | `ExperimentTaskDetailView.vue` | `/teaching/tasks/:taskId` | `teaching:task:view` | 同任务列表，Tabs 按权限裁剪 |
| 实验预约排课 | `TeachingReservationView.vue` | `/teaching/reservations` | `teaching:process:view` | 教师、实验室管理员、管理员；学生只读个人日程可选 |
| 实验过程记录 | `ExperimentProcessView.vue` | `/teaching/processes/:processId` | `teaching:process:view` | 教师、学生、实验室管理员、管理员 |
| 实验报告提交 | `ExperimentSubmissionView.vue` | `/teaching/submissions` | `teaching:submission:submit` 或 `teaching:submission:view` | 学生；教师只读可跳批阅 |
| 教师批阅 | `SubmissionReviewView.vue` | `/teaching/reviews/:taskId` | `teaching:submission:review` | 教师、授权管理员 |
| 成绩管理 | `GradeManagementView.vue` | `/teaching/grades` | `teaching:grade:view` | 教师、学生（本人）、管理员 |
| 教学数据分析 | `TeachingAnalyticsView.vue` | `/teaching/analytics` | `teaching:statistics:view` | 教师、管理员、学院领导；实验室管理员只看资源维度可选 |

当前 `frontend/src/views/TeachingView.vue` 建议在改造期变为 `/teaching` 总览容器或兼容重定向，不继续承载全部任务与提交逻辑。新增路由仍放在 `frontend/src/router/index.ts` 的 `MainLayout` children 中，使用现有 `lazyView()`；菜单配置仍由 `frontend/src/layouts/MainLayout.vue` 的 `menuCatalog/navGroups` 管理。

### 2.2 菜单层级

侧边栏保持一个“教学管理”一级菜单，避免十个菜单项挤占全局导航。进入模块后，在页面内容区使用 `TeachingModuleNav.vue` 展示二级导航：

- 教学总览
- 课程班级
- 实验任务
- 预约排课
- 实验过程
- 报告提交（学生优先）/教师批阅（教师优先）
- 成绩管理
- 数据分析

二级导航按 `auth.can(permission)` 过滤。任务详情和过程详情属于上下文页面，不作为固定二级导航项。

### 2.3 页面跳转关系

```mermaid
flowchart LR
    D["教学总览"] --> C["课程班级管理"]
    D --> T["实验任务管理"]
    D --> R["实验预约排课"]
    D --> G["成绩管理"]
    D --> A["教学数据分析"]
    C --> T
    T --> TD["实验任务详情"]
    TD --> R
    TD --> P["实验过程记录"]
    TD --> S["实验报告提交"]
    TD --> RV["教师批阅"]
    TD --> G
    R --> P
    P --> S
    S --> RV
    RV --> G
    G --> A
```

跳转携带稳定 ID：`taskId/processId/courseId/classId/submissionId`。筛选上下文使用 URL query，例如 `/teaching/tasks?courseId=12&status=published`；从详情返回列表时保留 query 和页码。

## 3. 共通页面骨架

所有教学页面遵循相同垂直结构：

1. `TeachingModuleNav` 二级导航。
2. `.lab-page-header`：标题、角色化副标题、面包屑/上下文、1–2 个主操作。
3. 可选 `MetricCard` 统计网格。
4. `SearchPanel` 筛选区。
5. 主内容 `el-card`：表格、日历、详情或工作区。
6. 底部分页或保存操作条。
7. `el-dialog/el-drawer` 承载创建、编辑、历史和辅助详情。

统一交互约定：

- 首次加载：卡片和表格使用 `v-loading`；统计卡用骨架占位，不让布局跳动。
- 局部命令：仅对应按钮进入 loading，并暂时禁用会产生冲突的相邻按钮。
- 空状态：使用 `el-empty`，文案解释为什么为空，并在有权限时给出下一步按钮。
- 错误：业务错误显示后端 message；页面主查询失败使用可重试错误态，局部保存失败用 `ElMessage.error` 并保留表单内容。
- 破坏性/不可逆状态操作：`ElMessageBox.confirm`，展示对象名称、目标状态及影响；需要原因时使用专用对话框，不用简单确认框代替。
- 状态：统一 `StatusTag`；教学状态映射需向后兼容扩展，禁止页面直接显示英文编码。

## 4. 教学总览 Dashboard

### 4.1 页面定义

| 项目 | 设计 |
| --- | --- |
| 用途 | 聚合当前用户教学待办、任务进度、成绩与资源使用，提供进入各工作流的快捷入口 |
| 用户角色 | 教师看本人课程；学生看本人任务/提交；管理员看授权范围；实验室管理员看预约与资源指标 |
| 页面布局 | 页头 → 6 个指标卡 → “待办与近期实验”双栏 → 2×2 图表网格 |
| 顶部统计 | 任务数量、待批阅数量、提交率、平均成绩、实验室使用率、设备使用情况；使用 `MetricCard`，点击跳到对应筛选页 |
| 搜索筛选 | 学期、课程、班级、日期范围；学生隐藏教师专属筛选；筛选由 `DashboardFilterBar` 包装 `SearchPanel` |
| 表格字段 | 待办表：类型、课程/任务、班级、截止/开始时间、状态、数量、操作；近期实验表：过程编号、任务、实验室、时间、预约状态、过程状态 |
| 操作按钮 | 查看任务、进入批阅、提交报告、查看排课、开始实验；均用 `PermissionButton` 或权限条件 |
| 弹窗/抽屉 | “全部待办”抽屉；指标口径说明 Popover；不在 Dashboard 内做复杂编辑 |
| 状态展示 | `StatusTag` 展示任务、提交、预约、过程状态；逾期同时用文字和图标，不只靠颜色 |
| 空状态 | 无课程：“暂无教学课程”；无待办：“当前没有待处理事项”；仍展示统计零值和导航 |
| 加载状态 | 指标、待办、图表分别加载；单一接口失败不阻塞其他区域 |
| 错误处理 | 顶部显示局部错误条与“重新加载”；权限变化导致 403 时隐藏对应卡片并刷新导航 |

### 4.2 图表

| 图表 | 形式 | 数据 | 组件策略 |
| --- | --- | --- | --- |
| 提交趋势 | 折线/面积图 | 按日/周提交率和提交量 | 单序列可复用 `TrendChart`；双序列需新增 `TeachingTrendChart`，内部仍用 ECharts |
| 成绩分布 | 分段柱状图 | 优秀/良好/中等/及格/不及格 | 新增 `ScoreDistributionChart` |
| 实验室使用情况 | 横向条形图或时间占用条 | 使用时长、过程数量、利用率 | 新增 `RoomUsageChart` |
| 设备使用排行 | 横向排名条 | 设备使用次数/时长 | 新增 `EquipmentUsageRanking`，前五项突出，完整榜单可跳分析页 |

视觉上不使用“彩虹卡片”。六个指标卡保持白色表面，通过现有 `tone-good/warn/risk/neutral` 小圆点与数值副文案表达语义。

### 4.3 页面接口

- `GET /api/teaching/statistics/overview`
- `GET /api/teaching/statistics/trends`
- `GET /api/teaching/statistics/score-distribution`
- `GET /api/teaching/statistics/tasks`
- `GET /api/teaching/processes`（近期过程）
- `GET /api/teaching/submissions`（教师待批阅或学生待提交）

## 5. 课程班级管理

### 5.1 页面定义

| 项目 | 设计 |
| --- | --- |
| 用途 | 管理课程、授课班级、班级学生和课程班级关系 |
| 用户角色 | 管理员、教师；实验室管理员无编辑权；学生不进入该页 |
| 页面布局 | 页头 + 课程指标 → `el-tabs`“课程”“班级” → 筛选 → 表格；右侧抽屉显示课程/班级关系详情 |
| 顶部统计 | 活跃课程、授课班级、学生人数、待完善课程；使用 4 个 `MetricCard` |
| 搜索筛选 | 课程：关键词、学期、状态、教师；班级：关键词、年级、专业、状态 |
| 表格字段 | 课程：课程编码、名称、学期、主讲教师、班级数、学生数、状态、更新时间、操作；班级：班级编码、名称、年级、专业、学生数、课程数、状态、操作 |
| 操作按钮 | 新建/编辑课程、激活/关闭课程、绑定班级、查看学生；新建/编辑/停用班级、维护学生 |
| 弹窗/抽屉 | `CourseForm` 对话框；`ClassForm` 对话框；`CourseClassBinder` 抽屉；`ClassStudentManager` 全宽抽屉 |
| 状态展示 | 课程 `draft/active/closed`、班级 `draft/enabled/disabled` 统一 StatusTag；标签旁显示阻止操作原因 |
| 空状态 | 无课程时给“新建课程”；无班级时提示先维护班级；筛选无结果给“清空筛选” |
| 加载状态 | Tab 独立请求与分页；抽屉打开后才加载关系和学生 |
| 错误处理 | 编码重复定位到字段；绑定冲突保留已选择班级；用户候选失败不清空现有成员 |

### 5.2 跳转与接口

- 点击课程名称 → `/teaching/tasks?courseId={id}`。
- 点击班级学生数 → 打开 `ClassStudentManager`。
- 接口：课程 CRUD/激活/关闭、班级 CRUD/停用、班级学生、课程班级绑定，以及用户权限模块学生候选接口。

## 6. 实验任务管理（列表页）

### 6.1 页面定义

| 项目 | 设计 |
| --- | --- |
| 用途 | 查询、创建、编辑和驱动任务发布/关闭/归档状态机 |
| 用户角色 | 教师和管理员管理；学生查看已发布任务；实验室管理员只读场地/设备需求 |
| 页面布局 | 页头主操作 → 任务统计卡 → SearchPanel → 任务表格/学生卡片模式 → 分页 |
| 顶部统计 | 草稿、已发布、进行中、待批阅、已关闭；教师显示管理口径，学生显示“待完成/已提交/已批阅”角色口径 |
| 搜索筛选 | 关键词、课程、班级、任务状态、截止日期范围；学生增加“只看待提交” |
| 表格字段 | 任务编号、标题、课程、班级、推荐实验室、截止时间、提交进度、过程数量、状态、更新时间、操作 |
| 操作按钮 | 查看；有权限时编辑、发布、撤回、关闭、补做、归档、取消、删除草稿；学生显示提交/查看结果 |
| 弹窗/抽屉 | `TaskForm` 大对话框；发布检查抽屉；关闭/取消/补做原因对话框 |
| 状态展示 | StatusTag；截止时间附“剩余 X 天/已逾期”；提交率用 `el-progress` 配合文本 |
| 空状态 | 无任务：教师可新建；学生提示尚未发布；筛选为空可重置 |
| 加载状态 | 表格 `v-loading`，状态命令按钮单独 loading，分页保持当前页 |
| 错误处理 | 发布前置条件错误在检查抽屉按课程/班级/场地/设备分组；状态冲突刷新单行，不整页丢失筛选 |

### 6.2 TaskForm 结构

分三步但不引入新向导框架，使用 Element Plus `el-steps`：

1. 基本信息：课程、标题、说明、截止时间。
2. 教学范围：班级、多班学生数预览、推荐实验室。
3. 实验要求：设备类型/指定设备/数量、任务附件、发布前检查摘要。

创建始终保存为 `draft`；“保存并发布”实际顺序是保存成功后调用发布命令，第二步失败时保留草稿。

## 7. 实验任务详情

### 7.1 页面定义

| 项目 | 设计 |
| --- | --- |
| 用途 | 提供一个任务的完整事实视图和进入过程、提交、批阅、成绩的上下文入口 |
| 用户角色 | 教师/管理员完整；学生只看本人可见内容；实验室管理员看资源与过程；敏感 Tabs 按权限隐藏 |
| 页面布局 | 面包屑 + 页头状态/主操作 → 任务摘要条 → 7 个 Tabs |
| 顶部统计 | 班级数、学生数、提交率、待批阅、平均成绩、实验过程数 |
| 搜索筛选 | 各 Tab 独立：学生关键词/班级/提交状态；过程状态/日期；成绩区间等 |
| 表格字段 | 由各 Tab 定义，见下表 |
| 操作按钮 | 编辑、发布/关闭/归档；创建过程、去排课、批量提醒、进入批阅、导出（能力实现后） |
| 弹窗/抽屉 | 附件预览抽屉、学生详情抽屉、过程创建对话框、状态原因对话框 |
| 状态展示 | 页头主 StatusTag；摘要显示截止时间和任务状态；Tab 徽标显示数量 |
| 空状态 | 每个 Tab 独立空态，例如“尚未创建实验过程”“暂无学生提交” |
| 加载状态 | 先加载任务基本信息，再按激活 Tab 懒加载；切换 Tab 不重复请求未失效数据 |
| 错误处理 | 任务不存在回列表；某 Tab 403 直接隐藏并清理 URL tab 参数；局部错误可重试 |

### 7.2 Tabs

| Tab | 内容 | 字段/操作 |
| --- | --- | --- |
| 基本信息 | 课程、标题、任务编号、班级、教师、推荐实验室、截止时间、创建/更新时间 | 编辑草稿、查看课程 |
| 实验要求 | 任务说明、设备需求、步骤/完成标准 | 编辑草稿；设备项跳设备详情 |
| 教学附件 | 文件列表 | 文件名、类型、大小、上传人、时间；预览/下载；草稿时上传/删除 |
| 班级学生 | 课程学生快照 | 学号/账号、姓名、班级、签到概况、提交状态、成绩；跳提交/成绩 |
| 提交情况 | 提交分页表 | 学生、班级、版本、提交时间、状态、分数；查看/退回/进入批阅 |
| 实验过程 | 过程列表 | 过程编号、班级、实验室、时间、预约/过程状态、签到率、设备；创建/查看 |
| 成绩统计 | 指标与图表 | 已批阅数、平均分、分布、班级比较；跳成绩管理/分析 |

URL 使用 `?tab=overview|requirements|attachments|students|submissions|processes|scores`，刷新后恢复当前 Tab。

## 8. 实验预约排课

### 8.1 页面定义

| 项目 | 设计 |
| --- | --- |
| 用途 | 按时间和实验室安排实验过程，查看冲突，并让实验室管理员完成预约审批 |
| 用户角色 | 教师创建排课；实验室管理员审批；管理员全局查看；学生只读本人课程日程 |
| 页面布局 | 页头 → 资源指标 → 视图切换 `日历/列表/待审批` → 筛选 → 主视图 |
| 顶部统计 | 本周实验次数、待审批、实验室占用率、冲突/资源不足数量 |
| 搜索筛选 | 日期范围、课程、班级、实验室、预约状态、过程状态、仅看本人 |
| 表格字段 | 列表：过程编号、课程任务、班级、实验室、开始/结束、人数、预约状态、过程状态、申请人、操作；审批：预约编号、冲突检查、容量、用途、申请人、时间 |
| 操作按钮 | 新建排课、编辑 planned、提交预约、取消预约、查看过程；审批通过/驳回 |
| 弹窗/抽屉 | `ReservationForm`；`ReservationApprovalDrawer`；冲突详情抽屉；实验室可用性抽屉 |
| 状态展示 | 预约和过程使用两个 StatusTag，避免合并成一个模糊状态；日历事件左侧色条映射状态 |
| 空状态 | 日历无事件显示轻量提示；待审批为空显示“暂无待审批预约” |
| 加载状态 | 日历按可视日期范围请求；切换视图保留筛选；拖动不是首期必需功能 |
| 错误处理 | 冲突返回时在表单内展示冲突时间段；审批失败保留意见；外部房间接口失败禁止提交 |

### 8.2 三种视图

- **日历视图**：周/月切换；横轴日期、日内时间纵轴；事件显示课程简称、班级、实验室、状态。点击打开详情，不在首期提供无校验拖拽改期。
- **列表视图**：适合批量筛选和分页，教师的日常管理入口。
- **审批页面**：实验室管理员专用；左表待审批，右抽屉展示房间容量、同时间预约、设备需求、任务和班级信息。

接口包括 `GET /api/rooms/available`、教学过程 CRUD、过程预约创建/查询，以及预约模块审批/取消接口。

## 9. 实验过程记录

### 9.1 页面定义

| 项目 | 设计 |
| --- | --- |
| 用途 | 在一次具体实验实施中完成开始、签到、设备使用、步骤、异常和结束留痕 |
| 用户角色 | 教师主控；学生签到并看本人参与；实验室管理员协助设备/场地；管理员审计 |
| 页面布局 | 固定上下文页头 → 状态与时间带 → 左侧 `ProcessTimeline` → 右侧工作区 Tabs/卡片 → 底部状态操作条 |
| 顶部统计 | 应到/已到、签到率、设备需求/已分配、步骤完成数、异常数、已用时 |
| 搜索筛选 | 签到名单：关键词、班级、状态；设备：关键词、类型、使用状态；异常：级别、状态 |
| 表格字段 | 签到：学生、班级、签到/签退时间、状态、来源、操作；设备：资产编号、名称、类型、借用单、使用状态、归还时间；异常：时间、类型、级别、描述、处理状态、责任人 |
| 操作按钮 | 标记就绪、实验开始、暂停/恢复、实验结束/终止；签到补录、分配设备、更新设备使用、完成步骤、记录异常 |
| 弹窗/抽屉 | 签到二维码/凭证对话框、设备选择抽屉、异常记录对话框、终止原因对话框、结束检查抽屉 |
| 状态展示 | 顶部 Process StatusTag；时间线记录状态变化；异常同时用图标、级别文字和颜色 |
| 空状态 | 无设备分配提示从任务需求添加；无签到记录提示开始后开放；无异常显示“本次实验暂无异常” |
| 加载状态 | 基础信息先加载；签到、设备、步骤、异常并行；实时刷新可用定时轮询但必须在卸载时停止 |
| 错误处理 | 外部设备/预约状态错误阻止开始；命令冲突刷新过程状态；局部保存失败不清空记录表单 |

### 9.2 工作区

1. **实验开始**：`planned` 显示预约/场地/设备检查；`ready` 显示“开始实验”；不满足项明确链接到排课或设备配置。
2. **签到**：教师端名单 + 手工更正；学生端显示本人签到按钮/结果。二维码只携带短期凭证，用户身份来自 JWT。
3. **设备使用**：需求与实际分配对照，使用 `EquipmentUsageTable`；设备状态由设备模块提供，教学只记录引用。
4. **步骤完成**：`ProcessStepChecklist` 展示任务要求的步骤和完成时间/操作者；若后端首期无步骤实体，可先作为设计后续项，不能用前端 localStorage 伪持久化。
5. **异常记录**：记录设备、安全、场地、其他异常；严重异常引导暂停或终止，但不能直接改设备/安全模块主状态。
6. **实验结束**：`ProcessCompletionDrawer` 汇总未签退学生、未归还设备、未完成步骤和未关闭异常，确认后调用 complete；异常结束使用 terminate。

## 10. 实验报告提交

### 10.1 页面定义

| 项目 | 设计 |
| --- | --- |
| 用途 | 学生查看本人任务，暂存报告、管理附件、提交/撤回/重交并查看教师反馈 |
| 用户角色 | 学生主用；教师/管理员只读时从详情进入，不在此编辑学生报告 |
| 页面布局 | 左侧“我的任务”列表/筛选，右侧当前任务报告编辑器；窄屏改为任务列表页 → 报告详情页 |
| 顶部统计 | 待提交、已提交、被退回、已批阅、临近截止 |
| 搜索筛选 | 课程、任务状态、提交状态、截止日期、关键词 |
| 表格字段 | 宽屏左侧简表：任务、课程、截止时间、提交状态、分数；独立列表模式增加班级、过程、提交时间 |
| 操作按钮 | 暂存、正式提交、撤回、重新提交、下载附件、查看历史版本；无代他人提交按钮 |
| 弹窗/抽屉 | 提交确认对话框；附件上传/预览；历史版本抽屉；教师反馈抽屉 |
| 状态展示 | 任务状态 + 提交状态双标签；截止倒计时；逾期提交显式“逾期”文字 |
| 空状态 | 无任务：“当前没有需要提交的实验报告”；未选任务提示从左侧选择 |
| 加载状态 | 左侧分页加载；切换任务时保护未保存草稿并提示；上传显示单文件进度 |
| 错误处理 | 版本冲突提示刷新并对比；附件失败保留正文；截止状态变化时禁止提交并显示补交申请说明 |

正文使用 Element Plus `el-input type="textarea"` 或项目已有编辑能力；未引入富文本依赖前，不设计依赖第三方编辑器的格式功能。

## 11. 教师批阅

### 11.1 页面定义

| 项目 | 设计 |
| --- | --- |
| 用途 | 教师高效率浏览学生提交、查看版本和附件、退回或评分 |
| 用户角色 | 课程教师、具备批阅权限的管理员 |
| 页面布局 | 三段式：顶部任务摘要和进度；左侧学生列表 280–340px；中间报告内容；右侧评分面板 320–380px。中屏右侧改抽屉，移动端按步骤切换 |
| 顶部统计 | 应交、已交、待批阅、已退回、已批阅、平均分 |
| 搜索筛选 | 左侧：班级、提交状态、关键词、仅待批阅；排序：提交时间/姓名/状态 |
| 表格字段 | 左侧不用完整表格而用 `ReviewStudentList`：姓名、班级、提交时间、版本、状态、分数；批量模式使用表格 |
| 操作按钮 | 上一位/下一位、退回修改、保存评分、保存并下一位、打开附件、查看历史版本；批量评分仅在规则明确后开放 |
| 弹窗/抽屉 | 附件预览抽屉、历史版本抽屉、退回原因对话框、成绩覆盖确认框 |
| 状态展示 | 学生项 StatusTag；当前版本、逾期标签、是否已修改成绩；保存后即时更新左侧进度 |
| 空状态 | 无提交时提示返回任务详情；筛选无待批阅时提供“查看全部” |
| 加载状态 | 列表与当前报告分离加载；预加载下一位基础数据但不预加载大附件；保存按钮独立 loading |
| 错误处理 | 乐观锁冲突弹出“提交版本已变化”并要求重载；评分失败保留输入；附件失败不阻塞正文批阅 |

### 11.2 右侧 SubmissionReview

- 分数：`el-input-number`，范围和精度来自课程/任务评分规则；没有规则时按 API 契约 0–100。
- 评价：多行输入，提供字数和必填策略；退回必须有明确原因。
- 历史：显示上次评分、评语、教师、时间及成绩版本。
- 主按钮：“保存评分并下一位”；次按钮：“仅保存”；危险/警告动作：“退回修改”。
- 报告 `reviewed` 后再次保存应走成绩修改接口，必须要求修改原因，不能复用首次批阅无痕覆盖。

## 12. 成绩管理

### 12.1 页面定义

| 项目 | 设计 |
| --- | --- |
| 用途 | 查询课程/任务成绩、查看本人结果、授权修改成绩并追踪历史 |
| 用户角色 | 教师管理本人课程；学生仅看本人；管理员按授权范围 |
| 页面布局 | 页头 → 统计卡 → SearchPanel → 成绩表 → 分页；学生视图可用结果卡 + 历史表 |
| 顶部统计 | 已评分人数、平均分、最高分、最低分、及格率、待批阅 |
| 搜索筛选 | 学期、课程、班级、任务、学生关键词、成绩区间、提交状态、是否有修改历史 |
| 表格字段 | 学生、班级、课程、任务、提交状态、分数、评语摘要、批阅教师、批阅时间、成绩版本、操作 |
| 操作按钮 | 查看报告、查看历史；教师有权限时修改成绩；导出按钮在真实 xlsx 能力上线后显示 |
| 弹窗/抽屉 | `ScorePanel` 修改成绩对话框；`GradeHistoryDrawer`；报告只读抽屉 |
| 状态展示 | 提交状态 StatusTag；成绩修改过显示“已更正 vN”；不及格不只用红色，还显示文字 |
| 空状态 | 无已评分成绩时提示先进入批阅；学生暂无成绩显示“教师尚未完成批阅” |
| 加载状态 | 表格分页、统计和历史抽屉独立；修改时只锁当前行 |
| 错误处理 | 成绩版本冲突要求刷新；归档后无更正权限显示原因；导出不可用不展示伪按钮 |

## 13. 教学数据分析

### 13.1 页面定义

| 项目 | 设计 |
| --- | --- |
| 用途 | 对课程、班级、任务、出勤、提交、成绩、实验室和设备使用进行可筛选分析 |
| 用户角色 | 教师、管理员、学院领导；实验室管理员只开放资源分析；学生不访问聚合分析页 |
| 页面布局 | 页头 + 口径说明 → 粘性筛选栏 → 指标卡 → 2 列图表 → 明细排行表 |
| 顶部统计 | 课程数、学生数、任务数、出勤率、提交率、平均分、实验室使用率、设备使用次数 |
| 搜索筛选 | 学期、课程、班级、任务、日期范围、统计粒度；筛选条件同步 URL query |
| 表格字段 | 任务分析：任务、学生数、出勤率、提交率、逾期数、平均分、状态；班级分析：班级、人数、出勤率、提交率、平均分 |
| 操作按钮 | 查看明细、跳任务/班级；导出在真实 Excel 可用且有 `teaching:grade:export` 时显示 |
| 弹窗/抽屉 | 指标口径抽屉、图表明细抽屉、导出字段配置对话框（后期） |
| 状态展示 | 图表图例和数值标签；任务表 StatusTag；异常低值用图标+文本，不单靠颜色 |
| 空状态 | 选定范围无数据时说明筛选范围，并提供重置；不能用全零图误导 |
| 加载状态 | 各图表卡片独立 skeleton；筛选变化防抖并取消过期 Axios 请求 |
| 错误处理 | 单图失败局部重试；导出失败保留筛选；无权限维度从筛选器中移除 |

### 13.2 图表规划

- 提交/出勤趋势：多序列折线。
- 成绩分布：柱状图。
- 班级比较：分组条形图。
- 实验室使用：横向条形或热度日历；首期优先条形图，避免引入复杂日历图配置。
- 设备使用排行：横向条形。
- 任务完成矩阵：表格 + 进度条优先，不为图而图。

## 14. 组件设计

### 14.1 建议目录

```text
frontend/src/components/teaching/
├─ TeachingModuleNav.vue
├─ TeachingPageState.vue
├─ DashboardFilterBar.vue
├─ TeachingMetricGrid.vue
├─ TaskTable.vue
├─ TaskForm.vue
├─ TaskPublishChecklist.vue
├─ TaskSummaryStrip.vue
├─ CourseForm.vue
├─ ClassForm.vue
├─ CourseClassBinder.vue
├─ ClassStudentManager.vue
├─ ReservationCalendar.vue
├─ ReservationList.vue
├─ ReservationForm.vue
├─ ReservationApprovalDrawer.vue
├─ ProcessTimeline.vue
├─ ProcessStatusActions.vue
├─ AttendanceTable.vue
├─ EquipmentUsageTable.vue
├─ ProcessStepChecklist.vue
├─ ProcessExceptionList.vue
├─ ProcessCompletionDrawer.vue
├─ SubmissionEditor.vue
├─ SubmissionFileList.vue
├─ SubmissionVersionDrawer.vue
├─ ReviewStudentList.vue
├─ SubmissionReview.vue
├─ ScorePanel.vue
├─ GradeHistoryDrawer.vue
├─ TeachingTrendChart.vue
├─ ScoreDistributionChart.vue
├─ RoomUsageChart.vue
└─ EquipmentUsageRanking.vue
```

### 14.2 页面拆分原则

| 页面 | 必拆组件 | 原因 |
| --- | --- | --- |
| Dashboard | MetricGrid、过滤器、四个图表、待办表 | 请求与错误状态独立，图表可在分析页复用 |
| 课程班级 | CourseForm、ClassForm、Binder、StudentManager | 表单/关系维护复杂，主页面只负责 Tab 和查询 |
| 任务列表/详情 | TaskTable、TaskForm、PublishChecklist、SummaryStrip | 列表和详情共享任务展示与状态动作 |
| 预约排课 | Calendar、List、Form、ApprovalDrawer | 三视图职责不同，审批属于实验室管理员工作区 |
| 实验过程 | Timeline、Attendance、Equipment、Steps、Exceptions、Completion | 每块有独立 API、权限和加载状态 |
| 报告提交 | Editor、FileList、VersionDrawer | 草稿保护、上传和版本查询应隔离 |
| 教师批阅 | StudentList、SubmissionReview、VersionDrawer | 三栏工作区需要独立滚动和请求状态 |
| 成绩 | ScorePanel、GradeHistoryDrawer | 首次批阅与成绩更正契约不同 |

### 14.3 现有组件复用与扩展

| 现有组件 | 复用方式 | 必要扩展 |
| --- | --- | --- |
| `PermissionButton.vue` | 单权限按钮直接复用 | 多权限/禁用原因可由父组件计算；若扩展组件必须保持现有 props 兼容 |
| `SearchPanel.vue` | 所有列表筛选外壳 | 复杂页面可在其 slot 中放选择器/日期范围；移动端需允许表单换行/折叠 |
| `StatusTag.vue` | 所有状态显示 | 增加课程、任务、提交、预约、过程、签到、设备使用状态中文映射；未知状态仍回退原值 |
| `MetricCard.vue` | Dashboard、任务、成绩、分析指标 | 现有 `Metric` 足够显示 label/value/delta/tone；点击跳转由外层包装，不强改组件 |
| `TrendChart.vue` | 单序列提交趋势 | 当前只有单折线；多序列和柱状图新增教学图表组件，不把所有图塞入一个万能组件 |
| Element Plus | 表格、分页、表单、Tabs、Dialog、Drawer、Calendar、Progress、Steps、Timeline、Empty、Skeleton | 继续使用全局主题覆盖，不引入平行组件库 |

## 15. API 规划

### 15.1 `frontend/src/api/teaching.ts`

建议按领域导出，统一复用 `http` 和 `unwrapApiResponse()`：

| API 对象 | 页面调用 |
| --- | --- |
| `teachingCourseApi` | 课程班级页：课程列表/详情/CRUD/激活/关闭、课程班级、课程学生 |
| `teachingClassApi` | 课程班级页：班级 CRUD、学生成员维护、用户候选 |
| `teachingTaskApi` | Dashboard、任务列表/详情：列表、详情、CRUD、发布/撤回/关闭/补做/归档/取消、设备需求 |
| `teachingReservationApi` | 预约排课：可用房间、过程预约、预约详情/取消/审批；跨模块调用仍在该前端聚合对象中封装但路径保持所属模块 |
| `teachingProcessApi` | 预约、过程页：过程 CRUD、就绪/开始/暂停/恢复/完成/取消/终止 |
| `teachingAttendanceApi` | 过程页：签到、签退、本人记录、名单、教师更正 |
| `teachingEquipmentUsageApi` | 任务详情/过程页：需求、实际设备记录；设备目录可复用现有 `equipmentApi/businessApi` |
| `teachingSubmissionApi` | 提交页、详情、批阅：列表/详情、草稿、提交/撤回/退回、版本 |
| `teachingReviewApi` | 批阅页：单个/批量批阅、批阅汇总 |
| `teachingGradeApi` | 成绩页：更正成绩、历史列表 |
| `teachingStatisticsApi` | Dashboard、分析页：overview/tasks/classes/distribution/trends/export |
| `fileApi`（建议独立 `frontend/src/api/files.ts`） | 任务附件、报告附件上传/下载/删除；不继续把通用文件放在教学 API 内 |

页面不得继续直接调用 `memberCApi`。兼容期可由 `teaching.ts` 内部调用旧 URL，但页面组件只依赖新的 typed API。

### 15.2 页面—接口矩阵

| 页面 | 主要接口 |
| --- | --- |
| Dashboard | statistics overview/trends/distribution/tasks、processes、submissions |
| 课程班级 | courses、classes、class students、course classes/students、system user candidates |
| 任务列表 | tasks list/create/update/delete、publish/withdraw/close/reopen/archive/cancel |
| 任务详情 | task detail、requirements、course students、submissions、processes、review summary、statistics |
| 预约排课 | processes、rooms available、process reservation、reservation approve/cancel |
| 实验过程 | process detail/state commands、attendances、process equipments、room/equipment detail |
| 报告提交 | tasks、submission me、draft/save/submit/withdraw、versions、files |
| 教师批阅 | task detail、submissions、review summary、review/return、versions/files |
| 成绩管理 | submissions、change-grade、grade-history、statistics |
| 数据分析 | all statistics endpoints、export（能力完成后） |

## 16. TypeScript 类型规划

### 16.1 `frontend/src/types/teaching.ts`

| 类型组 | 建议类型 |
| --- | --- |
| 基础枚举联合 | `CourseStatus`、`ClassStatus`、`TaskStatus`、`SubmissionStatus`、`ReservationStatus`、`ProcessStatus`、`AttendanceStatus`、`EquipmentUsageStatus` |
| 引用类型 | `UserBrief`、`CourseBrief`、`ClassBrief`、`RoomBrief`、`EquipmentBrief`、`FileResource` |
| 课程班级 | `Course`、`TeachingClass`、`ClassStudent`、`CourseClass`、对应 Query/Create/Update Payload |
| 任务 | `ExperimentTask`、`TaskEquipmentRequirement`、`TaskQuery`、`TaskFormModel`、状态命令 Payload |
| 预约过程 | `TeachingReservation`、`ExperimentProcess`、`ProcessQuery`、各状态命令 Payload |
| 签到设备 | `Attendance`、`AttendanceQuery`、`ProcessEquipmentUsage` |
| 提交批阅 | `ExperimentSubmission`、`SubmissionVersion`、`SubmissionDraftPayload`、`SubmissionReviewPayload`、`ReviewSummary` |
| 成绩 | `GradeHistory`、`GradeChangePayload` |
| 统计 | `TeachingOverview`、`TaskStatistics`、`ClassStatistics`、`ScoreDistribution`、`TeachingTrendPoint` |

继续复用 `frontend/src/types/api.ts` 的 `ApiResponse<T>` 和 `PageResult<T>`；教学类型从大而全的 `api.ts` 迁出后，可在兼容期从原文件 re-export，避免一次性破坏现有导入。

### 16.2 类型规则

- 禁止在教学 API 返回中使用 `Record<string, unknown>`。
- 状态字段使用字符串联合类型，状态命令返回 `StateAction`。
- 表单类型与响应类型分离，避免把 `id/status/audit` 字段误提交。
- 时间在 API 层保持 ISO 字符串，展示层统一格式化；项目当前没有日期库，首期用共享 `teachingTime.ts` 封装原生 `Intl.DateTimeFormat/Date`，不在每页散落字符串切片。
- 查询对象过滤掉 `undefined/空字符串` 后传给 Axios，分页状态统一为 `{page,size,total}`。

## 17. Pinia 状态规划

不建立一个保存所有教学业务数据的巨型 Store。建议：

- `frontend/src/stores/teaching.ts`：只保存跨页面稳定 UI 状态，如当前学期、最近课程、列表筛选快照、Dashboard 范围；不缓存敏感成绩全文。
- 当前用户、角色、权限继续使用 `useAuthStore`。
- 页面实体数据由页面/组合式函数管理，路由参数是详情页事实来源。
- 可抽取 `frontend/src/composables/teaching/useTeachingPage.ts`（分页/加载/错误）和 `useTeachingPermission.ts`（角色化展示），但不替代后端权限。
- 状态命令成功后精准刷新相关实体和统计；不要用全局 `window.location.reload()`。

## 18. 权限设计

### 18.1 页面访问矩阵

| 页面 | 管理员 | 教师 | 学生 | 实验室管理员 |
| --- | --- | --- | --- | --- |
| 教学总览 | 授权范围全局 | 本人课程 | 本人课程/任务 | 资源协作指标 |
| 课程班级 | 查看/管理 | 本人课程管理 | 不访问 | 默认不访问 |
| 任务列表/详情 | 查看/管理 | 本人课程管理 | 只读已发布 + 本人提交入口 | 只读资源需求/过程 |
| 预约排课 | 查看/管理 | 创建本人课程排课 | 只读个人日程（可选） | 审批/资源协同 |
| 实验过程 | 查看/管理 | 主持本人课程过程 | 签到/看本人参与 | 设备场地协同 |
| 报告提交 | 可审计查看 | 只读/跳批阅 | 本人草稿、提交、撤回、重交 | 不访问 |
| 教师批阅 | 授权可批阅 | 本人课程批阅 | 不访问 | 不访问 |
| 成绩管理 | 授权全局 | 本人课程 | 本人成绩 | 不访问 |
| 数据分析 | 授权全局 | 本人课程 | 不访问 | 仅资源维度 |

### 18.2 按钮权限

| 按钮/区域 | 权限 |
| --- | --- |
| 新建/编辑课程、绑定班级 | `teaching:course:manage` |
| 班级和成员维护 | `teaching:class:manage` |
| 新建/编辑任务 | `teaching:task:manage` |
| 发布/撤回任务 | `teaching:task:publish` |
| 创建/驱动实验过程 | `teaching:process:manage` |
| 学生签到 | `teaching:process:attendance` |
| 学生提交 | `teaching:submission:submit` |
| 教师退回/批阅 | `teaching:submission:review` |
| 修改成绩 | `teaching:grade:update` |
| 查看统计 | `teaching:statistics:view` |
| 导出成绩/统计 | `teaching:grade:export` |

`PermissionButton` 用于单权限动作；若用户有权限但状态不允许，按钮可保留但 disabled，并通过 Tooltip 解释原因。无权限则不显示。涉及数据范围时即便权限存在，页面也只展示 API 返回的可操作数据。

## 19. 响应式设计

### 19.1 断点策略

沿用 `theme.css` 当前响应式方式，不引入 Bootstrap/Tailwind 等断点体系：

- `>= 1280px`：完整桌面布局，Dashboard 6 卡、详情双栏、批阅三栏。
- `900–1279px`：指标卡 3×2；批阅右侧评分改 Drawer；图表保持两列或按宽度单列。
- `< 900px`：SearchPanel 折叠为“筛选”按钮 + Drawer；表格保留关键列，次要字段进入行详情 Drawer。
- `< 640px`：指标卡 2 列；页头操作收进 `el-dropdown`；日历默认列表视图；批阅和提交变为分步页面。

### 19.2 表格适配

- 关键列优先级：对象名称/编号、状态、时间、主操作。
- 不靠无限横向压缩；复杂表格允许横向滚动并固定首列/操作列。
- 移动端不把 10 列表格硬塞屏幕，使用 `TeachingMobileRecordCard`（如确需）或行详情抽屉；它是展示组件，不是第二套业务页面。
- 分页在窄屏使用 `prev,pager,next`，隐藏不必要的完整 layout。

## 20. 视觉规范

### 20.1 现有主题约束

直接使用 `frontend/src/styles/theme.css`：

- 背景 `--lab-bg`，卡片 `--lab-surface/--lab-surface-soft`。
- 主文字 `--lab-ink/--lab-ink-2`，次文字 `--lab-muted`。
- 主操作 `--lab-green`，信息 `--lab-blue`，提醒 `--lab-amber`，危险 `--lab-danger`。
- 边框 `--lab-line/--lab-line-strong`，阴影 `--lab-shadow`。
- 页头使用 `.lab-page-header`，内容仍位于 `.lab-content`。

不新增另一组颜色 Token，不使用紫色渐变或大面积高饱和状态背景。教学模块的识别点来自“课程—任务—过程”的清晰信息层级、时间线和学院型排版，而不是换一套皮肤。

### 20.2 密度与层级

- 页头标题 1 个，副标题说明当前角色范围；主操作不超过 2 个。
- 指标卡数值是视觉第一层，表格标题/任务名称第二层，元数据第三层。
- 卡片间距和圆角沿用现有 Element Plus 全局覆盖，不在每页发明不同阴影。
- 表格行高保持可扫描；长任务说明、评语使用 tooltip/抽屉，不撑高整行。
- 状态颜色必须同时有中文标签；危险动作使用 danger button 且靠右/二次确认。

### 20.3 动效与可访问性

- 使用 Element Plus 默认过渡和现有 Vue Transition；不增加持续漂浮或无业务意义动画。
- 图表载入可淡入，状态命令成功后单行轻量高亮；遵守 `prefers-reduced-motion`。
- 所有图标按钮有 `aria-label`；表单有可见 label；键盘可进入批阅学生列表、报告区和评分区。
- 图表必须有数值摘要或明细表入口，不能只靠图形传达。
- 颜色对比遵循现有深色文字/浅色表面基线；状态不能只靠红绿区分。

## 21. 加载、空态与错误规范

| 场景 | 规范 |
| --- | --- |
| 首屏加载 | Header 立即显示；内容卡 skeleton/v-loading；不闪“空数据” |
| 列表刷新 | 保留旧数据并显示表格 loading；成功后替换，失败保留旧数据并提示 |
| 无业务数据 | `el-empty` + 原因 + 有权限的下一步操作 |
| 筛选无结果 | 显示当前筛选摘要和“重置筛选” |
| 401 | 清理 auth 并按现有路由逻辑跳登录，携带 redirect |
| 403 | 页面级显示无权限并提供返回；区域级隐藏；按钮级不展示 |
| 409 状态冲突 | 提示数据已变化，刷新当前实体；保留用户未提交表单 |
| 422 外部资源错误 | 显示房间/设备/预约具体不可用原因和跳转入口 |
| 500 | 不展示堆栈；提供重试和可报告的操作上下文 |

## 22. 推荐实现顺序（仅设计建议）

1. 建立教学子路由、二级导航、`teaching.ts` API 和 `teaching.ts` 类型，不改变现有业务行为。
2. 先完成课程班级与任务列表/详情，这是所有后续页面的上下文基础。
3. 完成预约排课和实验过程，打通场地/设备跨模块协作。
4. 完成学生提交与教师批阅，再做成绩历史。
5. 最后接 Dashboard 和数据分析，复用已经稳定的统计口径。
6. 每阶段补页面级 Vitest、路由权限测试、`vue-tsc` 和 Vite build；真实角色浏览器验证覆盖管理员、教师、学生、实验室管理员。

## 23. 设计验收清单

- 十个页面均有明确 Vue 文件、路由、跳转与权限。
- 每个页面覆盖用途、角色、布局、统计、筛选、字段、按钮、弹层、状态、空态、加载和错误。
- 任务详情包含七个指定 Tabs。
- 批阅页实现学生列表—报告内容—评分评价/版本的清晰工作区。
- 实验过程覆盖开始、签到、设备、步骤、异常和结束。
- 预约排课覆盖日历、列表和审批。
- 页面只依赖当前 Vue 3 + TypeScript + Element Plus 技术栈及现有公共组件。
- 状态全部中文映射，权限同时覆盖路由、区域、按钮与数据范围。
- 响应式方案不复制业务页面，不引入新的 CSS 框架。
- API 与类型具有真实文件规划，并与目标 REST API 契约一致。
