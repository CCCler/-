# 教学管理模块文档中心

> 本文件是教学管理后续开发、维护、部署和验收的统一入口。最终业务口径优先阅读 `design/`，历史实施证据阅读 `phases/`，交付状态阅读 `acceptance/`。

## 1. 模块简介

教学管理模块围绕课程、班级、实验任务、实验报告、教师批阅、教学预约和学生实验过程形成业务闭环，并通过受控边界复用实验室、设备、文件、用户权限、二维码和 3D 全景能力。

后端领域根包为 `backend/src/main/java/com/hd/lab/teaching/`；新前端页面位于 `frontend/src/views/teaching/`。`/teaching` 已切换到新版教学总览；旧 `MemberCController`、`MemberCService`、`TeachingView.vue` 和旧接口仍作为未暴露入口的兼容实现保留。

## 2. 功能范围

- 课程、教学班级及学生关系查询。
- 实验任务创建、编辑、发布、关闭、归档和附件/设备要求关联。
- 学生实验报告首次提交、退回、重新提交和版本历史。
- 教师开始批阅、完成批阅、分项评分和成绩修改历史。
- 教学预约申请、实验室资源审批、冲突检测和场地预约联动。
- 学生级实验过程、签到签退、设备使用和操作日志。
- 教学设备二维码解析，以及实验过程中的扫码开始/结束使用。
- 3D 全景热点与实验过程设备上下文联动。
- 教学 Dashboard、任务/提交/成绩/过程/资源统计与后端筛选。

教学模块不拥有用户、实验室、设备、文件或全景主数据，边界见 [模块边界](design/module-boundary.md)。

## 3. 当前完成阶段

截至 2026-07-13，Phase 1 至 Phase 9B 已形成实施记录：

| 阶段 | 交付内容 | 文档 |
| --- | --- | --- |
| Phase 1 | 数据库与领域骨架 | [phase1-database.md](phases/phase1-database.md) |
| Phase 2 | 教学查询迁移 | [phase2-query.md](phases/phase2-query.md) |
| Phase 3 | 实验任务管理 | [phase3-task.md](phases/phase3-task.md) |
| Phase 4 | 实验报告提交 | [phase4-submission.md](phases/phase4-submission.md) |
| Phase 5 | 教师批阅评分 | [phase5-review.md](phases/phase5-review.md) |
| Phase 6 | 实验预约排课 | [phase6-reservation.md](phases/phase6-reservation.md) |
| Phase 7 | 学生实验过程 | [phase7-process.md](phases/phase7-process.md) |
| Phase 7.5 | 教学预约与场地预约收敛 | [phase7-5-convergence.md](phases/phase7-5-convergence.md) |
| Phase 8A | 教学设备二维码联动 | [phase8a-qr.md](phases/phase8a-qr.md) |
| Phase 8B | 3D 全景教学联动 | [phase8b-panorama.md](phases/phase8b-panorama.md) |
| Phase 9A | 核心教学前端 | [phase9a-ui.md](phases/phase9a-ui.md) |
| Phase 9B | Dashboard 与数据分析 | [phase9b-dashboard.md](phases/phase9b-dashboard.md) |

阶段完成不等同于生产环境验收；当前可证实的自动化结果见 [测试报告](acceptance/test-report.md)。

## 4. 架构说明

系统采用 Vue 3 + TypeScript + Element Plus 前端和 Spring Boot + MyBatis-Plus 后端。JWT 登录信息由 `frontend/src/stores/auth.ts` 保存，Axios 封装位于 `frontend/src/api/client.ts`，后端通过 `@PreAuthorize` 与 Service/Mapper 数据范围实施双层权限控制。

教学预约业务信息保存在 `experiment_reservation`，实验室真实时间占用由 `room_reservation` 负责，两者通过 `experiment_reservation.room_reservation_id` 关联。`experiment_process` 是学生级实际执行实例，`experiment_attendance` 是该实例的签到签退记录。

完整结构和调用链见 [最终架构](acceptance/final-architecture.md) 与 [架构设计](design/architecture.md)。

## 5. 文档导航

### 最终设计

1. [系统架构](design/architecture.md)
2. [数据库 ER](design/database-er.md)
3. [状态机](design/state-machine.md)
4. [模块边界](design/module-boundary.md)
5. [API 设计](design/api-design.md)
6. [UI 设计](design/ui-design.md)
7. [迁移方案](design/migration-plan.md)

### 交付与验收

- [自动化测试报告](acceptance/test-report.md)
- [数据库基线验收报告](acceptance/database-baseline-report.md)
- [部署指南](acceptance/deployment-guide.md)
- [已知限制](acceptance/known-limitations.md)
- [最终架构说明](acceptance/final-architecture.md)

