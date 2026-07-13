<script setup lang="ts">
import type { ProcessLog } from '../../types/teaching'
defineProps<{ logs: ProcessLog[] }>()
</script>

<template>
  <el-timeline v-if="logs.length" class="process-timeline">
    <el-timeline-item v-for="log in logs" :key="log.id" :timestamp="log.createdAt" placement="top">
      <strong>{{ log.actionType }}</strong><p>{{ log.content || '无补充说明' }}</p><small>{{ log.operatorName }}</small>
    </el-timeline-item>
  </el-timeline>
  <el-empty v-else description="暂无过程日志" :image-size="72" />
</template>

<style scoped>.process-timeline{padding-top:8px}.process-timeline p{margin:6px 0;color:var(--lab-text-muted,#64748b)}.process-timeline small{color:#82928d}</style>
