<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import SearchPanel from '../../components/SearchPanel.vue'
import TeachingAnalyticsChart from '../../components/teaching/TeachingAnalyticsChart.vue'
import { teachingApi } from '../../api/teaching'
import type {
  TeachingClass,
  TeachingCourse,
  TeachingOption,
  TeachingStatisticsEndpoint,
  TeachingStatisticsResult,
  TeachingTask,
} from '../../types/teaching'

const loading = ref(false)
const optionLoading = ref(false)
const error = ref('')
const results = reactive<Partial<Record<TeachingStatisticsEndpoint, TeachingStatisticsResult>>>({})
const courses = ref<TeachingCourse[]>([])
const classes = ref<TeachingClass[]>([])
const tasks = ref<TeachingTask[]>([])
const teachers = ref<TeachingOption[]>([])
const rooms = ref<TeachingOption[]>([])
const equipment = ref<TeachingOption[]>([])

const filters = reactive({
  courseId: undefined as number | undefined,
  classId: undefined as number | undefined,
  taskId: undefined as number | undefined,
  teacherId: undefined as number | undefined,
  roomId: undefined as number | undefined,
  equipmentId: undefined as number | undefined,
  startTime: '',
  endTime: '',
})

const endpoints: TeachingStatisticsEndpoint[] = ['tasks', 'submissions', 'scores', 'processes', 'resources']

const points = (endpoint: TeachingStatisticsEndpoint) =>
  (results[endpoint]?.series ?? []).map(({ label, value }) => ({
    label: label.replace(/^room:|^equipment:/, ''),
    value,
  }))

const resourcePoints = (kind: 'room' | 'equipment') =>
  (results.resources?.series ?? [])
    .filter((item) => item.label.startsWith(`${kind}:`))
    .map(({ label, value }) => ({
      label: label.replace(/^room:|^equipment:/, ''),
      value,
    }))

const courseLabel = (course: TeachingCourse) => `${course.courseCode} · ${course.name}`
const classLabel = (item: TeachingClass) => [item.grade, item.major, item.className].filter(Boolean).join(' · ')
const taskLabel = (task: TeachingTask) => `${task.taskNo} · ${task.title}`

async function loadOptions() {
  optionLoading.value = true
  try {
    const [courseResult, classResult, taskResult, teacherResult, roomResult, equipmentResult] = await Promise.allSettled([
      teachingApi.getCourses({ page: 1, size: 100 }),
      teachingApi.getClasses(),
      teachingApi.getTasks({ page: 1, size: 100 }),
      teachingApi.getTeachers(),
      teachingApi.getTeachingRooms(),
      teachingApi.getTeachingEquipment(),
    ])
    if (courseResult.status === 'fulfilled') courses.value = courseResult.value.records
    if (classResult.status === 'fulfilled') classes.value = classResult.value
    if (taskResult.status === 'fulfilled') tasks.value = taskResult.value.records
    if (teacherResult.status === 'fulfilled') teachers.value = teacherResult.value
    if (roomResult.status === 'fulfilled') rooms.value = roomResult.value
    if (equipmentResult.status === 'fulfilled') equipment.value = equipmentResult.value
  } finally {
    optionLoading.value = false
  }
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    const params = {
      ...filters,
      startTime: filters.startTime || undefined,
      endTime: filters.endTime || undefined,
    }
    const values = await Promise.all(endpoints.map((endpoint) => teachingApi.getStatistics(endpoint, params)))
    endpoints.forEach((endpoint, index) => {
      results[endpoint] = values[index]
    })
  } catch (e) {
    error.value = e instanceof Error ? e.message : '教学统计加载失败'
  } finally {
    loading.value = false
  }
}

function reset() {
  Object.assign(filters, {
    courseId: undefined,
    classId: undefined,
    taskId: undefined,
    teacherId: undefined,
    roomId: undefined,
    equipmentId: undefined,
    startTime: '',
    endTime: '',
  })
  load()
}

onMounted(async () => {
  await loadOptions()
  await load()
})
</script>

