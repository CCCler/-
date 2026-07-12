<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import type { MonitorMetric, MonitorOverview } from '../../types/monitor'

interface Props {
  monitorOverview: MonitorOverview | null
  loading: boolean
}

interface SummaryItem {
  label: string
  value: string
  tone?: 'normal' | 'warning' | 'critical'
}

interface SummaryCard {
  id: string
  eyebrow: string
  title: string
  status?: string
  statusTone?: 'normal' | 'warning' | 'critical'
  items: SummaryItem[]
}

const props = defineProps<Props>()
const cardCount = 5
const cloneCount = 2
const currentIndex = ref(cloneCount)
const transitionEnabled = ref(true)
const hovered = ref(false)
let autoplayTimer: ReturnType<typeof setInterval> | undefined
let resetTimer: ReturnType<typeof setTimeout> | undefined
let transitionTimer: ReturnType<typeof setTimeout> | undefined

const metricMap = computed(() => new Map(
  (props.monitorOverview?.metrics ?? []).map(metric => [`${metric.metricCode}:${metric.dimensionKey}`, metric]),
))

function metric(code: string, dimensionKey = 'current'): MonitorMetric | undefined {
  return metricMap.value.get(`${code}:${dimensionKey}`)
}

function numberValue(code: string, dimensionKey = 'current'): number | undefined {
  return metric(code, dimensionKey)?.metricValue
}

function formatted(code: string, dimensionKey = 'current', decimals = 0): string {
  const item = metric(code, dimensionKey)
  if (item?.metricValue == null) return item?.metricText ?? '—'
  const suffix = item.unit === '%' ? '%' : ''
  const value = Number(item.metricValue)
  return `${Number.isInteger(value) ? value.toFixed(0) : value.toFixed(decimals)}${suffix}`
}

function duration(milliseconds: number | undefined): string {
  if (milliseconds == null) return '—'
  const hours = Math.floor(milliseconds / 3_600_000)
  if (hours < 24) return `${hours}h`
  const days = Math.floor(hours / 24)
  return `${days}d ${hours % 24}h`
}

function severityTone(value: number | undefined, severe = false): SummaryItem['tone'] {
  if (!value) return 'normal'
  return severe ? 'critical' : 'warning'
}

function firstMetric(candidates: Array<[string, string?]>): string {
  for (const [code, key = 'current'] of candidates) {
    const item = metric(code, key)
    if (item) return formatted(code, key)
  }
  return '—'
}

const cards = computed<SummaryCard[]>(() => {
  const deadlocks = numberValue('jvm.thread.deadlocked.count')
  const databaseUp = numberValue('database.ping.success', 'primary') ?? numberValue('database.ping.success')
  const activeAlerts = firstMetric([['alert.active.count'], ['monitor.alert.active.count']])
  const warningAlerts = firstMetric([['alert.severity.count', 'WARNING'], ['monitor.alert.warning.count']])
  const criticalAlerts = firstMetric([['alert.severity.count', 'CRITICAL'], ['monitor.alert.critical.count']])
  return [
    {
      id: 'resources', eyebrow: '01 / RUNTIME', title: '系统资源',
      items: [
        { label: 'CPU 使用率', value: formatted('system.cpu.usage.percent', 'current', 1) },
        { label: 'Memory 使用率', value: formatted('system.memory.usage.percent', 'current', 1) },
        { label: '系统负载', value: formatted('system.load.average', 'current', 2) },
        { label: '运行时间', value: duration(numberValue('process.uptime.ms')) },
      ],
    },
    {
      id: 'jvm', eyebrow: '02 / JAVA VM', title: 'JVM 状态',
      status: deadlocks === 0 ? '正常' : '异常', statusTone: deadlocks === 0 ? 'normal' : 'critical',
      items: [
        { label: 'Heap 使用率', value: formatted('jvm.heap.usage.percent', 'current', 1) },
        { label: '线程数量', value: formatted('jvm.thread.live.count') },
        { label: 'GC 次数', value: formatted('jvm.gc.collection.count') },
        { label: '死锁线程', value: formatted('jvm.thread.deadlocked.count'), tone: severityTone(deadlocks, true) },
      ],
    },
    {
      id: 'database', eyebrow: '03 / DATASOURCE', title: '数据库与连接池',
      status: databaseUp === 1 ? '正常' : '异常', statusTone: databaseUp === 1 ? 'normal' : 'critical',
      items: [
        { label: 'Database', value: databaseUp === 1 ? 'UP' : databaseUp === 0 ? 'DOWN' : '—', tone: databaseUp === 1 ? 'normal' : 'critical' },
        { label: 'Connection Pool', value: formatted('datasource.connections.capacity.usage.percent', 'primary', 1) },
        { label: 'Active', value: `${formatted('datasource.connections.active', 'primary')} / ${formatted('datasource.connections.max', 'primary')}` },
        { label: 'Awaiting', value: formatted('datasource.connections.awaiting', 'primary'), tone: severityTone(numberValue('datasource.connections.awaiting', 'primary')) },
      ],
    },
    {
      id: 'business', eyebrow: '04 / SERVICES', title: '业务健康',
      items: [
        { label: 'IoT 在线数量', value: formatted('business.iot.online.count') },
        { label: '环境异常', value: formatted('business.environment.alarm.count'), tone: severityTone(numberValue('business.environment.alarm.count')) },
        { label: '维修任务', value: formatted('business.maintenance.pending.count'), tone: severityTone(numberValue('business.maintenance.pending.count')) },
        { label: '疑似超期借用', value: formatted('business.borrow.overdue.candidate.count'), tone: severityTone(numberValue('business.borrow.overdue.candidate.count'), true) },
      ],
    },
    {
      id: 'alerts', eyebrow: '05 / ALERTS', title: '系统告警',
      items: [
        { label: '当前 ACTIVE 告警', value: activeAlerts, tone: activeAlerts !== '0' && activeAlerts !== '—' ? 'warning' : 'normal' },
        { label: 'WARNING 数量', value: warningAlerts, tone: warningAlerts !== '0' && warningAlerts !== '—' ? 'warning' : 'normal' },
        { label: 'CRITICAL 数量', value: criticalAlerts, tone: criticalAlerts !== '0' && criticalAlerts !== '—' ? 'critical' : 'normal' },
      ],
    },
  ]
})

