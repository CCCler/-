<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { computed, onMounted, ref } from 'vue'
import { memberCApi } from '../api/modules'
import { useAuthStore } from '../stores/auth'
import type { ExperimentSubmission, ExperimentTask, PageResult } from '../types/api'
import { publishCurrentAiPageFacts } from '../utils/aiPageContext'

const auth = useAuthStore()
const loading = ref(false)
const submitLoading = ref(false)
const submissionVisible = ref(false)
const tasks = ref<PageResult<ExperimentTask>>({ records: [], total: 0, page: 1, size: 10 })
const submissions = ref<PageResult<ExperimentSubmission>>({ records: [], total: 0, page: 1, size: 10 })
const submissionForm = ref({
  taskId: 1,
  content: '已完成传感器数据采集、清洗和趋势分析。',
})
const userType = computed(() => auth.user?.userType ?? 'admin')
const canSubmitExperiment = computed(() => userType.value === 'student')
const pageSubtitle = computed(() =>
  canSubmitExperiment.value ? '学生端可查看实验任务并提交报告。' : '教师和管理员可查看实验任务与学生提交记录。',
)

async function load() {
  loading.value = true
  try {
    const [taskResult, submissionResult] = await Promise.all([memberCApi.experimentTasks(), memberCApi.experimentSubmissions()])
    tasks.value = taskResult
    submissions.value = submissionResult
    publishCurrentAiPageFacts({
      taskTotal: taskResult.total,
      submissionTotal: submissionResult.total,
      visibleTasks: taskResult.records.slice(0, 10).map(({ taskNo, title, courseName, roomName, deadline, status }) => ({ taskNo, title, courseName, roomName, deadline, status })),
      visibleSubmissions: submissionResult.records.slice(0, 10).map(({ taskTitle, status }) => ({ taskTitle, status })),
    })
  } finally {
    loading.value = false
  }
}

onMounted(load)

function openSubmission() {
  if (!canSubmitExperiment.value) {
    ElMessage.info('只有学生账号可以提交实验报告')
    return
  }
  submissionForm.value.taskId = tasks.value.records[0]?.id ?? 1
  submissionVisible.value = true
}

async function submitExperiment() {
  submitLoading.value = true
  try {
    await memberCApi.submitExperiment({
      taskId: submissionForm.value.taskId,
      content: submissionForm.value.content,
    })
    await load()
    submissionVisible.value = false
    ElMessage.success('实验提交已保存')
  } catch (error) {
    const message = error instanceof Error ? error.message : '提交失败'
    ElMessage.error(message)
  } finally {
    submitLoading.value = false
  }
}
</script>

<template>
  <div>
    <div class="lab-page-header">
      <div>
        <h1>教学管理</h1>
        <p>{{ pageSubtitle }}</p>
      </div>
      <el-button v-if="canSubmitExperiment" type="primary" @click="openSubmission">提交实验报告</el-button>
    </div>

    <el-card shadow="never">
      <template #header>实验任务</template>
      <el-table v-loading="loading" :data="tasks.records">
        <el-table-column prop="taskNo" label="任务编号" />
        <el-table-column prop="title" label="标题" />
        <el-table-column prop="courseName" label="课程" />
        <el-table-column prop="roomName" label="实验室" />
        <el-table-column prop="deadline" label="截止时间" />
        <el-table-column prop="status" label="状态" />
      </el-table>
    </el-card>

    <el-card shadow="never" style="margin-top: 16px">
      <template #header>提交记录</template>
      <el-table v-loading="loading" :data="submissions.records">
        <el-table-column prop="taskTitle" label="实验任务" min-width="180" />
        <el-table-column label="提交人" width="120">
          <template #default="{ row }">
            {{ row.studentName || '演示学生' }}
          </template>
        </el-table-column>
        <el-table-column prop="content" label="提交内容" min-width="220" show-overflow-tooltip />
        <el-table-column prop="status" label="状态" width="110" />
        <el-table-column prop="submittedAt" label="提交时间" width="180" />
      </el-table>
    </el-card>

    <el-dialog v-model="submissionVisible" title="提交实验报告" width="520px">
      <el-form label-position="top">
        <el-form-item label="实验任务">
          <el-select v-model="submissionForm.taskId" style="width: 100%">
            <el-option v-for="task in tasks.records" :key="task.id" :label="task.title" :value="task.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="提交内容">
          <el-input v-model="submissionForm.content" type="textarea" :rows="4" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="submissionVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="submitExperiment">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>
