<script setup lang="ts">
import * as echarts from 'echarts'
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { monitorApi } from '../api/monitor'
import type { EnergyAbnormalRecord, EnergyRankingRecord, EnergyRealtimeRecord } from '../api/monitor'
import { useMonitorSocket } from '../composables/useMonitorSocket'

interface NormalizedEnergyRecord {
  id: string
  name: string
  value: number
  unit: string
  time: string
  abnormalReason: string
  source: EnergyRankingRecord
}

const loading = ref(false)
const errorMessage = ref('')
const realtime = ref<EnergyRealtimeRecord[]>([])
const ranking = ref<EnergyRankingRecord[]>([])
const abnormal = ref<EnergyAbnormalRecord[]>([])
const refreshTime = ref('')
const chartEl = ref<HTMLElement>()
let chart: echarts.ECharts | undefined
let resizeObserver: ResizeObserver | undefined
let requestSequence = 0

function toFiniteNumber(value: unknown): number | null {
  if (value === null || value === undefined || value === '') return null
  const parsed = typeof value === 'number' ? value : Number(value)
  return Number.isFinite(parsed) ? parsed : null
}

function getEnergyValue(record: EnergyRankingRecord): number | null {
  const value = toFiniteNumber(record.total_consume)
  // 能源消耗量在当前业务模型中不应为负数；仅过滤图表派生数据，不修改接口原始记录。
  return value !== null && value >= 0 ? value : null
}

function formatEnergyUnit(unit: unknown): string {
  return typeof unit === 'string' && unit.trim() ? unit.trim() : ''
}

function getCategoryName(record: EnergyRankingRecord, index: number): string {
  const candidates = [record.target_name, record.name, record.device_name, record.laboratory_name]
  const name = candidates.find(value => typeof value === 'string' && value.trim())
  if (typeof name === 'string') return name.trim()
  if (record.target_id !== null && record.target_id !== undefined && String(record.target_id).trim()) {
    return `实验室 ${String(record.target_id).trim()}`
  }
  return `记录 ${index + 1}`
}

function formatEnergy(value: number | null, unit = ''): string {
  if (value === null || !Number.isFinite(value)) return '--'
  const formatted = new Intl.NumberFormat('zh-CN', { maximumFractionDigits: 2 }).format(value)
  return unit ? `${formatted} ${unit}` : formatted
}

function formatRecordTime(value: unknown): string {
  if (typeof value !== 'string' || !value.trim()) return ''
  const parsed = new Date(value.replace(' ', 'T'))
  if (Number.isNaN(parsed.getTime())) return value
  return new Intl.DateTimeFormat('zh-CN', {
    month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit', second: '2-digit', hour12: false,
  }).format(parsed)
}

function escapeHtml(value: unknown): string {
  return String(value ?? '').replace(/[&<>'"]/g, char => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', "'": '&#39;', '"': '&quot;' })[char] ?? char)
}

function findRealtime(record: EnergyRankingRecord): EnergyRealtimeRecord | undefined {
  return realtime.value.find(item => String(item.laboratory_id ?? '') === String(record.target_id ?? ''))
}

function findAbnormal(record: EnergyRankingRecord): EnergyAbnormalRecord | undefined {
  return abnormal.value.find(item => String(item.laboratory_id ?? '') === String(record.target_id ?? ''))
}

function normalizeEnergyRecords(records: EnergyRankingRecord[]): NormalizedEnergyRecord[] {
  const seenIds = new Set<string>()
  return records.flatMap((record, index) => {
    const value = getEnergyValue(record)
    if (value === null) return []
    const id = record.target_id === null || record.target_id === undefined ? `index-${index}` : `target-${record.target_id}`
    if (record.target_id !== null && record.target_id !== undefined && seenIds.has(id)) return []
    seenIds.add(id)
    const current = findRealtime(record)
    const issue = findAbnormal(record)
    return [{
      id,
      name: getCategoryName(record, index),
      value,
      unit: formatEnergyUnit(record.unit ?? current?.unit),
      time: String(record.collect_time ?? current?.collect_time ?? ''),
      abnormalReason: String(issue?.abnormal_type ?? ''),
      source: record,
    }]
  }).sort((a, b) => b.value - a.value)
}

