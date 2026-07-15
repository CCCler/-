<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import MetricCard from '../../components/MetricCard.vue'
import SearchPanel from '../../components/SearchPanel.vue'
import TrendChart from '../../components/TrendChart.vue'
import TeachingAnalyticsChart from '../../components/teaching/TeachingAnalyticsChart.vue'
import { teachingApi } from '../../api/teaching'
import { useAuthStore } from '../../stores/auth'
import type { Grade, TeachingCourse, TeachingStatisticsResult, TeachingSubmissionDetail, TeachingTask } from '../../types/teaching'

const router = useRouter()
const auth = useAuthStore()
const loading = ref(false)
const error = ref('')
const data = ref<TeachingStatisticsResult>()
const courses = ref<TeachingCourse[]>([])
const tasks = ref<TeachingTask[]>([])
const mySubmissions = ref<TeachingSubmissionDetail[]>([])
const myGrades = ref<Grade[]>([])
const filters = reactive({ courseId: undefined as number | undefined, taskId: undefined as number | undefined, startTime: '', endTime: '' })

const isStudent = computed(() => auth.hasRole('student') || auth.hasRole('ROLE_STUDENT') || auth.user?.userType === 'student')
const pendingTasks = computed(() =>
  tasks.value.filter((task) => {
    const submission = mySubmissions.value.find((item) => item.taskId === task.id)
    return !submission || submission.status === 'returned' || submission.status === 'not_submitted'
  }),
)
const completedSubmissions = computed(() =>
  mySubmissions.value.filter((item) => item.id && !['returned', 'not_submitted', 'draft', 'withdrawn'].includes(item.status)),
)
const teacherMetrics = computed(() => [
  { label: '实验任务', value: data.value?.metrics.taskCount ?? 0, delta: '当前数据范围', tone: 'neutral' as const },
  { label: '待批阅', value: data.value?.metrics.pendingReviewCount ?? 0, delta: '需要教师处理', tone: 'warn' as const },
  { label: '提交率', value: `${data.value?.metrics.submissionRate ?? 0}%`, delta: '按任务与提交计算', tone: 'good' as const },
  { label: '平均成绩', value: data.value?.metrics.averageScore ?? 0, delta: '已评分报告', tone: 'neutral' as const },
  { label: '过程完成率', value: `${data.value?.metrics.processCompletionRate ?? 0}%`, delta: '学生实验过程', tone: 'good' as const },
  { label: '资源使用', value: data.value?.metrics.resourceUsageCount ?? 0, delta: '实验室与设备', tone: 'neutral' as const },
])
const studentCards = computed(() => [
  { label: '待完成', value: pendingTasks.value.length, desc: '未提交或被退回的任务', action: '去提交', path: '/teaching/submissions', tone: 'warn' },
  { label: '已完成', value: completedSubmissions.value.length, desc: '已提交、批阅中或已评分的任务', action: '查看记录', path: '/teaching/submissions', tone: 'good' },
  { label: '成绩查看', value: myGrades.value.length, desc: '已发布的实验成绩记录', action: '查看成绩', path: '/teaching/dashboard', tone: 'neutral' },
])

const points = (dimension: string) => (data.value?.series ?? []).filter((item) => item.dimension === dimension).map((item) => ({ label: item.label, value: item.value }))

function formatDate(value?: string) {
  if (!value) return '-'
  return value.replace('T', ' ').slice(0, 16)
}

async function loadTeacherOverview() {
  data.value = await teachingApi.getStatistics('overview', {
    ...filters,
    courseId: filters.courseId || undefined,
    taskId: filters.taskId || undefined,
    startTime: filters.startTime || undefined,
    endTime: filters.endTime || undefined,
  })
}

