# 教学管理模块架构设计与改造基线

> 本文保留 2026-07-13 改造前扫描、问题和复用判断，作为架构决策基线。Phase 1–9B 已完成后的实际模块结构、业务流和入口以 [最终架构说明](../acceptance/final-architecture.md) 为准；路径均相对项目根目录 `D:\Practical_project\lab-management-platform`。

## 1. 技术栈及版本

### 1.1 前端

| 项目 | 当前实现与版本 | 实际证据 |
| --- | --- | --- |
| 框架 | Vue 3；清单声明 `^3.5.13`，当前 `pnpm-lock.yaml` 解析为 `3.5.39` | `frontend/package.json`、`frontend/pnpm-lock.yaml` |
| 构建工具 | Vite；声明 `^6.0.3`，锁文件解析为 `6.4.3`；Vue 插件声明 `^5.2.1`、解析为 `5.2.4` | `frontend/package.json`、`frontend/vite.config.ts`、`frontend/pnpm-lock.yaml` |
| TypeScript | 使用；声明 `^5.7.2`、解析为 `5.9.3`；构建先执行 `vue-tsc --noEmit` | `frontend/package.json`、`frontend/tsconfig.json` |
| UI 库 | Element Plus；声明 `^2.9.1`、解析为 `2.14.2`；图标 `@element-plus/icons-vue` 解析为 `2.3.2` | `frontend/package.json`、`frontend/src/main.ts` |
| 路由 | Vue Router；声明 `^4.5.0`、解析为 `4.6.4`；`createWebHistory()` + 静态路由 + `import.meta.glob` 懒加载 | `frontend/src/router/index.ts` 的 `routes`、`router.beforeEach` |
| 状态管理 | Pinia；声明 `^2.3.0`、解析为 `2.3.1` | `frontend/src/stores/auth.ts`、`app.ts`、`monitor.ts` |
| HTTP | Axios；声明 `^1.7.9`、解析为 `1.18.1`；统一实例 `http` 的 `baseURL='/api'`，请求拦截器添加 Bearer Token，`unwrapApiResponse()` 校验业务码 | `frontend/src/api/client.ts` |
| 图表 | ECharts；声明 `^5.5.1`、解析为 `5.6.0` | `frontend/src/components/TrendChart.vue`、`frontend/src/components/monitor/MonitorTrendChart.vue` |
| 日期时间 | 没有 dayjs/date-fns/moment 依赖；使用原生 `Date`、字符串切片和自有工具 | `frontend/src/utils/reservationTime.ts`、`frontend/src/utils/monitorTime.ts` |
| 测试 | Vitest `2.1.9`（声明 `^2.1.8`）+ jsdom `25.0.1` + Vue Test Utils `2.4.11` | `frontend/vite.config.ts`、`frontend/src/test/setup.ts` |

登录态由 `frontend/src/stores/auth.ts` 的 `useAuthStore` 管理：Token 以键 `lab-platform-token` 保存到 `localStorage`，用户、角色、权限和菜单只保存在 Pinia 内存；刷新时 `restoreSession()` 调用 `authApi.me()` 恢复。`frontend/src/api/client.ts` 每次请求再从 `localStorage` 读取 Token。

权限不是 Vue 自定义指令体系，当前有三种方式：

1. `frontend/src/router/index.ts` 的 `router.beforeEach()` 检查登录态及 `to.meta.permission`；无权限跳回 `/dashboard`。
2. `frontend/src/layouts/MainLayout.vue` 的 `availableMenus` 优先使用后端 `auth.menus`，否则按本地 `menuCatalog` 与 `auth.can(permission)` 过滤。
3. 按钮级可复用组件为 `frontend/src/components/PermissionButton.vue`，内部调用 `auth.can()`；部分页面也直接写 `v-if="auth.can(...)"` 或 `auth.hasRole(...)`。教学页没有使用该组件。

### 1.2 后端

