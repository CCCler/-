<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { teachingApi } from '../../api/teaching'
import SubmissionStatusTag from '../../components/teaching/SubmissionStatusTag.vue'
import TeachingStatusTag from '../../components/teaching/TeachingStatusTag.vue'
import type { AttendanceStatus, TeachingCourse, TeachingProcess, TeachingStatisticsResult, TeachingSubmission, TeachingTask } from '../../types/teaching'

const router = useRouter()
const loading = ref(false)
const statistics = ref<TeachingStatisticsResult>()
const tasks = ref<TeachingTask[]>([])
const submissions = ref<TeachingSubmission[]>([])
const processes = ref<TeachingProcess[]>([])
const coursesWithoutClass = ref<TeachingCourse[]>([])
const attendanceDialogVisible = ref(false)
const attendanceSubmitting = ref(false)
const selectedAttendanceTaskIds = ref<number[]>([])
const selectedAttendanceTaskId = ref<number>()
const attendanceStatuses = ref<AttendanceStatus[]>([])
const taskAttendanceStatusMap = ref<Record<number, AttendanceStatus[]>>({})
const attendanceLoading = ref(false)
const attendanceForm = reactive({ startTime: '', endTime: '', remark: '' })

const metrics = computed(() => statistics.value?.metrics ?? {})
const draftTaskCount = computed(() => tasks.value.filter((item) => item.status === 'draft').length)
const activeTaskCount = computed(() => tasks.value.filter((item) => ['published', 'in_progress'].includes(item.status)).length)
const pendingReviewSubmissions = computed(() => submissions.value
  .filter((item) => ['submitted', 'resubmitted', 'reviewing', 'late_submitted'].includes(item.status))
  .sort((a, b) => reviewPriority(b) - reviewPriority(a) || submittedTime(a) - submittedTime(b)))
const reviewedSubmissionCount = computed(() => submissions.value.filter((item) => item.status === 'reviewed').length)
const unreviewedSubmissionCount = computed(() => submissions.value.filter((item) => item.status !== 'reviewed').length)
const averageScore = computed(() => Number(metrics.value.averageScore ?? 0))
const runningProcesses = computed(() => processes.value.filter((item) => item.status === 'running'))
const signableTasks = computed(() => tasks.value.filter((item) => ['published', 'in_progress'].includes(item.status)))
const selectedAttendanceTask = computed(() => tasks.value.find((item) => item.id === selectedAttendanceTaskId.value))
const signedAttendanceCount = computed(() => attendanceStatuses.value.filter((item) => item.status === 'signed').length)
const requestedAttendanceCount = computed(() => attendanceStatuses.value.filter((item) => item.status === 'requested').length)
const pendingAttendanceCount = computed(() => Math.max(attendanceStatuses.value.length - signedAttendanceCount.value, 0))
const attendanceRate = computed(() => {
  if (!attendanceStatuses.value.length) return 0
  return Math.round((signedAttendanceCount.value / attendanceStatuses.value.length) * 100)
})
const taskProgressRows = computed(() => tasks.value.map((task) => {
  const taskSubmissions = submissions.value.filter((item) => item.taskId === task.id)
  const taskAttendance = taskAttendanceStatusMap.value[task.id] ?? []
  const classNames = [...new Set(taskAttendance.map((item) => item.className).filter(Boolean))]
  const signedCount = taskAttendance.filter((item) => item.status === 'signed').length
  const expectedCount = taskAttendance.length || undefined
  return {
    ...task,
    classSummary: classNames.length ? classNames.slice(0, 2).join('、') + (classNames.length > 2 ? `等${classNames.length}个班` : '') : '未关联',
    submittedCount: taskSubmissions.length,
    expectedCount,
    pendingReviewCount: taskSubmissions.filter((item) => ['submitted', 'resubmitted', 'reviewing', 'late_submitted'].includes(item.status)).length,
    attendanceRate: expectedCount ? Math.round((signedCount / expectedCount) * 100) : undefined,
  }
}))
const todayPriorities = computed(() => {
  const now = Date.now()
  const oneDay = 24 * 60 * 60 * 1000
  return [
    ...pendingReviewSubmissions.value
      .filter((item) => item.submittedAt && now - new Date(item.submittedAt).getTime() > oneDay)
      .slice(0, 3)
      .map((item) => ({
        key: `review-${item.id}`,
        tone: 'warning',
        title: '报告待批阅超过 24 小时',
        desc: `${item.studentName} · ${item.taskTitle}`,
        action: '去批阅',
        path: `/teaching/reviews/${item.id}`,
      })),
    ...tasks.value
      .filter((item) => ['published', 'in_progress'].includes(item.status) && item.deadline)
      .filter((item) => {
        const diff = new Date(item.deadline).getTime() - now
        return diff > 0 && diff <= oneDay
      })
      .slice(0, 2)
      .map((item) => ({
        key: `deadline-${item.id}`,
        tone: 'danger',
        title: '任务即将截止',
        desc: `${item.title} · ${formatDate(item.deadline)}`,
        action: '看任务',
        path: `/teaching/tasks/${item.id}`,
      })),
    ...coursesWithoutClass.value.slice(0, 2).map((item) => ({
      key: `course-class-${item.id}`,
      tone: 'info',
      title: '课程未关联有效班级',
      desc: `${item.name} 发布任务前需要维护班级范围`,
      action: '去维护',
      path: '/teaching/tasks',
    })),
  ].slice(0, 5)
})