async function loadStudentOverview() {
  const publishedTasks = (await teachingApi.getTasks({ page: 1, size: 100, status: 'published' })).records
  tasks.value = publishedTasks
  const submissions = await Promise.allSettled(publishedTasks.map((task) => teachingApi.getMySubmission(task.id)))
  mySubmissions.value = submissions
    .filter((item): item is PromiseFulfilledResult<TeachingSubmissionDetail | null> => item.status === 'fulfilled')
    .map((item) => item.value)
    .filter((item): item is TeachingSubmissionDetail => Boolean(item?.id))
  myGrades.value = (await teachingApi.getGrades({ page: 1, size: 100 })).records
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    if (isStudent.value) await loadStudentOverview()
    else await loadTeacherOverview()
  } catch (e) {
    error.value = e instanceof Error ? e.message : '教学总览加载失败'
  } finally {
    loading.value = false
  }
}

function reset() {
  Object.assign(filters, { courseId: undefined, taskId: undefined, startTime: '', endTime: '' })
  load()
}

onMounted(async () => {
  const [courseResult, taskResult] = await Promise.allSettled([
    teachingApi.getCourses({ page: 1, size: 100 }),
    teachingApi.getTasks({ page: 1, size: 100 }),
  ])
  if (courseResult.status === 'fulfilled') courses.value = courseResult.value.records
  if (taskResult.status === 'fulfilled' && !isStudent.value) tasks.value = taskResult.value.records
  await load()
})
</script>

<template>
  <section class="teaching-page" data-test="teaching-dashboard-page">
    <header class="lab-page-header">
      <div>
        <p class="teaching-page__eyebrow">Teaching Command / Live</p>
        <h1>{{ isStudent ? '我的教学任务' : '教学总览' }}</h1>
        <p>{{ isStudent ? '聚焦你接下来要做的事：待完成、已完成和成绩查看。' : '汇总任务、提交、成绩、实验过程与资源使用。' }}</p>
      </div>
      <el-button v-if="!isStudent" type="primary" @click="router.push('/teaching/analytics')">进入深度分析</el-button>
    </header>

    <template v-if="isStudent">
      <div v-if="error" class="teaching-error">
        {{ error }}
        <el-button link @click="load">重试</el-button>
      </div>
      <div v-loading="loading" class="student-overview">
        <article v-for="item in studentCards" :key="item.label" class="student-overview-card" :class="`student-overview-card--${item.tone}`">
          <div>
            <p>{{ item.label }}</p>
            <strong>{{ item.value }}</strong>
            <span>{{ item.desc }}</span>
          </div>
          <el-button link type="primary" @click="router.push(item.path)">{{ item.action }}</el-button>
        </article>
      </div>
      <div class="student-grade-panel">
        <div class="teaching-panel__head">
          <div>
            <h2>我的成绩</h2>
            <p>展示已批阅并发布的实验报告成绩。</p>
          </div>
          <el-button link type="primary" @click="load">刷新成绩</el-button>
        </div>
        <div v-if="myGrades.length" class="student-grade-list">
          <article v-for="grade in myGrades" :key="grade.submissionId" class="student-grade-card">
            <div class="student-grade-card__main">
              <p>{{ grade.courseName }}</p>
              <h3>{{ grade.taskTitle }}</h3>
              <span>批阅老师：{{ grade.reviewerName || '-' }} · {{ formatDate(grade.reviewTime) }}</span>
              <small v-if="grade.comment">评语：{{ grade.comment }}</small>
            </div>
            <div class="student-grade-card__score">
              <strong>{{ grade.score }}</strong>
              <span>/ {{ grade.totalScore }}</span>
            </div>
          </article>
        </div>
        <el-empty v-else :image-size="88" description="暂无已发布成绩" />
      </div>
    </template>

    <template v-else>
      <SearchPanel @search="load" @reset="reset">
        <el-form-item label="课程">
          <el-select v-model="filters.courseId" clearable style="width: 190px">
            <el-option v-for="item in courses" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="任务">
          <el-select v-model="filters.taskId" clearable filterable style="width: 220px">
            <el-option v-for="item in tasks" :key="item.id" :label="item.title" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="日期范围">
          <el-date-picker v-model="filters.startTime" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" placeholder="开始" />
          <span style="margin: 0 8px">至</span>
          <el-date-picker v-model="filters.endTime" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" placeholder="结束" />
        </el-form-item>
      </SearchPanel>
      <div v-if="error" class="teaching-error">
        {{ error }}
        <el-button link @click="load">重试</el-button>
      </div>
      <div v-loading="loading">
        <div class="dashboard-metrics">
          <MetricCard v-for="item in teacherMetrics" :key="item.label" :metric="item" />
        </div>
        <div class="dashboard-charts">
          <div class="teaching-panel">
            <div class="teaching-panel__head"><h2>任务状态</h2></div>
            <TrendChart :data="points('taskStatus')" />
          </div>
          <div class="teaching-panel">
            <div class="teaching-panel__head"><h2>提交状态</h2></div>
            <TeachingAnalyticsChart title="提交状态" type="pie" :data="points('submissionStatus')" />
          </div>
          <div class="teaching-panel">
            <div class="teaching-panel__head"><h2>实验过程</h2></div>
            <TeachingAnalyticsChart title="过程状态" type="bar" :data="points('processStatus')" />
          </div>
        </div>
      </div>
    </template>
  </section>