const renderedCards = computed(() => [
  ...cards.value.slice(-cloneCount),
  ...cards.value,
  ...cards.value.slice(0, cloneCount),
])
const trackStyle = computed(() => ({
  transform: `translateX(calc(-1 * ${currentIndex.value} * (var(--card-width) + var(--card-gap))))`,
  transition: transitionEnabled.value ? 'transform 600ms ease-in-out' : 'none',
}))
const activeCard = computed(() => ((currentIndex.value - cloneCount) % cardCount + cardCount) % cardCount)

function normalizePosition(): void {
  if (currentIndex.value < cloneCount) currentIndex.value += cardCount
  if (currentIndex.value >= cloneCount + cardCount) currentIndex.value -= cardCount
}

function move(step: number): void {
  transitionEnabled.value = true
  currentIndex.value += step
  if (resetTimer) clearTimeout(resetTimer)
  resetTimer = setTimeout(() => {
    transitionEnabled.value = false
    normalizePosition()
    transitionTimer = setTimeout(() => { transitionEnabled.value = true }, 0)
  }, 600)
}

function startAutoplay(): void {
  if (autoplayTimer) clearInterval(autoplayTimer)
  autoplayTimer = setInterval(() => {
    if (!hovered.value) move(1)
  }, 4000)
}

function pauseAutoplay(): void {
  hovered.value = true
}

function resumeAutoplay(): void {
  hovered.value = false
  startAutoplay()
}

onMounted(startAutoplay)
onUnmounted(() => {
  if (autoplayTimer) clearInterval(autoplayTimer)
  if (resetTimer) clearTimeout(resetTimer)
  if (transitionTimer) clearTimeout(transitionTimer)
})
</script>

<template>
  <section class="summary-carousel" aria-label="运行总览监控指标">
    <div v-if="monitorOverview?.partial" class="partial-notice" role="status">
      <span class="notice-mark">!</span>
      <div><strong>部分监控指标暂不可用</strong><small>{{ monitorOverview.errors.join('；') || '采集服务返回了不完整数据' }}</small></div>
    </div>

    <div v-if="loading && !monitorOverview" class="skeleton-row" aria-label="监控指标加载中">
      <div v-for="item in 2" :key="item" class="summary-skeleton"><i/><i/><i/><i/></div>
    </div>

    <div
      v-else
      class="carousel-viewport"
      data-testid="carousel-viewport"
      @mouseenter="pauseAutoplay"
      @mouseleave="resumeAutoplay"
    >
      <div class="carousel-track" data-testid="carousel-track" :style="trackStyle">
        <article
          v-for="(card, index) in renderedCards"
          :key="`${card.id}-${index}`"
          :class="['summary-card', { active: index === currentIndex }]"
          :aria-hidden="index !== currentIndex"
        >
          <header>
            <div><span class="card-eyebrow">{{ card.eyebrow }}</span><h2>{{ card.title }}</h2></div>
            <span v-if="card.status" :class="['status-chip', card.statusTone]"><i/>{{ card.status }}</span>
          </header>
          <div class="metric-list">
            <div v-for="item in card.items" :key="item.label" class="metric-item">
              <span>{{ item.label }}</span><strong :class="item.tone">{{ item.value }}</strong>
            </div>
          </div>
          <footer><span>LIVE METRICS</span><i/></footer>
        </article>
      </div>
    </div>

    <nav v-if="!loading || monitorOverview" class="carousel-controls" aria-label="轮播控制">
      <div class="carousel-dots">
        <button v-for="cardIndex in cardCount" :key="cardIndex" :class="{ active: activeCard === cardIndex - 1 }" :aria-label="`查看第 ${cardIndex} 张卡片`" @click="move(cardIndex - 1 - activeCard)"/>
      </div>
      <div class="arrow-buttons"><button aria-label="上一张" @click="move(-1)">←</button><button aria-label="下一张" @click="move(1)">→</button></div>
    </nav>
  </section>