const chartRecords = computed(() => normalizeEnergyRecords(ranking.value))
const energyUnit = computed(() => chartRecords.value.find(item => item.unit)?.unit ?? '')
const latestCollectionTime = computed(() => {
  const values = realtime.value.map(item => item.collect_time).filter((value): value is string => Boolean(value))
  return values.sort((a, b) => new Date(b.replace(' ', 'T')).getTime() - new Date(a.replace(' ', 'T')).getTime())[0] ?? ''
})
const updateLabel = computed(() => latestCollectionTime.value
  ? `数据时间 ${formatRecordTime(latestCollectionTime.value)}`
  : refreshTime.value ? `刷新时间 ${formatRecordTime(refreshTime.value)}` : '--')

const energyStatistics = computed(() => {
  const values = chartRecords.value.map(item => item.value)
  if (!values.length) return { total: null, average: null, maximum: null, maximumName: '', records: 0 }
  const total = values.reduce((sum, value) => sum + value, 0)
  return {
    total,
    average: total / values.length,
    maximum: values[0],
    maximumName: chartRecords.value[0]?.name ?? '',
    records: abnormal.value.length,
  }
})

function compactNumber(value: number): string {
  return new Intl.NumberFormat('zh-CN', { notation: value >= 10000 ? 'compact' : 'standard', maximumFractionDigits: 1 }).format(value)
}

function buildChartOption(records: NormalizedEnergyRecord[]): echarts.EChartsOption {
  const rotate = records.length > 6 ? 30 : 0
  const reduceMotion = window.matchMedia?.('(prefers-reduced-motion: reduce)').matches ?? false
  const maxValue = Math.max(...records.map(item => item.value))
  return {
    backgroundColor: 'transparent',
    animation: !reduceMotion,
    animationDuration: 650,
    animationEasing: 'cubicOut',
    grid: { top: 58, right: 30, bottom: rotate ? 92 : 62, left: 64, containLabel: true },
    tooltip: {
      trigger: 'axis',
      backgroundColor: 'rgba(255,255,255,.98)',
      borderColor: 'rgba(15,118,110,.18)',
      borderWidth: 1,
      padding: 12,
      textStyle: { color: '#334155', fontSize: 13 },
      extraCssText: 'border-radius:12px;box-shadow:0 12px 28px rgba(15,23,42,.12);',
      axisPointer: { type: 'shadow', shadowStyle: { color: 'rgba(15,118,110,.05)' } },
      formatter: params => {
        const first = Array.isArray(params) ? params[0] : params
        const index = typeof first?.dataIndex === 'number' ? first.dataIndex : -1
        const item = records[index]
        if (!item) return ''
        const rows = [
          `<strong style="display:block;margin-bottom:8px;color:#0f172a">${escapeHtml(item.name)}</strong>`,
          `<span>能耗值：${escapeHtml(formatEnergy(item.value, item.unit))}</span>`,
        ]
        if (item.time) rows.push(`<span>采集时间：${escapeHtml(formatRecordTime(item.time))}</span>`)
        if (item.abnormalReason) rows.push(`<span>状态：异常 · ${escapeHtml(item.abnormalReason)}</span>`)
        return `<div style="display:grid;gap:5px">${rows.join('')}</div>`
      },
    },
    xAxis: {
      type: 'category',
      data: records.map(item => item.name),
      axisLine: { lineStyle: { color: '#cbd5e1' } },
      axisTick: { show: false },
      axisLabel: {
        color: '#64748b', interval: 0, rotate, margin: 14,
        formatter: value => String(value).length > 10 ? `${String(value).slice(0, 10)}…` : String(value),
      },
    },
    yAxis: {
      type: 'value', min: 0, name: energyUnit.value ? `能耗（${energyUnit.value}）` : '能耗', nameGap: 20,
      nameTextStyle: { color: '#64748b', padding: [0, 0, 0, 8] },
      axisLine: { show: false }, axisTick: { show: false },
      axisLabel: { color: '#64748b', formatter: value => compactNumber(Number(value)) },
      splitLine: { lineStyle: { type: 'dashed', color: 'rgba(148,163,184,.24)' } },
    },
    dataZoom: records.length > 12 ? [{ type: 'inside', start: 0, end: Math.max(25, 1200 / records.length) }, { type: 'slider', height: 18, bottom: 12, borderColor: 'transparent', fillerColor: 'rgba(15,118,110,.14)', handleStyle: { color: '#0f766e' } }] : undefined,
    series: [{
      name: '实时能耗', type: 'bar', barMaxWidth: 44,
      data: records.map(item => ({
        value: item.value,
        itemStyle: {
          borderRadius: [8, 8, 2, 2],
          shadowBlur: 8, shadowColor: 'rgba(15,118,110,.16)', shadowOffsetY: 3,
          color: item.value === maxValue
            ? new echarts.graphic.LinearGradient(0, 0, 0, 1, [{ offset: 0, color: '#fbbf24' }, { offset: 1, color: '#f59e0b' }])
            : new echarts.graphic.LinearGradient(0, 0, 0, 1, [{ offset: 0, color: '#2dd4bf' }, { offset: 1, color: '#0f766e' }]),
        },
      })),
      label: { show: true, position: 'top', distance: 8, color: '#334155', fontWeight: 600, formatter: params => {
        const item = records[params.dataIndex]
        return item ? formatEnergy(item.value, item.unit) : ''
      } },
    }],
  }
}

