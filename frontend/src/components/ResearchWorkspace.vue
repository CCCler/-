<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { extensionApi } from '../api/modules'
import { useAuthStore } from '../stores/auth'
import type { ResearchActivity, ResearchMinutes, ResearchOutput, ResearchProject, ResearchProjectOption } from '../types/api'

type ResearchView = 'projects' | 'activities' | 'minutes' | 'outputs'

const researchViews: Array<{ name: ResearchView; label: string; userTypes: string[] }> = [
  { name: 'projects', label: '项目台账', userTypes: ['admin', 'leader', 'teacher', 'researcher'] },
  { name: 'activities', label: '活动申请', userTypes: ['admin', 'leader', 'manager', 'teacher', 'researcher'] },
  { name: 'minutes', label: '会议纪要', userTypes: ['admin', 'leader', 'teacher', 'researcher'] },
  { name: 'outputs', label: '成果归档', userTypes: ['admin', 'leader', 'teacher', 'researcher'] },
]

const auth = useAuthStore()
const activeView = ref<ResearchView>('projects')
const loading = ref(false)
const actionLoading = ref(false)
const projects = ref<ResearchProject[]>([])
const projectOptions = ref<ResearchProjectOption[]>([])
const activities = ref<ResearchActivity[]>([])
const minutes = ref<ResearchMinutes[]>([])
const outputs = ref<ResearchOutput[]>([])
const projectVisible = ref(false)
const activityVisible = ref(false)
const minutesVisible = ref(false)
const outputVisible = ref(false)
const approvalVisible = ref(false)
const selectedActivity = ref<ResearchActivity | null>(null)
const resourceInput = ref('')

const projectForm = reactive({ projectName: '', leaderId: undefined as number | undefined, startDate: '', endDate: '', status: 'active' })
const activityForm = reactive({ projectId: undefined as number | undefined, activityName: '', startTime: '', endTime: '', resources: [] as string[] })
const minutesForm = reactive({ activityId: undefined as number | undefined, title: '', content: '', fileId: undefined as number | undefined })
const outputForm = reactive({ projectId: undefined as number | undefined, title: '', outputType: 'report', fileId: undefined as number | undefined, status: 'archived' })
const approvalForm = reactive({ comment: '' })

const visibleViews = computed(() => researchViews.filter((view) => view.userTypes.includes(auth.user?.userType ?? '')))
const canAccess = (view: ResearchView) => visibleViews.value.some((item) => item.name === view)
const canApprove = computed(() => ['leader', 'manager', 'admin'].includes(auth.user?.userType ?? ''))
const activityProjects = computed(() => projects.value.length > 0 ? projects.value : projectOptions.value)
const minutesActivities = computed(() => activities.value.filter((item) => ['approved', 'archived'].includes(item.status)))

const statusText: Record<string, string> = {
  pending: '待审批',
  approved: '已通过',
  rejected: '已驳回',
  archived: '已归档',
  active: '进行中',
  draft: '草稿',
}

function statusLabel(status: string) {
  return statusText[status] ?? status
}

function statusType(status: string) {
  if (status === 'pending' || status === 'draft') return 'warning'
  if (status === 'approved' || status === 'active' || status === 'archived') return 'success'
  if (status === 'rejected') return 'danger'
  return 'info'
}

async function load() {
  const firstVisibleView = visibleViews.value[0]
  if (!firstVisibleView) return
  if (!canAccess(activeView.value)) activeView.value = firstVisibleView.name
  loading.value = true
  try {
    const requests: Array<Promise<void>> = []
    if (canAccess('projects')) requests.push(refreshProjects())
    if (canAccess('activities')) {
      requests.push(refreshActivities())
      if (!canAccess('projects')) requests.push(refreshProjectOptions())
    }
    if (canAccess('minutes')) requests.push(refreshMinutes())
    if (canAccess('outputs')) requests.push(refreshOutputs())
    const results = await Promise.allSettled(requests)
    if (results.some((result) => result.status === 'rejected')) {
      ElMessage.warning('部分科研数据加载失败，请稍后刷新')
    }
  } finally {
    loading.value = false
  }
}

