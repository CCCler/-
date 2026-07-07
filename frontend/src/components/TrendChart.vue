<script setup lang="ts">
import * as echarts from 'echarts'
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import type { TrendPoint } from '../types/api'

const props = defineProps<{ data: TrendPoint[]; dark?: boolean }>()
const el = ref<HTMLElement>()
let chart: echarts.ECharts | null = null

function render() {
  if (!el.value) return

  try {
    chart ??= echarts.init(el.value, undefined, { renderer: 'svg' })
    chart.setOption({
      backgroundColor: 'transparent',
      color: [props.dark ? '#76d9c4' : '#267c68'],
      tooltip: { trigger: 'axis' },
      xAxis: {
        type: 'category',
        data: props.data.map((item) => item.label),
        axisLine: { lineStyle: { color: props.dark ? '#5b728a' : '#cbd5e1' } },
        axisLabel: { color: props.dark ? '#d7e8f7' : '#475569' },
      },
      yAxis: {
        type: 'value',
        splitLine: { lineStyle: { color: props.dark ? '#24435d' : '#e2e8f0' } },
        axisLabel: { color: props.dark ? '#d7e8f7' : '#475569' },
      },
      series: [
        {
          type: 'line',
          smooth: true,
          data: props.data.map((item) => item.value),
          areaStyle: { opacity: props.dark ? 0.2 : 0.12 },
          symbolSize: 8,
        },
      ],
      grid: { left: 32, right: 16, top: 20, bottom: 28 },
    })
  } catch {
    chart = null
  }
}

onMounted(render)
watch(() => props.data, render, { deep: true })
onBeforeUnmount(() => chart?.dispose())
</script>

<template>
  <div ref="el" data-test="trend-chart" style="height: 260px; width: 100%" />
</template>