async function renderChart() {
  await nextTick()
  if (!chartEl.value || !chartRecords.value.length) {
    chart?.clear()
    return
  }
  chart ??= echarts.init(chartEl.value)
  chart.setOption(buildChartOption(chartRecords.value), true)
}

async function load() {
  if (loading.value) return
  const sequence = ++requestSequence
  loading.value = true
  errorMessage.value = ''
  try {
    const [nextRealtime, nextRanking, nextAbnormal] = await Promise.all([
      monitorApi.energyRealtime(),
      monitorApi.energyRanking({ targetType: 'LABORATORY', energyType: 'ELECTRICITY' }),
      monitorApi.energyAbnormal(),
    ])
    if (sequence !== requestSequence) return
    realtime.value = Array.isArray(nextRealtime) ? nextRealtime : []
    ranking.value = Array.isArray(nextRanking) ? nextRanking : []
    abnormal.value = Array.isArray(nextAbnormal) ? nextAbnormal : []
    refreshTime.value = new Date().toISOString()
  } catch (error) {
    if (sequence !== requestSequence) return
    console.error('能耗数据加载失败', error)
    errorMessage.value = '能耗数据暂时无法加载，请稍后重试。'
    ElMessage.error(errorMessage.value)
  } finally {
    if (sequence === requestSequence) loading.value = false
  }
}

const socket = useMonitorSocket(message => { if (message.type === 'ENERGY_ABNORMAL') void load() })
watch(chartRecords, () => { void renderChart() })

onMounted(() => {
  void load()
  socket.connect()
  if (chartEl.value && typeof ResizeObserver !== 'undefined') {
    resizeObserver = new ResizeObserver(() => chart?.resize())
    resizeObserver.observe(chartEl.value)
  }
})

onBeforeUnmount(() => {
  requestSequence++
  resizeObserver?.disconnect()
  chart?.dispose()
  chart = undefined
})
</script>

