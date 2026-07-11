<script setup lang="ts">
import { Box, Cpu, Lightning, Monitor, Warning } from '@element-plus/icons-vue'
import { markRaw } from 'vue'
import RadialOrbitalTimeline from '../components/RadialOrbitalTimeline.vue'
import type { OrbitalItem } from '../components/RadialOrbitalTimeline.vue'

const operations: OrbitalItem[] = [
  {
    id: 1,
    title: '环境感知',
    category: 'Environment',
    content: `温度:23.5℃
湿度:46%
VOC:0.02ppm
CO2:420ppm
空气质量:优秀`,
    icon: markRaw(Monitor),
    relatedIds: [2],
    status: 'completed',
    energy: 95,
  },
  {
    id: 2,
    title: '安全态势',
    category: 'Safety',
    content: `高风险事件:2
待处理事件:3
巡检完成率:91%`,
    icon: markRaw(Warning),
    relatedIds: [1, 3],
    status: 'in-progress',
    energy: 80,
  },
  {
    id: 3,
    title: '设备生命',
    category: 'Equipment',
    content: `在线设备:12/14

运行:
离心机01
显微镜02

今日借用:6次`,
    icon: markRaw(Cpu),
    relatedIds: [2, 4],
    status: 'completed',
    energy: 90,
  },
  {
    id: 4,
    title: '资源中心',
    category: 'Resource',
    content: `低库存:
乙醇 12%
手套 18%

待采购:
5项`,
    icon: markRaw(Box),
    relatedIds: [3, 5],
    status: 'pending',
    energy: 60,
  },
  {
    id: 5,
    title: '能源管理',
    category: 'Energy',
    content: `今日用电:
284kWh

设备耗能:
38%

节能评级:
A`,
    icon: markRaw(Lightning),
    relatedIds: [4],
    status: 'completed',
    energy: 85,
  },
]
</script>

<template>
  <div class="smart-lab-dashboard">
    <header class="smart-lab-header">
      <div>
        <p>SMART LAB COMMAND / 运行总览</p>
        <h1>智慧实验室运行中心</h1>
      </div>
      <div class="smart-lab-header__status">
        <i />
        <span>实时态势在线</span>
        <strong>5 个核心域</strong>
      </div>
    </header>

    <RadialOrbitalTimeline :items="operations" />
  </div>
</template>

<style scoped>
.smart-lab-dashboard {
  display: grid;
  gap: 18px;
}

.smart-lab-header {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
}

.smart-lab-header p {
  margin: 0 0 6px;
  color: #27805f;
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 0.16em;
}

.smart-lab-header h1 {
  margin: 0;
  color: #17231e;
  font-size: clamp(27px, 3vw, 42px);
  letter-spacing: -0.04em;
}

.smart-lab-header__status {
  display: flex;
  align-items: center;
  gap: 8px;
  padding-bottom: 6px;
  color: #66736c;
  font-size: 12px;
}

.smart-lab-header__status i {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #23a878;
  box-shadow: 0 0 0 5px rgba(35, 168, 120, 0.1);
}

.smart-lab-header__status strong {
  margin-left: 8px;
  color: #21322a;
}

@media (max-width: 680px) {
  .smart-lab-header {
    align-items: flex-start;
    flex-direction: column;
    gap: 10px;
  }
}
</style>
