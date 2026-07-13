# 教学管理模块部署指南

## 1. 前置条件

- Java 21。
- Maven 可用，Windows 环境可使用 `mvn.cmd`。
- Node.js 与 npm 可用，Windows 环境建议使用 `npm.cmd`。
- MySQL 8，并已创建项目数据库。
- 配置文件 `backend/src/main/resources/application.yml` 中的数据源、JWT 和文件存储参数已按目标环境配置。

不得把本地账号、密码或 Token 写入本文或提交到仓库。

## 2. 数据库准备

首次部署先执行 `database/schema/init.sql`，随后严格按以下顺序执行教学迁移：

1. `2026-07-13-teaching-phase1.sql`
2. `2026-07-13-teaching-phase3-task.sql`
3. `2026-07-13-teaching-phase4-submission.sql`
4. `2026-07-13-teaching-phase5-review.sql`
5. `2026-07-13-teaching-phase6-reservation.sql`
6. `2026-07-13-teaching-phase7-process.sql`
7. `2026-07-13-teaching-phase7-5-convergence.sql`
8. `2026-07-13-teaching-phase8a-qr.sql`

执行前备份数据库。迁移不得跳过 Phase 7 直接执行 Phase 7.5；不得删除旧 `course`、`experiment_task`、`experiment_submission` 或历史预约数据。

迁移后检查新增表、可空兼容字段和索引，并抽样确认旧教学接口仍可查询历史数据。

## 3. 后端构建与启动

```powershell
Set-Location backend
mvn.cmd test
mvn.cmd clean package
java -jar target/lab-management-backend-*.jar
```

启动后至少验证：Spring 上下文、Mapper 扫描、JWT 登录、旧教学接口、新 `/api/teaching/**` 接口和六个统计接口。

## 4. 前端构建

```powershell
Set-Location frontend
npm.cmd install
npm.cmd test
npm.cmd run build
```

部署 `frontend/dist/` 时，反向代理应将 `/api` 转发到后端，并支持 Vue Router history fallback 到 `index.html`。

## 5. 权限准备

先执行 `database/migration/2026-07-13-teaching-phase10b-permission-alignment.sql`。该迁移为四种标准角色幂等授予 `teaching:statistics:view`，并保证实验室管理员具备教学模块入口权限。自定义角色仍需通过现有 RBAC 能力分配所需 `teaching:*` 权限，特别检查：

- 教师：任务管理、提交查看、批阅、预约和过程查看。
- 学生：任务查看、报告提交、本人过程与成绩查看。
- 实验室管理员：负责实验室预约审批、过程和资源只读权限。
- Dashboard/分析用户：`teaching:statistics:view`。

不得通过前端隐藏按钮代替后端授权。

## 6. 冒烟检查

1. 管理员能打开 `/teaching/tasks`、`/teaching/dashboard` 和 `/teaching/analytics`。
2. 教师只能看到本人课程任务，并能完成创建、发布、批阅和本人预约流程。
3. 学生只能看到可见任务、本人提交和本人过程。
4. 实验室管理员只能审批负责实验室预约，不能查看报告正文或成绩。
5. 教学预约批准后存在有效 `room_reservation_id`。
6. 学生实验过程能完成签到、设备使用和结束，并留下日志。
7. 二维码和 `/extensions/panorama?processId={id}` 只在有效过程和权限下允许设备操作。

## 7. 回滚原则

- 应用回滚：恢复上一版本后端包与前端静态资源。
- 数据库回滚：优先停止新功能写入并恢复部署前备份；不要直接删除新增表或字段。
- 新旧接口并存期间旧页面文件仍保留；如需应用回滚，必须明确恢复 `/teaching` 到旧 `TeachingView.vue` 的路由映射，不能仅依靠 URL 切换，也不得绕过新数据一致性规则。
