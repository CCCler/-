<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { Document, FolderOpened, Monitor, Plus, Refresh } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { extensionApi } from '../api/modules'
import { useAuthStore } from '../stores/auth'
import type { BackupRecord, ServerNode, SystemLog } from '../types/api'

const auth = useAuthStore()
const health = ref<Record<string, unknown> | null>(null)
const checkedAt = ref('')
const nodes = ref<ServerNode[]>([])
const logs = ref<SystemLog[]>([])
const backups = ref<BackupRecord[]>([])
const backupVisible = ref(false)
const loading = reactive({ health: false, nodes: false, logs: false, backups: false, create: false })
const backupForm = reactive({ backupType: 'mysql', filePath: '' })

const canViewHealth = computed(() => auth.can('system:monitor:view'))
const canViewNodes = computed(() => auth.can('system:monitor:view'))
const canViewLogs = computed(() => auth.can('system:monitor:log:view'))
const canViewBackups = computed(() => auth.can('system:monitor:backup:record'))
const canCreateBackup = computed(() => auth.can('system:monitor:backup:record'))

function statusType(status: string) {
  if (status === 'UP' || status === '成功' || status === 'INFO') return 'success'
  if (status === 'DEGRADED' || status === 'WARN' || status === 'NOT_CONFIGURED') return 'warning'
  if (status === 'DOWN' || status === '失败' || status === 'ERROR') return 'danger'
  return 'info'
}

function healthLabel(value: unknown) {
  const status = String(value ?? '-')
  const labels: Record<string, string> = { UP: '正常', DOWN: '异常', NOT_CONFIGURED: '未配置' }
  return labels[status] ?? status
}

function updateCheckedAt() {
  checkedAt.value = new Intl.DateTimeFormat('zh-CN', {
    year: 'numeric', month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit', second: '2-digit', hour12: false,
  }).format(new Date())
}

async function refreshHealth(showMessage = true) {
  loading.health = true
  try {
    health.value = await extensionApi.systemHealth()
    updateCheckedAt()
    if (showMessage) ElMessage.success('健康状态已刷新')
  } catch (error: any) {
    ElMessage.error(error?.message ?? '健康检查失败')
  } finally {
    loading.health = false
  }
}

async function refreshNodes(showMessage = true) {
  loading.nodes = true
  try {
    nodes.value = await extensionApi.systemNodes()
    if (showMessage) ElMessage.success('服务器节点已刷新')
  } catch (error: any) {
    ElMessage.error(error?.message ?? '节点数据加载失败')
  } finally {
    loading.nodes = false
  }
}

async function refreshLogs(showMessage = true) {
  loading.logs = true
  try {
    logs.value = await extensionApi.systemLogs()
    if (showMessage) ElMessage.success('系统日志已刷新')
  } catch (error: any) {
    ElMessage.error(error?.message ?? '系统日志加载失败')
  } finally {
    loading.logs = false
  }
}

async function refreshBackups(showMessage = true) {
  loading.backups = true
  try {
    backups.value = await extensionApi.systemBackups()
    if (showMessage) ElMessage.success('备份记录已刷新')
  } catch (error: any) {
    ElMessage.error(error?.message ?? '备份记录加载失败')
  } finally {
    loading.backups = false
  }
}

function openBackupDialog() {
  backupForm.backupType = 'mysql'
  backupForm.filePath = ''
  backupVisible.value = true
}

async function submitBackup() {
  if (!backupForm.backupType || !backupForm.filePath.trim()) {
    ElMessage.warning('请填写备份类型和目标路径')
    return
  }

  loading.create = true
  try {
    await extensionApi.createSystemBackup({ backupType: backupForm.backupType, filePath: backupForm.filePath.trim() })
    backupVisible.value = false
    ElMessage.success('备份记录已登记，系统未执行真实备份')
    await refreshBackups(false)
  } catch (error: any) {
    ElMessage.error(error?.message ?? '创建备份失败')
  } finally {
    loading.create = false
  }
}

onMounted(async () => {
  const requests: Promise<void>[] = []
  if (canViewHealth.value) requests.push(refreshHealth(false))
  if (canViewNodes.value) requests.push(refreshNodes(false))
  if (canViewLogs.value) requests.push(refreshLogs(false))
  if (canViewBackups.value) requests.push(refreshBackups(false))
  await Promise.allSettled(requests)
})
</script>

