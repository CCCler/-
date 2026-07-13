# 教学管理 REST API 设计

> 依据：`docs/teaching-management/design/architecture.md`、`docs/teaching-management/design/database-er.md`、`docs/teaching-management/design/state-machine.md`、`docs/teaching-management/design/module-boundary.md`。本文保存正式 REST 契约；Phase 2–9B 已实现的真实接口、权限和兼容差异以对应阶段文档及 `backend/src/main/java/com/hd/lab/teaching/controller/` 为准。

## 1. 设计原则

### 1.1 路径与兼容策略

- 教学模块新增资源统一使用 `/api/teaching/**`。
- 当前已经存在的 `GET /api/courses`、`GET /api/experiment-tasks`、`GET/POST /api/experiment-submissions` 在迁移期保留为兼容入口，内部委托新教学 Service；新前端只调用 `/api/teaching/**`。
- 设备、场地预约、全景、用户权限和通用文件接口保持各自模块路径，不包装成重复的教学 API。
- 资源查询用 `GET`，创建用 `POST`，整体替换用 `PUT`，局部状态命令用语义化子资源 `POST /{id}:action`。命令式路径用于明确状态迁移，避免客户端直接提交任意 `status`。

### 1.2 统一响应

所有 JSON 接口使用现有 `backend/src/main/java/com/hd/lab/common/ApiResponse.java`：

```json
{
  "code": 0,
  "message": "success",
  "data": {}
}
```

- 单对象：`ApiResponse<SomeVO>`。
- 无返回体命令：`ApiResponse<Void>`。
- 分页：`ApiResponse<PageResult<SomeVO>>`，复用 `backend/src/main/java/com/hd/lab/business/dto/PageResult.java` 的 `records,total,page,size`。
- 分页参数统一为 `page`（从 1 开始）、`size`（默认 20，最大 100）；非法页码返回 `40000`。
- 文件上传成功返回 JSON；文件下载是唯一允许直接返回二进制流的接口，错误响应仍返回 `ApiResponse<Void>` JSON。

### 1.3 JWT、当前用户与权限

- 请求头：`Authorization: Bearer <JWT>`。
- `JwtAuthenticationFilter` 解析 Token，Controller 通过 `@AuthenticationPrincipal LoginUser loginUser` 获取当前用户。
- 未登录或 Token 无效：HTTP 401，`code=40100`。
- Controller 必须使用 `@PreAuthorize("hasAuthority('权限码')")`。
- Service 必须继续校验数据范围：教师只能操作本人主讲/协作课程；学生只能访问有效班级所修课程并操作本人签到、提交和成绩；管理员也必须有显式权限，不能只因 `user_type='admin'` 绕过。

本文接口表“权限”列中的单个权限码是注解简写：例如 `teaching:task:view` 完整含义为 `@PreAuthorize("hasAuthority('teaching:task:view')")`。多个权限使用 `hasAnyAuthority(...)`；仅要求登录的动态文件下载使用 `@PreAuthorize("isAuthenticated()")`，随后由 Service 按文件关联业务再次授权。跨模块接口也必须在其所属 Controller 使用对应注解，例如房间查询 `room:view`、预约审批 `room:approve`、设备查询 `equipment:view`、全景查看 `panorama:view`，不能因为由教学 Service 调用就跳过权限。

### 1.4 业务异常约定

沿用现有 `ErrorCode`，并建议在教学模块扩展稳定业务码：

| code | 含义 | HTTP |
| --- | --- | --- |
| `40000` | 参数错误、非法状态流转、关联资源不合法 | 200（沿用当前 `BusinessException` 行为） |
| `40100` | 未认证或 Token 无效 | 401 |
| `40300` | 权限不足或数据范围越权 | 403 |
| `40401` | 教学资源不存在或已软删除 | 200 |
| `40901` | 唯一键、成员、排期或幂等冲突 | 200 |
| `40902` | 当前状态不允许操作 | 200 |
| `42201` | 外部模块资源不可用或审批未完成 | 200 |
| `50000` | 未处理的服务端异常 | 500 |

前端必须继续调用 `unwrapApiResponse()` 检查 `code`，不能只看 HTTP 状态。

### 1.5 状态与审计

- 任务状态：`draft/published/in_progress/closed/archived/cancelled`。
- 提交状态：`draft/submitted/returned/resubmitted/reviewed/late_submitted/withdrawn`。
- 预约状态由场地模块拥有：`pending/approved/rejected/cancelled/in_use/completed/terminated`。
- 实验过程状态：`planned/ready/in_progress/suspended/completed/cancelled/terminated`。
- 客户端不得通过通用更新 DTO 任意修改状态；必须调用专用状态命令接口。
- 课程、任务、过程、提交、批阅、成绩修改、导出等关键操作接入 `@OperationAudit`。

## 2. 通用 DTO 与 VO

### 2.1 分页与引用 VO

| 类型 | 字段 |
| --- | --- |
| `PageQuery` | `page:int=1,size:int=20,keyword?:string` |
| `UserBriefVO` | `id,username,realName,userType,dept,status`；数据来自用户权限模块 |
| `ClassBriefVO` | `id,classCode,className,grade,major,status` |
| `CourseBriefVO` | `id,courseCode,name,semester,status` |
| `RoomBriefVO` | `id,roomCode,name,location,capacity,openStatus`；数据来自实验室模块 |
| `EquipmentBriefVO` | `id,assetNo,name,equipmentType,model,status,roomId,roomName`；数据来自设备模块 |
| `FileResourceVO` | `id,fileName,fileType,fileSize,downloadUrl,uploaderId,createdAt`；物理路径不返回客户端 |
| `StateActionVO` | `id,previousStatus,currentStatus,changedAt,changedBy` |

### 2.2 通用写入规则

- 所有 ID 为 `Long`；业务编号由服务端生成，创建 DTO 不接受客户端指定主键。
- 创建/更新 DTO 不接受 `createdBy/updatedBy/deleted`，由当前用户和持久层维护。
- 学生提交、签到 DTO 不接受 `studentId`；服务端使用 `LoginUser.userId`。教师代补录使用独立管理接口并记录原因。
- DTO 中的关联 ID 必须校验资源存在、启用状态和调用者数据范围。