const workflowSteps = computed(() => [
  {
    index: '01',
    title: '发布实验任务',
    desc: '创建实验要求、截止时间、资源需求，发布给学生。',
    todo: draftTaskCount.value,
    todoLabel: '草稿待发布',
    path: '/teaching/tasks',
    action: '去发布任务',
  },
  {
    index: '02',
    title: '学生过程查看',
    desc: '跟踪签到、实验过程、设备使用和进行状态。',
    todo: Number(metrics.value.runningProcessCount ?? metrics.value.processRunningCount ?? 0),
    todoLabel: '进行中过程',
    path: '/teaching/dashboard',
    action: '看过程总览',
  },
  {
    index: '03',
    title: '报告批阅',
    desc: '查看提交内容，进入批阅工作台评分与评价。',
    todo: Number(metrics.value.pendingReviewCount ?? pendingReviewSubmissions.value.length),
    todoLabel: '待批阅报告',
    path: '/teaching/submissions',
    action: '去批阅',
    highlight: true,
  },
  {
    index: '04',
    title: '成绩反馈',
    desc: '完成评分、发布评语，沉淀学生成绩反馈记录。',
    todo: reviewedSubmissionCount.value,
    todoLabel: '已反馈记录',
    path: '/teaching/submissions',
    action: '查看反馈',
  },
  {
    index: '05',
    title: '教学统计',
    desc: '查看完成率、提交率、平均分和过程完成情况。',
    todo: averageScore.value,
    todoLabel: '平均成绩',
    path: '/teaching/analytics',
    action: '进入统计',
  },
])

const overviewCards = computed(() => [
  { label: '实验任务', value: metrics.value.taskCount ?? tasks.value.length, hint: `${activeTaskCount.value} 个进行中/已发布` },
  { label: '待批阅报告', value: metrics.value.pendingReviewCount ?? pendingReviewSubmissions.value.length, hint: '优先处理学生提交' },
  { label: '提交率', value: `${metrics.value.submissionRate ?? 0}%`, hint: '按当前角色范围统计' },
  { label: '过程完成率', value: `${metrics.value.processCompletionRate ?? 0}%`, hint: '实验过程闭环状态' },
])

const feedbackCards = computed(() => [
  { label: '已反馈', value: reviewedSubmissionCount.value, hint: '已完成评分和评语' },
  { label: '未反馈', value: unreviewedSubmissionCount.value, hint: '含待批阅/批阅中/重交' },
  { label: '平均成绩', value: averageScore.value, hint: '基于已评分报告' },
])

function formatDate(value?: string) {
  if (!value) return '-'
  return value.replace('T', ' ').slice(0, 16)
}

