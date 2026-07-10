<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { extensionApi, extensionMockData } from '../api/modules'
import ResearchWorkspace from '../components/ResearchWorkspace.vue'
import type { ExtensionModuleKey, ExtensionModuleOverview } from '../types/api'

type MockColumn = {
  prop: string
  label: string
  minWidth?: number
}

type MockTable = {
  title: string
  columns: MockColumn[]
  records: Record<string, unknown>[]
}

const activeKey = ref<ExtensionModuleKey>('sample')
const modules = ref<ExtensionModuleOverview[]>([])

const mockTables: Record<ExtensionModuleKey, MockTable> = {
  sample: {
    title: '样品送检 Mock 数据',
    columns: [
      { prop: 'sampleNo', label: '样品编号', minWidth: 140 },
      { prop: 'sampleName', label: '样品名称', minWidth: 180 },
      { prop: 'inspectionItem', label: '送检项目', minWidth: 160 },
      { prop: 'owner', label: '提交人', minWidth: 120 },
      { prop: 'roomName', label: '实验室', minWidth: 120 },
      { prop: 'status', label: '状态', minWidth: 110 },
    ],
    records: extensionMockData.samples,
  },
  eln: {
    title: '电子实验记录本 Mock 数据',
    columns: [
      { prop: 'entryNo', label: '记录编号', minWidth: 140 },
      { prop: 'title', label: '标题', minWidth: 220 },
      { prop: 'author', label: '作者', minWidth: 120 },
      { prop: 'version', label: '版本', minWidth: 90 },
      { prop: 'status', label: '状态', minWidth: 110 },
      { prop: 'updatedAt', label: '更新时间', minWidth: 150 },
    ],
    records: extensionMockData.elnEntries,
  },
  research: {
    title: '科研活动 Mock 数据',
    columns: [
      { prop: 'projectNo', label: '项目编号', minWidth: 140 },
      { prop: 'activityName', label: '活动名称', minWidth: 180 },
      { prop: 'resourcesText', label: '资源占用', minWidth: 200 },
      { prop: 'status', label: '状态', minWidth: 110 },
      { prop: 'scheduledAt', label: '活动时间', minWidth: 150 },
    ],
    records: extensionMockData.researchActivities.map((item) => ({ ...item, resourcesText: item.resources.join('、') })),
  },
  panorama: {
    title: '3D 全景展示 Mock 数据',
    columns: [
      { prop: 'sceneNo', label: '场景编号', minWidth: 150 },
      { prop: 'sceneName', label: '场景名称', minWidth: 200 },
      { prop: 'resourceType', label: '资源类型', minWidth: 120 },
      { prop: 'hotspotsText', label: '热点', minWidth: 240 },
      { prop: 'visibility', label: '可见性', minWidth: 100 },
    ],
    records: extensionMockData.panoramas.map((item) => ({
      ...item,
      hotspotsText: extensionMockData.panoramaHotspots
        .filter((hotspot) => hotspot.sceneNo === item.sceneNo)
        .map((hotspot) => hotspot.name)
        .join('、'),
    })),
  },
  integration: {
    title: '数据对接 Mock 数据',
    columns: [
      { prop: 'clientId', label: '客户端编号', minWidth: 160 },
      { prop: 'systemName', label: '系统名称', minWidth: 180 },
      { prop: 'recentEndpoint', label: '最近调用接口', minWidth: 240 },
      { prop: 'statusCodeText', label: '状态码', minWidth: 100 },
      { prop: 'durationText', label: '耗时', minWidth: 90 },
      { prop: 'status', label: '状态', minWidth: 100 },
    ],
    records: extensionMockData.apiClients.map((client) => {
      const log = extensionMockData.apiLogs.find((item) => item.clientId === client.clientId)
      return {
        ...client,
        statusCodeText: log?.statusCode ?? '-',
        durationText: log ? `${log.durationMs}ms` : '-',
      }
    }),
  },
  deployment: {
    title: '部署支撑 Mock 数据',
    columns: [
      { prop: 'nodeNo', label: '节点编号', minWidth: 130 },
      { prop: 'nodeName', label: '节点名称', minWidth: 200 },
      { prop: 'ip', label: 'IP', minWidth: 120 },
      { prop: 'serviceStatus', label: '服务状态', minWidth: 110 },
      { prop: 'backupNo', label: '备份编号', minWidth: 130 },
      { prop: 'backupStatus', label: '备份状态', minWidth: 110 },
    ],
    records: extensionMockData.serverNodes.map((node, index) => ({
      ...node,
      backupNo: extensionMockData.backupRecords[index]?.backupNo ?? '-',
      backupStatus: extensionMockData.backupRecords[index]?.backupStatus ?? '-',
    })),
  },
}

