<script setup lang="ts">
import { Box, Cpu, Lightning, Monitor, Warning } from '@element-plus/icons-vue'
import { Activity, Radio } from '@lucide/vue'
import { computed, markRaw } from 'vue'
import RadialOrbitalTimeline from '../components/RadialOrbitalTimeline.vue'
import type { OrbitalItem } from '../components/RadialOrbitalTimeline.vue'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const displayName = computed(() => auth.user?.realName || auth.user?.username || '实验室成员')
const canViewOperations = computed(() => auth.hasRole('ROLE_ADMIN', 'ROLE_LAB_MANAGER'))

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
    <header class="dashboard-welcome">
      <div class="dashboard-welcome__copy">
        <span class="dashboard-welcome__mark"><Radio :size="18" /></span>
        <div>
          <p>SMART LAB WORKBENCH / 个性化工作台</p>
          <h1>欢迎回来，{{ displayName }}</h1>
          <small>这里汇总你的智慧实验室运行视图与管理入口。</small>
        </div>
      </div>
      <div class="dashboard-welcome__status">
        <Activity :size="17" />
        <span>业务信号实时同步</span>
      </div>
    </header>

    <section v-if="canViewOperations" class="operations-center">
      <header class="smart-lab-header">
        <div>
          <p>SMART LAB COMMAND / 运行总览</p>
          <h2>智慧实验室运行中心</h2>
        </div>
        <div class="smart-lab-header__status">
          <i />
          <span>实时态势在线</span>
          <strong>5 个核心域</strong>
        </div>
      </header>

      <RadialOrbitalTimeline :items="operations" />
    </section>
  </div>
</template>

<style scoped>
.smart-lab-dashboard {
  display: grid;
  gap: 18px;
}

.dashboard-welcome {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  overflow: hidden;
  padding: 18px 22px;
  border: 1px solid rgba(29, 99, 76, 0.13);
  border-radius: 20px;
  background:
    linear-gradient(110deg, rgba(255, 255, 255, 0.96), rgba(237, 247, 241, 0.93)),
    radial-gradient(circle at 85% 20%, rgba(53, 145, 111, 0.14), transparent 30%);
  box-shadow: 0 14px 42px rgba(24, 68, 53, 0.07);
}

.dashboard-welcome::after {
  position: absolute;
  right: -18px;
  bottom: -42px;
  width: 170px;
  height: 110px;
  border: 1px solid rgba(37, 119, 91, 0.13);
  border-radius: 50%;
  content: '';
  transform: rotate(-12deg);
}

.dashboard-welcome__copy {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 14px;
}

.dashboard-welcome__mark {
  display: grid;
  place-items: center;
  flex: 0 0 auto;
  width: 42px;
  height: 42px;
  border-radius: 14px;
  background: #164b3c;
  color: #dff5eb;
  box-shadow: 0 10px 24px rgba(22, 75, 60, 0.2);
}

.dashboard-welcome p,
.smart-lab-header p {
  margin: 0 0 5px;
  color: #27805f;
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.14em;
}

.dashboard-welcome h1 {
  margin: 0;
  color: #173e32;
  font: 800 clamp(23px, 2.5vw, 34px) / 1.2 Georgia, 'Noto Serif SC', serif;
  letter-spacing: -0.025em;
}

.dashboard-welcome small {
  display: block;
  margin-top: 5px;
  color: #73877f;
  font-size: 12px;
}

.dashboard-welcome__status {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 7px;
  padding: 8px 11px;
  border: 1px solid rgba(34, 124, 91, 0.13);
  border-radius: 999px;
  background: rgba(224, 244, 234, 0.82);
  color: #277156;
  font-size: 11px;
  font-weight: 700;
}

.operations-center {
  display: grid;
  gap: 16px;
  padding-top: 4px;
}

.smart-lab-header {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
}

.smart-lab-header h2 {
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
  .dashboard-welcome {
    align-items: flex-start;
    flex-direction: column;
    padding: 16px;
  }

  .smart-lab-header {
    align-items: flex-start;
    flex-direction: column;
    gap: 10px;
  }
}
</style>
