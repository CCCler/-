<script setup lang="ts">
import * as echarts from 'echarts'
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { monitorApi } from '../api/monitor'
import { useMonitorSocket } from '../composables/useMonitorSocket'
import { useAppStore } from '../stores/app'
import LaboratoryMapPanel from '../components/monitor/LaboratoryMapPanel.vue'

const router = useRouter()
const app = useAppStore()
const data = ref<Record<string, any>>({})
const loading = ref(false)
const clock = ref('')
const lastRefresh = ref('')

const energyEl = ref<HTMLElement>()
const alarmEl = ref<HTMLElement>()
const deviceEl = ref<HTMLElement>()
let energyChart: echarts.ECharts | undefined
let alarmChart: echarts.ECharts | undefined
let deviceChart: echarts.ECharts | undefined
let timer: number | undefined
let clockTimer: number | undefined

function updateClock() {
  const now = new Date()
  clock.value = now.toLocaleString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit', second: '2-digit' })
}

async function fullscreen() {
  await document.documentElement.requestFullscreen()
}

const kpis = computed(() => [
  { key: 'laboratoryCount', label: '实验室总数', icon: 'LAB', value: data.value.laboratoryCount ?? 0, unit: '间', color: '#267c68' },
  { key: 'onlineDeviceCount', label: '在线设备', icon: 'IOT', value: data.value.onlineDeviceCount ?? 0, unit: '台', color: '#267c68' },
  { key: 'alarmCount', label: '当前告警', icon: 'ALT', value: data.value.alarmCount ?? 0, unit: '条', color: '#b64b3c' },
  { key: 'energyToday', label: '今日用电', icon: 'PWR', value: (data.value.energyToday ?? 0).toFixed(1), unit: 'kWh', color: '#c9892b' },
  { key: 'systemHealth', label: '系统健康度', icon: 'SYS', value: (data.value.systemHealth ?? 100).toFixed(1), unit: '%', color: (data.value.systemHealth ?? 100) >= 80 ? '#267c68' : (data.value.systemHealth ?? 100) >= 60 ? '#c9892b' : '#b64b3c' },
])

const alarmLevelClass = (level: number) => ['', 'critical', 'high', 'medium', 'low'][level] ?? 'low'

function statusColor(status: string) {
  return { NORMAL: '#22c55e', ABNORMAL: '#ef4444', WARNING: '#f59e0b', OFFLINE: '#6b7280' }[status] ?? '#6b7280'
}

function tooltipStyle() {
  return { trigger: 'axis' as const, backgroundColor: 'rgba(255,255,255,.96)', borderColor: '#d9e1df', borderWidth: 1, padding: 12, extraCssText: 'border-radius:8px;box-shadow:0 10px 24px rgba(28,55,49,.12)', textStyle: { color: '#24413b', fontSize: 12 }, axisPointer: { lineStyle: { color: 'rgba(38,124,104,.35)' } } }
}

function makeLineOption(xData: any[], yData: any[], color: string, unit = '') {
  return {
    animationDuration: 900, animationEasing: 'cubicOut' as const, tooltip: tooltipStyle(),
    grid: { left: 20, right: 24, top: 34, bottom: 18, containLabel: true },
    xAxis: { type: 'category' as const, data: xData, boundaryGap: false, axisLine: { lineStyle: { color: '#d9e1df' } }, axisTick: { show: false }, axisLabel: { color: '#6b7c78', fontSize: 11 } },
    yAxis: { type: 'value' as const, name: unit, nameTextStyle: { color: '#6b7c78' }, splitLine: { lineStyle: { type: 'dashed' as const, color: 'rgba(107,124,120,.16)' } }, axisLine: { show: false }, axisTick: { show: false }, axisLabel: { color: '#6b7c78', fontSize: 11 } },
    series: [{ name: unit ? `趋势 (${unit})` : '趋势', type: 'line' as const, data: yData, smooth: true, showSymbol: yData.length < 10, symbol: 'circle', symbolSize: 5, lineStyle: { color, width: 2 }, itemStyle: { color, borderColor: '#fff', borderWidth: 1 }, label: { show: Boolean(unit), color: '#526b65', fontSize: 10, formatter: `{c}${unit}` },
      areaStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [{ offset: 0, color: color + '33' }, { offset: 1, color: 'transparent' }]) } }],
  }
}