## 3. 课程管理 API（教学模块）

### 3.1 DTO/VO

- `CourseCreateDTO`：`courseCode,name,semester,teacherId,status?`；创建状态只能省略或为 `draft`。
- `CourseUpdateDTO`：`name,semester,teacherId`；不含 `status`。
- `CourseQueryDTO`：`page,size,keyword,semester?,status?,teacherId?`。
- `CourseVO`：`id,courseCode,name,semester,status,teacher:UserBriefVO,classCount,studentCount,createdAt,updatedAt`。

### 3.2 接口

| HTTP / URL | 权限 | 请求 DTO | 返回 VO | 状态限制 | 异常情况 |
| --- | --- | --- | --- | --- | --- |
| `GET /api/teaching/courses` | `@PreAuthorize(hasAuthority('teaching:course:view'))` | Query `CourseQueryDTO` | `ApiResponse<PageResult<CourseVO>>` | 无；按权限和教师/学生范围过滤 | 页码非法 `40000`；筛选教师无权查看 `40300` |
| `GET /api/teaching/courses/{id}` | `teaching:course:view` | Path `id` | `ApiResponse<CourseVO>` | 非删除课程 | 不存在 `40401`；不在数据范围 `40300` |
| `POST /api/teaching/courses` | `teaching:course:manage` | `CourseCreateDTO` | `ApiResponse<CourseVO>` | 只能创建 `draft` | 编号重复 `40901`；教师不存在/非有效教师 `40000`；越权指定教师 `40300` |
| `PUT /api/teaching/courses/{id}` | `teaching:course:manage` | `CourseUpdateDTO` | `ApiResponse<CourseVO>` | `draft` 可改全部；已有已发布任务时禁止更换学期/主讲教师 | 不存在 `40401`；状态不允许 `40902`；教师无范围 `40300` |
| `DELETE /api/teaching/courses/{id}` | `teaching:course:manage` | Path `id` | `ApiResponse<Void>` | 仅 `draft` 且无任务、班级关系、过程和提交 | 存在引用 `40901`；状态不允许 `40902`；越权 `40300` |
| `POST /api/teaching/courses/{id}:activate` | `teaching:course:manage` | `CourseActivateDTO{reason?}` | `ApiResponse<StateActionVO>` | `draft -> active`；至少一个授课班级 | 无班级 `40000`；非法流转 `40902`；越权 `40300` |
| `POST /api/teaching/courses/{id}:close` | `teaching:course:manage` | `CourseCloseDTO{reason}` | `ApiResponse<StateActionVO>` | `active -> closed`；无进行中任务/过程 | 有进行中业务 `40901`；非法流转 `40902` |

兼容接口 `GET /api/courses` 映射到新分页查询，保留当前字段 `id/courseCode/name/teacherName/semester/status`。

## 4. 班级管理 API（教学模块）

### 4.1 DTO/VO

- `TeachingClassCreateDTO`：`classCode,className,grade,major,status?`。
- `TeachingClassUpdateDTO`：`className,grade,major`。
- `TeachingClassQueryDTO`：`page,size,keyword,grade?,major?,status?`。
- `TeachingClassVO`：`id,classCode,className,grade,major,status,studentCount,courseCount,createdAt,updatedAt`。
- `ClassStudentAddDTO`：`studentIds:List<Long>,joinedAt?`。
- `ClassStudentRemoveDTO`：`studentIds:List<Long>,leftAt?,reason`。
- `ClassStudentVO`：`relationId,classId,student:UserBriefVO,joinedAt,leftAt,status`。

### 4.2 接口

| HTTP / URL | 权限 | 请求 DTO | 返回 VO | 状态限制 | 异常情况 |
| --- | --- | --- | --- | --- | --- |
| `GET /api/teaching/classes` | `teaching:class:view` | `TeachingClassQueryDTO` | `ApiResponse<PageResult<TeachingClassVO>>` | 无 | 页码非法 `40000`；范围越权 `40300` |
| `GET /api/teaching/classes/{id}` | `teaching:class:view` | Path `id` | `ApiResponse<TeachingClassVO>` | 非删除班级 | 不存在 `40401`；越权 `40300` |
| `POST /api/teaching/classes` | `teaching:class:manage` | `TeachingClassCreateDTO` | `ApiResponse<TeachingClassVO>` | 只能创建 `enabled` 或 `draft`（最终实现需固定一种） | 班级编码重复 `40901`；字段非法 `40000` |
| `PUT /api/teaching/classes/{id}` | `teaching:class:manage` | `TeachingClassUpdateDTO` | `ApiResponse<TeachingClassVO>` | `draft/enabled`；已有归档课程数据时只允许改名称等非标识字段 | 状态不允许 `40902`；不存在 `40401` |
| `POST /api/teaching/classes/{id}:disable` | `teaching:class:manage` | `ClassStatusDTO{reason}` | `ApiResponse<StateActionVO>` | `enabled -> disabled`；不得有进行中的课程/过程 | 有活动关系 `40901`；非法状态 `40902` |
| `GET /api/teaching/classes/{id}/students` | `teaching:class:view` | Query `page,size,keyword?,status?` | `ApiResponse<PageResult<ClassStudentVO>>` | 班级存在 | 不存在 `40401`；越权 `40300` |
| `POST /api/teaching/classes/{id}/students` | `teaching:class:manage` | `ClassStudentAddDTO` | `ApiResponse<List<ClassStudentVO>>` | 班级 `draft/enabled`；学生账号启用 | 非学生用户 `40000`；重复成员 `40901`；账号不存在 `40401` |
| `DELETE /api/teaching/classes/{id}/students` | `teaching:class:manage` | `ClassStudentRemoveDTO` | `ApiResponse<Void>` | 可终止成员关系，但不得抹除历史签到/提交 | 不在班级 `40401`；存在进行中过程 `40901`；缺少原因 `40000` |

用户候选查询不由教学模块重复实现，调用用户权限模块 `GET /api/system/rbac/users?userType=student&status=enabled`（实际实现可在现有系统用户分页上扩展筛选）。

