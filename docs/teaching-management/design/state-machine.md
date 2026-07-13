# 教学管理状态机设计

> 依据：`docs/teaching-management/design/architecture.md`。本文是任务、提交、预约和学生实验过程的最终状态口径。Phase 3–7 已在对应 Service 与枚举中实施后端状态校验；数据库状态列仍保存稳定字符串，不能绕过 Service 直接流转。

## 1. 通用规则

- 所有状态变更必须由后端校验，前端隐藏按钮不能代替权限和状态校验。
- 状态编码存英文稳定值，页面通过 `StatusTag` 或数据字典显示中文标签，禁止直接显示英文状态。
- 业务删除不等于状态流转；已发布、已提交、已评分或已完成的数据不得通过软删除绕过审计。
- 关键动作必须记录当前用户、变更前后状态、时间和原因，并复用 `@OperationAudit`/`operation_log`。
- 非法流转统一拒绝；重复请求只有在结果完全一致时才允许幂等成功。

### 1.1 当前状态兼容基线

- `experiment_task.status` 当前默认 `draft`，演示数据使用 `published`，证据在 `database/schema/init.sql` 和 `database/seed/demo-data.sql`。
- `experiment_submission.status` 当前默认及写接口使用 `submitted`，演示数据还使用 `reviewed`；`MemberCService.createExperimentSubmission()` 目前会把重复提交原地更新回 `submitted`。
- `room_reservation.status` 当前默认 `pending`，现有审批规则只接受 `approved/rejected`；`database/seed/demo-data.sql` 的字典也只定义这三种。
- `experiment_process` 当前不存在，因此其全部状态均为新设计。
- 实施时应以兼容迁移扩展状态，而不是直接重命名现有 `draft/published/submitted/reviewed/pending/approved/rejected` 数据。

## 2. 实验任务状态流转

### 2.1 状态定义

| 状态 | 中文 | 含义 | 允许操作 | 禁止操作 |
| --- | --- | --- | --- | --- |
| `draft` | 草稿 | 教师正在编辑，学生不可见 | 编辑、配置班级/场地/设备需求、发布、删除草稿 | 学生查看、签到、提交、评分 |
| `published` | 已发布 | 学生可见，尚未开始具体实验 | 查看、创建实验过程、教师撤回（仅无有效过程/提交时）、关闭 | 删除；破坏性修改任务范围；未授权用户提交 |
| `in_progress` | 进行中 | 至少一个实验过程已开始 | 查看、签到、提交、管理进行中的过程 | 撤回为草稿、删除、变更所属课程 |
| `closed` | 已关闭 | 不再接受普通签到和提交，可进入批阅收尾 | 查看、批阅、在授权下开放补交/补做、归档 | 普通提交、新建常规过程、编辑核心要求 |
| `archived` | 已归档 | 教学活动与成绩已稳定，只读保存 | 查看、导出、审计查询 | 编辑、提交、签到、评分、删除 |
| `cancelled` | 已取消 | 任务作废，不再实施 | 查看取消原因、审计查询 | 签到、提交、评分、重新发布 |

### 2.2 状态图

```mermaid
stateDiagram-v2
    [*] --> draft
    draft --> published: 教师发布
    draft --> cancelled: 取消草稿
    published --> draft: 撤回且无过程/提交
    published --> in_progress: 首个实验过程开始
    published --> closed: 未实施直接关闭
    published --> cancelled: 无有效参与记录时取消
    in_progress --> closed: 所有过程结束/教师关闭
    closed --> in_progress: 授权开放补做
    closed --> archived: 批阅完成并归档
    cancelled --> [*]
    archived --> [*]
```

### 2.3 角色与前置条件

- 发布/撤回/关闭：课程主讲教师或具备 `teaching:task:manage` 且有数据范围的管理员。
- 发布前必须有有效课程、至少一个授课班级、截止时间，并通过推荐实验室/设备需求合法性检查。
- `published -> draft` 仅当不存在非取消实验过程、签到或提交；否则必须关闭或取消，不能回滚历史。
- `closed -> in_progress` 是补做例外，必须填写原因并创建新的实验过程，不应重开旧过程。