<template>
  <section class="deployment-workspace" aria-label="部署支撑工作台">
    <div class="deployment-toolbar">
      <div>
        <h2>部署支撑</h2>
        <p>查看运行状态、节点与审计记录，并维护备份登记。</p>
      </div>
      <div class="deployment-actions">
        <el-button v-if="canViewHealth" :icon="Refresh" :loading="loading.health" @click="refreshHealth">刷新健康状态</el-button>
        <el-button v-if="canCreateBackup" type="primary" :icon="Plus" @click="openBackupDialog">登记备份记录</el-button>
      </div>
    </div>

    <div v-if="canViewHealth" class="health-summary">
      <div class="health-item">
        <span>系统状态</span>
        <el-tag :type="statusType(String(health?.status))">{{ healthLabel(health?.status) }}</el-tag>
      </div>
      <div class="health-item">
        <span>数据库</span>
        <el-tag :type="statusType(String(health?.database))">{{ healthLabel(health?.database) }}</el-tag>
      </div>
      <div class="health-item">
        <span>缓存服务</span>
        <el-tag :type="statusType(String(health?.redis))">{{ healthLabel(health?.redis) }}</el-tag>
      </div>
      <div class="health-item">
        <span>应用版本</span>
        <strong>{{ health?.version ?? '-' }}</strong>
      </div>
      <div class="health-item">
        <span>检查时间</span>
        <strong>{{ checkedAt || '-' }}</strong>
      </div>
    </div>

    <div class="deployment-grid">
      <el-card v-if="canViewNodes" shadow="never" class="deployment-panel">
        <template #header>
          <div class="deployment-panel-header"><span><el-icon><Monitor /></el-icon>服务器节点</span><el-button link :icon="Refresh" :loading="loading.nodes" @click="refreshNodes">刷新</el-button></div>
        </template>
        <el-table :data="nodes" border empty-text="暂无服务器节点">
          <el-table-column prop="nodeNo" label="节点编号" min-width="135" />
          <el-table-column prop="nodeName" label="节点名称" min-width="140" />
          <el-table-column prop="ip" label="IP" min-width="120" />
          <el-table-column prop="role" label="角色" min-width="110" />
          <el-table-column prop="serviceStatus" label="服务状态" min-width="105"><template #default="{ row }"><el-tag :type="statusType(row.serviceStatus)">{{ healthLabel(row.serviceStatus) }}</el-tag></template></el-table-column>
        </el-table>
      </el-card>

      <el-card v-if="canViewLogs" shadow="never" class="deployment-panel">
        <template #header>
          <div class="deployment-panel-header"><span><el-icon><Document /></el-icon>运行日志</span><el-button link :icon="Refresh" :loading="loading.logs" @click="refreshLogs">刷新</el-button></div>
        </template>
        <el-table :data="logs" border empty-text="暂无系统日志">
          <el-table-column prop="level" label="级别" width="90"><template #default="{ row }"><el-tag :type="statusType(row.level)">{{ row.level }}</el-tag></template></el-table-column>
          <el-table-column prop="serviceName" label="服务" min-width="130" />
          <el-table-column prop="message" label="日志内容" min-width="220" show-overflow-tooltip />
          <el-table-column prop="loggedAt" label="记录时间" min-width="165" />
        </el-table>
      </el-card>

      <el-card v-if="canViewBackups" shadow="never" class="deployment-panel deployment-backups">
        <template #header>
          <div class="deployment-panel-header"><span><el-icon><FolderOpened /></el-icon>备份记录</span><el-button link :icon="Refresh" :loading="loading.backups" @click="refreshBackups">刷新</el-button></div>
        </template>
        <el-table :data="backups" border empty-text="暂无备份记录">
          <el-table-column prop="backupNo" label="备份编号" min-width="150" />
          <el-table-column prop="backupType" label="类型" min-width="100" />
          <el-table-column prop="target" label="目标路径" min-width="240" show-overflow-tooltip />
          <el-table-column prop="backupStatus" label="状态" min-width="100"><template #default="{ row }"><el-tag :type="statusType(row.backupStatus)">{{ row.backupStatus }}</el-tag></template></el-table-column>
          <el-table-column prop="createdAt" label="创建时间" min-width="165" />
        </el-table>
      </el-card>
    </div>

    <el-dialog v-model="backupVisible" title="登记备份记录" width="480px">
      <el-form label-position="top">
        <el-form-item label="备份类型" required><el-select v-model="backupForm.backupType" class="full-width"><el-option label="MySQL 数据库" value="mysql" /><el-option label="应用文件" value="application" /><el-option label="完整快照" value="full" /></el-select></el-form-item>
        <el-form-item label="目标路径" required><el-input v-model="backupForm.filePath" placeholder="例如 /backup/lab_management.sql" /></el-form-item>
      </el-form>
      <el-alert title="仅登记备份信息，系统不会执行或验证真实备份。" type="warning" :closable="false" />
      <template #footer><el-button @click="backupVisible = false">取消</el-button><el-button type="primary" :loading="loading.create" @click="submitBackup">确认登记</el-button></template>
    </el-dialog>
  </section>
</template>

<style scoped>
.deployment-workspace { margin-top: 4px; }
.deployment-toolbar, .deployment-panel-header, .deployment-actions { display: flex; align-items: center; }
.deployment-toolbar { justify-content: space-between; gap: 16px; padding: 14px 16px; margin-bottom: 12px; border: 1px solid var(--el-border-color-lighter); border-radius: 8px; background: var(--el-fill-color-light); }
.deployment-toolbar h2 { margin: 0 0 4px; font-size: 20px; }
.deployment-toolbar p { margin: 0; color: var(--el-text-color-regular); }
.deployment-actions { flex-wrap: wrap; gap: 8px; }
.health-summary { display: grid; grid-template-columns: repeat(5, minmax(120px, 1fr)); gap: 10px; margin-bottom: 12px; }
.health-item { display: grid; gap: 6px; padding: 12px; border: 1px solid var(--el-border-color-lighter); border-radius: 8px; background: var(--el-bg-color); }
.health-item > span { color: var(--el-text-color-secondary); font-size: 13px; }
.health-item strong { color: var(--el-text-color-primary); font-size: 14px; overflow-wrap: anywhere; }
.deployment-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px; }
.deployment-panel { border-radius: 8px; }
.deployment-backups { grid-column: 1 / -1; }
.deployment-panel-header { justify-content: space-between; gap: 12px; }
.deployment-panel-header > span { display: inline-flex; align-items: center; gap: 6px; font-weight: 700; }
.full-width { width: 100%; }
@media (max-width: 960px) { .health-summary { grid-template-columns: repeat(2, minmax(0, 1fr)); } .deployment-grid { grid-template-columns: 1fr; } .deployment-backups { grid-column: auto; } }
@media (max-width: 640px) { .deployment-toolbar { align-items: flex-start; flex-direction: column; } .health-summary { grid-template-columns: 1fr; } }
</style>