function makeBarOption(xData: any[], yData: any[], color: string) {
  return {
    animationDuration: 900, animationEasing: 'cubicOut' as const, tooltip: tooltipStyle(),
    grid: { left: 20, right: 20, top: 22, bottom: 20, containLabel: true },
    xAxis: { type: 'category' as const, data: xData, axisLine: { lineStyle: { color: '#d9e1df' } }, axisTick: { show: false }, axisLabel: { color: '#6b7c78', fontSize: 11 } },
    yAxis: { type: 'value' as const, splitLine: { lineStyle: { type: 'dashed' as const, color: 'rgba(107,124,120,.16)' } }, axisLine: { show: false }, axisTick: { show: false }, axisLabel: { color: '#6b7c78', fontSize: 11 } },
    series: [{ type: 'bar' as const, data: yData, barMaxWidth: 20, itemStyle: { borderRadius: [4, 4, 0, 0], color } }],
  }
}

async function load() {
  loading.value = true
  try {
    data.value = await monitorApi.dashboard()
    lastRefresh.value = new Date().toLocaleTimeString('zh-CN', { hour12: false })
    await nextTick()
    if (energyEl.value) {
      energyChart ??= echarts.init(energyEl.value)
      energyChart.setOption(makeLineOption((data.value.energyTrend ?? []).map((x: any) => x.label), (data.value.energyTrend ?? []).map((x: any) => x.value), '#267c68', 'kWh'), true)
    }
    if (alarmEl.value) {
      alarmChart ??= echarts.init(alarmEl.value)
      alarmChart.setOption(makeBarOption((data.value.alarmTrend ?? []).map((x: any) => x.label), (data.value.alarmTrend ?? []).map((x: any) => x.value), '#b64b3c'), true)
    }
    if (deviceEl.value) {
      deviceChart ??= echarts.init(deviceEl.value)
      deviceChart.setOption(makeLineOption((data.value.deviceTrend ?? []).map((x: any) => x.label), (data.value.deviceTrend ?? []).map((x: any) => x.value), '#34699a'), true)
    }
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '大屏数据加载失败')
  } finally { loading.value = false }
}

function resize() { energyChart?.resize(); alarmChart?.resize(); deviceChart?.resize() }

const socket = useMonitorSocket(() => load())

onMounted(() => {
  load()
  socket.connect()
  timer = window.setInterval(load, 30000)
  clockTimer = window.setInterval(updateClock, 1000)
  updateClock()
  addEventListener('resize', resize)
  // 进入大屏自动收起侧边栏
  app.sidebarCollapsed = true
})

onBeforeUnmount(() => {
  clearInterval(timer)
  clearInterval(clockTimer)
  removeEventListener('resize', resize)
  energyChart?.dispose()
  alarmChart?.dispose()
  deviceChart?.dispose()
  // 离开大屏恢复侧边栏
  app.sidebarCollapsed = false
})
</script>