async function loadCourseClassWarnings(courses: TeachingCourse[]) {
  const checks = await Promise.allSettled(courses.slice(0, 20).map(async (course) => ({
    course,
    classes: await teachingApi.getCourseClasses(course.id),
  })))
  coursesWithoutClass.value = checks
    .filter((item): item is PromiseFulfilledResult<{ course: TeachingCourse; classes: Awaited<ReturnType<typeof teachingApi.getCourseClasses>> }> => item.status === 'fulfilled')
    .filter((item) => !item.value.classes.some((classItem) => classItem.status === 'enabled'))
    .map((item) => item.value.course)
}

async function load() {
  loading.value = true
  try {
    const [statisticsResult, taskResult, submissionResult] = await Promise.allSettled([
      teachingApi.getStatistics('overview'),
      teachingApi.getTasks({ page: 1, size: 20 }),
      teachingApi.getSubmissions({ page: 1, size: 100 }),
    ])
    if (statisticsResult.status === 'fulfilled') statistics.value = statisticsResult.value
    if (taskResult.status === 'fulfilled') tasks.value = taskResult.value.records
    if (submissionResult.status === 'fulfilled') submissions.value = submissionResult.value.records
    const [processResult, courseResult] = await Promise.allSettled([
      teachingApi.getMyProcesses({ page: 1, size: 100 }),
      teachingApi.getCourses({ page: 1, size: 20 }),
    ])
    if (processResult.status === 'fulfilled') processes.value = processResult.value.records
    if (courseResult.status === 'fulfilled') await loadCourseClassWarnings(courseResult.value.records)
    if (!selectedAttendanceTaskId.value || !signableTasks.value.some((item) => item.id === selectedAttendanceTaskId.value)) {
      selectedAttendanceTaskId.value = signableTasks.value[0]?.id
    }
    await loadTaskAttendanceSummaries()
    if ([statisticsResult, taskResult, submissionResult].every((item) => item.status === 'rejected')) {
      throw new Error('教师流程数据加载失败')
    }
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '教师流程数据加载失败')
  } finally {
    loading.value = false
  }
}

function go(path: string) {
  router.push(path)
}

function submittedTime(row: TeachingSubmission) {
  return row.submittedAt ? new Date(row.submittedAt).getTime() : Number.MAX_SAFE_INTEGER
}

function reviewPriority(row: TeachingSubmission) {
  let score = 0
  if (row.late || row.status === 'late_submitted') score += 4
  if (row.status === 'resubmitted') score += 3
  if (row.status === 'submitted') score += 2
  if (row.submittedAt && Date.now() - new Date(row.submittedAt).getTime() > 24 * 60 * 60 * 1000) score += 5
  return score
}

function attendanceStatusLabel(status: string) {
  const map: Record<string, string> = {
    signed: '已签到',
    requested: '待学生签到',
    pending: '未签到',
    not_started: '未开始',
  }
  return map[status] ?? status
}

function attendanceStatusType(status: string) {
  if (status === 'signed') return 'success'
  if (status === 'requested') return 'warning'
  if (status === 'pending') return 'info'
  return 'info'
}

function attendanceSourceLabel(source?: string) {
  const map: Record<string, string> = {
    geo: '定位签到',
    manual: '手动签到',
    qr: '扫码签到',
  }
  return source ? map[source] ?? source : '-'
}

async function loadAttendanceStatus() {
  if (!selectedAttendanceTaskId.value) {
    attendanceStatuses.value = []
    return
  }
  attendanceLoading.value = true
  try {
    attendanceStatuses.value = await teachingApi.getAttendanceStatus(selectedAttendanceTaskId.value)
    taskAttendanceStatusMap.value = {
      ...taskAttendanceStatusMap.value,
      [selectedAttendanceTaskId.value]: attendanceStatuses.value,
    }
  } catch (error) {
    attendanceStatuses.value = []
    ElMessage.error(error instanceof Error ? error.message : '签到名单加载失败')
  } finally {
    attendanceLoading.value = false
  }
}

async function loadTaskAttendanceSummaries() {
  const taskIds = signableTasks.value.map((item) => item.id)
  if (!taskIds.length) {
    taskAttendanceStatusMap.value = {}
    attendanceStatuses.value = []
    return
  }
  const results = await Promise.allSettled(taskIds.map(async (taskId) => ({
    taskId,
    rows: await teachingApi.getAttendanceStatus(taskId),
  })))
  const nextMap: Record<number, AttendanceStatus[]> = {}
  results.forEach((result) => {
    if (result.status === 'fulfilled') nextMap[result.value.taskId] = result.value.rows
  })
  taskAttendanceStatusMap.value = nextMap
  if (selectedAttendanceTaskId.value) {
    attendanceStatuses.value = nextMap[selectedAttendanceTaskId.value] ?? []
  }
}

