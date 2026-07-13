# 教学管理模块最终架构说明

> 本文汇总 Phase 1–9B 后的实际架构和最终领域口径。目标设计细节仍分别查阅 `../design/` 下的专题文档。

## 1. 系统整体架构

```mermaid
flowchart LR
    UI["Vue 3 教学页面"] --> API["frontend/src/api/teaching.ts"]
    API --> JWT["Axios JWT /api"]
    JWT --> C["Teaching Controllers"]
    C --> S["Teaching Services"]
    S --> M["Teaching Mappers"]
    M --> DB[("MySQL 教学数据")]
    S --> RG["RoomAvailabilityGateway"]
    S --> QG["EquipmentQrResolverGateway"]
    S --> FILE["文件资源模块"]
    UI --> PANO["PanoramaExplorer.vue"]
    PANO --> API
```

前端使用 Vue Router、Pinia、Axios、Element Plus 和 ECharts；后端使用 Spring Boot、JWT、`@PreAuthorize`、MyBatis/MyBatis-Plus、统一 `ApiResponse<T>` 和 `PageResult<T>`。Controller 负责协议与权限入口，Service 负责状态机、事务和数据范围，Mapper 负责受范围约束的 SQL。

## 2. 模块划分

| 模块 | 权威职责 | 教学模块协作方式 |
| --- | --- | --- |
| 教学 | 课程班级关系、任务、提交、批阅、教学预约、学生实验过程、统计 | `com.hd.lab.teaching` 内部 Controller/Service/Mapper |
| 用户权限 | 用户、角色、权限、JWT 当前用户 | `LoginUser`、`@PreAuthorize`、`useAuthStore` |
| 实验室 | 实验室主数据、开放状态、容量、真实时间占用 | `RoomAvailabilityGateway` 与 `room_reservation` |
| 设备 | 设备主数据、状态、数量和二维码引用解析 | `EquipmentQrResolverGateway`，教学只保存关联和使用记录 |
| 文件 | 上传、下载和 `file_resource` | 教学附件表只关联 `file_id` |
| 3D 全景 | 场景、热点、模型加载与镜头定位 | 教学向全景页面传递 `processId`，不修改 Three.js 渲染器 |

详细边界见 [module-boundary.md](../design/module-boundary.md)。

## 3. 核心业务流程

```mermaid
flowchart TD
    COURSE["课程关联教学班级"] --> TASK["教师创建任务 DRAFT"]
    TASK --> PUB["发布 PUBLISHED"]
    PUB --> RES["教师申请教学预约"]
    RES --> APPROVE["实验室管理员审批"]
    APPROVE --> ROOM["关联有效 room_reservation"]
    ROOM --> PROCESS["学生开始实验过程 RUNNING"]
    PROCESS --> ATT["签到与设备使用"]
    ATT --> DONE["过程完成 COMPLETED"]
    PUB --> SUB["学生提交报告"]
    SUB --> REVIEW["教师批阅"]
    REVIEW --> GRADE["成绩与 score_history"]
    DONE --> CLOSE["任务关闭并归档"]
    GRADE --> CLOSE
```

任务、提交、预约和过程的允许与禁止操作见 [state-machine.md](../design/state-machine.md)。

## 4. 数据库设计

核心既有表为 `course`、`experiment_task`、`experiment_submission`。教学深化新增或扩展：

- 课程班级：`teaching_class`、`course_class`、`student_class`。
- 任务：`experiment_task_attachment`、`experiment_task_equipment`。
- 提交批阅：`experiment_submission_file`、`submission_history`、`experiment_submission_review`、`submission_review_item`、`score_history`。
- 教学预约：`experiment_reservation`、`reservation_equipment`，并通过 `room_reservation_id` 关联 `room_reservation`。
- 学生过程：`experiment_process`、`experiment_attendance`、`experiment_process_equipment`、`experiment_process_log`。

最终粒度：`experiment_reservation` 是班级级教学安排和资源申请；`room_reservation` 是实验室真实时间占用；`experiment_process` 是学生级实际执行实例；`experiment_attendance` 是该学生实例的签到签退记录。

