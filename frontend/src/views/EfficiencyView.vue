<script setup lang="ts">
import MetricCard from '../components/MetricCard.vue'
import TrendChart from '../components/TrendChart.vue'
import { dashboardMetrics, trend } from '../mock/data'
</script>

<template>
  <div>
    <div class="lab-page-header">
      <div>
        <h1>效能管理</h1>
        <p>设备利用率、场地利用率、安全闭环率与库存预警。</p>
      </div>
      <el-button type="primary">导出报表</el-button>
    </div>

    <div class="lab-grid" style="grid-template-columns: repeat(4, minmax(0, 1fr))">
      <MetricCard v-for="metric in dashboardMetrics" :key="metric.label" :metric="metric" />
    </div>

    <div class="lab-monitor-panel" style="margin-top: 16px">
      <TrendChart :data="trend" dark />
    </div>
  </div>
</template>
