<script setup lang="ts">
import { Calendar, Location, Reading } from '@element-plus/icons-vue'
import type { TeachingTask } from '../../types/teaching'
import TeachingStatusTag from './TeachingStatusTag.vue'

defineProps<{ task: TeachingTask }>()
defineEmits<{ detail: [id: number] }>()
</script>

<template>
  <article class="teaching-task-card" data-test="teaching-task-card" @click="$emit('detail', task.id)">
    <div class="task-card__index">{{ task.courseCode || 'LAB' }}</div>
    <div class="task-card__body">
      <div class="task-card__heading"><div><span>{{ task.taskNo }}</span><h3>{{ task.title }}</h3></div><TeachingStatusTag :status="task.status" /></div>
      <p class="task-card__course"><el-icon><Reading /></el-icon>{{ task.courseName }}</p>
      <div class="task-card__meta"><span><el-icon><Calendar /></el-icon>{{ task.deadline }}</span><span><el-icon><Location /></el-icon>{{ task.roomName || '未指定实验室' }}</span></div>
    </div>
  </article>
</template>

<style scoped>
.teaching-task-card{display:grid;grid-template-columns:86px 1fr;min-height:154px;border:1px solid #dce5df;background:#fff;cursor:pointer;transition:.2s ease;overflow:hidden}.teaching-task-card:hover{border-color:#83a99b;transform:translateY(-2px);box-shadow:0 12px 26px rgba(29,72,58,.08)}.task-card__index{display:grid;place-items:center;background:#183f35;color:#d8eee5;font:700 13px/1.2 ui-monospace,monospace;letter-spacing:.08em}.task-card__body{padding:20px}.task-card__heading{display:flex;justify-content:space-between;gap:16px}.task-card__heading span{color:#75867f;font-size:12px;letter-spacing:.06em}.task-card__heading h3{margin:4px 0 0;color:#173f34;font-size:18px}.task-card__course{display:flex;align-items:center;gap:7px;color:#3e665a}.task-card__meta{display:flex;gap:20px;flex-wrap:wrap;color:#75867f;font-size:13px}.task-card__meta span{display:flex;align-items:center;gap:6px}@media(max-width:680px){.teaching-task-card{grid-template-columns:1fr}.task-card__index{min-height:34px}.task-card__heading{align-items:flex-start}}
</style>