<template>
  <div v-loading="loading" class="screen">
    <!-- Header -->
    <header class="screen-header">
      <button class="screen-header__btn screen-header__back" @click="router.push('/monitor/realtime')">← 返回</button>
      <div class="screen-header__center">
        <h1>智慧实验室运行监控中心</h1>
        <p>SMART LAB OPERATION CENTER</p>
        <span class="screen-header__clock">{{ clock }}</span>
      </div>
      <div class="screen-header__actions"><span class="system-live"><i /> SYSTEM ONLINE</span><button class="screen-header__btn" @click="fullscreen">⛶ 全屏</button></div>
    </header>

    <!-- KPI Cards -->
    <section class="kpi-row">
      <article v-for="k in kpis" :key="k.key" class="kpi-card" :style="{ '--kpi-color': k.color }">
        <div class="kpi-card__head">
          <span class="kpi-card__icon">{{ k.icon }}</span>
          <span class="kpi-card__label">{{ k.label }}</span>
        </div>
        <strong class="kpi-card__value" :style="{ color: k.color }"><span :key="`${k.key}-${k.value}`">{{ k.value }}</span></strong>
        <small class="kpi-card__unit">{{ k.unit }}</small>
      </article>
    </section>

    <!-- Grid: Map + Alarms + Status -->
    <div class="dashboard-grid">
      <!-- 实验室状态分布 (spans 2 cols) -->
      <section class="panel panel--map">
        <h3 class="panel__title">📍 实验室状态分布</h3>
        <LaboratoryMapPanel />
      </section>

      <!-- 告警滚动 + 风险排行 -->
      <section class="panel">
        <h3 class="panel__title"><span>🚨 最新告警</span><small><i class="live-dot"/> LIVE</small></h3>
        <div class="alarm-list">
          <div v-for="a in data.recentAlarms" :key="a.alarm_no" class="alarm-item" :class="alarmLevelClass(a.alarm_level)">
            <i class="alarm-item__node" />
            <div class="alarm-item__content"><span class="alarm-item__time">{{ a.last_alarm_time || '--' }}</span><strong class="alarm-item__title">{{ a.alarm_title }}</strong><small>{{ a.alarm_no }}</small></div>
            <span class="alarm-item__level">L{{ a.alarm_level }}</span>
          </div>
          <el-empty v-if="!data.recentAlarms?.length" description="无告警" :image-size="60" />
        </div>

        <h3 class="panel__title" style="margin-top:20px">⚠️ 设备风险 TOP5</h3>
        <div class="risk-list">
          <div v-for="(d,index) in (data.deviceRanking ?? []).slice(0, 5)" :key="d.device_id" class="risk-item">
            <b class="risk-item__rank" :class="{top:index<3}">{{ index + 1 }}</b>
            <span class="risk-item__name">{{ d.device_name }}</span>
            <div class="risk-item__bar">
              <div class="risk-item__fill" :style="{ width: `${Math.min(100, Math.abs(d.decline_value ?? 0) * 3)}%`, background: (d.decline_value ?? 0) > 10 ? '#ef4444' : '#f59e0b' }" />
            </div>
            <span class="risk-item__val" :style="{ color: (d.decline_value ?? 0) > 10 ? '#ef4444' : '#f59e0b' }">-{{ d.decline_value ?? 0 }}</span>
          </div>
          <el-empty v-if="!(data.deviceRanking?.length)" description="无风险数据" :image-size="60" />
        </div>
      </section>

      <!-- 环境状态 + 利用率 -->
      <section class="panel">
        <h3 class="panel__title">🌡️ 环境状态</h3>
        <div class="env-status" v-if="data.environmentStatus?.length">
          <div v-for="e in data.environmentStatus" :key="e.status" class="env-item" :style="{ borderLeftColor: statusColor(e.status) }">
            <span class="env-item__label">{{ { NORMAL: '正常', ABNORMAL: '异常', WARNING: '预警' }[e.status as string] ?? e.status }}</span>
            <span class="env-item__val">{{ e.value }}</span>
          </div>
        </div>
        <el-empty v-else description="暂无环境数据" :image-size="60" />

        <h3 class="panel__title" style="margin-top:20px">📊 利用率排行</h3>
        <div class="util-list">
          <div v-for="r in (data.utilizationRanking ?? []).slice(0, 5)" :key="r.name" class="util-item">
            <span class="util-item__name">{{ r.name }}</span>
            <div class="util-item__bar">
              <div class="util-item__fill" :style="{ width: `${Math.min(100, (r.value ?? 0))}%` }" />
            </div>
            <span class="util-item__val">{{ r.value ?? 0 }}%</span>
          </div>
        </div>
      </section>

      <!-- Charts row -->
      <section class="panel">
        <h3 class="panel__title">📈 告警趋势</h3>
        <div ref="alarmEl" class="chart" />
      </section>
      <section class="panel panel--energy">
        <h3 class="panel__title"><span>⚡ 能耗趋势 · 近7日</span><small :class="{'is-refreshing':loading}">刷新 {{ lastRefresh || '--' }}</small></h3>
        <div ref="energyEl" class="chart" />
      </section>
      <section class="panel">
        <h3 class="panel__title">🔧 设备运行</h3>
        <div ref="deviceEl" class="chart" />
      </section>
    </div>
  </div>
