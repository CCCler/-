<script setup lang="ts">
import MetricCard from '../components/MetricCard.vue'
import TrendChart from '../components/TrendChart.vue'
import { dashboardMetrics, trend } from '../mock/data'
</script>

<template>
  <div>
    <div class="lab-page-header">
      <div>
        <h1>鏁堣兘绠＄悊</h1>
        <p>璁惧鍒╃敤鐜囥€佸満鍦板埄鐢ㄧ巼銆佸畨鍏ㄩ棴鐜巼涓庡簱瀛橀璀︺€?</p>
      </div>
      <el-button type="primary">瀵煎嚭鎶ヨ〃</el-button>
    </div>

    <div class="lab-grid" style="grid-template-columns: repeat(4, minmax(0, 1fr))">
      <MetricCard v-for="metric in dashboardMetrics" :key="metric.label" :metric="metric" />
    </div>

    <div class="lab-monitor-panel" style="margin-top: 16px">
      <TrendChart :data="trend" dark />
    </div>
  </div>
</template>
