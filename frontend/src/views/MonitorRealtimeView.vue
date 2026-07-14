<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { monitorApi } from '../api/monitor'
import TrendChart from '../components/TrendChart.vue'

const router = useRouter()
const route = useRoute()
const loading = ref(false)
const data = ref<Record<string, any>>({})
const filter = reactive<{ laboratoryId?: number; metricCode?: string; deviceStatus?: string; range: [Date, Date] | [] }>({ range: [] })
let timer: number | undefined
let summaryTimer: number | undefined
const summaryViewport = ref<HTMLElement>()
const summaryIndex = ref(0)

const SECTIONS = ['environment', 'devices', 'trends', 'efficiency', 'abnormal'] as const
const filterExpanded = ref(false)

function resetFilters() {
  filter.laboratoryId = undefined
  filter.metricCode = undefined
  filter.deviceStatus = undefined
  filter.range = []
  load()
}
const requestedSection = String(route.query.section ?? 'environment')
const activeSection = ref<string>(SECTIONS.includes(requestedSection as typeof SECTIONS[number]) ? requestedSection : 'environment')

const summaryCards = computed(() => {
  const s = data.value.summary ?? {}
  return [
    { label: '实验室总数', value: s.laboratoryTotal, icon: '楼', tone: 'blue' },
    { label: '正常实验室', value: s.normalLaboratoryCount, icon: '正', tone: 'green' },
    { label: '异常实验室', value: s.abnormalLaboratoryCount, icon: '异', tone: 'red' },
    { label: '在线设备', value: s.onlineDeviceCount, icon: '线', tone: 'cyan' },
    { label: '运行中设备', value: s.runningDeviceCount, icon: '▶', tone: 'purple' },
    { label: '故障设备', value: s.faultDeviceCount, icon: '⚠', tone: 'orange' },
    { label: '未关闭告警', value: s.openAlarmCount, icon: '◆', tone: 'rose' },
  ]
})
const carouselCards = computed(() => [...summaryCards.value, ...summaryCards.value])
const environmentTrend = computed(() => data.value.environment?.trend ?? [])
const deviceTrend = computed(() => data.value.devices?.trend ?? [])

async function load() {
  loading.value = true
  try {
    const params: Record<string, unknown> = {}
    if (filter.laboratoryId) params.laboratoryId = filter.laboratoryId
    if (filter.metricCode) params.metricCode = filter.metricCode
    if (filter.deviceStatus) params.deviceStatus = filter.deviceStatus
    if (filter.range.length === 2) { params.startTime = filter.range[0].toISOString(); params.endTime = filter.range[1].toISOString() }
    data.value = await monitorApi.realtimeOverview(params)
  } catch (error) { ElMessage.error(error instanceof Error ? error.message : '运行监控数据加载失败') }
  finally { loading.value = false }
}

function scrollTo(id: string) {
  activeSection.value = id
}
function advanceSummary() {
  const viewport = summaryViewport.value
  const card = viewport?.querySelector<HTMLElement>('.metric')
  if (!viewport || !card) return
  summaryIndex.value += 1
  viewport.scrollTo({ left: (card.offsetWidth + 14) * summaryIndex.value, behavior: 'smooth' })
  if (summaryIndex.value === summaryCards.value.length) window.setTimeout(() => { summaryIndex.value = 0; viewport.scrollTo({ left: 0, behavior: 'auto' }) }, 420)
}
function startSummaryCarousel() { window.clearInterval(summaryTimer); summaryTimer = window.setInterval(advanceSummary, 3000) }
function stopSummaryCarousel() { window.clearInterval(summaryTimer) }

onMounted(async () => {
  await load()
  timer = window.setInterval(load, 30000)
  startSummaryCarousel()
})
onBeforeUnmount(() => {
  window.clearInterval(timer)
  window.clearInterval(summaryTimer)
})
</script>