| 项目 | 当前实现与版本 | 实际证据 |
| --- | --- | --- |
| 框架 | Spring Boot `3.3.5` | `backend/pom.xml` 的 `spring-boot.version` |
| Java | Java 17，编译器 `<release>17</release>` | `backend/pom.xml` |
| 构建 | Maven，单模块 JAR | `backend/pom.xml` |
| Web/安全 | Spring MVC + Spring Security `6.3.4` 测试依赖；JWT `jjwt 0.12.6` | `backend/pom.xml`、`backend/src/main/java/com/hd/lab/security/*` |
| 持久层 | MyBatis-Plus `3.5.7`，同时大量使用注解 SQL 和 `JdbcTemplate` | `backend/pom.xml`、`LabManagementApplication.java` 的 `@MapperScan` |
| 数据库 | MySQL Connector/J `8.3.0`，本地库名 `lab_management` | `backend/pom.xml`、`backend/src/main/resources/application.yml` |
| 参数校验 | Jakarta Validation + Controller 参数上的 `@Valid`；DTO 使用 `@NotNull`、`@NotBlank`、`@DecimalMin` 等 | `MemberCController.java`、`MemberCRequests.java` |
| 测试 | JUnit 5、Mockito、Spring Boot Test、Spring Security Test | `backend/pom.xml`、`backend/src/test/java` |

项目编译目标是 Java 17；本次扫描机器实际 `java/mvn` 运行时为 Oracle JDK 21.0.5、Maven 3.8.8。这里应区分“项目要求版本”和“本机执行版本”。

统一响应为 `backend/src/main/java/com/hd/lab/common/ApiResponse.java`，成功业务码为 `0`；`GlobalExceptionHandler.java` 将 `BusinessException` 以 HTTP 200 + 非零业务码返回，校验异常为 HTTP 400，权限异常为 HTTP 403。前端必须继续通过 `unwrapApiResponse()` 检查 `code`，不能只依赖 HTTP 状态。

## 2. 前端目录结构

```text
frontend/
├─ package.json / pnpm-lock.yaml       # 依赖声明与实际解析版本
├─ vite.config.ts                      # Vite、/api 代理、Vitest
└─ src/
   ├─ api/
   │  ├─ client.ts                     # Axios、Token、统一响应解包
   │  ├─ modules.ts                    # 多业务 API；现教学接口也在此
   │  ├─ system-rbac.ts                # RBAC 专用 API
   │  └─ audit.ts / monitor.ts
   ├─ components/                      # 通用/跨模块组件
   ├─ layouts/MainLayout.vue           # 菜单目录、侧边栏、顶部栏
   ├─ router/index.ts                  # 路由和全局守卫
   ├─ stores/auth.ts                   # Token、用户、角色、权限、菜单
   ├─ types/api.ts                     # 通用和教学类型
   ├─ styles/theme.css                 # 全局主题、通用页面样式
   ├─ utils/                           # 原生日期时间辅助函数
   └─ views/TeachingView.vue           # 当前教学管理唯一页面
```

现有通用能力的准确位置：

- 表格、表单、分页、弹窗主要直接使用 Element Plus，未封装统一 `DataTable`、`Pagination`、`FormDialog`。可参考 `BusinessListView.vue`（表格/筛选/业务弹窗）、`SystemView.vue`（表格/分页/对话框/抽屉）、`AuditCenterView.vue`（服务端分页）。
- 可复用业务组件：`SearchPanel.vue`、`StatusTag.vue`、`PermissionButton.vue`、`ApprovalDialog.vue`、`MetricCard.vue`、`TrendChart.vue`。
- 文件上传现成前端实现位于 `frontend/src/components/ExtensionElnPanel.vue`，使用 `el-upload`，目标 `/api/eln/files`，请求头通过 `uploadHeaders` 添加 Bearer Token；文件预览/下载也在该组件中。
- 二维码 Blob 下载位于 `frontend/src/api/modules.ts` 的 `equipmentApi.generateQRCode()`，使用 `responseType:'blob'` 与 `URL.createObjectURL()`。
- “报表导出” `memberCApi.exportReport()` 只请求 `/reports/export` 并返回 JSON；“审计导出” `frontend/src/api/audit.ts` 也返回 JSON 数组。当前没有 xlsx/Excel 依赖、没有浏览器保存 Excel 文件的实现。
- 菜单位置是 `MainLayout.vue` 的 `menuCatalog`/`navGroups`。前端虽然支持 `auth.menus` 优先，但当前后端 `LoginResponse.java` 和 `AuthController.me()` 只返回用户、角色、权限，不返回 `menus`，因此当前实际使用的是本地 `menuCatalog` 按 `auth.can()` 过滤后的侧边栏。

### 2.1 当前教学管理前端映射

