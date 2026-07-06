<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { dashboardApi } from '../api/modules'
import MetricCard from '../components/MetricCard.vue'
import TrendChart from '../components/TrendChart.vue'
import type { Metric, TrendPoint } from '../types/api'

const metrics = ref<Metric[]>([])
const trend = ref<TrendPoint[]>([])

onMounted(async () => {
  metrics.value = await dashboardApi.metrics()
  trend.value = await dashboardApi.trend()
})
</script>

<template>
  <div>
    <div class="lab-page-header">
      <div>
        <h1>运行工作台</h1>
        <p>设备、场地、安全、耗材与环境态势总览</p>
      </div>
    </div>

    <div class="lab-grid" style="grid-template-columns: repeat(4, minmax(0, 1fr))">
      <MetricCard v-for="metric in metrics" :key="metric.label" :metric="metric" />
    </div>

    <div class="lab-grid" style="grid-template-columns: 2fr 1fr; margin-top: 16px">
      <el-card shadow="never">
        <template #header>近 7 日预约与告警趋势</template>
        <TrendChart :data="trend" />
      </el-card>

      <el-card shadow="never">
        <template #header>待办事项</template>
        <h2 class="dashboard-section-title">待办事项</h2>
        <el-timeline>
          <el-timeline-item timestamp="09:30">设备借用审批 6 项</el-timeline-item>
          <el-timeline-item timestamp="10:10">场地预约审批 4 项</el-timeline-item>
          <el-timeline-item timestamp="11:05">安全整改复核 2 项</el-timeline-item>
        </el-timeline>
      </el-card>
    </div>
  </div>
</template>