async function refreshProjects() {
  projects.value = await extensionApi.researchProjects()
}

async function refreshProjectOptions() {
  projectOptions.value = await extensionApi.researchProjectOptions()
}

async function refreshActivities() {
  activities.value = await extensionApi.researchActivities()
}

async function refreshMinutes() {
  minutes.value = await extensionApi.researchMinutes()
}

async function refreshOutputs() {
  outputs.value = await extensionApi.researchOutputs()
}

async function syncCurrentList(refresh: () => Promise<void>, warning: string) {
  try {
    await refresh()
  } catch {
    ElMessage.warning(warning)
  }
}

function showSubmitError(error: unknown, action: string) {
  const detail = error instanceof Error && error.message && !error.message.startsWith('Request failed')
    ? `：${error.message}`
    : ''
  ElMessage.error(`${action}失败${detail}，请检查填写内容或稍后重试`)
}

function resetProject() {
  Object.assign(projectForm, { projectName: '', leaderId: undefined, startDate: '', endDate: '', status: 'active' })
}

function resetActivity() {
  Object.assign(activityForm, { projectId: undefined, activityName: '', startTime: '', endTime: '', resources: [] })
  resourceInput.value = ''
}

function resetMinutes() {
  Object.assign(minutesForm, { activityId: undefined, title: '', content: '', fileId: undefined })
}

function resetOutput() {
  Object.assign(outputForm, { projectId: undefined, title: '', outputType: 'report', fileId: undefined, status: 'archived' })
}

function addResource() {
  const value = resourceInput.value.trim()
  if (value && !activityForm.resources.includes(value)) activityForm.resources.push(value)
  resourceInput.value = ''
}

function removeResource(resource: string) {
  activityForm.resources = activityForm.resources.filter((item) => item !== resource)
}

async function submitProject() {
  if (!projectForm.projectName.trim()) return ElMessage.warning('请填写项目名称')
  actionLoading.value = true
  try {
    const project = await extensionApi.createResearchProject({ ...projectForm, projectName: projectForm.projectName.trim() })
    projects.value = [project, ...projects.value.filter((item) => item.id !== project.id)]
    ElMessage.success('项目已建档')
    projectVisible.value = false
    resetProject()
    await syncCurrentList(refreshProjects, '项目已建档，列表同步失败，请稍后刷新')
  } catch (error) {
    showSubmitError(error, '项目建档')
  } finally {
    actionLoading.value = false
  }
}

async function submitActivity() {
  if (!activityForm.projectId || !activityForm.activityName.trim() || !activityForm.startTime || !activityForm.endTime) {
    return ElMessage.warning('请完整填写活动信息')
  }
  actionLoading.value = true
  try {
    const activity = await extensionApi.createResearchActivity({ ...activityForm, projectId: activityForm.projectId, activityName: activityForm.activityName.trim() })
    activities.value = [activity, ...activities.value.filter((item) => item.id !== activity.id)]
    activeView.value = 'activities'
    ElMessage.success('活动申请已提交')
    activityVisible.value = false
    resetActivity()
    await syncCurrentList(refreshActivities, '申请已提交，列表同步失败，请稍后刷新')
  } catch (error) {
    showSubmitError(error, '活动申请')
  } finally {
    actionLoading.value = false
  }
}

function openApproval(activity: ResearchActivity) {
  selectedActivity.value = activity
  approvalForm.comment = ''
  approvalVisible.value = true
}

