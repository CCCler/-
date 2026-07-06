<script setup lang="ts">
import TrendChart from '../components/TrendChart.vue'
import { trend } from '../mock/data'

const metrics = [
  ['娓╁害', '24.8掳C'],
  ['婀垮害', '47%'],
  ['鐑熼浘', '姝ｅ父'],
  ['PM2.5', '37'],
  ['VOC', '棰勮'],
  ['鐢ㄧ數', '12.4kW'],
]
</script>

<template>
  <div>
    <div class="lab-page-header">
      <div>
        <h1>瀹炴椂鐜鐪嬫澘</h1>
        <p>娓╂箍搴︺€佺儫闆俱€丳M2.5銆乂OC 涓庣敤鐢佃秼鍔跨洃娴嬨€?</p>
      </div>
      <el-select model-value="LAB-B402" style="width: 180px">
        <el-option label="鐗╄仈缃戝畨鍏ㄥ疄楠屽B402" value="LAB-B402" />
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
