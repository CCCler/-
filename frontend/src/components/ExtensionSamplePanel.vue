<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { extensionApi, systemApi } from '../api/modules'
import { useAuthStore } from '../stores/auth'

type ActionKey = 'createSample' | 'createApplication' | 'assignTask' | 'createReport'

const auth = useAuthStore()
const actionLoading = ref<ActionKey | null>(null)
const loading = ref(false)
const samples = ref<any[]>([])
const applications = ref<any[]>([])
const tasks = ref<any[]>([])
const allTasks = ref<any[]>([])
const reports = ref<any[]>([])
const users = ref<any[]>([])

const dialogVisible = reactive<Record<ActionKey, boolean>>({
  createSample: false,
  createApplication: false,
  assignTask: false,
  createReport: false,
})

const sampleForm = reactive({ sampleName: '', sampleType: '', inspectionItem: '' })
const applicationForm = reactive({ sampleId: '', inspectionItem: '', description: '' })
const taskForm = reactive({ taskNo: '', assigneeId: '', scheduleDate: '' })
const reportForm = reactive({ taskNo: '', conclusion: '' })

function openDialog(key: ActionKey) {
  if (key === 'createSample') {
    sampleForm.sampleName = ''
    sampleForm.sampleType = ''
    sampleForm.inspectionItem = ''
  } else if (key === 'createApplication') {
    applicationForm.sampleId = ''
    applicationForm.inspectionItem = ''
    applicationForm.description = ''
  } else if (key === 'assignTask') {
    taskForm.taskNo = ''
    taskForm.assigneeId = ''
    taskForm.scheduleDate = ''
  } else if (key === 'createReport') {
    reportForm.taskNo = ''
    reportForm.conclusion = ''
  }
  dialogVisible[key] = true
}

async function loadUsers() {
  try {
    const u = await systemApi.users()
    users.value = Array.isArray(u) ? u : []
  } catch { /* ignore */ }
}

async function loadData() {
  loading.value = true
  try {
    const [s, a, t, r] = await Promise.all([
      extensionApi.samples(),
      extensionApi.inspectionApplications(),
      extensionApi.inspectionTasks(),
      extensionApi.inspectionReports(),
    ])
    samples.value = Array.isArray(s) ? s : []
    applications.value = Array.isArray(a) ? a : []
    allTasks.value = Array.isArray(t) ? t : []
    // 管理员和实验室管理员看全部任务，其他角色只看分配给自己的
    if (auth.hasRole('admin', 'manager')) {
      tasks.value = allTasks.value
    } else {
      const userName = auth.user?.realName ?? ''
      tasks.value = allTasks.value.filter(task => task.assignee === userName)
    }
    reports.value = Array.isArray(r) ? r : []
  } catch (e: any) {
    console.error('加载样品数据失败:', e)
    ElMessage.error('加载数据失败: ' + (e?.message ?? '未知错误'))
  } finally {
    loading.value = false
  }
}

async function doAction(key: ActionKey, fn: () => Promise<unknown>) {
  actionLoading.value = key
  try {
    await fn()
    ElMessage.success('操作成功')
    dialogVisible[key] = false
    await loadData()
  } catch (e: any) {
    ElMessage.error(e?.message ?? '操作失败')
  } finally {
    actionLoading.value = null
  }
}

async function submitSample() {
  if (!sampleForm.sampleName.trim() || !sampleForm.sampleType.trim()) {
    ElMessage.warning('请填写样品名称和样品类型')
    return
  }
  await doAction('createSample', () => extensionApi.createSample({
    sampleName: sampleForm.sampleName.trim(), sampleType: sampleForm.sampleType.trim(),
    inspectionItem: sampleForm.inspectionItem || undefined,
  } as any))
}

async function submitApplication() {
  if (!applicationForm.sampleId.trim() || !applicationForm.inspectionItem.trim()) {
    ElMessage.warning('请填写样品编号和检测项目')
    return
  }
  actionLoading.value = 'createApplication'
  try {
    const result: any = await extensionApi.createInspectionApplication({
      sampleNo: applicationForm.sampleId.trim(), inspectionItem: applicationForm.inspectionItem.trim(),
      description: applicationForm.description || undefined,
    } as any)
    ElMessage.success(`申请创建成功！任务编号：${result.taskNo}（已自动创建，可用于分派）`)
    dialogVisible.createApplication = false
    await loadData()
  } catch (e: any) {
    ElMessage.error(e?.message ?? '送检申请失败')
  } finally {
    actionLoading.value = null
  }
}

