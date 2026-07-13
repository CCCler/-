<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { computed, onMounted, ref } from 'vue'
import { memberCApi } from '../api/modules'
import MetricCard from '../components/MetricCard.vue'
import TrendChart from '../components/TrendChart.vue'
import type { EfficiencyOverview, Metric, TrendPoint } from '../types/api'
import { publishCurrentAiPageFacts } from '../utils/aiPageContext'

const overview = ref<EfficiencyOverview>()
const trend = ref<TrendPoint[]>([])
const loading = ref(false)
const exportLoading = ref(false)
const metrics = computed<Metric[]>(() => {
  const summary = overview.value?.summary
  if (!summary) return []
  return [
    { label: '在线 IoT 设备', value: `${summary.onlineIotDeviceCount ?? 0}/${summary.iotDeviceCount ?? 0}`, delta: '环境监测', tone: 'good' },
    { label: '未关闭安全事件', value: summary.openSafetyEventCount ?? 0, delta: '安全闭环', tone: summary.openSafetyEventCount ? 'risk' : 'good' },
    { label: '待审批耗材', value: summary.pendingMaterialApplyCount ?? 0, delta: '领用申请', tone: summary.pendingMaterialApplyCount ? 'warn' : 'good' },
    { label: '活跃课程', value: summary.activeCourseCount ?? 0, delta: '教学运行', tone: 'neutral' },
  ]
})

async function load() {
  loading.value = true
  try {
    const [overviewResult, trendResult] = await Promise.all([memberCApi.efficiencyOverview(), memberCApi.efficiencyTrend()])
    overview.value = overviewResult
    trend.value = trendResult
    publishCurrentAiPageFacts({ summary: overviewResult.summary, snapshotDate: overviewResult.snapshotDate, trend: trendResult.slice(-12) })
  } finally {
    loading.value = false
  }
}

onMounted(load)

async function exportReport() {
  const summary = overview.value?.summary
  if (!summary) {
    ElMessage.warning('暂无可导出的效能数据')
    return
  }
  exportLoading.value = true
  try {
    await memberCApi.exportReport({
      reportType: 'efficiency',
      period: 'daily',
      date: overview.value?.snapshotDate,
    })
    ElMessage.success('效能报表已提交导出')
  } finally {
    exportLoading.value = false
  }
}
</script>

<template>
  <div>
    <div class="lab-page-header">
      <div>
        <h1>效能管理</h1>
        <p>设备利用率、场地利用率、安全闭环率与库存预警。</p>
      </div>
      <div style="display: flex; gap: 8px">
        <el-button :loading="loading" @click="load">刷新</el-button>
        <el-button class="efficiency-export-button" type="primary" :loading="exportLoading" @click="exportReport">导出报表</el-button>
      </div>
    </div>

    <div v-loading="loading" class="lab-grid" style="grid-template-columns: repeat(4, minmax(0, 1fr))">
      <MetricCard v-for="metric in metrics" :key="metric.label" :metric="metric" />
    </div>

    <div class="lab-monitor-panel" style="margin-top: 16px">
      <TrendChart :data="trend" dark />
    </div>
  </div>
</template>
