<script setup lang="ts">
import * as echarts from 'echarts'
import { nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'

const props = defineProps<{ title: string; type: 'line' | 'bar' | 'pie'; data: Array<{ label: string; value: number }> }>()
const root = ref<HTMLElement>()
const el = ref<HTMLElement>()
let chart: echarts.ECharts | null = null
let resizeObserver: ResizeObserver | null = null

const labelNames: Record<string, string> = {
  draft: '草稿',
  published: '已发布',
  in_progress: '进行中',
  closed: '已关闭',
  archived: '已归档',
  submitted: '已提交',
  returned: '已退回',
  resubmitted: '重新提交',
  reviewing: '批阅中',
  reviewed: '已批阅',
  late_submitted: '迟交',
  ungraded: '待评分',
  not_started: '未开始',
  running: '进行中',
  completed: '已完成',
  interrupted: '已中断',
  planned: '待开始',
}
const displayLabel = (label: string) => labelNames[label.toLowerCase()] ?? label

async function render() {
  await nextTick()
  if (!props.data.length) {
    chart?.dispose()
    chart = null
    return
  }
  if (!el.value) return

  chart ??= echarts.init(el.value, undefined, { renderer: 'svg' })
  const isPie = props.type === 'pie'
  const isBar = props.type === 'bar'
  const displayData = props.data.map((item) => ({ ...item, label: displayLabel(item.label) }))
  const barColors = ['#7657e8', '#c9beff']
  const common = {
    name: props.title,
    type: props.type,
    data: isPie
      ? displayData.map((item) => ({ name: item.label, value: item.value }))
      : isBar
        ? displayData.map((item, index) => ({ value: item.value, itemStyle: { color: barColors[index % barColors.length] } }))
        : displayData.map((item) => item.value),
  }

  chart.setOption({
    color: ['#267c68', '#4d8197', '#c18a35', '#8a6f9b', '#b95c50', '#5f766f'],
    animationDuration: 420,
    tooltip: isPie
      ? { trigger: 'item', confine: true, formatter: '{b}<br/>{a}：{c}（{d}%）' }
      : { trigger: 'axis', confine: true, axisPointer: { type: 'shadow' } },
    legend: isPie
      ? { type: 'scroll', orient: 'vertical', right: 24, top: 'middle', itemGap: 14, textStyle: { color: '#53625d' } }
      : undefined,
    xAxis: isPie
      ? undefined
      : {
          type: 'category',
          data: displayData.map((item) => item.label),
          axisLabel: { interval: 0, hideOverlap: true, color: isBar ? '#59636f' : '#697872', margin: isBar ? 18 : 14 },
          axisLine: isBar ? { show: false } : { lineStyle: { color: '#cfdbd6' } },
          axisTick: { show: false },
        },
    yAxis: isPie
      ? undefined
      : {
          type: 'value',
          show: !isBar,
          minInterval: 1,
          axisLabel: { color: '#697872' },
          splitLine: isBar ? { show: false } : { lineStyle: { color: '#e7eeeb', type: 'dashed' } },
        },
    series: [{
      ...common,
      smooth: props.type === 'line',
      symbolSize: props.type === 'line' ? 9 : undefined,
      barMaxWidth: isBar ? 36 : undefined,
      barCategoryGap: isBar ? '48%' : undefined,
      radius: isPie ? ['40%', '68%'] : undefined,
      center: isPie ? ['38%', '50%'] : undefined,
      label: isPie
        ? { show: true, formatter: '{b}\n{d}%', color: '#40514b' }
        : isBar
          ? { show: true, position: 'top', distance: 10, color: '#3d3655', fontWeight: 700 }
          : undefined,
      itemStyle: isBar ? { borderRadius: [12, 12, 12, 12] } : undefined,
      emphasis: isPie
        ? { scale: true, scaleSize: 8 }
        : isBar
          ? { itemStyle: { shadowBlur: 14, shadowColor: 'rgba(118, 87, 232, .28)', shadowOffsetY: 5 } }
          : undefined,
    }],
    grid: isPie
      ? undefined
      : isBar
        ? { left: 20, right: 20, top: 48, bottom: 18, containLabel: true }
        : { left: 28, right: 32, top: 40, bottom: 24, containLabel: true },
  }, true)
  chart.resize()
}

onMounted(() => {
  if (root.value && typeof ResizeObserver !== 'undefined') {
    resizeObserver = new ResizeObserver(() => chart?.resize())
    resizeObserver.observe(root.value)
  }
  void render()
})
watch(() => [props.type, props.title, props.data] as const, () => { void render() }, { deep: true, flush: 'post' })
onBeforeUnmount(() => {
  resizeObserver?.disconnect()
  chart?.dispose()
})
</script>

<template>
  <div ref="root" class="analytics-chart">
    <div class="analytics-chart__heading">
      <div>
        <span class="analytics-chart__kicker">STATISTICAL VIEW</span>
        <h3>{{ title }}</h3>
      </div>
      <span v-if="data.length" class="analytics-chart__count">{{ data.length }} 项</span>
    </div>
    <div v-if="data.length" ref="el" data-test="teaching-analytics-chart" class="analytics-chart__canvas" />
    <div v-else class="analytics-chart__empty">暂无统计数据</div>
  </div>
</template>

<style scoped>
.analytics-chart{width:100%;min-width:0;min-height:390px;padding:20px 22px 12px;overflow:visible;border:1px solid #e3ebe7;border-radius:14px;background:linear-gradient(145deg,#fff 0%,#fbfdfc 100%);box-sizing:border-box}
.analytics-chart__heading{display:flex;align-items:flex-start;justify-content:space-between;gap:16px;padding:0 4px 6px}
.analytics-chart__heading h3{margin:3px 0 0;color:#263b34;font-size:18px;font-weight:650;letter-spacing:.02em}
.analytics-chart__kicker{color:#7d928a;font-size:10px;font-weight:700;letter-spacing:.16em}
.analytics-chart__count{flex:none;padding:5px 10px;border:1px solid #d9e6e1;border-radius:999px;color:#557168;background:#f4f9f7;font-size:12px}
.analytics-chart__canvas{width:100%;min-width:0;height:330px}
.analytics-chart__empty{height:330px;display:grid;place-items:center;color:#82928d;background:linear-gradient(135deg,#fbfdfc,#f4f8f6)}
@media(max-width:720px){.analytics-chart{padding:16px 12px 8px}.analytics-chart__canvas,.analytics-chart__empty{height:310px}}
</style>