async function submitAssignTask() {
  if (!taskForm.taskNo.trim() || !taskForm.assigneeId) {
    ElMessage.warning('请选择待分派任务和检测人员')
    return
  }
  await doAction('assignTask', () => extensionApi.assignInspectionTask({
    taskNo: taskForm.taskNo,
    assigneeId: taskForm.assigneeId ? Number(taskForm.assigneeId) : undefined,
    scheduleDate: taskForm.scheduleDate || undefined,
  }))
}

async function submitReport() {
  if (!reportForm.taskNo.trim() || !reportForm.conclusion.trim()) {
    ElMessage.warning('请填写任务编号和检测结论')
    return
  }
  await doAction('createReport', () => extensionApi.createInspectionReport({
    taskNo: reportForm.taskNo.trim(), conclusion: reportForm.conclusion.trim(),
  } as any))
}

onMounted(() => { loadData(); loadUsers() })
</script>

<template>
  <div>
    <div class="extension-section-title">快捷操作</div>
    <div class="action-bar">
      <el-button v-if="auth.hasRole('researcher', 'admin', 'manager')" type="primary" @click="openDialog('createSample')">登记样品</el-button>
      <el-button v-if="auth.hasRole('researcher', 'admin')" type="primary" @click="openDialog('createApplication')">送检申请</el-button>
      <el-button v-if="auth.hasRole('manager', 'admin')" type="warning" @click="openDialog('assignTask')">分派任务</el-button>
      <el-button v-if="auth.hasRole('admin', 'manager')" type="success" @click="openDialog('createReport')">归档报告</el-button>
    </div>

    <!-- 样品列表 -->
    <div class="extension-section-title">样品列表</div>
    <el-table v-loading="loading" :data="samples" border size="small">
      <el-table-column prop="sampleNo" label="样品编号" min-width="170" />
      <el-table-column prop="sampleName" label="样品名称" min-width="150" />
      <el-table-column prop="sampleType" label="类型" min-width="90" />
      <el-table-column prop="inspectionItem" label="送检项目" min-width="140" />
      <el-table-column prop="status" label="状态" min-width="100" />
      <el-table-column prop="ownerName" label="提交人" min-width="100" />
      <el-table-column prop="createdAt" label="创建时间" min-width="150" />
    </el-table>

    <!-- 送检申请列表 -->
    <template v-if="!auth.hasRole('manager')">
    <div class="extension-section-title">送检申请</div>
    <el-table v-loading="loading" :data="applications" border size="small">
      <el-table-column prop="applicationNo" label="申请编号" min-width="170" />
      <el-table-column prop="sampleNo" label="样品编号" min-width="160" />
      <el-table-column prop="sampleName" label="样品名称" min-width="140" />
      <el-table-column prop="inspectionItem" label="检测项目" min-width="140" />
      <el-table-column prop="description" label="申请说明" min-width="160" />
      <el-table-column prop="applicant" label="申请人" min-width="100" />
      <el-table-column prop="status" label="状态" min-width="100" />
      <el-table-column prop="createdAt" label="创建时间" min-width="150" />
    </el-table>
    </template>

    <!-- 检测任务列表 -->
    <template v-if="!auth.hasRole('researcher')">
    <div class="extension-section-title">检测任务</div>
    <el-table v-loading="loading" :data="tasks" border size="small">
      <el-table-column prop="taskNo" label="任务编号" min-width="170" />
      <el-table-column prop="sampleNo" label="样品编号" min-width="150" />
      <el-table-column prop="assignee" label="检测人员" min-width="100" />
      <el-table-column prop="scheduleDate" label="排期日期" min-width="120" />
      <el-table-column prop="status" label="状态" min-width="100" />
      <el-table-column prop="createdAt" label="创建时间" min-width="150" />
      <el-table-column label="操作" min-width="160" fixed="right">
        <template #default="{ row }">
          <el-button v-if="auth.hasRole('manager', 'admin') && row.status === 'pending'" size="small" type="warning" @click="openDialog('assignTask'); taskForm.taskNo = row.taskNo">
            分派
          </el-button>
          <el-button v-if="row.status === 'assigned'" size="small" type="success" @click="openDialog('createReport'); reportForm.taskNo = row.taskNo">
            归档
          </el-button>
          <el-tag v-else-if="row.status === 'completed'" type="info">已完成</el-tag>
          <span v-else-if="row.status === 'pending' && !auth.hasRole('manager', 'admin')">{{ row.status }}</span>
        </template>
      </el-table-column>
    </el-table>
    </template>

    <!-- 检测报告列表 -->
    <template v-if="!auth.hasRole('researcher')">
    <div class="extension-section-title">检测报告</div>
    <el-table v-loading="loading" :data="reports" border size="small">
      <el-table-column prop="reportNo" label="报告编号" min-width="140" />
      <el-table-column prop="sampleNo" label="样品编号" min-width="140" />
      <el-table-column prop="conclusion" label="检测结论" min-width="220" />
      <el-table-column prop="status" label="状态" min-width="100" />
      <el-table-column prop="archivedAt" label="归档时间" min-width="150" />
    </el-table>
    </template>

    <el-dialog v-model="dialogVisible.createSample" title="样品登记" width="480px">
      <el-form :model="sampleForm" label-width="100px">
        <el-form-item label="样品名称">
          <el-input v-model="sampleForm.sampleName" placeholder="请输入样品名称" />
        </el-form-item>
        <el-form-item label="样品类型">
          <el-input v-model="sampleForm.sampleType" placeholder="如：材料、涂层、焊点样片" />
        </el-form-item>
        <el-form-item label="送检项目">
          <el-input v-model="sampleForm.inspectionItem" placeholder="如：耐腐蚀测试" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible.createSample = false">取消</el-button>
        <el-button type="primary" :loading="actionLoading === 'createSample'" @click="submitSample">提交</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="dialogVisible.createApplication" title="送检申请" width="480px">
      <el-form :model="applicationForm" label-width="100px">
        <el-form-item label="样品编号">
          <el-input v-model="applicationForm.sampleId" placeholder="如：SMP-20260710203045-A1B2C3" />
        </el-form-item>
        <el-form-item label="检测项目">
          <el-input v-model="applicationForm.inspectionItem" placeholder="请输入检测项目" />
        </el-form-item>
        <el-form-item label="申请说明">
          <el-input v-model="applicationForm.description" type="textarea" :rows="2" placeholder="申请说明（可选）" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible.createApplication = false">取消</el-button>
        <el-button type="primary" :loading="actionLoading === 'createApplication'" @click="submitApplication">提交</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="dialogVisible.assignTask" title="检测任务分派" width="480px">
      <el-form :model="taskForm" label-width="100px">
        <el-form-item label="任务编号">
          <el-input v-model="taskForm.taskNo" placeholder="点击任务列表的「分派」按钮自动填入" readonly />
        </el-form-item>
        <el-form-item label="检测人员">
          <el-select v-model="taskForm.assigneeId" placeholder="请选择检测人员" style="width: 100%">
            <el-option v-for="u in users" :key="u.id" :label="`${u.realName}（${u.username}）`" :value="u.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="排期日期">
          <el-date-picker v-model="taskForm.scheduleDate" type="date" value-format="YYYY-MM-DD" placeholder="选择或输入日期" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible.assignTask = false">取消</el-button>
        <el-button type="primary" :loading="actionLoading === 'assignTask'" @click="submitAssignTask">提交</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="dialogVisible.createReport" title="报告归档" width="480px">
      <el-form :model="reportForm" label-width="100px">
        <el-form-item label="任务编号">
          <el-input v-model="reportForm.taskNo" placeholder="如：IT-20260710203045-A1B2C3" />
        </el-form-item>
        <el-form-item label="检测结论">
          <el-input v-model="reportForm.conclusion" type="textarea" :rows="3" placeholder="请输入检测结论" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible.createReport = false">取消</el-button>
        <el-button type="primary" :loading="actionLoading === 'createReport'" @click="submitReport">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.extension-section-title {
  margin: 22px 0 12px;
  font-size: 16px;
  font-weight: 700;
}

.action-bar {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 6px;
}
</style>