| 类型 | 真实位置 | 类/符号 |
| --- | --- | --- |
| 页面 | `frontend/src/views/TeachingView.vue` | `load()`、`openSubmission()`、`submitExperiment()` |
| 路由 | `frontend/src/router/index.ts` | `/teaching`，`meta.permission='teaching:view'` |
| API | `frontend/src/api/modules.ts` | 实际调用 `memberCApi.experimentTasks()`、`experimentSubmissions()`、`submitExperiment()`；另有未被页面使用的 `teachingApi` |
| 类型 | `frontend/src/types/api.ts` | `ExperimentTask`、`ExperimentSubmission`、`ExperimentSubmissionPayload`、`PageResult` |
| 组件 | 无教学专属子组件 | 页面直接使用 `el-card/el-table/el-dialog/el-form/el-select/el-input` |
| 测试 | 无 `TeachingView.test.ts` | 仅 `frontend/src/api/client.test.ts` 覆盖部分教学 API 路径映射 |
| 样式 | 页面无 `<style>` | 依赖 `frontend/src/styles/theme.css` 中 `.lab-page-header` 等全局样式 |
| 菜单 | `frontend/src/layouts/MainLayout.vue` | `menuCatalog` 的 `/teaching` 与 `navGroups` 的“教学科研” |

## 3. 后端目录结构与组织规范

```text
backend/src/main/java/com/hd/lab/
├─ common/                # ApiResponse、BusinessException、全局异常
├─ config/                # Web/应用配置
├─ security/              # JWT 过滤器、LoginUser、权限装载、安全链
├─ auth/                  # controller/dto/service
├─ business/              # controller/dto/mapper/service（设备、场地）
├─ memberc/               # MemberCController/Requests/Service（IoT、安全、教学、耗材、效能）
├─ system/                # controller/dto/entity/mapper/service/vo（RBAC）
├─ audit/                 # annotation/aspect/controller/dto/enums/service/support
├─ eln/                   # controller/dto/mapper/service（文件与电子记录本）
├─ extensions/            # 全景等扩展能力
├─ research/ / inspection/# 领域化分层模块
└─ monitor/               # collector/controller/dto/model/scheduler/service
```

项目尚未形成完全统一的分层方式：

- `system` 最完整地采用 Entity/DTO/VO/Mapper/Service/Controller；Entity 使用 MyBatis-Plus `@TableName`，例如 `SysUser`、`SysRole`、`SysPermission`。
- `business`、`eln`、`research` 使用领域 Mapper 接口，SQL 写在 `@Select/@Insert/@Update/@Delete` 注解中；仓库中没有 Mapper XML 文件。
- `memberc` 没有 Mapper/Entity/VO，`MemberCService` 直接用 `JdbcTemplate` 和 `Map<String,Object>` 承载 SQL 结果。当前教学管理属于这一模式。
- 分页也有两套：`business.dto.PageResult<T>` + Mapper 的 `LIMIT/OFFSET`；`MemberCService.page()` 返回 Map，并把 `snake_case` 键手工转驼峰。没有使用 MyBatis-Plus `Page/IPage`。

认证链路：`SecurityConfig.securityFilterChain()` 将 `/api/**` 设为需认证，`JwtAuthenticationFilter.doFilterInternal()` 解析 Bearer Token，`LoginUserService.loadUserByUsername()` 从 `sys_user/sys_user_role/sys_role/sys_role_permission/sys_permission` 装载角色与权限，Controller 通过 `@AuthenticationPrincipal LoginUser` 获取当前用户。方法权限使用 `@PreAuthorize("hasAuthority('...')")`；但 `MemberCController` 的教学四个端点没有 `@PreAuthorize`，所以任何已登录用户都能访问。

操作日志由 `backend/src/main/java/com/hd/lab/audit/annotation/OperationAudit.java` 与 `audit/aspect/OperationAuditAspect.java` 提供，标注过的 Controller 方法会写 `operation_log`。教学 Controller 的查询与提交均未标注。业务表普遍有 `created_at/updated_at/created_by/updated_by/deleted`；逻辑删除约定是 `deleted=0`，但关联表与 `file_resource/message_notice/operation_log` 字段较少。

文件能力位于 `ElnController.uploadFile()/downloadFile()` 与 `ElnService.uploadFile()`，实际存储到运行目录 `uploads/eln`，元数据写的是 `eln_attachment`，不是基础表 `file_resource`。`SecurityConfig` 还将 `/api/eln/files/**` 整体公开。定时任务由 `monitor/scheduler/MonitorSnapshotScheduler` 的 `@Scheduled(fixedDelay=60000)` 和 `MonitorRetentionScheduler` 的 `@Scheduled(cron="0 30 2 * * *")` 实现。

## 4. 数据库相关表

