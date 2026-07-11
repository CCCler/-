<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { extensionApi, extensionMockData } from '../api/modules'
import ResearchWorkspace from '../components/ResearchWorkspace.vue'
import ExtensionSamplePanel from '../components/ExtensionSamplePanel.vue'
import ExtensionElnPanel from '../components/ExtensionElnPanel.vue'
import { useAuthStore } from '../stores/auth'
import type { ApiClient, ApiLog, ApiToken, DataDictionary, ExtensionModuleKey, ExtensionModuleOverview, SensorReadingPayload } from '../types/api'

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

const auth = useAuthStore()
const activeKey = ref<ExtensionModuleKey>('sample')
const modules = ref<ExtensionModuleOverview[]>([])

const mockTables: Record<ExtensionModuleKey, MockTable> = {
  sample: {
    title: '样品送检数据',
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
    title: '电子实验记录本数据',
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
    title: '科研活动数据',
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
    title: '3D 全景展示数据',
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
    title: '数据对接记录',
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
    title: '部署支撑数据',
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

const canManageIntegration = computed(() => auth.can('system:view') || auth.user?.userType === 'admin')
const visibleModules = computed(() => modules.value.filter((item) => item.key !== 'panorama' && (item.key !== 'integration' || canManageIntegration.value)))
const activeModule = computed(() => visibleModules.value.find((item) => item.key === activeKey.value) ?? visibleModules.value[0])
const activeMockTable = computed(() => mockTables[activeModule.value?.key ?? activeKey.value])
const activeHotspots = computed(() => extensionMockData.panoramaHotspots.filter((item) => item.sceneNo === 'PANO-2026-001'))
const integrationClient = ref({
  clientId: 'iot-simulator',
  clientSecret: 'open-api-demo-secret',
})
const integrationToken = ref<ApiToken | null>(null)
const integrationLabs = ref<Record<string, unknown>[]>([])
const integrationLogs = ref<ApiLog[]>([])
const integrationClients = ref<ApiClient[]>([])
const integrationDictionaries = ref<DataDictionary[]>([])
const integrationReadingForm = ref<SensorReadingPayload>({
  deviceCode: 'IOT-B402-TEMP-01',
  metric: 'temperature',
  value: 26.7,
  unit: 'C',
})
const integrationReadingResult = ref<Record<string, unknown> | null>(null)
const integrationLoading = ref({
  token: false,
  labs: false,
  reading: false,
  logs: false,
  clients: false,
  dictionaries: false,
  demo: false,
})
const maskedOpenToken = computed(() => {
  const token = integrationToken.value?.accessToken
  if (!token) {
    return '尚未获取'
  }
  return token.length > 18 ? `${token.slice(0, 10)}...${token.slice(-6)}` : token
})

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

async function fetchOpenToken() {
  integrationLoading.value.token = true
  try {
    integrationToken.value = await extensionApi.openAuthToken(integrationClient.value)
    ElMessage.success('开放接口 Token 获取成功')
  } finally {
    integrationLoading.value.token = false
  }
}

async function fetchOpenLabs() {
  integrationLoading.value.labs = true
  try {
    integrationLabs.value = await extensionApi.openLabs(integrationToken.value?.accessToken)
    ElMessage.success('开放实验室列表已刷新')
  } finally {
    integrationLoading.value.labs = false
  }
}

async function submitOpenReading() {
  integrationLoading.value.reading = true
  try {
    integrationReadingResult.value = await extensionApi.openIotReadings(
      {
        ...integrationReadingForm.value,
        value: Number(integrationReadingForm.value.value),
      },
      integrationToken.value?.accessToken,
    )
    ElMessage.success('IoT 读数已写入')
  } finally {
    integrationLoading.value.reading = false
  }
}

async function refreshApiLogs() {
  integrationLoading.value.logs = true
  try {
    integrationLogs.value = await extensionApi.apiLogs()
    ElMessage.success('接口日志已刷新')
  } finally {
    integrationLoading.value.logs = false
  }
}

async function refreshApiClients() {
  integrationLoading.value.clients = true
  try {
    integrationClients.value = await extensionApi.apiClients()
  } finally {
    integrationLoading.value.clients = false
  }
}

async function refreshDataDictionaries() {
  integrationLoading.value.dictionaries = true
  try {
    integrationDictionaries.value = await extensionApi.dataDictionaries()
  } finally {
    integrationLoading.value.dictionaries = false
  }
}

async function refreshIntegrationManagement() {
  await Promise.all([refreshApiClients(), refreshDataDictionaries(), refreshApiLogs()])
}

async function runIntegrationDemo() {
  integrationLoading.value.demo = true
  try {
    await fetchOpenToken()
    await fetchOpenLabs()
    await submitOpenReading()
    await refreshIntegrationManagement()
  } finally {
    integrationLoading.value.demo = false
  }
}

onMounted(async () => {
  modules.value = await extensionApi.modules()
  if (activeKey.value === 'integration' && !canManageIntegration.value) {
    activeKey.value = visibleModules.value[0]?.key ?? 'sample'
  }
  if (canManageIntegration.value) {
    await refreshIntegrationManagement()
  }
  if (auth.hasRole('student')) {
    activeKey.value = 'eln'
  }
})

watch(visibleModules, (items) => {
  if (!items.some((item) => item.key === activeKey.value)) {
    activeKey.value = items[0]?.key ?? 'sample'
  }
})
</script>

<template>
  <div>
    <div class="lab-page-header">
      <div>
        <h1>扩展模块</h1>
        <p>集中管理样品送检、电子实验记录、科研活动、全景展示、数据对接与部署支撑能力。</p>
      </div>
      <div class="extension-header-tags">
        <el-tag type="info">模块管理</el-tag>
        <el-tag type="success">开放接口</el-tag>
        <el-tag type="primary">运行审计</el-tag>
      </div>
    </div>

    <el-card shadow="never" class="extension-shell">
      <el-tabs v-model="activeKey" class="extension-tabs">
        <el-tab-pane v-for="item in visibleModules" :key="item.key" :label="item.name" :name="item.key" />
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

        <ExtensionSamplePanel v-if="activeModule.key === 'sample'" />
        <ExtensionElnPanel v-if="activeModule.key === 'eln'" />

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

        <template v-if="auth.hasRole('admin')">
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
        </template>

        <div v-if="activeModule.key === 'integration'" class="integration-workbench">
          <div class="extension-section-title">对接管理</div>
          <div class="integration-grid">
            <el-card shadow="never" class="integration-panel">
              <template #header>
                <div class="integration-panel-header">
                  <span>对接客户端</span>
                  <el-button link type="primary" :loading="integrationLoading.clients" @click="refreshApiClients">
                    刷新
                  </el-button>
                </div>
              </template>
              <el-table :data="integrationClients" border class="integration-table" empty-text="暂无对接客户端">
                <el-table-column prop="clientId" label="客户端编号" min-width="140" />
                <el-table-column prop="systemName" label="系统名称" min-width="150" />
                <el-table-column prop="recentEndpoint" label="最近调用" min-width="200" />
                <el-table-column prop="status" label="状态" width="90">
                  <template #default="{ row }">
                    <el-tag :type="statusTagType(String(row.status))">{{ row.status }}</el-tag>
                  </template>
                </el-table-column>
              </el-table>
            </el-card>

            <el-card shadow="never" class="integration-panel">
              <template #header>
                <div class="integration-panel-header">
                  <span>数据字典</span>
                  <el-button link type="primary" :loading="integrationLoading.dictionaries" @click="refreshDataDictionaries">
                    刷新
                  </el-button>
                </div>
              </template>
              <el-table :data="integrationDictionaries" border class="integration-table" empty-text="暂无数据字典">
                <el-table-column prop="dictCode" label="字典类型" min-width="150" />
                <el-table-column prop="dictName" label="字典名称" min-width="150" />
                <el-table-column prop="itemCount" label="条目数" width="90" />
                <el-table-column prop="enabledCount" label="启用数" width="90" />
              </el-table>
            </el-card>
          </div>

          <div class="extension-section-title">数据对接操作台</div>
          <div class="integration-toolbar">
            <div>
              <strong>当前开放 Token</strong>
              <span>{{ maskedOpenToken }}</span>
            </div>
            <el-button type="primary" :loading="integrationLoading.demo" @click="runIntegrationDemo">
              测试对接链路
            </el-button>
          </div>

          <div class="integration-grid">
            <el-card shadow="never" class="integration-panel">
              <template #header>
                <span>1. 获取开放 Token</span>
              </template>
              <el-form label-position="top">
                <el-form-item label="客户端编号">
                  <el-input v-model="integrationClient.clientId" placeholder="例如 iot-simulator" />
                </el-form-item>
                <el-form-item label="客户端密钥">
                  <el-input v-model="integrationClient.clientSecret" show-password />
                </el-form-item>
                <el-button type="primary" :loading="integrationLoading.token" @click="fetchOpenToken">
                  获取 Token
                </el-button>
              </el-form>
              <el-descriptions v-if="integrationToken" :column="1" size="small" border class="integration-result">
                <el-descriptions-item label="类型">{{ integrationToken.tokenType }}</el-descriptions-item>
                <el-descriptions-item label="有效期">{{ integrationToken.expiresIn }} 秒</el-descriptions-item>
                <el-descriptions-item label="范围">{{ integrationToken.scope }}</el-descriptions-item>
              </el-descriptions>
            </el-card>

            <el-card shadow="never" class="integration-panel">
              <template #header>
                <span>2. 查询开放实验室</span>
              </template>
              <el-button type="primary" plain :loading="integrationLoading.labs" @click="fetchOpenLabs">
                查询开放实验室
              </el-button>
              <el-table :data="integrationLabs" border class="integration-table" empty-text="点击按钮后显示开放实验室">
                <el-table-column prop="labCode" label="实验室编号" min-width="120" />
                <el-table-column prop="labName" label="实验室名称" min-width="180" />
                <el-table-column prop="location" label="位置" min-width="120" />
                <el-table-column prop="capacity" label="容量" width="80" />
                <el-table-column prop="openStatus" label="开放状态" min-width="100">
                  <template #default="{ row }">
                    <el-tag :type="statusTagType(String(row.openStatus))">{{ row.openStatus }}</el-tag>
                  </template>
                </el-table-column>
              </el-table>
            </el-card>

            <el-card shadow="never" class="integration-panel">
              <template #header>
                <span>3. 写入 IoT 读数</span>
              </template>
              <el-form label-position="top" class="reading-form">
                <el-form-item label="设备编码">
                  <el-input v-model="integrationReadingForm.deviceCode" />
                </el-form-item>
                <el-form-item label="指标">
                  <el-input v-model="integrationReadingForm.metric" />
                </el-form-item>
                <el-form-item label="数值">
                  <el-input-number v-model="integrationReadingForm.value" :precision="2" :step="0.1" />
                </el-form-item>
                <el-form-item label="单位">
                  <el-input v-model="integrationReadingForm.unit" />
                </el-form-item>
                <el-button type="primary" :loading="integrationLoading.reading" @click="submitOpenReading">
                  写入读数
                </el-button>
              </el-form>
              <el-alert
                v-if="integrationReadingResult"
                :title="`写入结果：${integrationReadingResult.accepted ? '已接收' : '已提交'}`"
                type="success"
                :closable="false"
                class="integration-result"
              />
            </el-card>

            <el-card shadow="never" class="integration-panel">
              <template #header>
                <span>4. 查看接口日志</span>
              </template>
              <el-button type="primary" plain :loading="integrationLoading.logs" @click="refreshApiLogs">
                刷新接口日志
              </el-button>
              <el-table :data="integrationLogs" border class="integration-table" empty-text="刷新后显示最近调用记录">
                <el-table-column prop="clientId" label="客户端" min-width="120" />
                <el-table-column prop="method" label="方法" width="80" />
                <el-table-column prop="endpoint" label="接口路径" min-width="190" />
                <el-table-column prop="statusCode" label="状态码" width="90">
                  <template #default="{ row }">
                    <el-tag :type="statusTagType(String(row.statusCode))">{{ row.statusCode }}</el-tag>
                  </template>
                </el-table-column>
                <el-table-column prop="durationMs" label="耗时(ms)" width="100" />
                <el-table-column prop="calledAt" label="调用时间" min-width="160" />
              </el-table>
            </el-card>
          </div>
        </div>

        <template v-if="activeKey !== 'sample' && activeKey !== 'eln'">
        <div class="extension-section-title">{{ activeMockTable.title }}</div>
        <el-alert
          :title="activeModule.key === 'integration'
            ? '可通过开放接口完成令牌签发、实验室查询、IoT 数据写入和调用日志审计。'
            : '当前模块展示核心数据与接口口径，便于统一管理扩展业务能力。'"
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

.integration-workbench {
  margin-top: 4px;
}

.integration-toolbar {
  display: flex;
  gap: 16px;
  align-items: center;
  justify-content: space-between;
  padding: 14px 16px;
  margin-bottom: 12px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 8px;
  background: var(--el-fill-color-light);
}

.integration-toolbar div {
  display: grid;
  gap: 4px;
}

.integration-toolbar span {
  color: var(--el-text-color-regular);
  font-family: ui-monospace, SFMono-Regular, Consolas, 'Liberation Mono', monospace;
}

.integration-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(280px, 1fr));
  gap: 12px;
}

.integration-panel {
  border-radius: 8px;
}

.integration-panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.integration-result,
.integration-table {
  margin-top: 12px;
}

.reading-form {
  display: grid;
  grid-template-columns: repeat(2, minmax(160px, 1fr));
  gap: 0 12px;
}

@media (max-width: 900px) {
  .extension-hero,
  .panorama-preview,
  .integration-grid,
  .reading-form {
    grid-template-columns: 1fr;
  }

  .extension-hero {
    display: block;
  }

  .integration-toolbar {
    align-items: flex-start;
    flex-direction: column;
  }

  .extension-status-stack {
    justify-content: flex-start;
    margin-top: 14px;
  }
}
</style>