## 3. 实验提交状态流转

### 3.1 状态定义

| 状态 | 中文 | 含义 | 允许操作 | 禁止操作 |
| --- | --- | --- | --- | --- |
| `draft` | 暂存 | 学生已保存但未正式提交 | 编辑内容/附件、提交、删除个人草稿 | 教师评分、他人查看 |
| `submitted` | 已提交 | 等待教师批阅 | 学生在允许期限内撤回；教师查看/退回/评分 | 未经撤回直接覆盖；其他学生修改 |
| `returned` | 已退回 | 教师要求修改 | 学生修改、重新提交 | 评分归档；教师代改正文 |
| `resubmitted` | 已重新提交 | 退回后的再次提交 | 教师查看/退回/评分 | 学生直接编辑已提交版本 |
| `reviewed` | 已批阅 | 已给出分数或评语 | 查看；授权教师更正成绩并写历史 | 学生撤回、覆盖正文、物理删除 |
| `late_submitted` | 逾期提交 | 经规则或授权产生的逾期提交 | 教师查看/退回/评分 | 当作准时提交；无授权逾期写入 |
| `withdrawn` | 已撤回 | 学生在允许窗口撤回 | 恢复为草稿并编辑 | 教师评分、保留为有效提交 |

### 3.2 状态图

```mermaid
stateDiagram-v2
    [*] --> draft
    draft --> submitted: 截止前正式提交
    draft --> late_submitted: 逾期且获准
    submitted --> withdrawn: 截止前撤回
    withdrawn --> draft: 继续编辑
    submitted --> returned: 教师退回
    late_submitted --> returned: 教师退回
    returned --> resubmitted: 学生重新提交
    resubmitted --> returned: 再次退回
    submitted --> reviewed: 教师评分/评语
    resubmitted --> reviewed: 教师评分/评语
    late_submitted --> reviewed: 教师评分/评语
    reviewed --> [*]
```

### 3.3 禁止规则

- 服务端必须使用当前登录学生 ID；学生请求不得通过 `studentId` 替他人提交。
- 学生必须属于任务课程的有效班级；任务必须为 `published/in_progress`，或具有明确补交授权。
- `submitted/resubmitted/late_submitted/reviewed` 正文不可被原地覆盖。若需留痕，应保存版本；当前 `MemberCService.createExperimentSubmission()` 的直接 UPDATE 仅为现状，不是目标规则。
- `reviewed` 后修改分数必须新增成绩变更历史并记录操作日志，不允许无痕覆盖 `score/review_comment`。

## 4. 预约状态流转

Phase 7.5 固定为双实体、单一场地占用口径：`experiment_reservation` 是班级级教学安排和资源申请，`room_reservation` 是所有普通/教学预约共享的实验室真实时间占用权威表。两者通过可空 `experiment_reservation.room_reservation_id` 关联；新教学预约批准时必须创建并关联有效场地预约，历史空关联记录不回填。

### 4.1 教学预约状态

| 状态 | 允许操作 | 禁止操作 |
| --- | --- | --- |
| `pending` | 教师取消；实验室管理员/管理员批准或驳回 | 学生开始实验、重复审批 |
| `approved` | 在尚无学生过程时取消；学生在有效窗口开始 | 修改核心资源；已有学生过程后取消 |
| `in_use` | 学生继续过程、查询审计 | 普通取消、修改资源 |
| `completed` | 查询、审计 | 取消、重新使用 |
| `rejected/cancelled` | 查看原因 | 启动学生过程、恢复原单 |

```mermaid
stateDiagram-v2
    [*] --> pending
    pending --> approved: 教学审批且创建 approved 场地预约
    pending --> rejected: 驳回
    pending --> cancelled: 申请人取消
    approved --> cancelled: 尚无学生过程且同步取消场地预约
    approved --> in_use: 首个学生过程开始
    in_use --> completed: 教学使用结束
```

