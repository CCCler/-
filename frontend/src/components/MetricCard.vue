<script setup lang="ts">
import type { Metric } from '../types/api'

defineProps<{ metric: Metric }>()
</script>

<template>
  <el-card class="metric-card" shadow="never">
    <p>{{ metric.label }}</p>
    <strong>{{ metric.value }}</strong>
    <span :class="`tone-${metric.tone}`">{{ metric.delta }}</span>
  </el-card>
</template>