<template>
  <main v-loading="loading" class="realtime-page" :data-active-section="activeSection">
    <header class="page-header"><div><h1>实验室运行总览</h1><p>统一查看实验室环境、设备状态、运行效能和当前异常，数据来自真实后端与数据库。</p></div><span>最后更新：{{ data.updateTime ?? '暂无数据' }}</span></header>
    <section class="filter-bar" :class="{ 'filter-bar--expanded': filterExpanded }">
      <div class="filter-bar__toggle" @click="filterExpanded = !filterExpanded">
        <span>🔍 筛选条件</span>
        <span class="filter-bar__arrow" :class="{ 'is-open': filterExpanded }">▾</span>
      </div>
      <div class="filter-bar__body">
        <div class="filter-bar__controls">
          <el-select v-model="filter.laboratoryId" clearable placeholder="选择实验室" size="default"><el-option v-for="lab in data.laboratories ?? []" :key="lab.id" :label="`${lab.room_code} ${lab.name}`" :value="lab.id" /></el-select>
          <el-date-picker v-model="filter.range" type="datetimerange" start-placeholder="开始" end-placeholder="结束" size="default" />
          <el-select v-model="filter.deviceStatus" clearable placeholder="设备状态" size="default"><el-option v-for="s in ['RUNNING','IDLE','FAULT','MAINTENANCE','OFFLINE']" :key="s" :label="s" :value="s" /></el-select>
          <el-select v-model="filter.metricCode" clearable placeholder="监测指标" size="default"><el-option v-for="m in data.metrics ?? []" :key="m.metric_code" :label="m.metric_name" :value="m.metric_code" /></el-select>
        </div>
        <div class="filter-bar__actions">
          <el-button @click="resetFilters" text>重置</el-button>
          <el-button type="primary" @click="load">刷新数据</el-button>
        </div>
      </div>
    </section>

    <nav class="section-nav" aria-label="实验室运行总览功能">
      <button type="button" :class="{active:activeSection==='environment'}" @click="scrollTo('environment')">环境状态</button>
      <button type="button" :class="{active:activeSection==='devices'}" @click="scrollTo('devices')">设备状态</button>
      <button type="button" :class="{active:activeSection==='trends'}" @click="scrollTo('trends')">实时趋势</button>
      <button type="button" :class="{active:activeSection==='efficiency'}" @click="scrollTo('efficiency')">效能概览</button>
      <button type="button" :class="{active:activeSection==='abnormal'}" @click="scrollTo('abnormal')">异常与告警</button>
    </nav>
    <section class="summary-carousel" aria-label="运行状态摘要" @mouseenter="stopSummaryCarousel" @mouseleave="startSummaryCarousel">
      <div ref="summaryViewport" class="summary-carousel__viewport"><div class="summary-carousel__track">
        <article v-for="(card, index) in carouselCards" :key="`${card.label}-${index}`" class="lab-monitor-panel metric" :class="`metric--${card.tone}`" role="group" aria-roledescription="slide">
          <div class="metric__head"><span>{{ card.label }}</span><i>{{ card.icon }}</i></div><strong>{{ card.value ?? 0 }}</strong><small>实时数据</small>
        </article>
      </div></div>
    </section>

    <section id="environment" class="lab-monitor-panel panel"><h2>环境状态</h2><div class="table-viewport"><el-table v-if="data.environment?.items?.length" :data="data.environment.items" max-height="390"><el-table-column prop="room_code" label="实验室编号"/><el-table-column prop="laboratory_name" label="实验室"/><el-table-column prop="metric_name" label="指标"/><el-table-column prop="metric_value" label="当前值"><template #default="s">{{ s.row.metric_value ?? '暂无数据' }} {{ s.row.metric_unit ?? '' }}</template></el-table-column><el-table-column prop="data_status" label="状态"><template #default="s"><el-tag :type="s.row.data_status==='NORMAL'?'success':s.row.data_status==='WARNING'?'warning':s.row.data_status==='ALARM'?'danger':'info'">{{ s.row.data_status }}</el-tag></template></el-table-column><el-table-column prop="alarm_count" label="当前告警"/><el-table-column prop="last_report_time" label="最后上报" min-width="180"/></el-table><el-empty v-else description="暂无环境监测点数据"/></div></section>

    <section id="devices" class="lab-monitor-panel panel"><h2>设备状态</h2><div class="table-viewport"><el-table v-if="data.devices?.items?.length" :data="data.devices.items" max-height="390"><el-table-column prop="asset_no" label="设备编号"/><el-table-column prop="device_name" label="设备"/><el-table-column prop="laboratory_name" label="实验室"/><el-table-column prop="asset_status" label="资产状态"/><el-table-column prop="runtime_status" label="运行状态"/><el-table-column prop="health_score" label="健康度"><template #default="s">{{ s.row.health_score ?? '暂无数据' }}</template></el-table-column><el-table-column prop="today_runtime_seconds" label="今日运行(秒)"/><el-table-column prop="alarm_count" label="当前告警"/><el-table-column label="操作" width="220"><template #default="s"><el-button link @click="router.push(`/equipment?id=${s.row.id}`)">设备详情</el-button><el-button link @click="router.push(`/monitor/alarms?deviceId=${s.row.id}`)">告警记录</el-button></template></el-table-column></el-table><el-empty v-else description="暂无设备运行数据"/></div></section>

    <section id="trends" class="trend-grid"><article class="lab-monitor-panel panel"><h2>环境趋势</h2><TrendChart :data="environmentTrend"/><el-empty v-if="!environmentTrend.length" description="所选时间段暂无历史数据"/></article><article class="lab-monitor-panel panel"><h2>设备运行趋势</h2><TrendChart :data="deviceTrend"/><el-empty v-if="!deviceTrend.length" description="所选时间段暂无运行记录"/></article></section>

    <section id="efficiency" class="lab-monitor-panel panel"><div class="panel-title"><h2>效能概览</h2><el-button @click="router.push('/monitor/efficiency/detail')">查看完整分析</el-button></div><div class="efficiency-cards"><article><span>实验室平均利用率</span><strong>{{ data.efficiency?.laboratoryAverage ?? 0 }}%</strong></article><article><span>设备平均利用率</span><strong>{{ data.efficiency?.deviceAverage ?? 0 }}%</strong></article><article><span>预约履约率</span><strong>{{ data.efficiency?.reservationFulfillmentRate ?? 0 }}%</strong></article></div><div class="ranking-grid"><div class="table-viewport"><el-table v-if="data.efficiency?.laboratoryRanking?.length" :data="data.efficiency.laboratoryRanking"><el-table-column prop="name" label="实验室利用率排行"/><el-table-column prop="value" label="利用率(%)"/></el-table><el-empty v-else description="暂无实验室效能数据"/></div><div class="table-viewport"><el-table v-if="data.efficiency?.deviceRanking?.length" :data="data.efficiency.deviceRanking"><el-table-column prop="name" label="设备利用率排行"/><el-table-column prop="value" label="利用率(%)"/></el-table><el-empty v-else description="暂无设备效能数据"/></div></div></section>

    <section id="abnormal" class="lab-monitor-panel panel"><h2>异常与告警</h2><div class="table-viewport"><el-table v-if="data.abnormal?.items?.length" :data="data.abnormal.items"><el-table-column prop="abnormal_type" label="异常类型"/><el-table-column prop="source_name" label="来源对象"/><el-table-column prop="laboratory_name" label="实验室"/><el-table-column prop="status" label="状态"/><el-table-column prop="occurred_time" label="发生时间"/><el-table-column prop="alarm_level" label="告警级别"/><el-table-column label="操作"><template #default="s"><el-button link @click="router.push(`/monitor/alarms?id=${s.row.id}`)">查看告警</el-button></template></el-table-column></el-table><el-empty v-else description="当前无未处理异常"/></div></section>

  </main>