初始化源为 `database/schema/init.sql`，演示数据为 `database/seed/demo-data.sql`；增量脚本在 `database/migration/`。DDL 只声明索引和逻辑关联，没有实际 `FOREIGN KEY` 约束。

| 领域/表 | 主键、重要字段、状态/审计/软删 | 逻辑关联 | 相关代码 |
| --- | --- | --- | --- |
| 用户 `sys_user` | `id`；`username,real_name,dept,user_type,status`；完整审计字段；`deleted` | 教师/学生均是本表行，按 `user_type` 和角色区分 | `system/entity/SysUser.java`、`SysUserMapper.java`、`LoginUserService.java` |
| 角色 `sys_role` | `id`；`role_code,role_name,status`；完整审计；`deleted`；迁移增加 `sort_order,is_system` | 通过 `sys_user_role` 关联用户 | `SysRole.java`、`SysRoleMapper.java`、`SystemRoleManagementMapper.java` |
| 用户角色 `sys_user_role` | `id`；`user_id,role_id,created_at`；无状态/软删；迁移增加 `created_by,created_time` | `user_id -> sys_user.id`，`role_id -> sys_role.id` | `SysRoleMapper.selectRoleCodesByUserId()`、`SystemUserManagementMapper` |
| 权限 `sys_permission` / `sys_role_permission` | 权限含 `permission_code,resource,action,permission_type,parent_id,status,deleted`；关联表无软删 | 角色经关联表获得权限 | `SysPermissionMapper.selectPermissionCodesByUserId()`、`SystemPermissionService.tree()` |
| 教师/学生 | **没有独立表** | `sys_user.user_type='teacher'/'student'`，角色通常为 `ROLE_TEACHER/ROLE_STUDENT` | `SysUser.userType`、`LoginUser.getUserType()` |
| 课程 `course` | `id`；`course_code,name,teacher_id,semester,status`；完整审计；`deleted` | `teacher_id -> sys_user.id` | `MemberCService.listCourses()` 内联 SQL |
| 班级 | **没有表** | 演示用户仅把班级文本写在 `sys_user.dept`，不能作为正式班级模型 | `database/seed/demo-data.sql` 的学生 `dept='软件工程2401'` |
| 课程-班级 | **没有表** | 当前无法表达选课、授课班、学生范围 | 无 |
| 实验任务 `experiment_task` | `id`；`task_no,course_id,title,room_id,content,deadline,status`；完整审计；`deleted` | `course_id -> course.id`，`room_id -> lab_room.id` | `MemberCService.listExperimentTasks()` |
| 实验提交 `experiment_submission` | `id`；`task_id,student_id,content,file_id,score,status,submitted_at,review_comment`；完整审计；`deleted` | `task_id -> experiment_task.id`，`student_id -> sys_user.id`，`file_id -> file_resource.id`（设计逻辑）；唯一键 `(task_id,student_id)` | `listExperimentSubmissions()`、`createExperimentSubmission()` |
| 实验室 `lab_room` | `id`；`room_code,name,location,capacity,risk_level,manager_id,open_status`；完整审计；`deleted` | 任务 `room_id`、设备 `room_id`、全景 `room_id` | `BusinessMapper`、`MemberCService.listExperimentTasks()` |
| 设备 `lab_equipment` | `id`；`room_id,asset_no,name,equipment_type,status,manager_id,qrcode_url,image_file_id`；完整审计；`deleted`；迁移增加 `qr_token,qr_image` | 房间、管理员、图片文件；全景热点可关联设备 | `BusinessMapper`、`BusinessService` |
| 设备借用 `equipment_borrow` | `id`；`borrow_no,equipment_id,applicant_id,start_time,end_time,status,approve_* ,return_*`；完整审计；`deleted` | 设备、申请人/审批人 | `BusinessMapper`、`BusinessService.createBorrow()/approveBorrow()` |
| 设备二维码 | **不是独立表** | `lab_equipment.qrcode_url` + 迁移字段 `qr_token/qr_image` | `BusinessController.equipmentQrcode()/scanEquipment()`、`database/migration/add-equipment-qrcode.sql` |
| 全景 `panorama_scene` / `panorama_hotspot` | 场景 `id,room_id,resource_url,visibility,status,deleted`；热点 `id,scene_id,name,x,y,target_type,target_id,object_name,deleted`，迁移又补 `z,description,model_type,position_json` | `scene_id -> panorama_scene.id`；设备卡片由 `target_type='equipment'`、`target_id -> lab_equipment.id` | `MemberBExtensionMapper.selectPanoramaHotspots()`、`PanoramaExplorer.vue` |
| 消息 `message_notice` | `id`；`receiver_id,title,content,notice_type,read_flag,created_at`；无更新审计/软删 | `receiver_id -> sys_user.id` | 仅 schema/seed；当前无 Controller/Service/前端通知 API，顶部铃铛是静态按钮 |
| 基础文件 `file_resource` | `id`；`file_name,file_type,file_size,file_path,uploader_id,created_at`；无状态/软删 | 可被 `experiment_submission.file_id`、设备图片等逻辑引用 | 当前没有针对该表的通用 Mapper/Service/Controller |
| ELN 附件 `eln_attachment` | 独立附件表，由迁移创建 | `entry_id -> eln_entry.id` | `ElnMapper.insertAttachment()`、`ElnService.uploadFile()`；与 `file_resource` 不统一 |
| 操作日志 `operation_log` | `id,module,biz_id,action,operator_id,detail,created_at`；迁移扩展审计号、请求、响应、变更、IP、trace、结果、耗时等字段；不软删 | 操作人及任意业务 ID | `OperationAuditAspect`、`OperationAuditServiceImpl`、`OperationAuditController` |