完整字段和关系见 [database-er.md](../design/database-er.md)。

## 5. 权限设计

```mermaid
flowchart LR
    JWT["JWT LoginUser"] --> PRE["Controller @PreAuthorize"]
    PRE --> SCOPE["Service 角色与所有权校验"]
    SCOPE --> SQL["Mapper 数据范围 SQL"]
    UIAUTH["Pinia useAuthStore"] --> ROUTE["路由 meta.permission(s)"]
    UIAUTH --> BUTTON["PermissionButton"]
```

- 管理员：全部授权教学数据。
- 教师：本人负责课程及其任务、提交、批阅和预约。
- 学生：可见课程任务、本人提交、成绩和过程。
- 实验室管理员：负责实验室预约、过程和资源上下文；不能查看报告正文或成绩。

前端权限裁剪不替代后端权限。统计接口统一要求 `teaching:statistics:view` 并在 SQL 聚合前应用角色数据范围。

## 6. 二维码流程

```mermaid
sequenceDiagram
    participant U as 学生/授权教师
    participant T as TeachingProcessController
    participant Q as EquipmentQrResolverGateway
    participant P as TeachingProcessService
    participant D as 教学过程数据
    U->>T: 提交 qrToken 与 processId
    T->>Q: 解析设备引用
    Q-->>T: equipmentId 与设备上下文
    T->>P: 校验过程、房间、人员、状态
    P->>D: 写入设备开始/结束和过程日志
    D-->>U: 返回受控设备使用上下文
```

二维码 Token 不由教学模块生成或猜测；教学模块不直接改变设备主状态。

## 7. 3D 全景流程

前端从实验过程页进入 `/extensions/panorama?processId={id}`。`PanoramaExplorer.vue` 继续负责场景、GLB、热点定位和镜头控制；选择设备热点后调用 `frontend/src/api/teaching.ts` 获取过程设备上下文。后端校验过程权限、实验室一致性和设备使用状态后，才允许全景入口开始或结束设备使用。

教学模块没有复制热点表、全景场景或 Three.js 渲染逻辑。详细实现历史见 [phase8b-panorama.md](../phases/phase8b-panorama.md)。

## 8. 实验过程流程

1. `TeachingProcessService.start()` 校验任务、学生班级、教学预约及其场地预约状态。
2. 同一学生、同一任务最多存在一个 `RUNNING` 过程。
3. 签到签退写入 `experiment_attendance`，操作写入 `experiment_process_log`。
4. 设备使用写入 `experiment_process_equipment`，扫码和全景入口使用相同 Service 规则。
5. 只有 `RUNNING` 过程可正常完成；已开始过程会阻止普通取消对应教学预约和场地预约。
6. 教师按任务查看学生过程，实验室管理员按负责实验室查看过程。

## 9. 数据分析流程

```mermaid
flowchart LR
    FILTER["课程/班级/任务/教师/实验室/设备/时间"] --> SC["TeachingStatisticsController"]
    SC --> SS["TeachingStatisticsService 角色 scope"]
    SS --> SM["TeachingStatisticsMapper 聚合 SQL"]
    SM --> VO["TeachingStatisticsVO"]
    VO --> DASH["TeachingDashboardView"]
    VO --> ANA["TeachingAnalyticsView"]
    ANA --> CHART["ECharts 折线/柱状/饼图"]
```

统计接口为 `/api/teaching/statistics/overview|tasks|submissions|scores|processes|resources`。所有筛选和角色范围在后端聚合前执行，前端只展示返回序列，并在空数据时显示明确空状态。

## 10. 入口索引

- 后端：`backend/src/main/java/com/hd/lab/teaching/`
- 前端：`frontend/src/views/teaching/`
- API：`frontend/src/api/teaching.ts`
- 路由：`frontend/src/router/index.ts`
- 自动化证据：[test-report.md](test-report.md)
- 部署步骤：[deployment-guide.md](deployment-guide.md)
- 风险清单：[known-limitations.md](known-limitations.md)