<template>
  <main class="energy-page">
    <header class="page-header">
      <div><h1>能耗分析</h1><p>真实采集记录、日累计、排行与规则异常。</p></div>
      <el-tag :type="socket.connected ? 'success' : 'info'">{{ socket.connected ? '实时连接' : '连接中' }}</el-tag>
    </header>

    <section class="statistics-grid" aria-label="能耗统计摘要">
      <article><span>总能耗</span><strong>{{ formatEnergy(energyStatistics.total, energyUnit) }}</strong><small>有效排行记录之和</small></article>
      <article><span>平均能耗</span><strong>{{ formatEnergy(energyStatistics.average, energyUnit) }}</strong><small>有效排行记录均值</small></article>
      <article><span>最高能耗</span><strong>{{ formatEnergy(energyStatistics.maximum, energyUnit) }}</strong><small>{{ energyStatistics.maximumName || '暂无数据' }}</small></article>
      <article><span>异常记录数</span><strong>{{ chartRecords.length ? energyStatistics.records : '--' }}</strong><small>后端规则检测结果</small></article>
    </section>

    <section class="energy-card chart-card" aria-labelledby="energy-chart-title">
      <div class="card-heading"><div><h2 id="energy-chart-title">实时能耗排行</h2><p>按近 30 天累计能耗从高到低展示</p></div><span>{{ updateLabel }}</span></div>
      <div v-loading="loading" class="chart-stage">
        <div v-if="errorMessage" class="state-panel" role="alert"><p>{{ errorMessage }}</p><el-button type="primary" :loading="loading" @click="load">重新加载</el-button></div>
        <el-empty v-else-if="!loading && !chartRecords.length" description="暂无能耗数据" />
        <div v-show="!errorMessage && chartRecords.length" ref="chartEl" class="chart" role="img" aria-label="实验室实时能耗排行条形图" />
      </div>
    </section>

    <section class="energy-card table-card energy">
      <h3>实时能耗</h3>
      <el-table v-loading="loading" :data="realtime" empty-text="暂无实时能耗数据">
        <el-table-column prop="laboratory_id" label="实验室"/><el-table-column prop="device_id" label="设备"/><el-table-column prop="energy_type" label="能源类型"/>
        <el-table-column prop="current_value" label="当前功率"/><el-table-column prop="today_total" label="今日累计"/><el-table-column prop="today_peak" label="今日峰值"/><el-table-column prop="unit" label="单位"/>
      </el-table>
      <h3>异常能耗</h3>
      <el-table v-loading="loading" :data="abnormal" empty-text="暂无异常能耗数据">
        <el-table-column prop="laboratory_id" label="实验室"/><el-table-column prop="energy_type" label="类型"/><el-table-column prop="today_total" label="今日消耗"/>
        <el-table-column prop="avg30" label="30日均值"/><el-table-column prop="abnormal_type" label="异常类型"/>
      </el-table>
    </section>
  </main>
</template>

<style scoped>
.energy-page{min-width:0;overflow-x:hidden}.page-header{display:flex;justify-content:space-between;align-items:center;gap:20px;margin-bottom:20px}.page-header h1{margin:0;color:#12352f}.page-header p{margin:10px 0 0;color:#64748b}
.statistics-grid{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:16px;margin-bottom:20px}.statistics-grid article,.energy-card{background:rgba(255,255,255,.94);border:1px solid rgba(15,118,110,.12);border-radius:16px;box-shadow:0 10px 30px rgba(15,23,42,.06)}.statistics-grid article{min-width:0;padding:18px 20px;border-top:3px solid #14b8a6}.statistics-grid span,.statistics-grid small{display:block;color:#64748b}.statistics-grid strong{display:block;margin:10px 0 7px;color:#0f766e;font-size:clamp(22px,2vw,30px);white-space:nowrap;overflow:hidden;text-overflow:ellipsis}.statistics-grid small{min-height:18px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.energy-card{margin-bottom:20px;padding:22px}.card-heading{display:flex;justify-content:space-between;align-items:flex-start;gap:20px}.card-heading h2{margin:0;color:#0f172a;font-size:20px}.card-heading p{margin:7px 0 0;color:#64748b;font-size:13px}.card-heading>span{color:#64748b;font-size:13px;white-space:nowrap}.chart-stage{position:relative;min-height:400px;margin-top:8px}.chart{width:100%;height:400px}.state-panel{min-height:400px;display:grid;place-content:center;justify-items:center;gap:12px;color:#64748b}.table-card h3{color:#0f172a}.table-card h3:first-child{margin-top:0}
@media(max-width:1000px){.statistics-grid{grid-template-columns:repeat(2,minmax(0,1fr))}}
@media(max-width:640px){.page-header,.card-heading{align-items:flex-start;flex-direction:column}.statistics-grid{grid-template-columns:1fr}.energy-card{padding:16px}.chart-stage,.chart,.state-panel{min-height:360px;height:360px}.card-heading>span{white-space:normal}}
@media(prefers-reduced-motion:reduce){.statistics-grid article,.energy-card{scroll-behavior:auto}}
</style>
