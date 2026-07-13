# 教学管理 Phase 7 实验过程记录后端

## 1. 实现范围

本阶段只实现学生个人实验过程启动、本人过程查询、详情、签到、正常结束、设备使用开始/结束、教师任务过程列表和动作日志。没有开发前端、二维码、3D 全景、数据分析或 AI 能力。

## 2. 数据库变化

迁移脚本：`database/migration/2026-07-13-teaching-phase7-process.sql`。

- 复用 `experiment_process`，新增可空兼容字段 `student_id`。
- 复用 `experiment_attendance`，不新增重复签到表。
- 复用 `experiment_process_equipment`，新增可空兼容字段 `user_id`；开始时间使用 `allocated_at`，结束时间使用 `actual_return_at`。
- 新增 `experiment_process_log`，保存过程、操作人、动作类型、内容和审计字段。
- 新增权限 `teaching:process:view/start/manage`。

迁移在本地 MySQL 连续执行两次成功。执行前后 `experiment_process/experiment_attendance/experiment_process_equipment` 行数均为 `0/0/0`，没有修改已有过程数据。

详细结构见 `docs/teaching-management/phases/history/phase7-database.md`。

## 3. 新增后端文件

- `backend/src/main/java/com/hd/lab/teaching/controller/TeachingProcessController.java`
- `backend/src/main/java/com/hd/lab/teaching/service/TeachingProcessService.java`
- `backend/src/main/java/com/hd/lab/teaching/mapper/TeachingProcessMapper.java`
- DTO：`ProcessStartDTO`、`ProcessQueryDTO`、`ProcessEquipmentDTO`
- VO：`ProcessVO`、`ProcessDetailVO`、`ProcessLogVO`、`ProcessAttendanceVO`、`ProcessEquipmentVO`
- 测试：`backend/src/test/java/com/hd/lab/teaching/TeachingProcessServiceTest.java`

修改 `ProcessStatus`，增加 `not_started/running/interrupted`，同时保留 Phase 1 的旧过程状态，不改写旧数据。

## 4. API

| 方法 | URL | 权限 | 返回 |
|---|---|---|---|
| POST | `/api/teaching/process/start` | `teaching:process:start` | `ApiResponse<ProcessDetailVO>` |
| GET | `/api/teaching/process/my` | `teaching:process:view` | `ApiResponse<PageResult<ProcessVO>>` |
| GET | `/api/teaching/process/{id}` | `teaching:process:view` | `ApiResponse<ProcessDetailVO>` |
| POST | `/api/teaching/process/{id}/attendance` | `teaching:process:start` | `ApiResponse<ProcessDetailVO>` |
| POST | `/api/teaching/process/{id}/finish` | start 或 manage | `ApiResponse<ProcessDetailVO>` |
| POST | `/api/teaching/process/{id}/equipment/start` | start 或 manage | `ApiResponse<ProcessDetailVO>` |
| POST | `/api/teaching/process/{id}/equipment/end` | start 或 manage | `ApiResponse<ProcessDetailVO>` |
| GET | `/api/teaching/process/tasks/{taskId}` | `teaching:process:view` | `ApiResponse<PageResult<ProcessVO>>` |

启动、签到、结束和设备动作均接入现有 `@OperationAudit`，并另外写入业务级 `experiment_process_log`。

## 5. 状态流转

```text
not_started（无数据库记录） -> running -> completed
                                   |
                                   +-> interrupted
```

- 调用开始接口时直接创建 `running` 记录；`not_started` 是尚无记录的虚拟状态。
- 只有 `running -> completed` 可以通过当前结束接口执行。
- `interrupted` 已纳入状态模型，但本阶段接口清单没有异常中断命令，因此不新增未约定端点；后续若实现必须要求异常原因并写日志。
- 已完成过程不能再次结束、签到或开始/结束设备使用。

## 6. 业务规则

### 开始实验

- 任务必须存在，且状态为 `published/in_progress`。
- 当前用户必须是学生，并属于任务课程的有效教学班级；客户端不能指定 `studentId/classId`。
- 如果传入预约，预约必须属于任务，状态为 `approved/in_use`，且当前时间处于预约窗口。
- 如果任务存在有效预约但请求未指定预约，则拒绝启动。
- Service 先锁定学生用户行，再检查 `student_id + task_id + running`，避免同一学生并发创建多个进行中过程。
- 有预约时启动会将预约从 `approved` 推进为 `in_use`。

### 签到与结束

- 签到只允许当前过程学生，且过程必须 `running`；重复签到被拒绝。
- 正常结束只允许 `running`；存在未结束设备使用记录时禁止结束。

### 设备使用

- 设备必须存在且状态为 `available`。
- 使用人来自当前 JWT，记录在 `user_id`。
- 同一过程同一设备只允许一条使用记录。
- 开始记录 `allocated_at`，结束记录 `actual_return_at`，不直接修改 `lab_equipment.status`。

## 7. 权限和数据范围

- 学生：只能启动、签到、查看和操作自己的实验过程。
- 教师：只能查看或管理 `course.teacher_id` 属于自己的任务过程。
- 实验室管理员：只能查看或管理 `lab_room.manager_id` 属于自己的实验室过程。
- 管理员：全部。

Controller 使用 `@PreAuthorize`；Service 继续通过 `student_id`、课程教师和实验室负责人校验数据范围。

## 8. 日志

以下动作写 `experiment_process_log`：

- `start`
- `attendance`
- `equipment_start`
- `equipment_end`
- `finish`

日志只新增不覆盖，详情接口按创建顺序返回 `ProcessLogVO`。

## 9. 测试结果

采用 RED-GREEN 流程，`TeachingProcessServiceTest` 共 10 项：

1. 学生开始实验。
2. 重复开始被拒绝。
3. 无权限学生被拒绝。
4. 签到成功。
5. 正常结束实验。
6. 设备开始、结束及使用人留痕。
7. 教师查看本人任务的学生过程。
8. 已完成过程非法再次结束。
9. 启动、签到、结束日志完整。
10. 存在 `running` 学生过程时禁止关闭实验任务。

执行结果：

- `mvn.cmd -Dtest=TeachingProcessServiceTest test`：10/10 通过。
- `mvn.cmd test`：106/106 通过，0 failure，0 error。
- Phase 1–6、Spring Boot 上下文和 Mapper 扫描回归全部通过。

## 10. 风险

1. Phase 1 的 `experiment_process` 原本表达班级级实施，本阶段通过可空 `student_id` 扩展为个人过程。查询和统计必须区分旧班级过程与新个人过程。
2. 一个课程可能关联多个班级；学生同时属于多个有效班级时，本阶段按最小班级 ID 选择，需要后续明确主班级规则。
3. 预约在首个学生启动时变为 `in_use`，但个人过程结束不能可靠判断整个班级是否全部结束，因此本阶段不自动把预约推进为 `completed`。
4. `interrupted` 尚无公开命令；未来实现时必须保存异常原因并处理未结束设备记录。
5. 设备使用只记录过程事实，不替代设备借用、维修和台账状态模块。