</template>

<style scoped>
.realtime-page { display: grid; gap: 18px; position: relative; width: 100%; min-width: 0; max-width: 100%; overflow-x: clip; }
.realtime-page > * { min-width: 0; max-width: 100%; box-sizing: border-box; }
.page-header, .panel-title { display: flex; justify-content: space-between; align-items: center; }
/* ===== Filter Bar ===== */
.filter-bar {
  background: linear-gradient(135deg, rgba(38, 124, 104, 0.12), rgba(26, 96, 80, 0.06));
  border: 1px solid var(--lab-monitor-line);
  border-radius: 10px;
  overflow: hidden;
}
.filter-bar__toggle {
  display: none;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  cursor: pointer;
  font-size: 14px;
  color: #8fb8ad;
  user-select: none;
}
.filter-bar__arrow {
  transition: transform 0.25s;
  font-size: 12px;
}
.filter-bar__arrow.is-open { transform: rotate(180deg); }

.filter-bar__body {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 12px 16px;
  flex-wrap: wrap;
}
.filter-bar__controls {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  flex: 1;
}
.filter-bar__controls > * {
  min-width: 0;
  width: 170px;
}
.filter-bar__controls .el-date-editor {
  width: 260px;
}
.filter-bar__actions {
  display: flex;
  gap: 8px;
  flex-shrink: 0;
}

@media (max-width: 900px) {
  .filter-bar__toggle { display: flex; }
  .filter-bar__body { display: none; }
  .filter-bar--expanded .filter-bar__body { display: flex; }
  .filter-bar__controls > * { width: 100%; }
  .filter-bar__controls .el-date-editor { width: 100%; }
  .filter-bar__actions { width: 100%; justify-content: flex-end; }
}

