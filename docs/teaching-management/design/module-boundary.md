# 教学管理模块边界设计

> 依据：`docs/teaching-management/design/architecture.md`。本文是教学与用户权限、实验室、设备、文件及 3D 全景之间的最终责任边界；Phase 7.5、8A、8B 已按 Gateway 与关联记录方式实施，禁止后续在教学模块复制跨域主数据。

## 1. 边界目标

教学管理负责回答：谁在什么课程和班级中，完成什么实验任务，在哪一次实验过程中参与、提交并获得什么评阅结果。它不负责复制用户身份、设备台账、实验室主数据、预约审批或 3D 场景资源。

```mermaid
flowchart LR
    U["用户权限模块"] -->|用户、角色、权限、当前用户| T["教学管理"]
    E["设备管理"] -->|设备状态、数量、借用结果、二维码| T
    R["实验室/场地管理"] -->|房间、开放状态、预约结果| T
    P["3D 全景模块"] -->|场景、热点、设备卡片入口| T
    T -->|课程、班级、任务、过程、签到、提交、成绩| V["教学页面/统计"]
```

## 2. 教学管理模块范围

### 2.1 模块内职责

- 课程教学信息：课程、学期、主讲/助教关系、课程状态。
- 教学组织：班级、班级学生、课程班级关系和教学数据范围。
- 实验任务：草稿、发布、关闭、归档，任务说明、截止时间、推荐场地和设备需求。
- 教学预约：班级级任务排课、教师、班级、设备需求和教学审批展示；批准后编排实验室模块产生权威场地占用。
- 实验过程：一名学生针对任务的一次实际执行，保存学生、班级、实际场地和教学预约引用。
- 实验参与：该学生执行实例的签到/签退、出勤状态和补做关联。
- 实验提交：正文、通用附件引用、提交版本、退回与重新提交。
- 评阅与成绩：分数、评语、成绩修改历史、教师数据范围。
- 教学通知触发：产生“任务发布、退回、评分、补做”等通知事件，但不自行维护第二套通知基础设施。
- 教学查询与统计：课程、任务、提交、出勤、成绩的筛选与汇总。

### 2.2 模块外职责

- 用户账号、密码、Token、角色、权限树。
- 设备台账、实时状态、数量口径、借用审批、维修、二维码生成。
- 实验室、工位、开放时段、容量、真实时间占用、普通场地预约及场地预约状态。
- 3D 模型、场景资源、热点坐标、GLB 对象映射和设备热点卡片。
- 文件二进制存储、病毒/类型/大小检查和通用下载授权。
- 操作日志、消息通知、Excel 文件生成等平台公共基础设施。

## 3. 与设备管理的边界

现有设备实现位于 `backend/src/main/java/com/hd/lab/business/`，核心表为 `lab_equipment`、`equipment_borrow`、`maintenance_order`；API 由 `BusinessController` 提供，前端 API 位于 `frontend/src/api/modules.ts` 的 `equipmentApi/businessApi`。

| 场景 | 教学管理负责 | 设备管理负责 | 禁止做法 |
| --- | --- | --- | --- |
| 任务设备需求 | 保存设备类型、指定设备或需求数量 | 提供设备目录、类型、当前可用状态 | 在教学表复制设备名称、状态、库存数量作为主数据 |
| 实验设备准备 | 保存过程实际使用的 `equipment_id` | 校验可用性、冲突、维修状态 | 教学模块直接把 `lab_equipment.status` 改为可用/借出 |
| 借用 | 保存可选 `borrow_id` 作为来源 | `BusinessService.createBorrow()/approveBorrow()` 完成申请审批 | 教学模块另建一套设备借用单和审批状态 |
| 二维码 | 提供教学上下文入口或引用 | `BusinessController.equipmentQrcode()/scanEquipment()` 生成与解析 | 教学模块另建二维码表或重复生成逻辑 |
| 归还/异常 | 记录过程说明和影响 | 归还验收、维修工单、设备状态 | 用实验过程完成状态代替设备归还 |

协作原则：教学模块通过设备查询/借用服务获得结果，保存 ID 和业务快照说明；设备主状态永远以设备模块为准。

## 4. 与实验室管理的边界

