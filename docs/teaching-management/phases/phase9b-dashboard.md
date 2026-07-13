# Phase 9B 教学 Dashboard 与数据分析实施说明

> 完成日期：2026-07-13

## 1. 页面

- `frontend/src/views/teaching/TeachingDashboardView.vue`，路由 `/teaching/dashboard`：角色数据范围内的任务、待批阅、提交率、平均成绩、过程完成率和资源使用总览。
- `frontend/src/views/teaching/TeachingAnalyticsView.vue`，路由 `/teaching/analytics`：任务、提交、成绩、实验过程、实验室资源和设备使用六个 Tabs。
- `frontend/src/components/teaching/TeachingAnalyticsChart.vue`：复用项目已有 ECharts 5，统一折线图、柱状图、饼图与空状态。

两条路由均要求 `teaching:statistics:view`。前端只控制页面可达性；后端 `TeachingStatisticsController` 的 `@PreAuthorize` 是最终鉴权边界。

## 2. 后端统计接口

控制器：`backend/src/main/java/com/hd/lab/teaching/controller/TeachingStatisticsController.java`  
服务：`backend/src/main/java/com/hd/lab/teaching/service/TeachingStatisticsService.java`  
Mapper：`backend/src/main/java/com/hd/lab/teaching/mapper/TeachingStatisticsMapper.java`

| 接口 | 结果 |
| --- | --- |
| `GET /api/teaching/statistics/overview` | Dashboard 聚合指标和主要状态序列 |
| `GET /api/teaching/statistics/tasks` | 任务数量、完成数量、完成率、提交率和状态序列 |
| `GET /api/teaching/statistics/submissions` | 提交人数、迟交数、当前退回数和状态序列 |
| `GET /api/teaching/statistics/scores` | 已评分数、平均/最高/最低分、优秀率、及格率、分数段 |
| `GET /api/teaching/statistics/processes` | 开始/完成数量、完成率、过程状态和设备使用次数 |
| `GET /api/teaching/statistics/resources` | 实验室过程使用次数、设备使用次数和资源排行 |

返回结构为 `ApiResponse<TeachingStatisticsVO>`。`TeachingStatisticsVO` 包含 `scope`、`metrics`、`series` 和 `appliedFilters`。

## 3. 数据范围

`TeachingStatisticsService.scope(LoginUser)` 固定四类范围，Mapper 在 SQL 聚合前应用：

- 管理员：`scope=all`，查询全部授权数据。
- 教师：`course.teacher_id = 当前用户ID`。
- 学生：通过 `course_class`、`student_class` 限定可见任务，并将提交和实验过程限定为本人。
- 实验室管理员：通过 `lab_room.manager_id = 当前用户ID` 限定负责实验室；成绩序列为空，不暴露学生成绩。

前端不会先查询全量数据再过滤。

## 4. 后端筛选

`TeachingStatisticsQueryDTO` 支持 `courseId`、`classId`、`taskId`、`teacherId`、`roomId`、`equipmentId`、`startTime`、`endTime`。`TeachingStatisticsController.Params` 使用显式 `@RequestParam(name=...)`，所有有效筛选均传入 `TeachingStatisticsMapper` 的动态 SQL。

## 5. 统计口径

- 任务完成：状态为 `closed` 或 `archived`。
- 提交统计：按当前有效 `experiment_submission` 聚合；`returned` 是当前处于退回状态的提交数，不等价于历史累计退回动作次数。
- 成绩：仅统计已有提交成绩；优秀为 90 分及以上，及格为 60 分及以上；最高、最低和平均分来自后端 SQL。
- 实验过程：以学生级 `experiment_process` 为粒度；开始人数排除 `not_started/planned`，完成数取 `completed`。
- 资源：实验室按学生过程的 `room_id` 使用次数，设备按 `experiment_process_equipment` 记录次数。
- 当前表中可用于跨状态精确累计的历史字段有限，平均实验时长、签到率和资源使用时长已保留指标键但当前返回保守值；不得在前端推测或伪造。

## 6. 测试

- `TeachingStatisticsControllerTest`：六个端点、统计权限拒绝。
- `TeachingStatisticsServiceTest`：教师筛选下推、学生/实验室管理员范围、空数据稳定返回。
- `frontend/src/api/teaching.test.ts`：统计接口和筛选参数。
- `TeachingAnalyticsChart.test.ts`：折线、柱状、饼图与空状态。
- `TeachingPhase9BViews.test.ts`：Dashboard 加载和五类分析请求。
- `frontend/src/router/router.test.ts`：Dashboard 与 Analytics 路由注册。

最终门禁结果：后端 35 个测试套件、148 个测试通过，0 失败、0 错误、0 跳过；前端 35 个测试文件、134 个测试通过；`npm.cmd run build` 通过并包含 `vue-tsc --noEmit`。

## 7. 风险与后续准备

1. `teaching:statistics:view` 必须由既有 RBAC 管理界面授予需要访问统计的角色；本阶段未绕过权限或直接修改权限数据。
2. 当前“历史退回次数”没有独立动作统计 API，页面展示当前退回数量；如需累计次数应基于 `submission_history` 增加明确口径。
3. 精确实验时长、签到率和资源使用时长需要在后续统计完善阶段增加专门聚合 SQL；当前不在前端估算。
4. ECharts 随主应用存在既有大 chunk 告警，本阶段没有引入新的图表依赖。