### 4.2 场地预约状态和同步规则

`room_reservation` 的 `pending/approved/rejected/cancelled/in_use/completed/terminated` 由实验室模块拥有。教学模块只能通过 `RoomAvailabilityGateway` 创建或取消关联记录，`TeachingReservationMapper` 不直接写场地表。

- 教学 `approved` 且关联场地 `approved`：学生过程允许在预约窗口内开始。
- 教学 `cancelled/rejected`，或场地 `cancelled/rejected/terminated`：尚未开始的学生过程禁止启动。
- 教学取消会同步取消状态为 `pending/approved` 的关联场地预约。
- 教学或场地预约进入 `in_use/completed`，或者已经产生 `running/completed/interrupted` 学生过程后，禁止普通取消。
- 异常终止必须保留原因和审计记录；Phase 7.5 不新增异常终止接口。

## 5. 实验过程状态流转

`experiment_process` 已实现，正式粒度是一名学生针对一个任务的一次实际实验执行实例。`class_id` 表示该学生所属教学班级，`student_id` 表示执行人，`reservation_id` 指向班级级 `experiment_reservation`。`experiment_attendance` 是该学生实例的签到/签退记录。

### 5.1 状态定义

| 状态 | 中文 | 允许操作 | 禁止操作 |
| --- | --- | --- | --- |
| `NOT_STARTED` | 未开始 | 满足任务、班级和预约条件后创建过程 | 签到、设备使用、结束；该状态不落库 |
| `RUNNING` | 进行中 | 签到、设备开始/结束、正常完成 | 重复开始、普通取消对应预约、修改核心关联 |
| `COMPLETED` | 已完成 | 查看详情、日志和审计 | 再次结束、继续签到或使用设备 |
| `INTERRUPTED` | 已中断 | 只读、审计、另建补做过程 | 恢复原过程、普通完成；本阶段无操作接口 |

```mermaid
stateDiagram-v2
    [*] --> NOT_STARTED
    NOT_STARTED --> RUNNING: 学生启动且教学/场地预约有效
    RUNNING --> COMPLETED: 正常结束
    RUNNING --> INTERRUPTED: 异常终止（状态预留，接口未实现）
    COMPLETED --> [*]
    INTERRUPTED --> [*]
```

### 5.2 进入条件与联动

- 学生必须属于任务课程的有效班级；显式教学预约必须属于该任务和该班级。
- 新关联预约要求教学状态 `approved/in_use`、场地状态 `approved`，且当前时间处于预约窗口。
- 历史 `room_reservation_id IS NULL` 的已批准教学预约保留兼容启动；新批准预约不得为空。
- 同一学生、同一任务只能有一个 `RUNNING` 过程；不同学生共享班级预约时各自创建独立过程。
- `RUNNING -> COMPLETED` 前必须结束该过程的所有设备使用记录。

## 6. 跨状态机一致性

| 触发事件 | 必须满足 | 联动结果 |
| --- | --- | --- |
| 发布任务 | 课程和班级有效 | 任务变 `published`，学生获得可见性，可发送通知 |
| 开始实验过程 | 任务为 `published/in_progress`，教学预约 `approved/in_use`，关联场地预约 `approved`，班级匹配 | 新建该学生的 `RUNNING` 过程；教学预约可进入 `in_use` |
| 学生签到 | 学生过程为 `RUNNING` 且当前用户是过程所属学生 | 新增该学生实例的签到，不改用户或场地主数据 |
| 学生提交 | 任务允许提交且学生在课程范围内 | 创建提交版本并进入 `submitted` 或 `late_submitted` |
| 关闭任务 | 所有非取消过程已结束 | 任务变 `closed`，停止普通提交和新过程 |
| 归档任务 | 所有有效提交完成批阅或已明确豁免 | 任务变 `archived`，所有教学业务只读 |
