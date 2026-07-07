<script setup lang="ts">
import type { Metric } from '../types/api'

defineProps<{ metric: Metric }>()
</script>

<template>
  <el-card class="metric-card" shadow="never">
    <div class="metric-card__topline">
      <p>{{ metric.label }}</p>
      <span :class="`metric-card__dot tone-bg-${metric.tone}`" />
    </div>
    <strong>{{ metric.value }}</strong>
    <span class="metric-card__delta" :class="`tone-${metric.tone}`">{{ metric.delta }}</span>
  </el-card>
</template>