<template>
  <section class="teaching-page" data-test="teaching-analytics-page">
    <header class="lab-page-header">
      <div>
        <p class="teaching-page__eyebrow">Teaching Intelligence / Evidence</p>
        <h1>教学数据分析</h1>
        <p>筛选条件会提交到后端统计，图表只展示当前角色授权范围内的聚合结果。</p>
      </div>
    </header>

    <SearchPanel @search="load" @reset="reset">
      <el-form-item label="课程">
        <el-select
          v-model="filters.courseId"
          :loading="optionLoading"
          clearable
          filterable
          placeholder="全部课程"
          style="width: 220px"
        >
          <el-option v-for="course in courses" :key="course.id" :label="courseLabel(course)" :value="course.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="班级">
        <el-select
          v-model="filters.classId"
          :loading="optionLoading"
          clearable
          filterable
          placeholder="全部班级"
          style="width: 220px"
        >
          <el-option v-for="item in classes" :key="item.id" :label="classLabel(item)" :value="item.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="任务">
        <el-select
          v-model="filters.taskId"
          :loading="optionLoading"
          clearable
          filterable
          placeholder="全部任务"
          style="width: 240px"
        >
          <el-option v-for="task in tasks" :key="task.id" :label="taskLabel(task)" :value="task.id" />
        </el-select>
      </el-form-item>
      <el-form-item v-if="teachers.length" label="教师">
        <el-select
          v-model="filters.teacherId"
          :loading="optionLoading"
          clearable
          filterable
          placeholder="全部教师"
          style="width: 200px"
        >
          <el-option v-for="teacher in teachers" :key="teacher.id" :label="teacher.label" :value="teacher.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="实验室">
        <el-select
          v-model="filters.roomId"
          :loading="optionLoading"
          clearable
          filterable
          placeholder="全部实验室"
          style="width: 220px"
        >
          <el-option v-for="room in rooms" :key="room.id" :label="room.label" :value="room.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="设备">
        <el-select
          v-model="filters.equipmentId"
          :loading="optionLoading"
          clearable
          filterable
          placeholder="全部设备"
          style="width: 220px"
        >
          <el-option v-for="item in equipment" :key="item.id" :label="item.label" :value="item.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="日期">
        <el-date-picker v-model="filters.startTime" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" placeholder="开始时间" />
        <el-date-picker v-model="filters.endTime" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" placeholder="结束时间" />
      </el-form-item>
    </SearchPanel>

    <div v-if="error" class="teaching-error">
      {{ error }}
      <el-button link @click="load">重试</el-button>
    </div>

    <el-tabs v-loading="loading" class="teaching-analytics-tabs" type="border-card">
      <el-tab-pane label="任务分析">
        <TeachingAnalyticsChart title="任务状态" type="line" :data="points('tasks')" />
      </el-tab-pane>
      <el-tab-pane label="提交分析">
        <TeachingAnalyticsChart title="提交状态" type="pie" :data="points('submissions')" />
      </el-tab-pane>
      <el-tab-pane label="成绩分析">
        <TeachingAnalyticsChart title="成绩分布" type="bar" :data="points('scores')" />
      </el-tab-pane>
      <el-tab-pane label="实验过程分析">
        <TeachingAnalyticsChart title="实验过程" type="bar" :data="points('processes')" />
      </el-tab-pane>
      <el-tab-pane label="实验室资源分析">
        <TeachingAnalyticsChart title="实验室使用" type="bar" :data="resourcePoints('room')" />
      </el-tab-pane>
      <el-tab-pane label="设备使用分析">
        <TeachingAnalyticsChart title="设备使用" type="bar" :data="resourcePoints('equipment')" />
      </el-tab-pane>
    </el-tabs>
  </section>
</template>

<style scoped>
@import '../../styles/teaching.css';
.teaching-analytics-tabs {
  width: 100%;
  min-width: 0;
}
.teaching-analytics-tabs :deep(.el-tabs__content) {
  min-width: 0;
  padding: 20px;
  overflow: visible;
  background: #f8fbf9;
}
.teaching-analytics-tabs :deep(.el-tab-pane) {
  width: 100%;
  min-width: 0;
}
@media (max-width: 900px) {
  .teaching-analytics-tabs :deep(.el-tabs__content) {
    padding: 12px;
  }
}
</style>