/* ===== Section Nav ===== */
.section-nav {
  display: flex;
  gap: 8px;
  width: max-content;
  max-width: 100%;
  padding: 5px;
  overflow-x: auto;
  border: 1px solid rgba(15,118,110,.14);
  border-radius: 12px;
  background: #eef7f4;
}
.section-nav button{min-width:124px;padding:9px 16px;border:0;border-radius:9px;background:transparent;color:#526b65;font:inherit;font-weight:600;white-space:nowrap;cursor:pointer;transition:.2s ease}.section-nav button:hover{color:#0f766e}.section-nav button.active{background:#fff;color:#0f766e;box-shadow:0 4px 12px rgba(15,23,42,.08)}
.realtime-page #environment,.realtime-page #devices,.realtime-page #trends,.realtime-page #efficiency,.realtime-page #abnormal{display:none}.realtime-page[data-active-section="environment"] #environment,.realtime-page[data-active-section="devices"] #devices,.realtime-page[data-active-section="trends"] #trends,.realtime-page[data-active-section="efficiency"] #efficiency,.realtime-page[data-active-section="abnormal"] #abnormal{display:grid}.realtime-page[data-active-section="environment"] #environment,.realtime-page[data-active-section="devices"] #devices,.realtime-page[data-active-section="efficiency"] #efficiency,.realtime-page[data-active-section="abnormal"] #abnormal{display:block}

/* ===== Summary ===== */
.summary-carousel { width: 100%; min-width: 0; max-width: 100%; overflow: hidden; contain: inline-size; }
.summary-carousel__viewport { width: 100%; min-width: 0; max-width: 100%; overflow: hidden; scroll-behavior: smooth; }
.summary-carousel__track { display: flex; gap: 14px; width: max-content; padding: 2px; }
.metric { flex: 0 0 clamp(150px, 14vw, 230px); min-width: 150px; max-width: 230px; padding: 18px; position: relative; overflow: hidden; border: 1px solid #dce5e2; border-top: 3px solid var(--metric-color); background: #ffffff; color: var(--lab-ink); box-shadow: 0 6px 18px rgba(31, 72, 63, 0.06); }
.metric::after { display: none; }
.metric__head { display: flex; align-items: center; justify-content: space-between; color: var(--el-text-color-secondary); }
.metric__head i { display: grid; place-items: center; width: 30px; height: 30px; border-radius: 9px; background: color-mix(in srgb, var(--metric-color) 14%, transparent); color: var(--metric-color); font-style: normal; font-weight: 700; }
.metric strong { display: block; font-size: 30px; margin-top: 8px; color: var(--metric-color); }
.metric small { color: var(--el-text-color-placeholder); }
.metric--blue,.metric--green,.metric--red,.metric--cyan,.metric--purple,.metric--orange,.metric--rose { --metric-color: #267c68; }
.metric--red .metric__head i,.metric--orange .metric__head i { color: #b64b3c; background: rgba(182,75,60,.12); }
.metric--rose .metric__head i { color: #c9892b; background: rgba(201,137,43,.14); }

/* ===== Panels ===== */
.panel { width: 100%; min-width: 0; max-width: 100%; padding: 20px; overflow: hidden; scroll-margin-top: 60px; box-sizing: border-box; }
.trend-grid, .ranking-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 18px; min-width: 0; max-width: 100%; }
.trend-grid > *, .ranking-grid > * { min-width: 0; max-width: 100%; }
.table-viewport { width: 100%; min-width: 0; max-width: 100%; overflow-x: auto; }
.table-viewport :deep(.el-table) { width: 100% !important; max-width: 100%; }
.efficiency-cards { display: grid; grid-template-columns: repeat(3, 1fr); gap: 12px; margin: 16px 0; }
.efficiency-cards article { padding: 16px; background: #f4f8f7; border-radius: 8px; }
.efficiency-cards strong { display: block; font-size: 24px; margin-top: 8px; }

/* ===== Back to Top ===== */
.back-top-btn {
  position: fixed;
  bottom: 32px;
  right: 32px;
  z-index: 200;
  width: 44px;
  height: 44px;
  border-radius: 50%;
  border: 1px solid var(--el-border-color);
  background: var(--el-bg-color);
  color: var(--el-color-primary);
  font-size: 22px;
  cursor: pointer;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.12);
  display: flex;
  align-items: center;
  justify-content: center;
  transition: transform 0.2s, box-shadow 0.2s;
}
.back-top-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.18);
}
.back-top-fade-enter-active, .back-top-fade-leave-active { transition: opacity 0.3s, transform 0.3s; }
.back-top-fade-enter-from, .back-top-fade-leave-to { opacity: 0; transform: translateY(10px); }

@media (max-width: 900px) {
  .metric { flex-basis: calc((100vw - 70px) / 4); }
  .trend-grid, .ranking-grid { grid-template-columns: 1fr; }
  .page-header { align-items: flex-start; flex-direction: column; }
  .back-top-btn { bottom: 20px; right: 16px; }
}
</style>