## 5. 课程班级关系 API（教学模块）

### 5.1 DTO/VO

- `CourseClassBindDTO`：`classIds:List<Long>`。
- `CourseClassUnbindDTO`：`classIds:List<Long>,reason`。
- `CourseClassVO`：`relationId,course:CourseBriefVO,teachingClass:ClassBriefVO,status,studentCount,createdAt`。

### 5.2 接口

| HTTP / URL | 权限 | 请求 DTO | 返回 VO | 状态限制 | 异常情况 |
| --- | --- | --- | --- | --- | --- |
| `GET /api/teaching/courses/{courseId}/classes` | `teaching:course:view` | Query `page,size,status?` | `ApiResponse<PageResult<CourseClassVO>>` | 课程存在 | 课程不存在 `40401`；教师越权 `40300` |
| `POST /api/teaching/courses/{courseId}/classes` | `teaching:course:manage` | `CourseClassBindDTO` | `ApiResponse<List<CourseClassVO>>` | 课程 `draft/active`；班级有效 | 重复绑定 `40901`；班级无效 `40000`；课程越权 `40300` |
| `DELETE /api/teaching/courses/{courseId}/classes` | `teaching:course:manage` | `CourseClassUnbindDTO` | `ApiResponse<Void>` | 仅无已发布任务、过程、签到、提交依赖时解绑 | 存在教学历史 `40901`；缺少原因 `40000`；越权 `40300` |
| `GET /api/teaching/courses/{courseId}/students` | `teaching:course:view` | Query `page,size,keyword?,classId?` | `ApiResponse<PageResult<CourseStudentVO>>` | 从有效 `course_class + class_student` 计算 | 课程/班级不存在 `40401`；班级不属于课程 `40000`；越权 `40300` |

`CourseStudentVO`：`student:UserBriefVO,classInfo:ClassBriefVO,membershipStatus,joinedAt`。该接口只聚合关系，不创建第二份课程学生表。

## 6. 实验任务管理 API（教学模块）

### 6.1 DTO/VO

- `ExperimentTaskCreateDTO`：`courseId,title,content,deadline,roomId?,classIds?,equipmentRequirements?`。
- `ExperimentTaskUpdateDTO`：`title,content,deadline,roomId?,classIds?,equipmentRequirements?`；不含状态。
- `TaskEquipmentRequirementDTO`：`equipmentType?,equipmentId?,requiredQuantity,remark?`；`equipmentType/equipmentId` 至少一项。
- `ExperimentTaskQueryDTO`：`page,size,keyword,courseId?,classId?,status?,deadlineFrom?,deadlineTo?`。
- `ExperimentTaskVO`：`id,taskNo,course:CourseBriefVO,title,content,deadline,status,recommendedRoom?:RoomBriefVO,classes:List<ClassBriefVO>,equipmentRequirements:List<TaskEquipmentRequirementVO>,processCount,submissionCount,createdBy,createdAt,updatedAt`。

### 6.2 CRUD 接口

| HTTP / URL | 权限 | 请求 DTO | 返回 VO | 状态限制 | 异常情况 |
| --- | --- | --- | --- | --- | --- |
| `GET /api/teaching/tasks` | `teaching:task:view` | `ExperimentTaskQueryDTO` | `ApiResponse<PageResult<ExperimentTaskVO>>` | 学生仅看所属课程的 `published/in_progress/closed/archived`；教师按课程范围 | 筛选越权 `40300`；页码非法 `40000` |
| `GET /api/teaching/tasks/{id}` | `teaching:task:view` | Path `id` | `ApiResponse<ExperimentTaskVO>` | 学生不可看 `draft/cancelled`，除非另有管理权限 | 不存在 `40401`；数据范围越权 `40300` |
| `POST /api/teaching/tasks` | `teaching:task:manage` | `ExperimentTaskCreateDTO` | `ApiResponse<ExperimentTaskVO>` | 创建为 `draft`；课程 `active` | 课程/班级不合法 `40000`；教师越权 `40300`；设备/房间不存在 `42201` |
| `PUT /api/teaching/tasks/{id}` | `teaching:task:manage` | `ExperimentTaskUpdateDTO` | `ApiResponse<ExperimentTaskVO>` | `draft` 可编辑；`published` 仅允许非破坏性说明修订，且须审计 | 非法状态 `40902`；截止时间早于当前时间 `40000`；外部资源无效 `42201` |
| `DELETE /api/teaching/tasks/{id}` | `teaching:task:manage` | Path `id` | `ApiResponse<Void>` | 仅 `draft` 且无过程/提交 | 状态不允许 `40902`；存在引用 `40901`；越权 `40300` |

### 6.3 发布、关闭、归档接口

| HTTP / URL | 权限 | 请求 DTO | 返回 VO | 状态限制 | 异常情况 |
| --- | --- | --- | --- | --- | --- |
| `POST /api/teaching/tasks/{id}:publish` | `teaching:task:publish` | `TaskPublishDTO{notifyStudents:boolean=true}` | `ApiResponse<StateActionVO>` | `draft -> published`；课程有效、至少一个班级、截止时间有效 | 课程/班级/资源校验失败 `40000/42201`；非法流转 `40902`；越权 `40300` |
| `POST /api/teaching/tasks/{id}:withdraw` | `teaching:task:publish` | `TaskReasonDTO{reason}` | `ApiResponse<StateActionVO>` | `published -> draft`；无有效过程、签到、提交 | 已产生业务记录 `40901`；非法流转 `40902` |
| `POST /api/teaching/tasks/{id}:close` | `teaching:task:manage` | `TaskReasonDTO{reason?}` | `ApiResponse<StateActionVO>` | `published/in_progress -> closed`；所有非取消过程结束 | 仍有进行中过程 `40901`；非法流转 `40902` |
| `POST /api/teaching/tasks/{id}:reopen` | `teaching:task:manage` | `TaskReopenDTO{reason,newDeadline}` | `ApiResponse<StateActionVO>` | `closed -> in_progress`；仅为补做并创建后续过程 | 新截止时间非法 `40000`；无补做权限 `40300`；非法流转 `40902` |
| `POST /api/teaching/tasks/{id}:archive` | `teaching:task:manage` | `TaskReasonDTO{reason?}` | `ApiResponse<StateActionVO>` | `closed -> archived`；有效提交均已批阅或豁免 | 存在未批阅提交 `40901`；非法流转 `40902` |
| `POST /api/teaching/tasks/{id}:cancel` | `teaching:task:manage` | `TaskReasonDTO{reason}` | `ApiResponse<StateActionVO>` | `draft/published -> cancelled`；已发生参与记录时禁止 | 存在签到/提交 `40901`；缺少原因 `40000` |

