<script setup lang="ts">
import { AlertTriangle, ArrowUpRight, BellRing, CheckCircle2, Clock3, Inbox, RefreshCcw } from '@lucide/vue'
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { workbenchApi } from '../../api/workbench'
import type { WorkbenchNotice, WorkbenchNoticeLevel, WorkbenchNoticeResponse } from '../../types/workbench'

const router = useRouter()
const loading = ref(true)
const error = ref('')
const response = ref<WorkbenchNoticeResponse | null>(null)

const summaryItems = computed(() => [
  { key: 'critical' as const, label: '紧急', value: response.value?.summary.critical ?? 0, icon: AlertTriangle },
  { key: 'warning' as const, label: '关注', value: response.value?.summary.warning ?? 0, icon: Clock3 },
  { key: 'info' as const, label: '进展', value: response.value?.summary.info ?? 0, icon: CheckCircle2 },
])

const levelMeta: Record<WorkbenchNoticeLevel, { label: string; icon: typeof AlertTriangle }> = {
  critical: { label: '紧急', icon: AlertTriangle },
  warning: { label: '需关注', icon: Clock3 },
  info: { label: '状态更新', icon: CheckCircle2 },
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    response.value = await workbenchApi.notices(8)
  } catch (cause) {
    error.value = cause instanceof Error ? cause.message : 'unknown error'
  } finally {
    loading.value = false
  }
}

function openNotice(notice: WorkbenchNotice) {
  if (notice.route) router.push(notice.route)
}

function formatTime(value: string | null) {
  if (!value) return ''
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  return new Intl.DateTimeFormat('zh-CN', {
    month: 'numeric', day: 'numeric', hour: '2-digit', minute: '2-digit', hour12: false,
  }).format(date)
}

onMounted(load)
</script>

<template>
  <section class="notice-panel" aria-labelledby="important-notice-title" aria-live="polite">
    <div class="notice-panel__glow" aria-hidden="true" />
    <header class="notice-panel__header">
      <div class="notice-panel__identity">
        <span class="notice-panel__signal"><BellRing :size="20" :stroke-width="1.8" /></span>
        <div>
          <p>PRIORITY SIGNALS / 实时聚合</p>
          <h2 id="important-notice-title">重要通知</h2>
        </div>
      </div>
      <div class="notice-panel__summary" aria-label="通知数量摘要">
        <span
          v-for="item in summaryItems"
          :key="item.key"
          :class="`is-${item.key}`"
          :data-testid="item.key === 'critical' ? 'notice-critical-count' : undefined"
        >
          <component :is="item.icon" :size="14" />
          {{ item.label }} <strong>{{ item.value }}</strong>
        </span>
      </div>
    </header>

    <div v-if="loading" class="notice-panel__loading" data-testid="notice-loading">
      <span v-for="item in 3" :key="item" class="notice-skeleton"><i /><b /><em /></span>
    </div>

    <div v-else-if="error" class="notice-panel__state is-error">
      <AlertTriangle :size="28" />
      <div><strong>重要通知暂时无法加载</strong><small>其他工作台功能不受影响</small></div>
      <button data-testid="notice-retry" type="button" @click="load"><RefreshCcw :size="15" />重新加载</button>
    </div>

    <div v-else-if="!response?.items.length" class="notice-panel__state is-empty">
      <Inbox :size="30" />
      <div><strong>当前没有需要重点关注的信息</strong><small>新的业务变化会在这里及时出现</small></div>
    </div>

    <div v-else class="notice-panel__list">
      <article
        v-for="notice in response.items"
        :key="notice.key"
        class="notice-item"
        :class="[`is-${notice.level}`, { 'is-overdue': notice.overdue }]"
        data-testid="notice-item"
      >
        <span class="notice-item__rail" aria-hidden="true" />
        <div class="notice-item__icon">
          <component :is="levelMeta[notice.level].icon" :size="18" :stroke-width="1.9" />
        </div>
        <div class="notice-item__body">
          <div class="notice-item__topline">
            <span>{{ levelMeta[notice.level].label }}</span>
            <time v-if="notice.dueAt">{{ notice.overdue ? '已逾期 · ' : '截至 ' }}{{ formatTime(notice.dueAt) }}</time>
            <time v-else>{{ formatTime(notice.occurredAt) }}</time>
          </div>
          <h3>{{ notice.title }}</h3>
          <p>{{ notice.content }}</p>
        </div>
        <button data-testid="notice-action" type="button" @click="openNotice(notice)">
          {{ notice.actionLabel }}<ArrowUpRight :size="15" />
        </button>
      </article>
    </div>
  </section>
</template>