</template>

<style scoped>
.summary-carousel{--card-gap:18px;--card-width:calc((100% - var(--card-gap)) / 2);display:grid;gap:14px;margin:2px 0 24px}.carousel-viewport{overflow:hidden;margin:0 -18px;padding:10px 18px 18px}.carousel-track{display:flex;gap:var(--card-gap);will-change:transform}.summary-card{box-sizing:border-box;flex:0 0 var(--card-width);min-height:268px;padding:25px 27px 19px;border:1px solid #dfe9e6;border-radius:16px;background:#fff;box-shadow:0 8px 26px rgba(29,65,57,.07);opacity:.72;transform:scale(.975);transition:opacity 600ms ease,transform 600ms ease,box-shadow 600ms ease}.summary-card.active{opacity:1;transform:scale(1);box-shadow:0 18px 44px rgba(29,65,57,.12)}.summary-card header{display:flex;justify-content:space-between;align-items:flex-start;gap:16px}.card-eyebrow{font:700 10px/1.2 ui-monospace,SFMono-Regular,Consolas,monospace;letter-spacing:.17em;color:#75928a}.summary-card h2{margin:8px 0 0;font-family:"Noto Serif SC","Songti SC",serif;font-size:23px;letter-spacing:-.02em;color:#183b34}.status-chip{display:inline-flex;align-items:center;gap:7px;padding:6px 10px;border:1px solid #dce8e4;border-radius:999px;background:#f7faf9;font-size:12px;color:#617b74}.status-chip i{width:6px;height:6px;border-radius:50%;background:#91a49f}.status-chip.normal i{background:#2f9d73;box-shadow:0 0 0 3px #e2f3ed}.status-chip.critical i{background:#c95d55;box-shadow:0 0 0 3px #f8e7e5}.metric-list{display:grid;grid-template-columns:1fr 1fr;gap:18px 26px;margin-top:30px}.metric-item{min-width:0;padding-top:11px;border-top:1px solid #e8efed}.metric-item span{display:block;margin-bottom:7px;font-size:12px;color:#71857f}.metric-item strong{font:650 21px/1.15 "Aptos","Segoe UI",sans-serif;color:#1c4038}.metric-item strong.normal{color:#26845f}.metric-item strong.warning{color:#ad781d}.metric-item strong.critical{color:#bd514a}.summary-card footer{display:flex;align-items:center;gap:10px;margin-top:24px;font:700 9px/1 ui-monospace,monospace;letter-spacing:.18em;color:#9aaba6}.summary-card footer i{height:1px;flex:1;background:#e7eeec}.carousel-controls{display:flex;align-items:center;justify-content:space-between}.carousel-dots{display:flex;gap:7px}.carousel-dots button{width:7px;height:7px;padding:0;border:0;border-radius:99px;background:#cbd8d4;cursor:pointer;transition:width .3s ease,background .3s ease}.carousel-dots button.active{width:25px;background:#2d7464}.arrow-buttons{display:flex;gap:8px}.arrow-buttons button{width:34px;height:34px;border:1px solid #d6e2de;border-radius:50%;background:#fff;color:#315b51;cursor:pointer;transition:border-color .2s ease,transform .2s ease}.arrow-buttons button:hover{border-color:#73a89b;transform:translateY(-1px)}.partial-notice{display:flex;align-items:center;gap:11px;padding:11px 14px;border:1px solid #ead9ae;border-radius:12px;background:#fffaf0;color:#75591e}.partial-notice .notice-mark{display:grid;place-items:center;width:22px;height:22px;border-radius:50%;background:#d49a37;color:#fff;font-weight:800}.partial-notice div{display:flex;align-items:baseline;gap:10px}.partial-notice strong{font-size:13px}.partial-notice small{color:#92783e}.skeleton-row{display:grid;grid-template-columns:repeat(2,1fr);gap:var(--card-gap);padding:10px 0 18px}.summary-skeleton{display:grid;grid-template-columns:1fr 1fr;gap:22px;padding:26px;min-height:215px;border-radius:16px;background:#fff;border:1px solid #e2ebe8}.summary-skeleton i{height:54px;border-radius:9px;background:linear-gradient(90deg,#eef3f1 25%,#f7f9f8 50%,#eef3f1 75%);background-size:200% 100%;animation:skeleton 1.5s infinite}@keyframes skeleton{to{background-position:-200% 0}}@media(min-width:1700px){.summary-carousel{--card-width:calc((100% - var(--card-gap) * 1.2) / 2.2)}}@media(max-width:760px){.summary-carousel{--card-width:100%;--card-gap:12px}.carousel-viewport{margin:0 -10px;padding-inline:10px}.summary-card{min-height:282px;padding:23px 22px}.metric-list{gap:18px}.partial-notice div{display:grid;gap:3px}.skeleton-row{grid-template-columns:1fr}.summary-skeleton:nth-child(2){display:none}}@media(prefers-reduced-motion:reduce){.summary-card{transition:none}}
</style>