兼容 `GET /api/experiment-tasks` 返回新列表的字段子集，不能绕过新权限和数据范围。

## 7. 实验预约 API（跨实验室预约模块）

教学模块不拥有 `room_reservation` 状态。预约写操作调用现有 `BusinessService`/`BusinessController`；教学仅保存 `experiment_process.reservation_id`。

### 7.1 DTO/VO

- `TeachingReservationCreateDTO`：`processId,roomId,startTime,endTime,participantCount,purpose`。
- 教学 Service 根据当前用户构造现有 `ReservationRequest`，不能接受客户端指定 `applicantId`。
- `TeachingReservationVO`：`reservationId,reservationNo,processId,room:RoomBriefVO,startTime,endTime,participantCount,status,approveUser?,approveTime?,rejectReason?,cancelReason?`。

### 7.2 接口

| HTTP / URL | 所属/权限 | 请求 DTO | 返回 VO | 状态限制 | 异常情况 |
| --- | --- | --- | --- | --- | --- |
| `GET /api/rooms/available` | 实验室模块；调用者需 `teaching:process:manage`，外部接口按房间查看权限控制 | Query `startTime,endTime,participantCount?` | `ApiResponse<List<RoomBriefVO>>` | 时间合法 | 时间冲突/参数非法 `40000` |
| `POST /api/teaching/processes/{processId}/reservation` | 教学编排；`teaching:process:manage` | `TeachingReservationCreateDTO`（URL 已含 processId，body 不重复亦可） | `ApiResponse<TeachingReservationVO>` | 过程 `planned`，尚无有效预约 | 过程越权 `40300`；重复预约 `40901`；房间不可用/冲突 `42201` |
| `GET /api/teaching/processes/{processId}/reservation` | 教学模块；`teaching:process:view` | Path `processId` | `ApiResponse<TeachingReservationVO>` | 过程存在 | 未创建预约 `40401`；越权 `40300` |
| `POST /api/reservations/{id}:cancel` | 实验室预约模块；房间预约取消权限 | `ReservationCancelDTO{reason}` | `ApiResponse<StateActionVO>` | `pending/approved -> cancelled` 且未开始 | 预约已使用 `40902`；非申请人/无权限 `40300` |
| `PUT /api/reservations/{id}/approve` | 实验室预约模块；现有审批权限 | 现有 `ApprovalRequest{status:'approved'|'rejected',comment?}` | `ApiResponse<TeachingReservationVO>` | 仅 `pending` | 重复审批 `40902`；冲突/房间失效 `42201`；无审批权 `40300` |

预约变更事件到达教学模块后：`approved` 可触发资源复核；`rejected/cancelled/terminated` 必须阻止未开始过程进入 `ready/in_progress`。教学模块禁止直接 UPDATE `room_reservation.status`。

## 8. 实验过程 API（教学模块编排）

### 8.1 DTO/VO

- `ExperimentProcessCreateDTO`：`taskId,classId,roomId,startTime,endTime,remark?`。
- `ExperimentProcessUpdateDTO`：`roomId,startTime,endTime,remark?`；不含状态。
- `ExperimentProcessQueryDTO`：`page,size,taskId?,courseId?,classId?,roomId?,status?,startFrom?,startTo?`。
- `ExperimentProcessVO`：`id,processNo,task:TaskBriefVO,classInfo:ClassBriefVO,room:RoomBriefVO,reservation?:TeachingReservationVO,startTime,endTime,status,attendanceSummary,equipmentSummary,remark,createdAt,updatedAt`。

### 8.2 接口

| HTTP / URL | 权限 | 请求 DTO | 返回 VO | 状态限制 | 异常情况 |
| --- | --- | --- | --- | --- | --- |
| `GET /api/teaching/processes` | `teaching:process:view` | `ExperimentProcessQueryDTO` | `ApiResponse<PageResult<ExperimentProcessVO>>` | 按课程/班级范围过滤 | 越权筛选 `40300`；参数非法 `40000` |
| `GET /api/teaching/processes/{id}` | `teaching:process:view` | Path `id` | `ApiResponse<ExperimentProcessVO>` | 过程存在 | 不存在 `40401`；越权 `40300` |
| `POST /api/teaching/processes` | `teaching:process:manage` | `ExperimentProcessCreateDTO` | `ApiResponse<ExperimentProcessVO>` | 任务 `published/in_progress/closed(补做授权)`；创建为 `planned` | 班级不属于任务课程 `40000`；时间冲突 `40901`；房间不可用 `42201` |
| `PUT /api/teaching/processes/{id}` | `teaching:process:manage` | `ExperimentProcessUpdateDTO` | `ApiResponse<ExperimentProcessVO>` | 仅 `planned`；`ready` 需先退回 planned | 状态不允许 `40902`；预约已通过需重新预约 `40901` |
| `DELETE /api/teaching/processes/{id}` | `teaching:process:manage` | Path `id` | `ApiResponse<Void>` | 仅 `planned` 且无预约/签到/设备记录 | 存在引用 `40901`；状态不允许 `40902` |
| `POST /api/teaching/processes/{id}:mark-ready` | `teaching:process:manage` | `ProcessReadyDTO{resourceCheckComment?}` | `ApiResponse<StateActionVO>` | `planned -> ready`；预约 approved、房间开放、设备需求满足 | 预约未通过/资源不足 `42201`；非法流转 `40902` |
| `POST /api/teaching/processes/{id}:start` | `teaching:process:manage` | `ProcessStartDTO{actualStartTime?}` | `ApiResponse<StateActionVO>` | `ready -> in_progress`；处于允许时间窗口 | 过早/过晚 `40000`；预约状态错误 `42201`；非法流转 `40902` |
| `POST /api/teaching/processes/{id}:suspend` | `teaching:process:manage` | `ProcessReasonDTO{reason}` | `ApiResponse<StateActionVO>` | `in_progress -> suspended` | 缺少原因 `40000`；非法流转 `40902` |
| `POST /api/teaching/processes/{id}:resume` | `teaching:process:manage` | `ProcessReasonDTO{reason}` | `ApiResponse<StateActionVO>` | `suspended -> in_progress`；异常已解除 | 资源仍不可用 `42201`；非法流转 `40902` |
| `POST /api/teaching/processes/{id}:complete` | `teaching:process:manage` | `ProcessCompleteDTO{actualEndTime?,summary?}` | `ApiResponse<StateActionVO>` | `in_progress -> completed` | 未关闭签到/设备未处理可返回 `40901`；结束时间非法 `40000` |
| `POST /api/teaching/processes/{id}:cancel` | `teaching:process:manage` | `ProcessReasonDTO{reason}` | `ApiResponse<StateActionVO>` | `planned/ready -> cancelled` | 已开始 `40902`；预约取消失败 `42201` |
| `POST /api/teaching/processes/{id}:terminate` | `teaching:process:manage` | `ProcessReasonDTO{reason}` | `ApiResponse<StateActionVO>` | `in_progress/suspended -> terminated` | 缺少原因 `40000`；非法流转 `40902` |