现有场地实现同样位于 `business` 模块，核心表为 `lab_room`、`lab_station`、`room_schedule`、`room_reservation`，主要方法为 `BusinessService.availableRooms()`、`createReservation()`、`approveReservation()`。

| 场景 | 教学管理负责 | 实验室/预约管理负责 | 禁止做法 |
| --- | --- | --- | --- |
| 推荐实验室 | 任务保存可空 `room_id` | 维护房间名称、位置、容量、开放状态 | 教学模块新建实验室主表或复制开放状态 |
| 实验排期 | `experiment_reservation` 保存任务、教师、班级、人数和设备需求 | `room_reservation` 保存真实时间占用并统一普通/教学冲突 | 只写教学预约却不产生场地占用 |
| 预约审批 | 审批教学安排，并通过 `RoomAvailabilityGateway` 请求创建/关联场地记录 | 锁房间、检查统一日历、创建和取消场地占用 | `TeachingReservationMapper` 直接写 `room_reservation` |
| 取消 | 校验尚无已开始学生过程，取消教学单 | 同步取消尚未使用的关联场地预约；拒绝取消使用中/已完成记录 | 任一侧无审计地单边取消 |
| 开始实验 | 校验任务、学生班级、教学预约状态与时间 | 提供关联场地预约为 `approved` 的事实 | 场地预约未批准或已失效时允许过程开始 |
| 使用结束 | 完成实验过程、关闭签到 | 完成场地使用记录和统计口径 | 用教学过程状态替代预约状态 |

同一事实只保留一个权威来源：`experiment_reservation` 是班级级教学安排和资源申请，`room_reservation` 是实验室真实时间占用权威记录，二者通过可空 `room_reservation_id` 关联；`experiment_process` 是学生级实际执行实例。历史空关联预约保留查询兼容，但所有新批准教学预约必须建立场地关联。

## 5. 与 3D 全景模块的边界

全景后端位于 `backend/src/main/java/com/hd/lab/extensions/MemberBExtensionController.java`、`MemberBExtensionService.java`、`extensions/mapper/MemberBExtensionMapper.java`；前端位于 `frontend/src/views/PanoramaExplorer.vue`；表为 `panorama_scene`、`panorama_hotspot`。

| 教学管理可以做 | 3D 全景负责 | 不属于教学管理 |
| --- | --- | --- |
| 从课程、任务或实验过程提供“查看实验室全景”入口 | 加载场景、模型资源和热点 | GLB 加载、镜头聚焦、Object 名称解析 |
| 传入 `room_id/scene_id/equipment_id` 作为上下文 | 根据 `target_type/target_id` 展示设备热点卡片 | 维护热点坐标、`object_name`、`position_json` |
| 在任务材料中引用公开或授权场景 | 控制场景可见性、热点创建和导览 | 复制 `panorama_scene/hotspot` 到教学表 |
| 接收用户从热点返回教学任务的导航参数 | 管理设备卡片与现有设备详情联动 | 以全景热点作为设备或教学数据权威来源 |

建议采用松耦合导航：教学只保存可选场景引用或按 `room_id` 查询场景；全景页面通过路由查询参数接收 `taskId/processId` 上下文。两侧不跨模块直接写对方表。

## 6. 与用户权限模块的边界

用户权限实现位于 `backend/src/main/java/com/hd/lab/system/`、`security/`、`auth/`；核心表为 `sys_user/sys_role/sys_permission/sys_user_role/sys_role_permission`。前端登录态和权限位于 `frontend/src/stores/auth.ts`，路由守卫位于 `frontend/src/router/index.ts`。

### 6.1 权限模块负责

- 用户账号、资料类型 `user_type`、启停状态、密码与登录。
- RBAC 角色和权限码维护。
- JWT 认证、`LoginUser`、`GrantedAuthority` 和 `@PreAuthorize` 基础设施。
- 前端 Token、当前用户、角色、权限和菜单可见性。

### 6.2 教学模块负责

- 引用 `sys_user.id` 表示教师和学生，不复制姓名、账号、密码或角色。
- 定义教学权限码及其业务语义，例如：
  - `teaching:course:view/manage`
  - `teaching:task:view/manage/publish`
  - `teaching:process:manage/attendance`
  - `teaching:submission:view/submit/review`
  - `teaching:grade:view/update/export`
