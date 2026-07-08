<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { memberCApi } from '../api/modules'
import type { ExperimentTask, PageResult } from '../types/api'

const loading = ref(false)
const tasks = ref<PageResult<ExperimentTask>>({ records: [], total: 0, page: 1, size: 10 })

async function load() {
  loading.value = true
  try {
    tasks.value = await memberCApi.experimentTasks()
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div>
    <div class="lab-page-header">
      <div>
        <h1>教学管理</h1>
        <p>课程、实验任务、学生提交和成绩评阅。</p>
      </div>
      <el-button type="primary">发布实验任务</el-button>
    </div>

    <el-card shadow="never">
      <el-table v-loading="loading" :data="tasks.records">
        <el-table-column prop="taskNo" label="任务编号" />
        <el-table-column prop="title" label="标题" />
        <el-table-column prop="courseName" label="课程" />
        <el-table-column prop="roomName" label="实验室" />
        <el-table-column prop="deadline" label="截止时间" />
        <el-table-column prop="status" label="状态" />
      </el-table>
    </el-card>
  </div>
</template>