## 9. 签到 API（教学模块）

### 9.1 DTO/VO

- `AttendanceCheckInDTO`：`source:'manual'|'qrcode'|'device',proofToken?`；不含学生 ID。
- `AttendanceCheckOutDTO`：`source,proofToken?`。
- `AttendanceManageDTO`：`studentId,status,checkInAt?,checkOutAt?,reason`；仅教师补录/更正。
- `AttendanceQueryDTO`：`page,size,processId,status?,keyword?`。
- `AttendanceVO`：`id,processId,student:UserBriefVO,checkInAt,checkOutAt,status,source,managedReason?,createdAt,updatedAt`。

### 9.2 接口

| HTTP / URL | 权限 | 请求 DTO | 返回 VO | 状态限制 | 异常情况 |
| --- | --- | --- | --- | --- | --- |
| `POST /api/teaching/processes/{id}/attendance:check-in` | `teaching:process:attendance` | `AttendanceCheckInDTO` | `ApiResponse<AttendanceVO>` | 过程 `in_progress`；当前学生属于目标班级；在签到窗口 | 非班级学生 `40300`；重复签到 `40901`；窗口关闭/过程状态错误 `40902`；凭证无效 `40000` |
| `POST /api/teaching/processes/{id}/attendance:check-out` | `teaching:process:attendance` | `AttendanceCheckOutDTO` | `ApiResponse<AttendanceVO>` | 已签到且过程 `in_progress/completed` 的允许补签退窗口 | 未签到 `40901`；重复签退 `40901`；凭证无效 `40000` |
| `GET /api/teaching/processes/{id}/attendance/me` | `teaching:process:attendance` | Path `id` | `ApiResponse<AttendanceVO>` | 当前学生在过程班级范围 | 无记录 `40401`；越权 `40300` |
| `GET /api/teaching/processes/{id}/attendances` | `teaching:process:view` | `AttendanceQueryDTO` | `ApiResponse<PageResult<AttendanceVO>>` | 教师/管理员在过程数据范围 | 过程不存在 `40401`；越权 `40300` |
| `PUT /api/teaching/processes/{id}/attendances/{studentId}` | `teaching:process:manage` | `AttendanceManageDTO` | `ApiResponse<AttendanceVO>` | 过程 `in_progress/completed/terminated`；必须填写更正原因 | 学生不属于班级 `40000`；无原因 `40000`；归档任务禁止 `40902` |

二维码签到若使用设备/全景入口，只负责提供签到账户可验证的短期凭证；用户身份仍来自 JWT，二维码内容不得直接信任 `studentId`。

## 10. 设备使用记录 API（教学模块 + 设备模块）

### 10.1 DTO/VO

- `ProcessEquipmentAddDTO`：`equipmentId,borrowId?,quantity=1,remark?`。
- `ProcessEquipmentUpdateDTO`：`status:'allocated'|'in_use'|'returned'|'fault',remark?,actualReturnAt?`。
- `ProcessEquipmentVO`：`id,processId,equipment:EquipmentBriefVO,borrowId?,borrowNo?,quantity,status,allocatedAt,actualReturnAt,remark`。

### 10.2 接口

| HTTP / URL | 权限 | 请求 DTO | 返回 VO | 状态限制 | 异常情况 |
| --- | --- | --- | --- | --- | --- |
| `GET /api/teaching/tasks/{taskId}/equipment-requirements` | `teaching:task:view` | Path `taskId` | `ApiResponse<List<TaskEquipmentRequirementVO>>` | 任务可见 | 不存在 `40401`；越权 `40300` |
| `PUT /api/teaching/tasks/{taskId}/equipment-requirements` | `teaching:task:manage` | `List<TaskEquipmentRequirementDTO>` | `ApiResponse<List<TaskEquipmentRequirementVO>>` | 任务 `draft`；published 仅允许不降低已承诺资源的安全变更 | 设备/类型无效 `42201`；数量非法 `40000`；状态不允许 `40902` |
| `GET /api/teaching/processes/{id}/equipments` | `teaching:process:view` | Path `id` | `ApiResponse<List<ProcessEquipmentVO>>` | 过程可见 | 不存在 `40401`；越权 `40300` |
| `POST /api/teaching/processes/{id}/equipments` | `teaching:process:manage` | `ProcessEquipmentAddDTO` | `ApiResponse<ProcessEquipmentVO>` | 过程 `planned/ready/in_progress`；设备可用或有有效借用 | 设备不存在/维修中 `42201`；重复分配 `40901`；借用单不匹配 `40000` |
| `PUT /api/teaching/processes/{id}/equipments/{recordId}` | `teaching:process:manage` | `ProcessEquipmentUpdateDTO` | `ApiResponse<ProcessEquipmentVO>` | 合法使用状态迁移；过程未归档 | 非法状态 `40902`；设备归还需由设备模块确认 `42201` |
| `DELETE /api/teaching/processes/{id}/equipments/{recordId}` | `teaching:process:manage` | Path IDs | `ApiResponse<Void>` | 仅过程 `planned/ready` 且设备尚未使用 | 已使用/有借用 `40901`；状态不允许 `40902` |