const activeModule = computed(() => modules.value.find((item) => item.key === activeKey.value) ?? modules.value[0])
const activeMockTable = computed(() => mockTables[activeKey.value])
const activeHotspots = computed(() => extensionMockData.panoramaHotspots.filter((item) => item.sceneNo === 'PANO-2026-001'))

function statusTagType(status: string) {
  if (status.includes('待') || status.includes('申请') || status === 'DEGRADED' || status === 'WARN') {
    return 'warning'
  }
  if (status.includes('失败') || status === 'DOWN' || status === 'ERROR') {
    return 'danger'
  }
  if (status.includes('已') || status === 'UP' || status === '启用' || status === '200') {
    return 'success'
  }
  return 'info'
}

onMounted(async () => {
  modules.value = await extensionApi.modules()
})
</script>

<template>
  <div>
    <div class="lab-page-header">
      <div>
        <h1>扩展模块</h1>
        <p>按照需求与设计说明书预留 P2 扩展能力，当前以 Mock 数据演示前端入口与接口口径。</p>
      </div>
      <div class="extension-header-tags">
        <el-tag type="info">P2 预留</el-tag>
        <el-tag type="success">Mock 演示</el-tag>
        <el-tag type="warning">后端待接入</el-tag>
      </div>
    </div>

    <el-card shadow="never" class="extension-shell">
      <el-tabs v-model="activeKey" class="extension-tabs">
        <el-tab-pane v-for="item in modules" :key="item.key" :label="item.name" :name="item.key" />
      </el-tabs>

      <template v-if="activeModule">
        <template v-if="activeModule.key === 'research'">
          <section class="research-page-heading">
            <div>
              <h2>科研活动</h2>
              <p>集中处理科研项目、活动申请、会议纪要与成果归档。</p>
            </div>
          </section>
          <ResearchWorkspace />
        </template>

        <template v-else>
        <section class="extension-hero">
          <div>
            <div class="extension-kicker">{{ activeModule.subsystem }}</div>
            <h2>{{ activeModule.name }}</h2>
            <p>{{ activeModule.description }}</p>
          </div>
          <div class="extension-status-stack">
            <el-tag v-for="status in activeModule.statuses" :key="status" :type="statusTagType(status)">
              {{ status }}
            </el-tag>
          </div>
        </section>

        <el-descriptions :column="1" border class="extension-descriptions">
          <el-descriptions-item label="参与角色">
            <el-tag v-for="role in activeModule.roles" :key="role" class="inline-tag" effect="plain">
              {{ role }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="核心数据表">
            <el-tag v-for="table in activeModule.tables" :key="table" class="inline-tag" type="info" effect="plain">
              {{ table }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="典型流程">
            <el-steps :active="activeModule.flow.length" finish-status="success" simple>
              <el-step v-for="step in activeModule.flow" :key="step" :title="step" />
            </el-steps>
          </el-descriptions-item>
        </el-descriptions>

        <div class="extension-section-title">核心功能项</div>
        <div class="feature-grid">
          <el-card v-for="feature in activeModule.features" :key="feature.title" shadow="never" class="feature-card">
            <h3>{{ feature.title }}</h3>
            <p>{{ feature.description }}</p>
          </el-card>
        </div>

        <div v-if="activeModule.key === 'panorama'" class="panorama-preview">
          <div class="panorama-canvas">
            <div class="panorama-label">软件工程实验室 A302</div>
            <button
              v-for="(hotspot, index) in activeHotspots"
              :key="hotspot.id"
              class="hotspot"
              :style="{ left: `${24 + index * 24}%`, top: `${36 + (index % 2) * 24}%` }"
              type="button"
            >
              {{ index + 1 }}
            </button>
          </div>
          <div class="hotspot-list">
            <el-card v-for="hotspot in activeHotspots" :key="hotspot.id" shadow="never">
              <h3>{{ hotspot.name }}</h3>
              <p>{{ hotspot.description }}</p>
              <el-tag size="small">{{ hotspot.targetType }}</el-tag>
            </el-card>
          </div>
        </div>

        <div class="extension-section-title">接口清单</div>
        <el-table :data="activeModule.endpoints" border>
          <el-table-column prop="feature" label="功能" min-width="120" />
          <el-table-column prop="method" label="方法" width="90">
            <template #default="{ row }">
              <el-tag :type="row.method === 'GET' ? 'success' : row.method === 'POST' ? 'primary' : 'warning'" effect="plain">
                {{ row.method }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="path" label="接口路径" min-width="230" />
          <el-table-column prop="request" label="请求要点" min-width="180" />
          <el-table-column prop="response" label="响应要点" min-width="180" />
          <el-table-column prop="permission" label="权限" min-width="140" />
          <el-table-column prop="status" label="状态" min-width="130">
            <template #default="{ row }">
              <el-tag :type="statusTagType(row.status)">{{ row.status }}</el-tag>
            </template>
          </el-table-column>
        </el-table>

        <div class="extension-section-title">{{ activeMockTable.title }}</div>
        <el-alert
          title="后端接口尚未实现时，本页面使用 Mock 数据保持可预览；设置 VITE_REAL_API_MODULES=extensions 后，已封装的真实接口会按说明书路径请求。"
          type="info"
          :closable="false"
          class="mock-alert"
        />
        <el-table :data="activeMockTable.records" border>
          <el-table-column
            v-for="column in activeMockTable.columns"
            :key="column.prop"
            :prop="column.prop"
            :label="column.label"
            :min-width="column.minWidth"
          >
            <template #default="{ row }">
              <el-tag v-if="column.prop.toLowerCase().includes('status')" :type="statusTagType(String(row[column.prop]))">
                {{ row[column.prop] }}
              </el-tag>
              <span v-else>{{ row[column.prop] }}</span>
            </template>
          </el-table-column>
        </el-table>
        </template>
      </template>
    </el-card>
  </div>
</template>

<style scoped>
.extension-header-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: flex-end;
}

.extension-shell {
  border-radius: 8px;
}

.extension-tabs {
  margin-bottom: 16px;
}

.research-page-heading {
  padding: 4px 0 0;
}

.research-page-heading h2 {
  margin: 0 0 6px;
  font-size: 22px;
}

.research-page-heading p {
  margin: 0;
  color: var(--el-text-color-regular);
}

.extension-hero {
  display: flex;
  gap: 24px;
  align-items: flex-start;
  justify-content: space-between;
  padding: 20px;
  margin-bottom: 16px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 8px;
  background: var(--el-fill-color-lighter);
}

.extension-kicker {
  margin-bottom: 8px;
  color: var(--el-color-primary);
  font-size: 13px;
  font-weight: 700;
}

.extension-hero h2 {
  margin: 0 0 8px;
  font-size: 24px;
}

.extension-hero p {
  max-width: 780px;
  margin: 0;
  color: var(--el-text-color-regular);
  line-height: 1.7;
}

.extension-status-stack {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: flex-end;
  min-width: 220px;
}

.extension-descriptions {
  margin-bottom: 22px;
}

.inline-tag {
  margin: 3px 8px 3px 0;
}

.extension-section-title {
  margin: 22px 0 12px;
  font-size: 16px;
  font-weight: 700;
}

.feature-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 12px;
}

.feature-card {
  border-radius: 8px;
}

.feature-card h3,
.hotspot-list h3 {
  margin: 0 0 8px;
  font-size: 15px;
}

.feature-card p,
.hotspot-list p {
  margin: 0;
  color: var(--el-text-color-regular);
  line-height: 1.6;
}

.panorama-preview {
  display: grid;
  grid-template-columns: minmax(280px, 1.35fr) minmax(220px, 0.65fr);
  gap: 16px;
  margin-top: 18px;
}

.panorama-canvas {
  position: relative;
  min-height: 280px;
  overflow: hidden;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 8px;
  background:
    linear-gradient(160deg, rgba(52, 137, 219, 0.25), rgba(38, 180, 129, 0.14)),
    repeating-linear-gradient(90deg, rgba(40, 80, 120, 0.14) 0, rgba(40, 80, 120, 0.14) 2px, transparent 2px, transparent 42px),
    var(--el-fill-color);
}

.panorama-label {
  position: absolute;
  left: 18px;
  top: 18px;
  padding: 8px 12px;
  border-radius: 6px;
  color: var(--el-text-color-primary);
  background: rgba(255, 255, 255, 0.86);
  font-weight: 700;
}

.hotspot {
  position: absolute;
  display: inline-flex;
  width: 30px;
  height: 30px;
  align-items: center;
  justify-content: center;
  border: 2px solid #fff;
  border-radius: 50%;
  color: #fff;
  background: var(--el-color-primary);
  box-shadow: 0 8px 18px rgba(24, 45, 80, 0.22);
  cursor: pointer;
}

.hotspot-list {
  display: grid;
  gap: 10px;
}

.mock-alert {
  margin-bottom: 12px;
}

@media (max-width: 900px) {
  .extension-hero,
  .panorama-preview {
    grid-template-columns: 1fr;
  }

  .extension-hero {
    display: block;
  }

  .extension-status-stack {
    justify-content: flex-start;
    margin-top: 14px;
  }
}
</style>
