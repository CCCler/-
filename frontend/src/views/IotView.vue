<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { memberCApi } from '../api/modules'
import TrendChart from '../components/TrendChart.vue'
import type { IotRealtime, TrendPoint } from '../types/api'

const roomCode = ref('LAB-B402')
const realtime = ref<IotRealtime>({ metrics: [] })
const history = ref<TrendPoint[]>([])
const loading = ref(false)
const metricLabels: Record<string, string> = {
  temperature: '温度',
  humidity: '湿度',
  smoke: '烟雾',
  pm25: 'PM2.5',
  voc: 'VOC',
  power: '用电',
}
const metrics = computed(() =>
  realtime.value.metrics.map((item) => [metricLabels[item.metric] ?? item.metric, `${item.value}${item.unit === 'C' ? '°C' : item.unit ?? ''}`]),
)

async function load() {
  loading.value = true
  try {
    const [realtimeResult, historyResult] = await Promise.all([memberCApi.iotRealtime(roomCode.value), memberCApi.iotHistory('temperature')])
    realtime.value = realtimeResult
    history.value = historyResult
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
        <h1>实时环境看板</h1>
        <p>温湿度、烟雾、PM2.5、VOC 与用电趋势监测。</p>
      </div>
      <el-select v-model="roomCode" style="width: 180px" @change="load">
        <el-option label="物联网安全实验室B402" value="LAB-B402" />
      </el-select>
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