设备目录、状态和借用仍调用设备模块：`GET /api/equipment`、`GET /api/equipment/{id}`、`POST /api/equipment/borrow`、`GET /api/equipment/borrow/pending`、`PUT /api/equipment/borrow/{id}/approve`。教学接口禁止直接更新 `lab_equipment.status`。

## 11. 实验提交 API（教学模块）

### 11.1 DTO/VO

- `SubmissionDraftDTO`：`taskId,processId?,content,fileIds:List<Long>`；不含 `studentId/status/score`。
- `SubmissionSubmitDTO`：`expectedVersion:int`，用于乐观并发控制。
- `SubmissionReturnDTO`：`comment`。
- `SubmissionQueryDTO`：`page,size,taskId?,processId?,classId?,studentId?,status?,keyword?`；学生请求忽略/拒绝他人 `studentId`。
- `ExperimentSubmissionVO`：`id,task:TaskBriefVO,processId?,student:UserBriefVO,content,files:List<FileResourceVO>,version,status,submittedAt,score?,reviewComment?,reviewedAt?,reviewer?,createdAt,updatedAt`。

### 11.2 接口

| HTTP / URL | 权限 | 请求 DTO | 返回 VO | 状态限制 | 异常情况 |
| --- | --- | --- | --- | --- | --- |
| `GET /api/teaching/submissions` | `teaching:submission:view` | `SubmissionQueryDTO` | `ApiResponse<PageResult<ExperimentSubmissionVO>>` | 学生仅本人；教师仅本人课程 | 查询他人越权 `40300`；参数非法 `40000` |
| `GET /api/teaching/submissions/{id}` | `teaching:submission:view` | Path `id` | `ApiResponse<ExperimentSubmissionVO>` | 数据范围内 | 不存在 `40401`；越权 `40300` |
| `GET /api/teaching/tasks/{taskId}/submission/me` | `teaching:submission:submit` | Path `taskId` | `ApiResponse<ExperimentSubmissionVO>` | 当前学生属于课程 | 无记录 `40401`；不属于课程 `40300` |
| `POST /api/teaching/submissions/drafts` | `teaching:submission:submit` | `SubmissionDraftDTO` | `ApiResponse<ExperimentSubmissionVO>` | 任务 `published/in_progress` 或补交授权；创建/更新仅 `draft/returned/withdrawn` | 任务不可提交 `40902`；非课程学生 `40300`；附件无权/不存在 `40000`；版本冲突 `40901` |
| `POST /api/teaching/submissions/{id}:submit` | `teaching:submission:submit` | `SubmissionSubmitDTO` | `ApiResponse<StateActionVO>` | `draft -> submitted/late_submitted`，`returned -> resubmitted` | 截止且无补交授权 `40902`；版本冲突 `40901`；正文与附件均空 `40000` |
| `POST /api/teaching/submissions/{id}:withdraw` | `teaching:submission:submit` | `SubmissionWithdrawDTO{reason?}` | `ApiResponse<StateActionVO>` | `submitted -> withdrawn`，且未过截止时间、未批阅 | 已批阅/过期 `40902`；非本人 `40300` |
| `POST /api/teaching/submissions/{id}:return` | `teaching:submission:review` | `SubmissionReturnDTO` | `ApiResponse<StateActionVO>` | `submitted/resubmitted/late_submitted -> returned` | 非课程教师 `40300`；非法状态 `40902`；评语为空 `40000` |
| `GET /api/teaching/submissions/{id}/versions` | `teaching:submission:view` | Path `id` | `ApiResponse<List<SubmissionVersionVO>>` | 数据范围内 | 不存在 `40401`；越权 `40300` |

兼容 `GET/POST /api/experiment-submissions`：GET 使用新数据范围；POST 在迁移期将旧 payload 转为草稿并提交，但必须忽略客户端 `studentId`，最终废弃旧 POST。

## 12. 附件上传 API（通用文件模块，被教学调用）

附件不属于教学主数据，目标应抽取基于 `file_resource` 的鉴权文件服务；不直接复用当前公开下载的 `/api/eln/files/**`。

### 12.1 DTO/VO

- 上传为 `multipart/form-data`：`file:MultipartFile,purpose:'teaching-submission'|'teaching-task',bizId?`。
- `FileResourceVO`：见通用 VO。
- `FileBindDTO`：`fileIds:List<Long>`；绑定动作通常随任务/提交 DTO 完成，不提供客户端任意绑定接口。

### 12.2 接口

| HTTP / URL | 所属/权限 | 请求 DTO | 返回 VO | 状态限制 | 异常情况 |
| --- | --- | --- | --- | --- | --- |
| `POST /api/files` | 通用文件模块；`teaching:task:manage` 或 `teaching:submission:submit`（按 purpose 判断） | multipart 上传 | `ApiResponse<FileResourceVO>` | 上传者有效；purpose 合法 | 空文件/超 50MB/类型禁止 `40000`；无权限 `40300`；存储失败 `50000` |
| `GET /api/files/{id}` | 通用文件模块；已认证 + 业务授权回调 | Path `id` | 二进制流 | 调用者可查看关联任务/提交 | 文件不存在 `40401`；越权 `40300`；物理文件丢失 `50000` |
| `DELETE /api/files/{id}` | 通用文件模块；上传者及相应教学编辑权限 | Path `id` | `ApiResponse<Void>` | 文件未绑定，或关联业务仍为可编辑草稿 | 已绑定已发布任务/已提交记录 `40901`；越权 `40300` |

下载 URL 必须使用文件 ID，不返回 `file_path`；服务端检查文件与任务/提交关系，禁止把教学下载路径设为 `permitAll`。