function dateTimeInputValue(value: Date) {
  const pad = (number: number) => String(number).padStart(2, '0')
  return `${value.getFullYear()}-${pad(value.getMonth() + 1)}-${pad(value.getDate())}T${pad(value.getHours())}:${pad(value.getMinutes())}:${pad(value.getSeconds())}`
}

function openAttendanceDialog() {
  const now = new Date()
  const end = new Date(now.getTime() + 30 * 60 * 1000)
  attendanceForm.startTime = dateTimeInputValue(now)
  attendanceForm.endTime = dateTimeInputValue(end)
  attendanceForm.remark = ''
  selectedAttendanceTaskIds.value = signableTasks.value.map((item) => item.id)
  attendanceDialogVisible.value = true
}

async function submitAttendanceRequest() {
  if (!selectedAttendanceTaskIds.value.length) return ElMessage.warning('请选择需要签到的实验任务')
  if (!attendanceForm.startTime || !attendanceForm.endTime) return ElMessage.warning('请设置签到开始和结束时间')
  attendanceSubmitting.value = true
  try {
    const result = await teachingApi.requestAttendanceBatch({
      taskIds: selectedAttendanceTaskIds.value,
      startTime: attendanceForm.startTime,
      endTime: attendanceForm.endTime,
      remark: attendanceForm.remark || undefined,
    })
    ElMessage.success(`已发送 ${result.sent} 条签到通知${result.skipped ? `，跳过 ${result.skipped} 条` : ''}`)
    attendanceDialogVisible.value = false
    await load()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '发起签到失败')
  } finally {
    attendanceSubmitting.value = false
  }
}

function goReview(row: TeachingSubmission) {
  router.push(`/teaching/reviews/${row.id}`)
}

function focusAttendanceTask(taskId: number) {
  selectedAttendanceTaskId.value = taskId
  loadAttendanceStatus()
}

onMounted(load)
</script>

