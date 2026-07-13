<script setup lang="ts">
import * as echarts from 'echarts'
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'

const props = defineProps<{ title: string; type: 'line' | 'bar' | 'pie'; data: Array<{ label: string; value: number }> }>()
const el = ref<HTMLElement>(); let chart: echarts.ECharts | null = null
function render() {
  if (!el.value || !props.data.length) return
  chart ??= echarts.init(el.value, undefined, { renderer: 'svg' })
  const common = { name: props.title, type: props.type, data: props.type === 'pie' ? props.data.map((item) => ({ name: item.label, value: item.value })) : props.data.map((item) => item.value) }
  chart.setOption({ color: ['#267c68','#4d8197','#c18a35','#8a6f9b','#b95c50'], tooltip: { trigger: props.type === 'pie' ? 'item' : 'axis' }, legend: props.type === 'pie' ? { bottom: 0 } : undefined, xAxis: props.type === 'pie' ? undefined : { type: 'category', data: props.data.map((item) => item.label) }, yAxis: props.type === 'pie' ? undefined : { type: 'value' }, series: [{ ...common, smooth: props.type === 'line', radius: props.type === 'pie' ? ['42%','70%'] : undefined }], grid: { left: 44, right: 18, top: 24, bottom: 38 } })
}
onMounted(render); watch(() => props.data, render, { deep: true }); onBeforeUnmount(() => chart?.dispose())
</script>

<template><div class="analytics-chart"><div v-if="data.length" ref="el" data-test="teaching-analytics-chart" class="analytics-chart__canvas" /><div v-else class="analytics-chart__empty">暂无统计数据</div></div></template>
<style scoped>.analytics-chart{min-height:300px}.analytics-chart__canvas{width:100%;height:300px}.analytics-chart__empty{height:300px;display:grid;place-items:center;color:#82928d;background:linear-gradient(135deg,#fbfdfc,#f4f8f6)}</style>