结论：课程、任务、提交、房间、设备、借用、二维码、全景、日志已有数据基础；班级、课程-班级/学生范围、签到、教学资源归属、成绩修改历史均不存在。消息与基础文件只有表，没有可直接用于教学的完整业务 API。

## 5. 当前教学管理调用链

### 5.1 页面展示和调用

`TeachingView.vue` 的 `onMounted(load)` 并发调用：

```text
实验任务卡片
TeachingView.load()
  -> memberCApi.experimentTasks()
  -> GET /api/experiment-tasks
  -> MemberCController.experimentTasks(page=1,size=20)
  -> MemberCService.listExperimentTasks()
  -> experiment_task
     LEFT JOIN course ON course.id=experiment_task.course_id
     LEFT JOIN lab_room ON lab_room.id=experiment_task.room_id

提交记录卡片
TeachingView.load()
  -> memberCApi.experimentSubmissions()
  -> GET /api/experiment-submissions
  -> MemberCController.experimentSubmissions(..., LoginUser)
  -> MemberCService.listExperimentSubmissions()
  -> experiment_submission
     INNER JOIN experiment_task ON task.id=submission.task_id
     LEFT JOIN sys_user ON user.id=submission.student_id
```

任务表展示 `taskNo/title/courseName/roomName/deadline/status`。提交表展示 `taskTitle/studentName/content/status/submittedAt`，虽类型中存在 `score/reviewComment`，页面没有展示。课程接口 `GET /api/courses` 与 `MemberCService.listCourses()` 已存在，但当前页面不调用，因此没有课程列表或筛选。

学生提交链路为 `submitExperiment()` → `POST /api/experiment-submissions` → `MemberCController.createExperimentSubmission()` → `MemberCService.createExperimentSubmission()`。服务用 `(task_id,student_id,deleted=0)` 查重：存在则覆盖 `content/file_id/status/submitted_at`，不存在则插入；这正是当前任务与提交的关联方式。它没有先验证任务存在、任务已发布、未过截止时间、学生属于课程，也没有限制只能替自己提交。

### 5.2 当前角色与权限

- 数据种子只把 `teaching:view` 授予 `ROLE_ADMIN`、`ROLE_TEACHER`、`ROLE_STUDENT`，位置：`database/seed/demo-data.sql`。
- 前端路由和菜单按 `teaching:view` 控制；学生提交按钮按 `auth.user.userType === 'student'` 控制。
- 后端四个教学端点仅受 `SecurityConfig` 的“已认证”约束，没有 `@PreAuthorize('teaching:...')`。因此只要知道 URL，经理、安全员、领导等已登录用户也能直接读取课程/任务/提交并调用提交接口。
- `listExperimentSubmissions()` 只对 `isStudent(loginUser)` 增加 `s.student_id=当前用户`；教师、管理员以及其他用户类型可看到全部提交。`listExperimentTasks()` 和 `listCourses()` 不按教师、学生或班级过滤。

## 6. 用户和权限模型

用户模型是 `sys_user` + `sys_user_role` + `sys_role` + `sys_role_permission` + `sys_permission`。登录后 `LoginUser` 同时把 `ROLE_*` 与权限编码转换为 Spring `GrantedAuthority`。前端 `CurrentUser.userType` 是资料类型，`roles`/`permissions` 才是授权数据；后续教学改造不应仅依赖 `user_type` 做安全判断。