<template>
  <section v-loading="loading" class="teaching-page workflow-page" data-test="teacher-workflow-page">
    <header class="lab-page-header">
      <div>
        <p class="teaching-page__eyebrow">Teacher Workspace</p>
        <h1>教师工作台</h1>
      </div>
      <div class="teaching-actions">
        <el-button @click="load">刷新</el-button>
        <el-button type="success" :disabled="!signableTasks.length" @click="openAttendanceDialog">发起签到</el-button>
        <el-button type="primary" @click="go('/teaching/tasks')">新建/发布任务</el-button>
      </div>
    </header>

    <section class="teaching-panel priority-panel">
      <div class="teaching-panel__head">
        <h2>今日优先处理</h2>
        <span class="teaching-muted">{{ todayPriorities.length ? '按紧急程度聚合' : '暂无紧急待办' }}</span>
      </div>
      <div v-if="todayPriorities.length" class="priority-list">
        <article v-for="item in todayPriorities" :key="item.key" class="priority-item" :class="`is-${item.tone}`">
          <div>
            <strong>{{ item.title }}</strong>
            <p>{{ item.desc }}</p>
          </div>
          <el-button link type="primary" @click="go(item.path)">{{ item.action }}</el-button>
        </article>
      </div>
      <el-empty v-else :image-size="80" description="暂无紧急待办" />
    </section>

    <div class="workflow-overview">
      <article v-for="card in overviewCards" :key="card.label">
        <span>{{ card.label }}</span>
        <strong>{{ card.value }}</strong>
        <small>{{ card.hint }}</small>
      </article>
    </div>

    <div class="workflow-line">
      <article v-for="step in workflowSteps" :key="step.index" class="workflow-step" :class="{ 'is-highlight': step.highlight }">
        <div class="workflow-step__index">{{ step.index }}</div>
        <div class="workflow-step__body">
          <h2>{{ step.title }}</h2>
          <p>{{ step.desc }}</p>
          <div class="workflow-step__meta">
            <strong>{{ step.todo }}</strong>
            <span>{{ step.todoLabel }}</span>
          </div>
          <el-button :type="step.highlight ? 'primary' : 'default'" @click="go(step.path)">{{ step.action }}</el-button>
        </div>
      </article>
    </div>

    <div class="workflow-panels">
      <section class="teaching-panel">
        <div class="teaching-panel__head">
          <h2>课程班级提醒</h2>
          <el-button link type="primary" @click="go('/teaching/tasks')">维护课程班级</el-button>
        </div>
        <div v-if="coursesWithoutClass.length" class="course-warning-list">
          <article v-for="course in coursesWithoutClass" :key="course.id">
            <strong>{{ course.name }}</strong>
            <span>{{ course.semester }} · 暂无有效班级</span>
          </article>
        </div>
        <el-empty v-else :image-size="76" description="课程班级关系正常" />
      </section>

      <section class="teaching-panel">
        <div class="teaching-panel__head">
          <h2>最近实验任务</h2>
          <el-button link type="primary" @click="go('/teaching/tasks')">全部任务</el-button>
        </div>
        <el-table :data="taskProgressRows" size="small" empty-text="暂无任务">
          <el-table-column prop="title" label="任务" min-width="180" />
          <el-table-column prop="classSummary" label="班级" min-width="130" />
          <el-table-column label="提交" width="95">
            <template #default="{ row }">
              <span>{{ row.submittedCount }}/{{ row.expectedCount ?? '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="pendingReviewCount" label="待批阅" width="90" />
          <el-table-column label="签到率" width="90">
            <template #default="{ row }">
              <span>{{ row.attendanceRate === undefined ? '-' : `${row.attendanceRate}%` }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="status" label="状态" width="110">
            <template #default="{ row }">
              <TeachingStatusTag :status="row.status" />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="150">
            <template #default="{ row }">
              <el-button link type="primary" @click="go(`/teaching/tasks/${row.id}`)">详情</el-button>
              <el-button link type="primary" @click="go('/teaching/submissions')">报告</el-button>
              <el-button
                link
                type="primary"
                :disabled="!['published', 'in_progress'].includes(row.status)"
                @click="focusAttendanceTask(row.id)"
              >
                签到
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </section>

      <section class="teaching-panel">
        <div class="teaching-panel__head">
          <h2>待处理报告</h2>
          <el-button link type="primary" @click="go('/teaching/submissions')">提交管理</el-button>
        </div>
        <el-table :data="pendingReviewSubmissions" size="small" empty-text="暂无待批阅报告">
          <el-table-column prop="studentName" label="学生" width="110" />
          <el-table-column prop="taskTitle" label="任务" min-width="180" />
          <el-table-column prop="submittedAt" label="提交时间" min-width="150" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <SubmissionStatusTag :status="row.status" :late="row.late" />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="90">
            <template #default="{ row }">
              <el-button link type="primary" @click="goReview(row)">批阅</el-button>
            </template>
          </el-table-column>
        </el-table>
      </section>

      <section class="teaching-panel">
        <div class="teaching-panel__head">
          <h2>学生过程追踪</h2>
          <el-button link type="primary" @click="go('/teaching/dashboard')">过程总览</el-button>
        </div>
        <el-table :data="processes" size="small" empty-text="暂无实验过程">
          <el-table-column prop="studentName" label="学生" width="100" />
          <el-table-column prop="taskTitle" label="任务" min-width="170" />
          <el-table-column prop="roomName" label="实验室" min-width="120" />
          <el-table-column label="状态" width="110">
            <template #default="{ row }"><TeachingStatusTag :status="row.status" /></template>
          </el-table-column>
          <el-table-column label="操作" width="90">
            <template #default="{ row }">
              <el-button link type="primary" @click="go(`/teaching/process/${row.id}`)">查看</el-button>
            </template>
          </el-table-column>
        </el-table>
      </section>

      <section class="teaching-panel attendance-panel">
        <div class="teaching-panel__head">
          <div>
            <h2>签到跟踪</h2>
            <span class="teaching-muted">{{ selectedAttendanceTask?.title || '选择任务查看签到名单' }}</span>
          </div>
          <div class="attendance-toolbar">
            <el-select
              v-model="selectedAttendanceTaskId"
              placeholder="选择实验任务"
              size="small"
              style="width: 220px"
              @change="loadAttendanceStatus"
            >
              <el-option v-for="task in signableTasks" :key="task.id" :label="task.title" :value="task.id" />
            </el-select>
            <el-button link type="primary" :disabled="!selectedAttendanceTaskId" @click="loadAttendanceStatus">刷新</el-button>
          </div>
        </div>
        <div class="attendance-summary">
          <article>
            <span>应到</span>
            <strong>{{ attendanceStatuses.length }}</strong>
          </article>
          <article>
            <span>已签</span>
            <strong>{{ signedAttendanceCount }}</strong>
          </article>
          <article>
            <span>待签/未签</span>
            <strong>{{ pendingAttendanceCount }}</strong>
          </article>
          <article>
            <span>签到率</span>
            <strong>{{ attendanceRate }}%</strong>
          </article>
        </div>
        <el-table v-loading="attendanceLoading" :data="attendanceStatuses" size="small" empty-text="暂无签到名单">
          <el-table-column prop="studentName" label="学生" width="110" />
          <el-table-column prop="className" label="班级" min-width="130" />
          <el-table-column label="状态" width="110">
            <template #default="{ row }">
              <el-tag :type="attendanceStatusType(row.status)">{{ attendanceStatusLabel(row.status) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="签到方式" width="110">
            <template #default="{ row }">{{ attendanceSourceLabel(row.source) }}</template>
          </el-table-column>
          <el-table-column label="签到时间" min-width="150">
            <template #default="{ row }">{{ formatDate(row.checkInAt) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="90">
            <template #default="{ row }">
              <el-button v-if="row.processId" link type="primary" @click="go(`/teaching/process/${row.processId}`)">过程</el-button>
              <span v-else class="teaching-muted">-</span>
            </template>
          </el-table-column>
        </el-table>
      </section>

      <section class="teaching-panel">
        <div class="teaching-panel__head">
          <h2>成绩反馈概览</h2>
          <el-button link type="primary" @click="go('/teaching/analytics')">成绩分析</el-button>
        </div>
        <div class="feedback-grid">
          <article v-for="item in feedbackCards" :key="item.label">
            <span>{{ item.label }}</span>
            <strong>{{ item.value }}</strong>
            <small>{{ item.hint }}</small>
          </article>
        </div>
      </section>
    </div>

    <el-dialog v-model="attendanceDialogVisible" title="发起实验签到" width="720px">
      <el-form label-position="top">
        <el-form-item label="签到时间范围" required>
          <div class="attendance-time-range">
            <el-date-picker
              v-model="attendanceForm.startTime"
              type="datetime"
              value-format="YYYY-MM-DDTHH:mm:ss"
              placeholder="开始时间"
            />
            <span>至</span>
            <el-date-picker
              v-model="attendanceForm.endTime"
              type="datetime"
              value-format="YYYY-MM-DDTHH:mm:ss"
              placeholder="结束时间"
            />
          </div>
        </el-form-item>
        <el-form-item label="签到说明">
          <el-input v-model="attendanceForm.remark" type="textarea" :rows="3" maxlength="300" show-word-limit placeholder="例如：请在进入实验室后 10 分钟内完成定位签到" />
        </el-form-item>
        <el-form-item label="选择实验任务" required>
          <el-table
            :data="signableTasks"
            size="small"
            max-height="320"
            @selection-change="selectedAttendanceTaskIds = $event.map((item: TeachingTask) => item.id)"
          >
            <el-table-column type="selection" width="46" />
            <el-table-column prop="title" label="任务" min-width="180" />
            <el-table-column prop="courseName" label="课程" min-width="150" />
            <el-table-column prop="roomName" label="实验室" min-width="120" />
            <el-table-column prop="deadline" label="截止时间" min-width="150" />
          </el-table>
          <el-empty v-if="!signableTasks.length" :image-size="76" description="暂无已发布或进行中的实验任务" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="attendanceDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="attendanceSubmitting" @click="submitAttendanceRequest">发送签到通知</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<style scoped>
@import '../../styles/teaching.css';

.workflow-page { gap: 20px; }
.workflow-overview { display:grid; grid-template-columns:repeat(4,minmax(0,1fr)); gap:14px; }
.workflow-overview article { padding:18px; border:1px solid #dfe9e4; background:linear-gradient(135deg,#fff,#f6fbf8); }
.workflow-overview span, .workflow-overview small { color:#71817b; }
.workflow-overview strong { display:block; margin:8px 0 4px; color:#1d6b58; font-size:28px; }
.workflow-line { display:grid; grid-template-columns:repeat(5,minmax(0,1fr)); gap:12px; }
.workflow-step { position:relative; display:flex; gap:12px; min-height:210px; padding:18px; border:1px solid #dfe9e4; background:#fff; }
.workflow-step::after { content:''; position:absolute; top:42px; right:-12px; width:12px; height:1px; background:#cad8d2; }
.workflow-step:last-child::after { display:none; }
.workflow-step.is-highlight { border-color:#8fc8b8; box-shadow:0 14px 28px rgba(39,115,95,.12); }
.workflow-step__index { display:grid; place-items:center; flex:0 0 38px; width:38px; height:38px; border-radius:50%; background:#eaf6f1; color:#20735e; font-weight:800; }
.workflow-step__body { display:flex; flex-direction:column; align-items:flex-start; min-width:0; }
.workflow-step h2 { margin:4px 0 8px; color:#173f34; font-size:17px; }
.workflow-step p { margin:0; min-height:62px; color:#71817b; line-height:1.6; font-size:13px; }
.workflow-step__meta { margin:12px 0; }
.workflow-step__meta strong { margin-right:6px; color:#1d6b58; font-size:24px; }
.workflow-step__meta span { color:#71817b; font-size:13px; }
.workflow-panels { display:grid; grid-template-columns:1fr 1fr; gap:16px; }
.priority-panel { padding:18px; }
.priority-list { display:grid; gap:10px; }
.priority-item { display:flex; align-items:center; justify-content:space-between; gap:14px; padding:14px; border:1px solid #dfe9e4; background:#fff; }
.priority-item strong { color:#173f34; }
.priority-item p { margin:4px 0 0; color:#71817b; }
.priority-item.is-warning { border-color:#f2c078; background:#fffaf0; }
.priority-item.is-danger { border-color:#f6a5a5; background:#fff5f5; }
.priority-item.is-info { border-color:#b7d4f6; background:#f5f9ff; }
.course-warning-list { display:grid; gap:10px; }
.course-warning-list article { padding:12px; border:1px solid #f0d9aa; background:#fffaf0; }
.course-warning-list strong, .course-warning-list span { display:block; }
.course-warning-list strong { color:#173f34; }
.course-warning-list span { margin-top:4px; color:#8a6d3b; }
.feedback-grid { display:grid; grid-template-columns:repeat(3,minmax(0,1fr)); gap:12px; }
.feedback-grid article { padding:16px; border:1px solid #dfe9e4; background:linear-gradient(135deg,#fff,#f6fbf8); }
.feedback-grid span, .feedback-grid small { color:#71817b; }
.feedback-grid strong { display:block; margin:8px 0 4px; color:#1d6b58; font-size:26px; }
.attendance-time-range { display:flex; align-items:center; gap:10px; flex-wrap:wrap; }
.attendance-panel { grid-column:1 / -1; }
.attendance-toolbar { display:flex; align-items:center; gap:8px; flex-wrap:wrap; }
.attendance-summary { display:grid; grid-template-columns:repeat(4,minmax(0,1fr)); gap:10px; margin-bottom:14px; }
.attendance-summary article { padding:12px 14px; border:1px solid #dfe9e4; background:#f8fcfa; }
.attendance-summary span { display:block; color:#71817b; font-size:12px; }
.attendance-summary strong { display:block; margin-top:4px; color:#1d6b58; font-size:22px; }

@media (max-width: 1180px) {
  .workflow-line { grid-template-columns:1fr; }
  .workflow-step { min-height:auto; }
  .workflow-step::after { display:none; }
}

@media (max-width: 900px) {
  .workflow-overview, .workflow-panels, .feedback-grid, .attendance-summary { grid-template-columns:1fr; }
}
</style>
