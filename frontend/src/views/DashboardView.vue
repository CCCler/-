<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { onMounted, ref } from 'vue'
import { dashboardApi } from '../api/modules'
import MetricCard from '../components/MetricCard.vue'
import TrendChart from '../components/TrendChart.vue'
import type { Metric, TrendPoint } from '../types/api'

const metrics = ref<Metric[]>([])
const trend = ref<TrendPoint[]>([])
const liveStatus = [
  { label: '在线实验室', value: '12 / 14', tone: 'good' },
  { label: '高风险告警', value: '2', tone: 'risk' },
  { label: '今日用电', value: '284 kWh', tone: 'neutral' },
  { label: '巡检完成率', value: '91%', tone: 'good' },
]
const pendingItems = [
  ['09:30', '设备借用审批 6 项', 'equipment'],
  ['10:10', '场地预约审批 4 项', 'room'],
  ['11:05', '安全整改复核 2 项', 'safety'],
]

onMounted(async () => {
  metrics.value = await dashboardApi.metrics()
  trend.value = await dashboardApi.trend()
})

function exportBrief() {
  const lines = [
    '智慧实验室运行简报',
    '日期：2026-07-07',
    '',
    '核心指标：',
    ...metrics.value.map((item) => `${item.label}：${item.value}（${item.delta}）`),
    '',
    '待办流转：',
    ...pendingItems.map(([time, text]) => `${time} ${text}`),
  ]
  const blob = new Blob([lines.join('\n')], { type: 'text/plain;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = 'lab-brief-2026-07-07.txt'
  link.click()
  URL.revokeObjectURL(url)
  ElMessage.success('运行简报已生成')
}
</script>

<template>
  <div>
    <div class="lab-page-header">
      <div>
        <h1>运行工作台</h1>
        <p>面向实验中心的设备、场地、安全、耗材与环境态势总览</p>
      </div>
      <el-button type="primary" @click="exportBrief">生成运行简报</el-button>
    </div>

    <section class="dashboard-hero">
      <div>
        <p class="dashboard-hero__eyebrow">今日运行摘要</p>
        <h2>实验中心整体运行平稳，B402 需要重点关注 VOC 与用电波动。</h2>
      </div>
      <div class="dashboard-hero__meta">
        <span>2026-07-07</span>
        <strong>值班：实验室管理员</strong>
      </div>
    </section>

    <section class="dashboard-metrics">
      <MetricCard v-for="metric in metrics" :key="metric.label" :metric="metric" />
    </section>

    <section class="lab-monitor-panel dashboard-live">
      <div class="dashboard-live__head">
        <div>
          <p>实验室实时态势</p>
          <h2>环境监测与安全巡检</h2>
        </div>
        <el-tag effect="dark" type="success">在线同步</el-tag>
      </div>
      <div class="dashboard-live__grid">
        <div v-for="item in liveStatus" :key="item.label">
          <span>{{ item.label }}</span>
          <strong :class="`tone-${item.tone}`">{{ item.value }}</strong>
        </div>
      </div>
    </section>

    <div class="dashboard-lower">
      <el-card class="lab-card" shadow="never">
        <template #header>近 7 日预约与告警趋势</template>
        <TrendChart :data="trend" />
      </el-card>

      <el-card class="lab-card" shadow="never">
        <template #header>待办流转</template>
        <el-timeline>
          <el-timeline-item v-for="[time, text, type] in pendingItems" :key="text" :timestamp="time">
            <span class="dashboard-todo" :data-type="type">{{ text }}</span>
          </el-timeline-item>
        </el-timeline>
      </el-card>
    </div>
  </div>
</template>
