<script setup lang="ts">
import TrendChart from '../components/TrendChart.vue'
import { trend } from '../mock/data'

const metrics = [
  ['温度', '24.8°C'],
  ['湿度', '47%'],
  ['烟雾', '正常'],
  ['PM2.5', '37'],
  ['VOC', '预警'],
  ['用电', '12.4kW'],
]
</script>

<template>
  <div>
    <div class="lab-page-header">
      <div>
        <h1>实时环境看板</h1>
        <p>温湿度、烟雾、PM2.5、VOC 与用电趋势监测。</p>
      </div>
      <el-select model-value="LAB-B402" style="width: 180px">
        <el-option label="物联网安全实验室B402" value="LAB-B402" />
      </el-select>
    </div>

    <section class="lab-monitor-panel">
      <div class="lab-grid" style="grid-template-columns: repeat(6, minmax(0, 1fr))">
        <div v-for="[label, value] in metrics" :key="label">
          <p>{{ label }}</p>
          <strong>{{ value }}</strong>
        </div>
      </div>
      <TrendChart :data="trend" dark />
    </section>
  </div>
</template>