## 13. 教师批阅 API（教学模块）

### 13.1 DTO/VO

- `SubmissionReviewDTO`：`score:BigDecimal,reviewComment,expectedSubmissionVersion:int`。
- `BatchReviewDTO`：`items:List<{submissionId,score,reviewComment,expectedSubmissionVersion}>`；每项独立校验，建议事务策略明确为全成全败。
- `ReviewVO`：`submissionId,status,score,reviewComment,reviewer:UserBriefVO,reviewedAt,gradeVersion`。

### 13.2 接口

| HTTP / URL | 权限 | 请求 DTO | 返回 VO | 状态限制 | 异常情况 |
| --- | --- | --- | --- | --- | --- |
| `POST /api/teaching/submissions/{id}:review` | `teaching:submission:review` | `SubmissionReviewDTO` | `ApiResponse<ReviewVO>` | `submitted/resubmitted/late_submitted -> reviewed` | 非课程教师 `40300`；分数越界 `40000`；版本冲突 `40901`；非法状态 `40902` |
| `POST /api/teaching/submissions:batch-review` | `teaching:submission:review` | `BatchReviewDTO` | `ApiResponse<List<ReviewVO>>` | 所有提交均为可批阅状态且属于同一授权范围 | 任一越权 `40300`；任一版本/状态冲突 `40901/40902`；重复 ID `40000` |
| `GET /api/teaching/tasks/{taskId}/review-summary` | `teaching:submission:review` | Path `taskId` | `ApiResponse<ReviewSummaryVO>` | 任务在教师范围 | 任务不存在 `40401`；越权 `40300` |

`ReviewSummaryVO`：`taskId,totalStudents,submittedCount,reviewedCount,returnedCount,missingCount,averageScore,maxScore,minScore`。

## 14. 成绩修改历史 API（教学模块）

### 14.1 DTO/VO

- `GradeChangeDTO`：`newScore,newReviewComment?,reason,expectedGradeVersion:int`。
- `GradeHistoryQueryDTO`：`page,size,submissionId?,taskId?,studentId?,changedBy?,startTime?,endTime?`。
- `GradeHistoryVO`：`id,submissionId,taskId,student:UserBriefVO,oldScore,newScore,oldReviewComment,newReviewComment,reason,changedBy:UserBriefVO,changedAt,gradeVersion,auditNo?`。

### 14.2 接口

| HTTP / URL | 权限 | 请求 DTO | 返回 VO | 状态限制 | 异常情况 |
| --- | --- | --- | --- | --- | --- |
| `POST /api/teaching/submissions/{id}:change-grade` | `teaching:grade:update` | `GradeChangeDTO` | `ApiResponse<ReviewVO>` | 提交必须 `reviewed`；任务 `closed/archived` 时需更高授权或禁止（实现前固定策略） | 非法分数 `40000`；原因为空 `40000`；版本冲突 `40901`；数据范围越权 `40300` |
| `GET /api/teaching/submissions/{id}/grade-history` | `teaching:grade:view` | Query `page,size` | `ApiResponse<PageResult<GradeHistoryVO>>` | 学生可看本人；教师看本人课程 | 无提交 `40401`；越权 `40300` |
| `GET /api/teaching/grade-history` | `teaching:grade:view` | `GradeHistoryQueryDTO` | `ApiResponse<PageResult<GradeHistoryVO>>` | 按课程/组织数据范围 | 越权筛选 `40300`；时间范围非法 `40000` |

成绩修改必须在同一事务内写最终成绩、成绩历史和操作审计；不得原地覆盖而不留历史。

## 15. 教学统计 API（教学模块聚合，只读）

### 15.1 DTO/VO

- `TeachingStatisticsQueryDTO`：`courseId?,classId?,taskId?,semester?,startDate?,endDate?`。
- `TeachingOverviewVO`：`courseCount,classCount,studentCount,taskCount,processCount,submissionRate,attendanceRate,reviewCompletionRate,averageScore`。
- `TaskStatisticsVO`：`taskId,taskNo,title,totalStudents,processCount,attendedCount,submittedCount,reviewedCount,lateCount,averageScore,status`。
- `ClassStatisticsVO`：`classId,className,studentCount,attendanceRate,submissionRate,averageScore`。
- `ScoreDistributionVO`：`ranges:List<{label,min,max,count,percentage}>`。
- `TeachingTrendPointVO`：`label,attendanceRate,submissionRate,averageScore`。

### 15.2 接口

| HTTP / URL | 权限 | 请求 DTO | 返回 VO | 状态限制 | 异常情况 |
| --- | --- | --- | --- | --- | --- |
| `GET /api/teaching/statistics/overview` | `teaching:statistics:view` | `TeachingStatisticsQueryDTO` | `ApiResponse<TeachingOverviewVO>` | 只统计调用者数据范围内且未删除数据 | 课程/班级不匹配 `40000`；越权 `40300`；日期非法 `40000` |
| `GET /api/teaching/statistics/tasks` | `teaching:statistics:view` | Query + `page,size` | `ApiResponse<PageResult<TaskStatisticsVO>>` | 同上 | 页码非法 `40000`；越权 `40300` |
| `GET /api/teaching/statistics/classes` | `teaching:statistics:view` | Query + `page,size` | `ApiResponse<PageResult<ClassStatisticsVO>>` | 同上 | 班级不在课程 `40000`；越权 `40300` |
| `GET /api/teaching/statistics/score-distribution` | `teaching:statistics:view` | `TeachingStatisticsQueryDTO` | `ApiResponse<ScoreDistributionVO>` | 仅已批阅有效成绩 | 无成绩返回空分布，不报错；越权 `40300` |
| `GET /api/teaching/statistics/trends` | `teaching:statistics:view` | Query `dimension:'day'|'week'|'month'` + 其他筛选 | `ApiResponse<List<TeachingTrendPointVO>>` | 时间跨度与粒度需匹配 | 粒度非法/跨度过大 `40000`；越权 `40300` |
| `POST /api/teaching/statistics:export` | `teaching:grade:export` | `TeachingStatisticsExportDTO{filters,columns,format:'xlsx'}` | `ApiResponse<ExportTaskVO>` 或同步二进制（实现前二选一） | 只导出授权范围；敏感字段需脱敏 | 当前项目无真实 Excel 能力 `42201`，实现后才开放；字段非法 `40000`；越权 `40300` |