async function submitApproval(status: 'approved' | 'rejected') {
  if (!selectedActivity.value) return
  actionLoading.value = true
  try {
    await extensionApi.approveResearchActivity(selectedActivity.value.id, { status, comment: approvalForm.comment })
    ElMessage.success(status === 'approved' ? '活动已通过审批' : '活动已驳回')
    approvalVisible.value = false
    await syncCurrentList(refreshActivities, '审批已完成，列表同步失败，请稍后刷新')
  } catch (error) {
    showSubmitError(error, '活动审批')
  } finally {
    actionLoading.value = false
  }
}

async function submitMinutes() {
  if (!minutesForm.activityId || !minutesForm.title.trim() || !minutesForm.content.trim()) {
    return ElMessage.warning('请完整填写会议纪要')
  }
  actionLoading.value = true
  try {
    const record = await extensionApi.createResearchMinutes({ ...minutesForm, activityId: minutesForm.activityId, title: minutesForm.title.trim(), content: minutesForm.content.trim() })
    minutes.value = [record, ...minutes.value.filter((item) => item.id !== record.id)]
    ElMessage.success('会议纪要已记录')
    minutesVisible.value = false
    resetMinutes()
    await syncCurrentList(refreshMinutes, '纪要已保存，列表同步失败，请稍后刷新')
  } catch (error) {
    showSubmitError(error, '会议纪要保存')
  } finally {
    actionLoading.value = false
  }
}

async function submitOutput() {
  if (!outputForm.projectId || !outputForm.title.trim()) return ElMessage.warning('请完整填写成果信息')
  actionLoading.value = true
  try {
    const output = await extensionApi.createResearchOutput({ ...outputForm, projectId: outputForm.projectId, title: outputForm.title.trim() })
    outputs.value = [output, ...outputs.value.filter((item) => item.id !== output.id)]
    ElMessage.success('成果已归档')
    outputVisible.value = false
    resetOutput()
    await syncCurrentList(refreshOutputs, '成果已归档，列表同步失败，请稍后刷新')
  } catch (error) {
    showSubmitError(error, '成果归档')
  } finally {
    actionLoading.value = false
  }
}

onMounted(load)
</script>

