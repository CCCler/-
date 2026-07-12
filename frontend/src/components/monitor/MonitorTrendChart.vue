<script setup lang="ts">
import * as echarts from 'echarts'
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import type { TrendPoint } from '../../types/monitor'
const props = defineProps<{ title: string; points: TrendPoint[]; unit?: string }>()
const root = ref<HTMLElement>(); let chart: echarts.ECharts | null = null; let observer: ResizeObserver | null = null
function render(){if(!chart)return;chart.setOption({grid:{left:48,right:20,top:42,bottom:30},tooltip:{trigger:'axis'},xAxis:{type:'category',data:props.points.map(p=>p.collectedAt),axisLabel:{color:'#78918c'}},yAxis:{type:'value',name:props.unit,axisLabel:{color:'#78918c'},splitLine:{lineStyle:{color:'#e8efed'}}},series:[{type:'line',smooth:true,showSymbol:false,data:props.points.map(p=>p.value),lineStyle:{color:'#1c7c68',width:3},areaStyle:{color:'rgba(28,124,104,.12)'}}]})}
onMounted(()=>{if(root.value){chart=echarts.init(root.value);render();observer=new ResizeObserver(()=>chart?.resize());observer.observe(root.value)}});watch(()=>props.points,render,{deep:true});onBeforeUnmount(()=>{observer?.disconnect();chart?.dispose()})
</script>
<template><section class="trend-card"><h3>{{ title }}</h3><div ref="root" class="trend-chart" /></section></template>
<style scoped>.trend-card{padding:18px;border:1px solid #dce8e5;border-radius:16px;background:#fff}.trend-card h3{margin:0;color:#173d35}.trend-chart{height:280px}</style>