统计查询可复用前端 `TrendChart.vue`/`MetricCard.vue`，但图表库不影响 API 契约。Excel 在通用导出能力实现前不得把 JSON 响应伪装为 `.xlsx`。

## 16. 全景与教学导航 API（全景模块，被教学调用）

教学模块不维护场景、热点或 GLB 对象。只使用现有全景能力：

| HTTP / URL | 所属/权限 | 请求 | 返回 | 状态限制 | 异常情况 |
| --- | --- | --- | --- | --- | --- |
| `GET /api/panoramas?roomId={roomId}` | 全景模块；场景查看权限或现有可见性规则 | Query `roomId` | `ApiResponse<List<PanoramaSceneVO>>` | 场景 enabled 且调用者可见 | 房间不存在 `40401`；不可见 `40300` |
| `GET /api/panoramas/{id}/scene` | 全景模块；场景查看权限 | Path `id` | `ApiResponse<PanoramaSceneDetailVO>` | 场景可见 | 不存在 `40401`；不可见 `40300` |

教学前端通过 `roomId/sceneId/equipmentId/taskId/processId` 路由参数实现页面跳转，不新增“教学热点 CRUD”。热点写接口仍属于 `MemberBExtensionController.createPanoramaHotspot()`。

## 17. 用户权限模块协作接口

| 用途 | 所属接口/服务 | 教学调用规则 |
| --- | --- | --- |
| 当前用户 | JWT + `@AuthenticationPrincipal LoginUser` | 所有写操作从服务端当前用户取 ID，不信任 DTO 中的操作者 |
| 教师/学生候选 | 系统用户分页 API（现有 `/api/system/rbac/users`，需支持 `userType/status` 筛选） | 只读取 `UserBriefVO`；不在教学模块创建用户 |
| 角色权限配置 | `/api/system/rbac/roles/**`、`/permissions/tree` | 由系统管理员分配教学权限码；教学模块不写 RBAC 表 |
| 权限执行 | `@PreAuthorize` + `LoginUser.getAuthorities()` | Controller 做能力校验，Service 做数据范围 |

建议教学权限树父节点为 `teaching:view`，其下按课程、班级、任务、过程、提交、成绩、统计分组。权限迁移追加到 `sys_permission/sys_role_permission`，不硬编码“教师一定拥有全部教学权限”。

## 18. 接口归属总表

| 能力 | API 所有者 | 教学模块行为 | 禁止行为 |
| --- | --- | --- | --- |
| 课程、班级、课程班级 | 教学模块 | CRUD、关系和数据范围 | 复制用户账号 |
| 任务、过程、签到、提交、批阅、成绩历史、统计 | 教学模块 | 完整业务规则和状态机 | 绕过专用状态命令直接写 status |
| 设备目录、状态、借用、二维码 | 设备模块 | 查询并保存 ID/借用引用 | 直接改设备状态或新建教学借用单 |
| 房间、开放时段、预约审批 | 实验室预约模块 | 查询房间、创建/引用预约、监听状态 | 直接改预约状态或复制房间主数据 |
| 全景场景、热点、设备卡片 | 全景模块 | 提供跳转上下文 | 创建教学专属热点表/API |
| 用户、角色、权限、JWT | 用户权限模块 | 引用用户 ID、声明权限、校验当前用户 | 复制教师/学生账号或仅靠 userType 授权 |
| 文件二进制与元数据 | 通用文件模块 | 引用 fileId、提供业务授权回调 | 暴露物理路径或公开下载 |
| 操作审计、通知、Excel | 平台公共模块 | 触发/调用公共能力 | 建第二套日志、通知或伪 Excel |

## 19. 推荐 Controller 与返回类型映射

```text
teaching/controller/
├─ CourseController              ApiResponse<CourseVO> / ApiResponse<PageResult<CourseVO>>
├─ TeachingClassController       ApiResponse<TeachingClassVO> / PageResult<ClassStudentVO>
├─ CourseClassController         ApiResponse<List<CourseClassVO>>
├─ ExperimentTaskController      ApiResponse<ExperimentTaskVO> / StateActionVO
├─ ExperimentProcessController   ApiResponse<ExperimentProcessVO> / StateActionVO
├─ AttendanceController          ApiResponse<AttendanceVO> / PageResult<AttendanceVO>
├─ ProcessEquipmentController    ApiResponse<ProcessEquipmentVO>
├─ SubmissionController          ApiResponse<ExperimentSubmissionVO> / StateActionVO
├─ ReviewController              ApiResponse<ReviewVO>
├─ GradeHistoryController        ApiResponse<PageResult<GradeHistoryVO>>
└─ TeachingStatisticsController  ApiResponse<TeachingOverviewVO> / PageResult<...>
```

Mapper 只访问教学拥有的表；设备、房间、预约、全景、用户和文件通过对应模块 Service/API 协作。Controller 不直接调用其他模块 Mapper。

## 20. 实施前必须确认的契约决策

1. 课程状态最终枚举，以及 `course.teacher_id` 与可选 `course_teacher` 的第一阶段取舍。
2. 班级成员历史的唯一约束和学生转班规则。
3. 提交是否允许同一任务多过程、多次有效提交或分组提交；这决定现有 `(task_id,student_id)` 唯一约束是否调整。
4. 已归档任务是否允许成绩更正，以及需要何种更高权限/审批。
5. 预约扩展状态 `in_use/completed/terminated` 是否由现有场地模块本次同步实现。
6. 文件服务的允许类型、下载授权回调和 `file_resource` 审计字段扩展。
7. 批量批阅采用全成全败还是逐项结果；本文推荐全成全败以避免部分成绩落库。
8. Excel 采用同步二进制还是异步导出任务；在真正实现前不开放导出端点。

以上决策确认后再固化 OpenAPI/Apifox 契约、DTO 校验注解和数据库迁移；本阶段仅完成 API 设计。