<template>
  <section class="research-workspace" v-loading="loading">
    <div class="research-toolbar">
      <el-tabs v-if="visibleViews.length" v-model="activeView" class="research-tabs">
        <el-tab-pane v-for="view in visibleViews" :key="view.name" :label="view.label" :name="view.name" />
      </el-tabs>
      <el-button v-if="canAccess('projects') && activeView === 'projects'" type="primary" @click="resetProject(); projectVisible = true">新建项目</el-button>
      <el-button v-else-if="canAccess('activities') && activeView === 'activities'" type="primary" @click="resetActivity(); activityVisible = true">申请活动</el-button>
      <el-button v-else-if="canAccess('minutes') && activeView === 'minutes'" type="primary" @click="resetMinutes(); minutesVisible = true">记录纪要</el-button>
      <el-button v-else-if="canAccess('outputs') && activeView === 'outputs'" type="primary" @click="resetOutput(); outputVisible = true">成果归档</el-button>
    </div>

    <el-empty v-if="!visibleViews.length" description="当前身份暂无科研功能权限" />

    <el-table v-else-if="activeView === 'projects'" :data="projects" border>
      <el-table-column prop="projectNo" label="项目编号" min-width="180" />
      <el-table-column prop="projectName" label="项目名称" min-width="220" />
      <el-table-column prop="leader" label="负责人" min-width="120" />
      <el-table-column prop="period" label="项目周期" min-width="180" />
      <el-table-column prop="status" label="状态" width="110"><template #default="{ row }"><el-tag :type="statusType(row.status)">{{ statusLabel(row.status) }}</el-tag></template></el-table-column>
    </el-table>

    <el-table v-else-if="activeView === 'activities'" :data="activities" border>
      <el-table-column prop="activityNo" label="活动编号" min-width="180" />
      <el-table-column prop="projectNo" label="项目编号" min-width="170" />
      <el-table-column prop="activityName" label="活动名称" min-width="180" />
      <el-table-column label="资源占用" min-width="200"><template #default="{ row }">{{ row.resources?.join('、') || '-' }}</template></el-table-column>
      <el-table-column prop="scheduledAt" label="开始时间" min-width="160" />
      <el-table-column prop="approveComment" label="审批意见" min-width="160"><template #default="{ row }">{{ row.approveComment || '-' }}</template></el-table-column>
      <el-table-column prop="status" label="状态" width="110"><template #default="{ row }"><el-tag :type="statusType(row.status)">{{ statusLabel(row.status) }}</el-tag></template></el-table-column>
      <el-table-column label="操作" width="100" fixed="right"><template #default="{ row }"><el-button v-if="canApprove && row.status === 'pending'" class="research-approval-action" type="warning" link @click="openApproval(row)">审批</el-button><span v-else>-</span></template></el-table-column>
    </el-table>

    <el-table v-else-if="activeView === 'minutes'" :data="minutes" border>
      <el-table-column prop="activityNo" label="活动编号" min-width="180" />
      <el-table-column prop="activityName" label="关联活动" min-width="180" />
      <el-table-column prop="title" label="纪要标题" min-width="180" />
      <el-table-column prop="content" label="纪要内容" min-width="280" show-overflow-tooltip />
      <el-table-column prop="recorder" label="记录人" min-width="120" />
      <el-table-column prop="createdAt" label="记录时间" min-width="160" />
    </el-table>

    <el-table v-else :data="outputs" border>
      <el-table-column prop="outputNo" label="成果编号" min-width="180" />
      <el-table-column prop="projectNo" label="项目编号" min-width="170" />
      <el-table-column prop="title" label="成果标题" min-width="220" />
      <el-table-column prop="outputType" label="成果类型" min-width="130" />
      <el-table-column prop="fileId" label="文件 ID" width="110"><template #default="{ row }">{{ row.fileId ?? '-' }}</template></el-table-column>
      <el-table-column prop="status" label="状态" width="110"><template #default="{ row }"><el-tag :type="statusType(row.status)">{{ statusLabel(row.status) }}</el-tag></template></el-table-column>
    </el-table>

    <el-dialog v-model="projectVisible" title="新建科研项目" width="520px">
      <el-form label-position="top"><el-form-item label="项目名称" required><el-input v-model="projectForm.projectName" /></el-form-item><el-form-item label="负责人 ID"><el-input-number v-model="projectForm.leaderId" :min="1" /></el-form-item><el-form-item label="项目周期"><el-date-picker v-model="projectForm.startDate" value-format="YYYY-MM-DD" type="date" placeholder="开始日期" /><span class="date-divider">至</span><el-date-picker v-model="projectForm.endDate" value-format="YYYY-MM-DD" type="date" placeholder="结束日期" /></el-form-item></el-form>
      <template #footer><el-button @click="projectVisible = false">取消</el-button><el-button type="primary" :loading="actionLoading" @click="submitProject">建档</el-button></template>
    </el-dialog>

    <el-dialog v-model="activityVisible" title="科研活动申请" width="560px">
      <el-form label-position="top"><el-form-item label="所属项目" required><el-select v-model="activityForm.projectId" class="full-width"><el-option v-for="project in activityProjects" :key="project.id" :label="`${project.projectNo} · ${project.projectName}`" :value="project.id" /></el-select></el-form-item><el-form-item label="活动名称" required><el-input v-model="activityForm.activityName" /></el-form-item><el-form-item label="活动时间" required><el-date-picker v-model="activityForm.startTime" value-format="YYYY-MM-DD HH:mm:ss" type="datetime" placeholder="开始时间" /><span class="date-divider">至</span><el-date-picker v-model="activityForm.endTime" value-format="YYYY-MM-DD HH:mm:ss" type="datetime" placeholder="结束时间" /></el-form-item><el-form-item label="资源占用"><div class="resource-input"><el-input v-model="resourceInput" placeholder="例如 LAB-A302" @keyup.enter="addResource" /><el-button @click="addResource">添加</el-button></div><div class="resource-tags"><el-tag v-for="resource in activityForm.resources" :key="resource" closable @close="removeResource(resource)">{{ resource }}</el-tag></div></el-form-item></el-form>
      <template #footer><el-button @click="activityVisible = false">取消</el-button><el-button type="primary" :loading="actionLoading" @click="submitActivity">提交申请</el-button></template>
    </el-dialog>

    <el-dialog v-model="minutesVisible" title="记录会议纪要" width="560px">
      <el-form label-position="top"><el-form-item label="关联活动" required><el-select v-model="minutesForm.activityId" class="full-width"><el-option v-for="activity in minutesActivities" :key="activity.id" :label="`${activity.activityNo} · ${activity.activityName}`" :value="activity.id" /></el-select></el-form-item><el-form-item label="纪要标题" required><el-input v-model="minutesForm.title" /></el-form-item><el-form-item label="纪要内容" required><el-input v-model="minutesForm.content" type="textarea" :rows="5" /></el-form-item><el-form-item label="文件 ID"><el-input-number v-model="minutesForm.fileId" :min="1" /></el-form-item></el-form>
      <template #footer><el-button @click="minutesVisible = false">取消</el-button><el-button type="primary" :loading="actionLoading" @click="submitMinutes">保存纪要</el-button></template>
    </el-dialog>

    <el-dialog v-model="outputVisible" title="科研成果归档" width="520px">
      <el-form label-position="top"><el-form-item label="所属项目" required><el-select v-model="outputForm.projectId" class="full-width"><el-option v-for="project in projects" :key="project.id" :label="`${project.projectNo} · ${project.projectName}`" :value="project.id" /></el-select></el-form-item><el-form-item label="成果标题" required><el-input v-model="outputForm.title" /></el-form-item><el-form-item label="成果类型"><el-select v-model="outputForm.outputType" class="full-width"><el-option label="报告" value="report" /><el-option label="论文" value="paper" /><el-option label="专利" value="patent" /><el-option label="数据集" value="dataset" /></el-select></el-form-item><el-form-item label="文件 ID"><el-input-number v-model="outputForm.fileId" :min="1" /></el-form-item></el-form>
      <template #footer><el-button @click="outputVisible = false">取消</el-button><el-button type="primary" :loading="actionLoading" @click="submitOutput">归档</el-button></template>
    </el-dialog>

    <el-dialog v-model="approvalVisible" title="科研活动审批" width="500px">
      <el-form label-position="top"><el-form-item label="活动"><el-input :model-value="selectedActivity?.activityName" disabled /></el-form-item><el-form-item label="审批意见"><el-input v-model="approvalForm.comment" type="textarea" :rows="4" placeholder="填写审批意见" /></el-form-item></el-form>
      <template #footer><el-button :loading="actionLoading" @click="submitApproval('rejected')">驳回</el-button><el-button type="primary" :loading="actionLoading" @click="submitApproval('approved')">通过</el-button></template>
    </el-dialog>
  </section>
</template>

<style scoped>
.research-workspace { margin-top: 22px; }
.research-toolbar { display: flex; align-items: center; justify-content: space-between; gap: 16px; margin-bottom: 12px; border-bottom: 1px solid var(--el-border-color-lighter); }
.research-tabs { flex: 1; }
.research-tabs :deep(.el-tabs__header) { margin-bottom: 0; }
.full-width { width: 100%; }
.date-divider { margin: 0 8px; color: var(--el-text-color-secondary); }
.resource-input { display: flex; width: 100%; gap: 8px; }
.resource-tags { display: flex; flex-wrap: wrap; gap: 6px; margin-top: 8px; }
@media (max-width: 720px) { .research-toolbar { align-items: stretch; flex-direction: column; } .date-divider { display: inline-block; margin: 6px 8px; } }
</style>
