<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { computed, onMounted, ref } from 'vue'
import { memberCApi } from '../api/modules'
import TrendChart from '../components/TrendChart.vue'
import { useAuthStore } from '../stores/auth'
import type { IotRealtime, TrendPoint } from '../types/api'
import { publishCurrentAiPageFacts } from '../utils/aiPageContext'

const auth = useAuthStore()
const roomCode = ref('LAB-B402')
const realtime = ref<IotRealtime>({ metrics: [] })
const history = ref<TrendPoint[]>([])
const loading = ref(false)
const submitLoading = ref(false)
const metricLabels: Record<string, string> = {
  temperature: '温度',
  humidity: '湿度',
  smoke: '烟雾',
  pm25: 'PM2.5',
  voc: 'VOC',
  power: '用电',
}
const canSimulateReading = computed(() => ['admin', 'manager', 'safety'].includes(auth.user?.userType ?? 'admin'))
const metrics = computed(() =>
  realtime.value.metrics.map((item) => [metricLabels[item.metric] ?? item.metric, `${item.value}${item.unit === 'C' ? '°C' : item.unit ?? ''}`]),
)

async function load() {
  loading.value = true
  try {
    const [realtimeResult, historyResult] = await Promise.all([memberCApi.iotRealtime(roomCode.value), memberCApi.iotHistory('temperature')])
    realtime.value = realtimeResult
    history.value = historyResult
    publishCurrentAiPageFacts({
      roomCode: roomCode.value,
      realtimeMetrics: realtimeResult.metrics.slice(0, 10).map(({ metric, value, unit, alarmFlag }) => ({ metric, value, unit, alarmFlag })),
      recentTrend: historyResult.slice(-7),
    })
    ElMessage.success('环境数据已刷新')
  } finally {
    loading.value = false
  }
}

async function simulateReading() {
  if (!canSimulateReading.value) {
    ElMessage.info('当前角色只能查看环境数据')
    return
  }
  submitLoading.value = true
  try {
    const value = Number((24 + Math.random() * 8).toFixed(1))
    const result = await memberCApi.createIotReading({
      deviceCode: 'IOT-B402-TEMP-01',
      metric: 'temperature',
      value,
      unit: 'C',
    })
    await load()
    ElMessage.success(result.alarmFlag ? '已上报异常读数，并触发安全事件' : `已上报温度读数 ${value}°C`)
  } catch (error) {
    const message = error instanceof Error ? error.message : '上报失败'
    ElMessage.error(message)
  } finally {
    submitLoading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div>
    <div class="lab-page-header">
      <div>
        <h1>实时环境看板</h1>
        <p>温湿度、烟雾、PM2.5、VOC 与用电趋势监测。</p>
      </div>
      <div style="display: flex; gap: 8px">
        <el-select v-model="roomCode" style="width: 180px" @change="load">
          <el-option label="物联网安全实验室B402" value="LAB-B402" />
        </el-select>
        <el-button :loading="loading" @click="load">刷新</el-button>
        <el-button v-if="canSimulateReading" type="primary" :loading="submitLoading" @click="simulateReading">模拟上报</el-button>
      </div>
    </div>

    <section v-loading="loading" class="lab-monitor-panel">
      <div class="lab-grid" style="grid-template-columns: repeat(6, minmax(0, 1fr))">
        <div v-for="[label, value] in metrics" :key="label">
          <p>{{ label }}</p>
          <strong>{{ value }}</strong>
        </div>
      </div>
      <TrendChart :data="history" dark />
    </section>
  </div>
</template>