建议沿用现有 RBAC 管理链路（`SystemUserController/SystemRoleController/SystemPermissionController`、`SystemUserService/SystemRoleService/SystemPermissionService`），新增教学细粒度权限，例如查看课程、维护课程、发布任务、提交实验、批阅评分、导出成绩。前端用 `PermissionButton`/`auth.can()` 控按钮，后端必须在 Controller 用 `@PreAuthorize` 做最终裁决；教师数据范围还需在 Service 通过 `course.teacher_id=LoginUser.userId` 限制，不能只靠权限码。

## 7. 可复用模块

| 能力 | 复用判断 | 应复用的真实实现 | 限制/扩展点 |
| --- | --- | --- | --- |
| 课程 | 部分可复用 | `course`、`MemberCService.listCourses()`、`GET /api/courses` | 只有列表；需教学领域化 CRUD、教师范围、班级关系 |
| 教师/学生 | 用户与 RBAC 可复用 | `sys_user`、`LoginUserService`、系统 RBAC API | 不新建重复账号表；可新增教学档案/班级关系，但身份仍引用 `sys_user.id` |
| 实验室 | 可直接复用 | `lab_room`、`BusinessController.listRooms()/availableRooms()`、`BusinessMapper` | 任务发布时调用现有房间查询，不另建实验室表 |
| 设备状态/数量 | 可直接复用 | `lab_equipment`、`BusinessMapper.selectEquipmentPage()`、`MemberCService.efficiencyEquipment()`、`BusinessHealthCollector` | 教学任务如需设备需求，应引用设备/设备类型，不复制库存状态 |
| 设备借用 | 可直接复用 | `equipment_borrow`、`BusinessService.createBorrow()/approveBorrow()` | 教学场景只需增加任务/课程业务来源关联时再做增量字段或关联表 |
| 设备二维码 | 可直接复用 | `BusinessController.equipmentQrcode()/scanEquipment()`、`lab_equipment.qr_token` | 不另建二维码表 |
| 3D 热点卡片 | 可直接复用 | `PanoramaExplorer.vue`、`MemberBExtensionController.panoramaScene()`、`MemberBExtensionMapper.selectPanoramaHotspots()` | 通过 `target_type/target_id` 复用设备卡片；教学只增加入口/关联，不复制热点模型 |
| 文件上传 | 技术实现可复用，模型需统一 | `ElnController.uploadFile()/downloadFile()`、`ElnService.uploadFile()`、`ExtensionElnPanel.vue` | 当前写 `eln_attachment` 且下载公开；教学附件应先抽取通用文件服务并落 `file_resource`，不要直接耦合 ELN |
| 消息通知 | 表可复用，服务不可直接复用 | `message_notice` | 需要补通用通知 Service/API；不要新建第二套通知表 |
| Excel 导出 | 不可直接复用为 Excel | `/reports/export` 和 `/audit/operations/export` 只返回 JSON/文本语义 | 可复用导出权限与审计模式；真正 xlsx 需新增库和二进制响应 |
| 权限校验 | 可直接复用 | `@PreAuthorize`、`LoginUser`、`PermissionButton`、路由守卫、RBAC 管理模块 | 教学端点当前尚未接入细粒度权限 |
| 操作日志 | 可直接复用 | `@OperationAudit` + `OperationAuditAspect` + `operation_log` | 给课程/任务/评分/导出等写操作加注解和必要变更摘要 |
| 分页/筛选 | 后端模式可借鉴，前端组件部分复用 | `PageResult`、`AuditCenterView.vue`、`SearchPanel.vue` | 教学页当前没分页控件且 API 没传页码；建议统一 typed `PageResult` |
| 图表 | 可直接复用 | `TrendChart.vue`、`MetricCard.vue`、ECharts | 教学统计只新增数据 API 和配置，不新造图表基础组件 |

## 8. 当前问题