</template>

<style scoped>
@import '../../styles/teaching.css';
.dashboard-metrics {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
}
.dashboard-charts {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}
.dashboard-charts > :last-child {
  grid-column: 1 / -1;
}
.student-overview {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}
.student-overview-card {
  border: 1px solid rgba(43, 118, 98, 0.12);
  border-radius: 18px;
  padding: 20px;
  background: #fff;
  box-shadow: 0 12px 28px rgba(39, 83, 69, 0.08);
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  gap: 14px;
}
.student-overview-card p {
  margin: 0 0 8px;
  color: #71817b;
}
.student-overview-card strong {
  display: block;
  font-size: 34px;
  color: #1f3b34;
  line-height: 1;
}
.student-overview-card span {
  display: block;
  margin-top: 10px;
  color: #71817b;
}
.student-overview-card--warn {
  background: linear-gradient(135deg, #fffaf0, #fff);
}
.student-overview-card--good {
  background: linear-gradient(135deg, #f1fff8, #fff);
}
.student-overview-card--neutral {
  background: linear-gradient(135deg, #f4f8ff, #fff);
}
.student-grade-panel {
  margin-top: 18px;
  border: 1px solid rgba(43, 118, 98, 0.12);
  border-radius: 18px;
  background: #fff;
  box-shadow: 0 12px 28px rgba(39, 83, 69, 0.08);
  padding: 18px;
}
.student-grade-list {
  display: grid;
  gap: 12px;
}
.student-grade-card {
  border: 1px solid rgba(43, 118, 98, 0.1);
  border-radius: 16px;
  padding: 16px;
  background: linear-gradient(135deg, #ffffff, #f8fffc);
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: center;
}
.student-grade-card__main {
  min-width: 0;
}
.student-grade-card__main p,
.student-grade-card__main h3 {
  margin: 0;
}
.student-grade-card__main p {
  color: #71817b;
  font-size: 13px;
}
.student-grade-card__main h3 {
  margin-top: 4px;
  color: #1f3b34;
  font-size: 17px;
}
.student-grade-card__main span,
.student-grade-card__main small {
  display: block;
  margin-top: 8px;
  color: #71817b;
  line-height: 1.45;
}
.student-grade-card__score {
  min-width: 92px;
  text-align: right;
  color: #2b7662;
}
.student-grade-card__score strong {
  font-size: 34px;
  line-height: 1;
}
.student-grade-card__score span {
  color: #71817b;
}
@media (max-width: 900px) {
  .dashboard-metrics,
  .dashboard-charts,
  .student-overview {
    grid-template-columns: 1fr;
  }
  .dashboard-charts > :last-child {
    grid-column: auto;
  }
  .student-grade-card {
    align-items: flex-start;
    flex-direction: column;
  }
  .student-grade-card__score {
    text-align: left;
  }
}
</style>