<style scoped>
.notice-panel{--forest:#103d31;--mint:#dff4e9;position:relative;overflow:hidden;padding:20px;border:1px solid rgba(31,102,79,.18);border-radius:20px;background:linear-gradient(145deg,rgba(249,253,250,.98),rgba(237,247,241,.94));box-shadow:0 18px 50px rgba(20,62,49,.09);isolation:isolate}.notice-panel__glow{position:absolute;z-index:-1;right:-90px;top:-125px;width:330px;height:330px;border-radius:50%;background:radial-gradient(circle,rgba(55,151,117,.16),transparent 68%)}.notice-panel__header{display:flex;align-items:center;justify-content:space-between;gap:18px;margin-bottom:17px}.notice-panel__identity{display:flex;align-items:center;gap:12px}.notice-panel__signal{display:grid;place-items:center;width:42px;height:42px;border-radius:14px;background:var(--forest);color:#d9f6e9;box-shadow:0 9px 22px rgba(16,61,49,.22)}.notice-panel__identity p{margin:0 0 2px;color:#558074;font:800 9px/1.4 ui-monospace,SFMono-Regular,Consolas,monospace;letter-spacing:.13em}.notice-panel__identity h2{margin:0;color:#183c32;font:800 22px/1.15 Georgia,'Noto Serif SC',serif;letter-spacing:.02em}.notice-panel__summary{display:flex;gap:7px;flex-wrap:wrap;justify-content:flex-end}.notice-panel__summary span{display:flex;align-items:center;gap:5px;padding:6px 9px;border:1px solid rgba(49,106,87,.1);border-radius:999px;background:rgba(255,255,255,.7);color:#607a71;font-size:11px}.notice-panel__summary strong{color:#264d40;font-size:13px}.notice-panel__summary .is-critical{color:#a33b36}.notice-panel__summary .is-warning{color:#98691f}.notice-panel__summary .is-info{color:#27745c}.notice-panel__list{display:grid;gap:8px}.notice-item{position:relative;display:grid;grid-template-columns:auto minmax(0,1fr) auto;align-items:center;gap:12px;overflow:hidden;padding:13px 13px 13px 15px;border:1px solid rgba(44,93,77,.1);border-radius:14px;background:rgba(255,255,255,.76);transition:transform .2s ease,border-color .2s ease,box-shadow .2s ease}.notice-item:hover{transform:translateY(-1px);border-color:rgba(39,116,91,.28);box-shadow:0 9px 22px rgba(26,76,60,.08)}.notice-item__rail{position:absolute;left:0;inset-block:9px;width:3px;border-radius:0 4px 4px 0;background:#3c9578}.notice-item.is-warning .notice-item__rail{background:#d7a13e}.notice-item.is-critical .notice-item__rail{background:#d4534c;box-shadow:0 0 13px rgba(212,83,76,.4)}.notice-item__icon{display:grid;place-items:center;width:34px;height:34px;border-radius:11px;background:#e6f4ed;color:#287257}.notice-item.is-warning .notice-item__icon{background:#fff4dd;color:#a26b17}.notice-item.is-critical .notice-item__icon{background:#ffeae7;color:#b6403a}.notice-item__body{min-width:0}.notice-item__topline{display:flex;align-items:center;gap:8px;margin-bottom:3px;color:#7a8e86;font-size:10px}.notice-item__topline>span{font-weight:800;letter-spacing:.05em}.notice-item__topline time{overflow:hidden;text-overflow:ellipsis;white-space:nowrap}.notice-item.is-overdue .notice-item__topline time{color:#b6403a;font-weight:700}.notice-item h3{margin:0;color:#1b4437;font-size:14px;line-height:1.35}.notice-item p{overflow:hidden;margin:3px 0 0;color:#687d75;font-size:12px;line-height:1.45;text-overflow:ellipsis;white-space:nowrap}.notice-item button,.notice-panel__state button{display:flex;align-items:center;gap:4px;border:0;border-radius:10px;cursor:pointer;font:700 11px/1 inherit;transition:.2s ease}.notice-item button{padding:8px 10px;background:#e3f2eb;color:#22664f}.notice-item button:hover{background:var(--forest);color:white}.notice-panel__state{display:flex;align-items:center;justify-content:center;gap:12px;min-height:122px;border:1px dashed rgba(47,104,84,.2);border-radius:14px;color:#568074}.notice-panel__state div{display:grid;gap:3px}.notice-panel__state strong{color:#31594c;font-size:13px}.notice-panel__state small{color:#81958d}.notice-panel__state.is-error{color:#b54b45}.notice-panel__state button{margin-left:10px;padding:8px 10px;background:#edf5f1;color:#315f50}.notice-panel__loading{display:grid;gap:8px}.notice-skeleton{display:grid;grid-template-columns:34px 160px 1fr;gap:12px;align-items:center;height:61px;padding:0 13px;border-radius:14px;background:rgba(255,255,255,.55)}.notice-skeleton i,.notice-skeleton b,.notice-skeleton em{display:block;border-radius:8px;background:linear-gradient(90deg,#e5eee9,#f4f8f6,#e5eee9);background-size:220% 100%;animation:noticeShimmer 1.5s infinite}.notice-skeleton i{width:34px;height:34px}.notice-skeleton b{height:13px}.notice-skeleton em{height:9px}@keyframes noticeShimmer{to{background-position:-220% 0}}@media(max-width:760px){.notice-panel{padding:16px}.notice-panel__header{align-items:flex-start;flex-direction:column}.notice-panel__summary{justify-content:flex-start}.notice-item{grid-template-columns:auto minmax(0,1fr)}.notice-item button{grid-column:2;justify-self:start}.notice-skeleton{grid-template-columns:30px 1fr}.notice-skeleton em{display:none}}@media(prefers-reduced-motion:reduce){.notice-item,.notice-skeleton i,.notice-skeleton b,.notice-skeleton em{transition:none;animation:none}}
</style>