- 在 Controller 使用 `@PreAuthorize` 做能力校验，在 Service 做课程教师、班级学生等数据范围校验。
- 对教师/学生变更只维护教学关系，例如班级成员或课程教师关系；账号角色变化调用系统 RBAC 服务。

### 6.3 权限与数据范围矩阵

| 主体 | 能力权限 | 数据范围 |
| --- | --- | --- |
| 系统管理员 | 可配置教学权限；是否有教学业务操作权应显式授权 | 授权后可全局，不能仅因 `user_type='admin'` 自动绕过 |
| 任课教师 | 课程、任务、过程、提交评阅、成绩 | 仅 `course.teacher_id` 或 `course_teacher` 授权课程 |
| 学生 | 查看任务、签到、提交、查看本人结果 | 仅有效班级成员对应课程，且仅本人签到/提交/成绩 |
| 实验室管理员 | 查看资源需求，协同场地/设备 | 只处理设备/场地资源，不自动获得成绩和学生提交全文 |
| 学院领导 | 教学汇总、只读统计 | 按授权组织范围；不修改任务和成绩 |

禁止仅以 `sys_user.user_type` 判断安全权限。当前 `TeachingView.vue` 用 `userType === 'student'` 控制提交按钮只能作为展示条件，后端最终必须校验权限码和数据范围。

## 7. 公共能力边界

| 公共能力 | 权威实现 | 教学模块使用方式 |
| --- | --- | --- |
| 文件 | 目标应抽取基于 `file_resource` 的通用文件服务；现有 ELN 文件实现仅可参考 | 保存 `file_id`，不处理物理路径；下载必须鉴权 |
| 通知 | `message_notice` 是现有基础表，但服务尚缺 | 发布领域事件或调用通用通知服务，不新建教学通知表 |
| 操作审计 | `@OperationAudit`、`OperationAuditAspect`、`operation_log` | 课程、任务、评分、导出等关键操作接入统一审计 |
| 分页 | `PageResult` 和现有分页模式 | 返回统一分页 DTO，不复制分页协议 |
| 图表 | `TrendChart.vue`、`MetricCard.vue`、ECharts | 只提供教学统计数据和图表配置 |
| Excel | 当前无真正 Excel 实现 | 未来调用通用导出服务；教学负责字段、权限与数据范围 |

## 8. 模块交互规则

1. 模块间优先通过 Service/API/领域事件协作，不跨模块直接写 Mapper 或表；教学预约使用 `business.service.RoomAvailabilityGateway`，不得由 `TeachingReservationMapper` 修改 `room_reservation`。
2. 教学模块可以查询设备、房间、全景和用户，但只持久化它们的 ID 及必要业务快照。
3. 写操作只由拥有该主数据的模块执行：设备状态归设备模块，预约状态归场地模块，角色权限归系统模块，全景热点归全景模块。
4. 外部模块失败时不得把教学状态推进为成功。例如预约未通过，实验过程不能进入 `ready/in_progress`。
5. 跨模块操作需要幂等键、清晰的失败补偿和统一审计；避免数据库跨表“半成功”。

## 9. 建议代码边界映射

以下是后续设计落点，不是本阶段创建的业务代码：

```text
backend/src/main/java/com/hd/lab/teaching/
├─ controller/   # 教学 HTTP 契约、@PreAuthorize、当前用户
├─ service/      # 教学规则、状态机、数据范围、跨模块编排
├─ mapper/       # 只访问教学拥有的表
├─ entity/       # 教学实体
├─ dto/          # 请求参数
├─ vo/           # 响应视图
└─ event/        # 通知、审计、跨模块事件

frontend/src/
├─ api/teaching.ts
├─ types/teaching.ts
├─ components/teaching/
└─ views/TeachingView.vue
```

设备、实验室、全景、系统权限的既有文件保持在各自模块，教学模块不迁入、不复制。迁移当前 `MemberCController/MemberCService` 教学方法时应保留现有 `/api/courses`、`/api/experiment-tasks`、`/api/experiment-submissions` URL 兼容层。