1. 教学代码混在 `memberc` 聚合类中：没有 Teaching Controller/Service/Mapper/Entity/DTO/VO，也没有教学后端测试。
2. `TeachingView.vue` 实际调用 `memberCApi`，而 `modules.ts` 又存在未使用的 `teachingApi`，形成重复入口和类型降级（`Record<string,unknown>`）。
3. 页面没有真正分页：后端默认只返回前 20 条，`tasks.page/submissions.page` 无分页控件或查询参数。
4. 任务状态和提交状态直接显示英文 `published/reviewed/submitted`；页面没有使用 `StatusTag` 或数据字典映射。
5. `studentName || '演示学生'` 是硬编码兜底；表单默认 `taskId:1`、默认提交内容也是演示静态数据。
6. 没有课程/任务 CRUD，没有发布、撤回、关闭等状态流转；没有提交详情、撤回/重交规则；没有教师评分/评语接口及成绩修改历史。
7. 数据范围不完整：课程不关联班级/学生，学生能看到所有任务；教师能看到所有教师的提交；其他已登录角色也能绕过前端访问教学 API。
8. 提交接口允许请求体传 `studentId`，已登录学生可尝试代他人提交；也没有校验 task、状态、截止时间、课程成员资格。
9. `experiment_submission.file_id` 有字段但教学页面没有上传；现有 ELN 上传写另一张附件表，基础 `file_resource` 没有服务。
10. 表的“外键”仅为逻辑关联，无数据库 FK；删除/软删与引用完整性必须在 Service 保证。
11. 现有“导出”不生成 Excel；若后续验收要求 Excel，不能把当前 JSON 响应描述为 Excel 能力。
12. 需求文档要求签到和成绩修改留痕（`docs/01_inception/01_软件需求规格说明书.md` 的“实验教学管理”），当前无表、无接口、无页面。

应保留：`TeachingView.vue` 路由入口和整体页面壳、`ExperimentTask/ExperimentSubmission/PageResult` 类型方向、现有三张教学表及数据、`MemberCService` 当前查询 SQL 的字段口径、RBAC/JWT/审计/房间设备/全景/图表基础能力。

应扩展：课程/班级/成员关系、任务 CRUD 与发布状态、附件、提交规则、教师批阅、成绩历史、教学通知、细粒度权限、分页筛选、状态中文化、测试。

建议重构：把教学代码从 `MemberCController/MemberCService` 迁到 `teaching/controller|service|mapper|dto|vo`；拆出 `frontend/src/api/teaching.ts` 与 `frontend/src/types/teaching.ts`；再按五个页面/组件拆分 `TeachingView.vue`。迁移期间保留原 URL，避免一次性破坏前端。

## 9. 改造风险

- **越权风险（高）**：教学后端无方法级权限，且提交者 ID 可由客户端传入。
- **数据模型风险（高）**：没有班级/选课关系，无法定义“学生应看到哪些任务”和“教师可批阅哪些学生”。
- **状态一致性风险（高）**：状态只是自由字符串，没有统一枚举或合法迁移校验；重复提交直接覆盖原记录。
- **成绩审计风险（高）**：`score/review_comment` 可容纳最终值，但无法满足成绩修改留痕。
- **文件安全风险（高）**：现有 ELN 下载路径整体 `permitAll`，且教学基础文件模型与 ELN 附件模型分裂。
- **兼容风险（中）**：`memberc` 返回 `Map`，字段名依赖 `camelizeList()`；改为 DTO 时必须保持现有 JSON 字段。
- **分页风险（中）**：当前 UI 看似完整但仅看到默认 20 条，改造需同步处理页码、筛选和总数。
- **迁移风险（中）**：增量 SQL 命名混用时间戳与 `V00x__`，且部分脚本使用存储过程补列；必须确定唯一执行顺序，不能重复执行破坏性 `V002__extension_member_a_fixed.sql`。
- **双重身份风险（中）**：`user_type` 与 RBAC 角色可能不一致；权限判断必须以权限/角色为主、资料类型为辅助。
- **需求边界风险（中）**：旧 `api/frontend-api-alignment.md` 曾称教学为静态占位，但当前代码已接真实接口；后续应以当前代码与本文为基线。

## 10. 后续五个模块的真实文件映射

根据需求文档 `docs/03_design/05_系统架构设计说明书.md` 明确的“课程、实验任务、签到、提交、成绩”五项，推荐按以下五个子模块改造；“班级”作为课程模块的基础关系一并建设。