### 历史资料

`phases/history/` 完整保留原阶段分析和数据库专项说明。它们用于追溯当时决策，不覆盖 `design/` 中的最终口径。

## 6. 数据库迁移说明

新环境先初始化不含 18 张教学表的平台基础结构，再执行 `database/schema/teaching-management-v1.sql` 一次性创建教学模块最终结构；当前完整 `init.sql` 含历史教学表，不能与基线直接串行使用。验证方式和部署约束见 [数据库基线验收报告](acceptance/database-baseline-report.md)。

已有环境先初始化 `database/schema/init.sql`，再按依赖顺序执行：

1. `database/migration/2026-07-13-teaching-phase1.sql`
2. `database/migration/2026-07-13-teaching-phase3-task.sql`
3. `database/migration/2026-07-13-teaching-phase4-submission.sql`
4. `database/migration/2026-07-13-teaching-phase5-review.sql`
5. `database/migration/2026-07-13-teaching-phase6-reservation.sql`
6. `database/migration/2026-07-13-teaching-phase7-process.sql`
7. `database/migration/2026-07-13-teaching-phase7-5-convergence.sql`
8. `database/migration/2026-07-13-teaching-phase8a-qr.sql`
9. `database/migration/2026-07-13-teaching-phase10b-permission-alignment.sql`

Phase 2、8B、9A、9B 和 10A 没有教学数据库迁移。Phase 7.5 必须在 Phase 7 后执行，不能按文件名字典序替代依赖顺序。部署前应备份数据库，并按 [部署指南](acceptance/deployment-guide.md) 验证迁移状态。

## 7. 后端入口

- Controller：`backend/src/main/java/com/hd/lab/teaching/controller/`
- Service：`backend/src/main/java/com/hd/lab/teaching/service/`
- Mapper：`backend/src/main/java/com/hd/lab/teaching/mapper/`
- DTO / VO：`backend/src/main/java/com/hd/lab/teaching/dto/`、`vo/`
- 状态枚举：`backend/src/main/java/com/hd/lab/teaching/enums/`
- 跨模块场地入口：`com.hd.lab.business.service.RoomAvailabilityGateway`
- 跨模块二维码入口：`com.hd.lab.business.service.EquipmentQrResolverGateway`
- 统计入口：`TeachingStatisticsController`、`TeachingStatisticsService`、`TeachingStatisticsMapper`

## 8. 前端入口

- 路由：`frontend/src/router/index.ts`
- 教学页面：`frontend/src/views/teaching/`
- 教学组件：`frontend/src/components/teaching/`
- API：`frontend/src/api/teaching.ts`
- 类型：`frontend/src/types/teaching.ts`
- 模块入口：`/teaching`，自动进入 `/teaching/dashboard`
- 旧兼容页面：`frontend/src/views/TeachingView.vue`，当前不再绑定公开路由
- 新核心入口：`/teaching/tasks`
- 教学总览：`/teaching/dashboard`
- 数据分析：`/teaching/analytics`
- 全景教学模式：`/extensions/panorama?processId={processId}`

## 9. 权限体系

- 管理员：具备相应 `teaching:*` 权限时访问全部教学数据。
- 教师：仅管理本人负责课程、任务、提交、批阅和预约。
- 学生：仅访问可见任务、本人提交、成绩和学生级实验过程。
- 实验室管理员：按负责实验室审批预约并查看资源与过程，不查看报告正文和成绩。

前端 `useAuthStore`、`auth.can()` 和 `PermissionButton` 只负责路由与按钮展示；后端 JWT、`@PreAuthorize`、Service 数据范围和 Mapper SQL 是最终安全边界。统计页面额外要求 `teaching:statistics:view`。

## 10. 已知限制

- 旧 `TeachingView.vue` 和旧教学接口仍作为兼容代码保留，尚未完成调用方清点和最终删除。
- 部分历史教学预约没有 `room_reservation_id`，继续采用 Phase 7.5 兼容规则。
- `experiment_process_equipment` 的既有唯一约束限制同一过程对同一设备只能保存一段使用记录。
- 历史累计退回次数、平均实验时长、签到率和资源使用时长仍缺少完整精确统计口径。
- 通用文件中心尚无教学专用文件选择器，前端当前使用已有文件 ID 关联。
- 前端生产构建存在既有大 chunk 警告；未影响当前构建通过，但需要独立性能治理。
- 当前没有生产部署、真实浏览器端到端或正式用户验收结论。

详细风险、影响和建议见 [已知限制](acceptance/known-limitations.md)。
