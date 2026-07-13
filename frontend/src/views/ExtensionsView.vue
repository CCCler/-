<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { extensionApi } from '../api/modules'
import ResearchWorkspace from '../components/ResearchWorkspace.vue'
import DeploymentSupportWorkspace from '../components/DeploymentSupportWorkspace.vue'
import ExtensionSamplePanel from '../components/ExtensionSamplePanel.vue'
import ExtensionElnPanel from '../components/ExtensionElnPanel.vue'
import DutyHygienePanel from '../components/DutyHygienePanel.vue'
import { useAuthStore } from '../stores/auth'
import type { ApiClient, ApiLog, ApiToken, DataDictionary, ExtensionModuleKey, ExtensionModuleOverview, SensorReadingPayload } from '../types/api'
import { publishCurrentAiPageFacts } from '../utils/aiPageContext'

const auth = useAuthStore()
const activeKey = ref<ExtensionModuleKey>('sample')
const modules = ref<ExtensionModuleOverview[]>([])

const canManageIntegration = computed(() => auth.can('system:view') || auth.user?.userType === 'admin')
const canViewDeployment = computed(() => auth.can('system:monitor:view') || auth.can('system:monitor:log:view') || auth.can('system:monitor:backup:record'))
const visibleModules = computed(() => modules.value.filter((item) => item.key !== 'panorama' && item.key !== 'sample' && item.key !== 'eln'
  && (item.key !== 'integration' || canManageIntegration.value)
  && (item.key !== 'deployment' || canViewDeployment.value)))
const activeModule = computed(() => visibleModules.value.find((item) => item.key === activeKey.value) ?? visibleModules.value[0])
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
    await refreshApiLogs(false)
    ElMessage.success('IoT 读数已写入')
  } finally {
    integrationLoading.value.reading = false
  }
}

async function refreshApiLogs(showMessage = true) {
  integrationLoading.value.logs = true
  try {
    integrationLogs.value = await extensionApi.apiLogs()
    if (showMessage) ElMessage.success('接口日志已刷新')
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
  publishCurrentAiPageFacts({
    modules: modules.value.map(({ key, name, statuses, description }) => ({ key, name, statuses, description })),
  })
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
        <h1>扩展业务工作台</h1>
        <p>集中办理样品送检、电子实验记录、科研活动、数据对接与部署支撑业务。</p>
      </div>
      <div class="extension-header-tags">
        <el-tag type="success">真实接口</el-tag>
        <el-tag type="primary">业务办理</el-tag>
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

        <DeploymentSupportWorkspace v-else-if="activeModule.key === 'deployment'" />

        <template v-else>
        <ExtensionSamplePanel v-if="activeModule.key === 'sample'" />
        <ExtensionElnPanel v-if="activeModule.key === 'eln'" />
        <DutyHygienePanel v-if="activeModule.key === 'duty'" />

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

.extension-section-title {
  margin: 22px 0 12px;
  font-size: 16px;
  font-weight: 700;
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
  .integration-grid,
  .reading-form {
    grid-template-columns: 1fr;
  }

  .integration-toolbar {
    align-items: flex-start;
    flex-direction: column;
  }

}
</style>
