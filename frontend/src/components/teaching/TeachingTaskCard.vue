<script setup lang="ts">
import { ArrowRight, Calendar, Location, MagicStick, Reading } from '@element-plus/icons-vue'
import type { TeachingTask } from '../../types/teaching'
import TeachingStatusTag from './TeachingStatusTag.vue'

const props = defineProps<{ task: TeachingTask }>()
defineEmits<{ detail: [id: number] }>()

const formattedDeadline = props.task.deadline.replace('T', ' ').slice(0, 16)
</script>

<template>
  <article
    class="teaching-task-card"
    data-test="teaching-task-card"
    role="button"
    tabindex="0"
    :aria-label="`查看实验任务：${task.title}`"
    @click="$emit('detail', task.id)"
    @keydown.enter.prevent="$emit('detail', task.id)"
    @keydown.space.prevent="$emit('detail', task.id)"
  >
    <div class="task-card__layer task-card__layer--rear" data-test="task-card-layer" aria-hidden="true" />
    <div class="task-card__layer task-card__layer--middle" data-test="task-card-layer" aria-hidden="true" />
    <div class="task-card__surface">
      <div class="task-card__topline">
        <div class="task-card__identity">
          <span class="task-card__icon"><el-icon><MagicStick /></el-icon></span>
          <span class="task-card__number">{{ task.taskNo }}</span>
        </div>
        <TeachingStatusTag :status="task.status" />
      </div>
      <div class="task-card__body">
        <div>
          <p class="task-card__course"><el-icon><Reading /></el-icon>{{ task.courseCode || 'LAB' }} · {{ task.courseName }}</p>
          <h3>{{ task.title }}</h3>
        </div>
        <div class="task-card__meta">
          <span data-test="task-card-deadline"><el-icon><Calendar /></el-icon>{{ formattedDeadline }}</span>
          <span><el-icon><Location /></el-icon>{{ task.roomName || '未指定实验室' }}</span>
        </div>
      </div>
      <span class="task-card__detail">查看任务 <el-icon><ArrowRight /></el-icon></span>
    </div>
  </article>
</template>

<style scoped>
.teaching-task-card{position:relative;min-height:214px;margin:20px 4px 4px 20px;cursor:pointer;outline:none;isolation:isolate}.task-card__layer,.task-card__surface{position:absolute;inset:0;border:1px solid rgba(38,89,72,.16);border-radius:18px;background:rgba(255,255,255,.72);box-shadow:0 14px 38px rgba(33,73,61,.07);transition:transform .45s cubic-bezier(.2,.8,.2,1),border-color .3s ease,box-shadow .3s ease}.task-card__layer{pointer-events:none;backdrop-filter:blur(8px)}.task-card__layer--rear{z-index:0;transform:translate(-18px,-18px) rotate(-3.2deg);opacity:.44}.task-card__layer--middle{z-index:1;transform:translate(-9px,-9px) rotate(-1.6deg);opacity:.68}.task-card__surface{z-index:2;display:flex;flex-direction:column;overflow:hidden;background:linear-gradient(135deg,rgba(255,255,255,.98),rgba(245,250,247,.96));transform:rotate(-.35deg)}.task-card__surface::after{position:absolute;right:-32px;top:-45px;width:190px;height:190px;border-radius:50%;background:radial-gradient(circle,rgba(70,151,123,.12),transparent 67%);content:"";pointer-events:none}.teaching-task-card:hover .task-card__surface,.teaching-task-card:focus-visible .task-card__surface{transform:translate(8px,3px) rotate(0);border-color:rgba(39,115,95,.42);box-shadow:0 22px 46px rgba(29,72,58,.14)}.teaching-task-card:hover .task-card__layer--middle,.teaching-task-card:focus-visible .task-card__layer--middle{transform:translate(-13px,-12px) rotate(-2.6deg)}.teaching-task-card:hover .task-card__layer--rear,.teaching-task-card:focus-visible .task-card__layer--rear{transform:translate(-26px,-24px) rotate(-5deg)}.teaching-task-card:focus-visible .task-card__surface{outline:3px solid rgba(39,115,95,.2);outline-offset:3px}.task-card__topline{display:flex;align-items:center;justify-content:space-between;gap:12px;padding:16px 18px 12px;border-bottom:1px solid rgba(44,92,76,.1)}.task-card__identity{display:flex;align-items:center;gap:9px;min-width:0}.task-card__icon{display:grid;place-items:center;flex:0 0 auto;width:28px;height:28px;border-radius:50%;background:#1e5d4d;color:#e3f5ee;box-shadow:0 5px 12px rgba(30,93,77,.2)}.task-card__number{overflow:hidden;color:#527167;font:700 11px/1.2 ui-monospace,monospace;letter-spacing:.1em;text-overflow:ellipsis;white-space:nowrap}.task-card__body{position:relative;z-index:1;display:flex;flex:1;flex-direction:column;justify-content:space-between;gap:14px;padding:16px 18px 13px}.task-card__course{display:flex;align-items:center;gap:7px;margin:0 0 7px;color:#4a7869;font-size:12px}.task-card__body h3{display:-webkit-box;overflow:hidden;margin:0;color:#163e33;font-size:19px;line-height:1.4;letter-spacing:.01em;-webkit-box-orient:vertical;-webkit-line-clamp:2}.task-card__meta{display:grid;gap:6px;color:#74877f;font-size:12px}.task-card__meta span{display:flex;align-items:center;gap:7px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}.task-card__detail{position:absolute;right:17px;bottom:13px;z-index:3;display:flex;align-items:center;gap:4px;padding-left:28px;background:linear-gradient(90deg,transparent,#f7faf8 26%);color:#27735f;font-size:12px;font-weight:700;opacity:0;transform:translateX(-5px);transition:.25s ease}.teaching-task-card:hover .task-card__detail,.teaching-task-card:focus-visible .task-card__detail{opacity:1;transform:translateX(0)}
@media(max-width:680px){.teaching-task-card{min-height:220px;margin:16px 3px 3px 15px}.task-card__layer--rear{transform:translate(-13px,-13px) rotate(-2.4deg)}.task-card__layer--middle{transform:translate(-7px,-7px) rotate(-1.2deg)}.task-card__body h3{font-size:18px}.task-card__detail{display:none}}
@media(prefers-reduced-motion:reduce){.task-card__layer,.task-card__surface,.task-card__detail{transition:none}.teaching-task-card:hover .task-card__surface,.teaching-task-card:focus-visible .task-card__surface{transform:none}}
</style>