</template>

<style scoped>
/* ===== Screen ===== */
.screen {
  min-height: 100vh;
  position: relative;
  isolation: isolate;
  overflow: hidden;
  background:
    radial-gradient(circle at 18% 12%, rgba(14, 165, 233, .16), transparent 28%),
    radial-gradient(circle at 82% 20%, rgba(20, 184, 166, .12), transparent 30%),
    linear-gradient(145deg, #07101f 0%, #091a31 48%, #07111f 100%);
  color: #e2e8f0;
  padding: 16px 24px 24px;
  box-sizing: border-box;
  font-family: 'PingFang SC', 'Microsoft YaHei', sans-serif;
}
.screen::before{content:'';position:fixed;inset:0;z-index:-2;pointer-events:none;background-image:linear-gradient(rgba(56,189,248,.035) 1px,transparent 1px),linear-gradient(90deg,rgba(56,189,248,.035) 1px,transparent 1px);background-size:32px 32px;mask-image:linear-gradient(to bottom,rgba(0,0,0,.9),transparent)}
.screen::after{content:'';position:fixed;left:0;right:0;top:-12%;height:18%;z-index:5;pointer-events:none;background:linear-gradient(to bottom,transparent,rgba(34,211,238,.07),transparent);animation:screenScan 9s linear infinite}

/* ===== Header ===== */
.screen-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
  min-height: 70px;
  padding: 0 12px;
  border-bottom: 1px solid rgba(56,189,248,.16);
  background: linear-gradient(90deg,transparent,rgba(14,165,233,.055),transparent);
}
.screen-header__center {
  text-align: center;
}
.screen-header__center h1 {
  font-size: 26px;
  font-weight: 700;
  margin: 0;
  letter-spacing: 2px;
  background: linear-gradient(90deg, #38bdf8, #67e8f9, #2dd4bf);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}
.screen-header__center p{margin:4px 0 0;color:#4f7894;font-size:10px;letter-spacing:4px}
.screen-header__clock {
  font-size: 13px;
  color: #64748b;
  margin-top: 2px;
  display: block;
}
.screen-header__btn {
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 255, 255, 0.1);
  color: #94a3b8;
  padding: 6px 16px;
  border-radius: 8px;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.2s;
}
.screen-header__btn:hover {
  background: rgba(255, 255, 255, 0.12);
  color: #e2e8f0;
}
.screen-header__back {
  position: static;
}
.screen-header__actions{display:flex;align-items:center;gap:12px}.system-live{display:flex;align-items:center;gap:7px;color:#5eead4;font-size:11px;letter-spacing:1px}.system-live i,.live-dot{width:7px;height:7px;border-radius:50%;background:#2dd4bf;box-shadow:0 0 0 0 rgba(45,212,191,.6);animation:pulseLive 1.8s infinite}

/* ===== KPI Row ===== */
.kpi-row {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 14px;
  margin-bottom: 14px;
}
.kpi-card {
  position:relative;
  overflow:hidden;
  background: linear-gradient(135deg, rgba(15, 35, 61, .88), rgba(17, 29, 51, .62));
  border: 1px solid rgba(96, 165, 250, .18);
  border-radius: 12px;
  padding: 16px 20px;
  display: flex;
  flex-direction: column;
  gap: 6px;
  backdrop-filter: blur(8px);
}
.kpi-card::before{content:'';position:absolute;left:0;top:13px;bottom:13px;width:4px;border-radius:0 4px 4px 0;background:var(--kpi-color);box-shadow:0 0 14px var(--kpi-color)}.kpi-card::after{content:'';position:absolute;width:90px;height:90px;right:-36px;top:-42px;border-radius:50%;background:color-mix(in srgb,var(--kpi-color) 12%,transparent);filter:blur(8px)}
.kpi-card__head {
  display: flex;
  align-items: center;
  gap: 8px;
}
.kpi-card__icon {
  font-size: 20px;
}
.kpi-card__label {
  font-size: 13px;
  color: #94a3b8;
}
.kpi-card__value {
  font-size: 38px;
  font-weight: 800;
  line-height: 1.1;
  font-variant-numeric: tabular-nums;
}
.kpi-card__value span{display:inline-block;animation:numberRoll .65s cubic-bezier(.2,.8,.2,1)}
.kpi-card__unit {
  font-size: 12px;
  color: #64748b;
}

/* ===== Dashboard Grid ===== */
.dashboard-grid {
  display: grid;
  grid-template-columns: 2fr 1fr 1fr;
  grid-template-rows: auto auto;
  gap: 14px;
}

/* ===== Panel ===== */
.panel {
  position:relative;
  background: linear-gradient(145deg, rgba(14, 31, 55, .78), rgba(10, 24, 45, .62));
  border: 1px solid rgba(56, 189, 248, .16);
  border-radius: 12px;
  padding: 16px;
  backdrop-filter: blur(8px);
  overflow: hidden;
  box-shadow:inset 0 1px 0 rgba(125,211,252,.06),0 12px 32px rgba(0,0,0,.16);
}
.panel::before{content:'';position:absolute;left:0;top:0;width:42px;height:1px;background:#22d3ee;box-shadow:0 0 8px #22d3ee}.panel--energy{grid-column:span 2}.panel--energy .chart{height:280px}
.panel__title {
  font-size: 15px;
  font-weight: 600;
  margin: 0 0 12px;
  color: #e2e8f0;
  display:flex;align-items:center;justify-content:space-between;gap:10px;
}
.panel__title small{display:flex;align-items:center;gap:6px;color:#4d7793;font-size:10px;font-weight:500}.panel__title small.is-refreshing{color:#67e8f9;animation:refreshPulse .8s infinite alternate}
.panel--map {
  grid-column: span 2;
  grid-row: span 2;
}

/* ===== Map ===== */
.map {
  height: 340px;
  position: relative;
  background: radial-gradient(ellipse at center, rgba(59, 130, 246, 0.08) 0%, transparent 70%);
  border: 1px dashed rgba(71, 85, 105, 0.2);
  border-radius: 8px;
}
.map-card {
  position: absolute;
  background: rgba(17, 24, 39, 0.9);
  border: 1px solid rgba(71, 85, 105, 0.4);
  border-radius: 8px;
  padding: 6px 8px;
  display: flex;
  align-items: center;
  gap: 6px;
  cursor: pointer;
  transition: all 0.2s;
  overflow: hidden;
  min-width: 0;
}
.map-card:hover {
  transform: scale(1.06);
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.5);
  z-index: 2;
  border-color: #60a5fa;
}
.map-card.abnormal {
  border-color: rgba(239, 68, 68, 0.6);
  background: rgba(127, 29, 29, 0.7);
}
.map-card.warning {
  border-color: rgba(245, 158, 11, 0.6);
  background: rgba(120, 89, 16, 0.7);
}
.map-card.offline {
  border-color: rgba(107, 114, 128, 0.4);
  background: rgba(55, 65, 81, 0.7);
}
.map-card__dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex-shrink: 0;
}
.map-card__name {
  font-size: 11px;
  color: #e2e8f0;
  display: block;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.map-card__code {
  font-size: 10px;
  color: #64748b;
}

/* ===== Alarm List ===== */
.alarm-list {
  max-height: 160px;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 0;
  padding-left:8px;
}
.alarm-item {
  position:relative;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 10px;
  border-radius: 6px;
  background: rgba(255, 255, 255, 0.03);
  border-left: 1px solid rgba(96,165,250,.2);
  border-radius:0;
}
.alarm-item__node{position:absolute;left:-5px;top:17px;width:8px;height:8px;border-radius:50%;background:#64748b;border:2px solid #10223c;box-shadow:0 0 8px currentColor}.critical .alarm-item__node{background:#fb4f67}.high .alarm-item__node{background:#fb923c}.medium .alarm-item__node{background:#fbbf24}.low .alarm-item__node{background:#2dd4bf}.alarm-item__content{display:grid;gap:2px;min-width:0;flex:1}.alarm-item__content small,.alarm-item__time{color:#52718e;font-size:10px}
.alarm-item.critical {
  border-left-color: #ef4444;
  background: rgba(239, 68, 68, 0.08);
}
.alarm-item.high {
  border-left-color: #f97316;
  background: rgba(249, 115, 22, 0.06);
}
.alarm-item.medium {
  border-left-color: #f59e0b;
  background: rgba(245, 158, 11, 0.05);
}
.alarm-item.low {
  border-left-color: #22c55e;
}
.alarm-item__level {
  font-size: 12px;
  font-weight: 700;
  padding: 2px 6px;
  border-radius: 3px;
  flex-shrink: 0;
}
.critical .alarm-item__level { background: rgba(239, 68, 68, 0.3); color: #fca5a5; }
.high .alarm-item__level { background: rgba(249, 115, 22, 0.3); color: #fdba74; }
.medium .alarm-item__level { background: rgba(245, 158, 11, 0.3); color: #fcd34d; }
.low .alarm-item__level { background: rgba(34, 197, 94, 0.3); color: #86efac; }
.alarm-item__title {
  font-size: 13px;
  color: #cbd5e1;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* ===== Risk List ===== */
.risk-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.risk-item {
  display: flex;
  align-items: center;
  gap: 10px;
}
.risk-item__rank{display:grid;place-items:center;width:22px;height:22px;flex:0 0 22px;border:1px solid rgba(96,165,250,.2);border-radius:6px;color:#6f8da8;font-size:11px;background:rgba(30,64,100,.25)}.risk-item__rank.top{color:#fde68a;border-color:rgba(251,191,36,.35);box-shadow:inset 0 0 10px rgba(251,191,36,.1)}
.risk-item__name {
  font-size: 12px;
  color: #94a3b8;
  width: 70px;
  flex-shrink: 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.risk-item__bar {
  flex: 1;
  height: 8px;
  background: rgba(255, 255, 255, 0.05);
  border-radius: 4px;
  overflow: hidden;
}
.risk-item__fill {
  height: 100%;
  border-radius: 4px;
  transition: width 0.5s ease;
  box-shadow:0 0 10px currentColor;
}
.risk-item__val {
  font-size: 13px;
  font-weight: 700;
  width: 36px;
  text-align: right;
  flex-shrink: 0;
}

/* ===== Environment Status ===== */
.env-status {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.env-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 10px;
  background: rgba(255, 255, 255, 0.03);
  border-radius: 6px;
  border-left: 4px solid;
}
.env-item__label {
  font-size: 13px;
  color: #94a3b8;
}
.env-item__val {
  font-size: 20px;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}

/* ===== Utilization ===== */
.util-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.util-item {
  display: flex;
  align-items: center;
  gap: 10px;
}
.util-item__name {
  font-size: 12px;
  color: #94a3b8;
  width: 80px;
  flex-shrink: 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.util-item__bar {
  flex: 1;
  height: 8px;
  background: rgba(255, 255, 255, 0.05);
  border-radius: 4px;
  overflow: hidden;
}
.util-item__fill {
  height: 100%;
  border-radius: 4px;
  background: linear-gradient(90deg, #22c55e, #3b82f6);
  transition: width 0.5s ease;
}
.util-item__val {
  font-size: 13px;
  color: #e2e8f0;
  width: 44px;
  text-align: right;
  flex-shrink: 0;
}

/* ===== Charts ===== */
.chart {
  height: 220px;
}
@keyframes pulseLive{70%{box-shadow:0 0 0 7px rgba(45,212,191,0)}100%{box-shadow:0 0 0 0 rgba(45,212,191,0)}}@keyframes screenScan{from{transform:translateY(0)}to{transform:translateY(700vh)}}@keyframes numberRoll{from{opacity:0;transform:translateY(18px);filter:blur(4px)}to{opacity:1;transform:none;filter:none}}@keyframes refreshPulse{to{opacity:.45}}
@media(max-width:1200px){.kpi-row{grid-template-columns:repeat(3,1fr)}.dashboard-grid{grid-template-columns:1fr 1fr}.panel--map,.panel--energy{grid-column:span 2}}
@media(max-width:760px){.screen{padding:12px}.screen-header{align-items:flex-start;flex-wrap:wrap}.screen-header__center{order:-1;width:100%}.screen-header__actions{margin-left:auto}.kpi-row{grid-template-columns:repeat(2,1fr)}.dashboard-grid{grid-template-columns:1fr}.panel--map,.panel--energy{grid-column:span 1}.panel--energy .chart{height:240px}}
@media(prefers-reduced-motion:reduce){.screen::after,.system-live i,.live-dot,.kpi-card__value span,.panel__title small.is-refreshing{animation:none}}

/* Project-aligned restrained theme */
.screen{background:linear-gradient(180deg,#f7faf9,#eef2f3 260px);color:#142c28}.screen::before{background-image:linear-gradient(rgba(38,124,104,.025) 1px,transparent 1px),linear-gradient(90deg,rgba(38,124,104,.025) 1px,transparent 1px);background-size:36px 36px;mask-image:none}.screen::after{display:none}.screen-header{border-bottom-color:#d9e1df;background:transparent}.screen-header__center h1{background:none;color:#143d34;-webkit-text-fill-color:initial;font-size:24px}.screen-header__center p{color:#8a9a96;letter-spacing:3px}.screen-header__clock{color:#6b7c78}.screen-header__btn{background:#fff;border-color:#d9e1df;color:#526b65}.screen-header__btn:hover{background:#f0f6f4;color:#267c68}.system-live{color:#267c68}.system-live i,.live-dot{background:#267c68;box-shadow:none;animation:none}.kpi-card{background:#fff;border-color:#d9e1df;border-radius:10px;box-shadow:0 8px 22px rgba(28,55,49,.06);backdrop-filter:none}.kpi-card::before{width:3px;box-shadow:none}.kpi-card::after{display:none}.kpi-card__icon{display:grid;place-items:center;min-width:34px;height:24px;padding:0 6px;border-radius:5px;background:#eef7f4;color:#267c68;font-size:10px;font-weight:800;letter-spacing:.5px}.kpi-card__label,.kpi-card__unit{color:#6b7c78}.kpi-card__value{font-size:34px}.panel{background:#fff;border-color:#d9e1df;border-radius:10px;box-shadow:0 8px 24px rgba(28,55,49,.055);backdrop-filter:none}.panel::before{display:none}.panel__title{color:#24413b}.panel__title small{color:#7d8f8a}.alarm-item{background:#f8faf9;border-left-color:#d9e1df}.alarm-item__node{border-color:#fff;box-shadow:none}.alarm-item__title{color:#24413b}.alarm-item__content small,.alarm-item__time{color:#879792}.alarm-item.critical{background:#fff6f4}.alarm-item.high,.alarm-item.medium{background:#fffaf2}.risk-item__rank{border-color:#d9e1df;background:#f7faf9;color:#6b7c78}.risk-item__rank.top{color:#8b641f;border-color:#ead8b7;box-shadow:none}.risk-item__name,.env-item__label,.util-item__name{color:#6b7c78}.risk-item__bar,.util-item__bar{background:#edf2f1}.risk-item__fill{box-shadow:none}.env-item{background:#f7faf9}.env-item__val,.util-item__val{color:#24413b}.util-item__fill{background:#267c68}
.screen :deep(.map-tools){color:#6b7c78}.screen :deep(.map-tools button){background:#fff;border-color:#d9e1df;color:#526b65}.screen :deep(.map-canvas){background-color:#f7faf9;background-image:linear-gradient(rgba(38,124,104,.045) 1px,transparent 1px),linear-gradient(90deg,rgba(38,124,104,.045) 1px,transparent 1px);background-size:28px 28px;border-color:#d9e1df;box-shadow:inset 0 0 30px rgba(38,124,104,.025)}.screen :deep(.room){background:#fff;color:#24413b;border-width:1px;clip-path:none;box-shadow:0 5px 14px rgba(28,55,49,.07);border-radius:8px}.screen :deep(.room:hover){box-shadow:0 8px 18px rgba(28,55,49,.12)}.screen :deep(.room--alarm),.screen :deep(.room--abnormal),.screen :deep(.room--has-alarm){box-shadow:0 5px 14px rgba(182,75,60,.1)}.screen :deep(.room>strong){color:#143d34}.screen :deep(.room>div){color:#6b7c78}.screen :deep(.status-light){box-shadow:none}.screen :deep(.room--normal .status-light){animation:none}
</style>