| 子模块 | 当前真实文件/表 | 建议落点（后续新增或迁移，非本阶段实现） |
| --- | --- | --- |
| 1. 课程与班级 | `course`；`MemberCController.courses()`；`MemberCService.listCourses()`；前端目前无课程页 | `backend/.../teaching/controller/CourseController.java`、`service/CourseService.java`、`mapper/CourseMapper.java`、`dto/`；`frontend/src/components/teaching/CoursePanel.vue`、`api/teaching.ts`；增量新增班级与课程班级关系 |
| 2. 实验任务 | `experiment_task`；`MemberCController.experimentTasks()`；`MemberCService.listExperimentTasks()`；`TeachingView.vue` 任务表 | `TeachingTaskController/Service/Mapper`；`frontend/src/components/teaching/ExperimentTaskPanel.vue`；保留 `/api/experiment-tasks` |
| 3. 实验签到 | 当前无表/接口/页面；可参考 `access_record`、`room_reservation`、当前用户链路 | `AttendanceController/Service/Mapper`；`frontend/src/components/teaching/AttendancePanel.vue`；新增签到记录表，必要时逻辑关联任务/学生/房间，不复制用户和房间表 |
| 4. 实验提交与附件 | `experiment_submission`；`MemberCController.createExperimentSubmission()/experimentSubmissions()`；`ElnController` 文件技术实现；`TeachingView.vue` 提交表/弹窗 | `SubmissionController/Service/Mapper`；`frontend/src/components/teaching/SubmissionPanel.vue`；抽取通用文件服务并使用 `file_resource` |
| 5. 成绩与评阅 | `experiment_submission.score/review_comment/status`；当前无写接口/页面 | `GradeController/Service/Mapper`；`frontend/src/components/teaching/GradePanel.vue`；新增成绩变更历史表并用 `@OperationAudit` |

建议保留顶层 `/teaching` 路由与 `TeachingView.vue`，让它成为五个子模块的容器；不要为每个子模块复制用户、课程、实验室、设备、附件、权限和日志基础能力。

## 11. 推荐数据库变更方式

1. 不改写 `database/schema/init.sql` 作为第一步，也不要直接连接数据库手工建表；先新增单一、可重复检查的时间戳迁移，例如 `database/migration/2026-07-xx-teaching-management.sql`。
2. 优先保留 `course`、`experiment_task`、`experiment_submission`，通过增量表/字段演进；建议新增班级表、课程-班级关系、班级-学生关系、签到表、成绩变更历史表。所有用户引用继续指向 `sys_user.id`。
3. 需要教学资源/附件时复用 `file_resource`，先补通用文件服务；不要再创建教学专属文件元数据表，也不要直接复用 ELN 的 `eln_attachment` 作为通用表。
4. 新表延续现有字段约定：`BIGINT id`、业务编号唯一键、`status`、`created_at/updated_at/created_by/updated_by/deleted`；关系列建索引。是否引入真实 FK 要全项目统一评估，不能只对教学局部引入。
5. 权限数据使用同一迁移追加到 `sys_permission/sys_role_permission`，避免依赖只用于全量初始化的 seed；权限码按 `teaching:<resource>:<action>` 组织。
6. 迁移应包含前置存在性检查、唯一约束与回滚/备份说明，并在开发库先验证；本阶段不执行任何迁移。

## 12. 推荐开发顺序

1. **先固化契约与安全边界**：为现有三接口补契约测试，定义 DTO、状态枚举、数据范围和教学权限矩阵；保持原 URL 与响应字段兼容。
2. **课程/班级/成员模型**：这是任务可见范围、签到和成绩的共同前置；复用 `sys_user`，不建重复教师/学生账号表。
3. **任务管理与状态机**：课程教师创建草稿、发布、关闭；复用 `lab_room`，按需关联设备/场地能力。
4. **学生任务列表、签到、提交与附件**：服务端强制使用当前学生 ID，校验班级成员、任务状态和截止时间；抽取通用文件服务。
5. **教师批阅、成绩与修改历史**：限制课程教师/授权管理员，记录每次评分变更并接入 `@OperationAudit` 和通知。
6. **前端拆分和体验统一**：`TeachingView` 作为容器，复用 `SearchPanel/StatusTag/PermissionButton/Element Plus`，补分页、筛选、中文状态与空态。
7. **统计与 Excel**：最后复用 `TrendChart/MetricCard`；若确需 Excel，再实现真正的 `.xlsx` 二进制导出、权限和审计。
8. **全链路验证**：后端单元/安全/数据库集成测试，前端 Vitest + `vue-tsc` + Vite build，最后按管理员、教师、学生和无权限角色做真实 API/浏览器验证。

---

### 扫描结论

当前教学管理不是纯静态占位：任务列表、提交列表和学生提交已经走真实数据库。但它仍是最小演示链路，缺少领域分层、班级/成员、CRUD、状态机、教师批阅、成绩历史、附件整合、细粒度权限与完整测试。后续改造应以保留现有 URL/三张表为兼容基础，优先补安全与数据范围，并复用现有 RBAC、实验室、设备、借用、二维码、全景、审计、分页样式和图表能力。
