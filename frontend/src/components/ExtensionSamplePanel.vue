<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { UploadFilled } from '@element-plus/icons-vue'
import { extensionApi, systemApi } from '../api/modules'
import { http } from '../api/client'
import { useAuthStore } from '../stores/auth'

type ActionKey = 'createSample' | 'createApplication' | 'assignTask' | 'createReport'

const sampleTypeCategories: Record<string, string[]> = {
  '化学试剂': ['有机试剂', '无机试剂', '酸类试剂', '碱类试剂', '盐类试剂', '氧化剂', '还原剂', '催化剂', '指示剂', '标准溶液', '缓冲溶液'],
  '液体样品': ['溶液样品', '反应液', '滤液', '母液', '洗涤液', '有机液体', '无机液体', '废液', '悬浊液', '乳浊液'],
  '固体样品': ['粉末样品', '晶体样品', '颗粒样品', '块状样品', '片状样品', '薄膜样品', '沉淀样品', '干燥固体'],
  '气体样品': ['标准气体', '混合气体', '工业气体', '反应尾气', '空气样品'],
  '材料样品': ['高分子材料', '聚合物样品', '纳米材料', '复合材料', '催化材料', '电极材料', '功能材料', '膜材料'],
  '环境样品': ['水样', '地下水样', '地表水样', '废水样', '纯水样', '超纯水样', '土壤样', '沉积物样', '空气样', '粉尘样', '烟气样', 'VOC样品'],
  '药品样品': ['药物样品', '药品原料', '中药样品', '制剂样品', '药液样品'],
  '其他': ['对照样品', '留样样品', '复检样品', '未知样品', '其他'],
}

const storageConditionCategories: Record<string, string[]> = {
  '保存温度': ['常温保存（15～25℃）', '阴凉保存（≤20℃）', '冷藏保存（2～8℃）', '冷冻保存（-20℃）', '超低温保存（-80℃）', '液氮保存（-196℃）'],
  '光照要求': ['避光保存', '遮光保存', '无特殊要求'],
  '密封要求': ['密封保存', '真空保存', '充氮保存', '惰性气体保护', '无特殊要求'],
  '湿度要求': ['干燥保存', '防潮保存', '恒湿保存', '无特殊要求'],
  '存放位置': ['常温样品柜', '冷藏柜', '冷冻柜', '超低温冰箱', '危险品柜', '易燃品柜', '酸柜', '碱柜', '毒害品柜', '独立存放区'],
}

const dangerLevels = ['普通样品', '易燃', '易爆', '易挥发', '腐蚀性', '氧化性', '有毒', '剧毒', '危险化学品']
const labRooms = ['A301', 'C201']

const auth = useAuthStore()
const canSeeAllData = computed(() => auth.hasRole('admin', 'lab_manager', 'safety', 'leader'))
const actionLoading = ref<ActionKey | null>(null)
const loading = ref(false)
const samples = ref<any[]>([])
const applications = ref<any[]>([])
const tasks = ref<any[]>([])
const allTasks = ref<any[]>([])
const reports = ref<any[]>([])
const users = ref<any[]>([])
const detailVisible = ref(false)
const detailSample = ref<any>(null)
const qrcodeVisible = ref(false)
const qrcodeUrl = ref('')

async function deleteSample(sample: any) {
  try {
    await ElMessageBox.confirm(
      `确认删除样品「${sample.sampleName}」（编号：${sample.sampleNo}）吗？该样品关联的所有送检申请、检测任务和检测报告也将一并删除，此操作不可恢复。`,
      '删除确认',
      { confirmButtonText: '确认删除', cancelButtonText: '取消', type: 'warning' }
    )
    await extensionApi.deleteSample(sample.sampleNo)
    ElMessage.success('删除成功')
    await loadData()
  } catch {
    // 用户取消
  }
}

function showQrcode(sample: any) {
  const origin = window.location.origin
  const base = origin.includes('localhost') ? 'http://192.168.1.33:5173' : origin
  qrcodeUrl.value = `https://api.qrserver.com/v1/create-qr-code/?size=260x260&data=${encodeURIComponent(base + '/scan/' + sample.sampleNo)}`
  qrcodeVisible.value = true
}

const searchForm = reactive({
  sampleNo: '',
  sampleName: '',
  sampleType: '',
  experimentPersonnel: '',
  createdAt: '',
})

const dialogVisible = reactive<Record<ActionKey, boolean>>({
  createSample: false,
  createApplication: false,
  assignTask: false,
  createReport: false,
})

const sampleForm = reactive({
  sampleName: '',
  sampleType: [] as string[],
  inspectionItem: '',
  dangerLevel: '',
  storageTemp: '',
  storageLight: '',
  storageSeal: '',
  experiment: '',
  experimentPersonnel: '',
  labRoom: '',
  experimentDate: '',
})
const applicationForm = reactive({ sampleId: '', inspectionItem: '', description: '' })
const taskForm = reactive({ taskNo: '', applicant: '', scheduleDate: '' })
const reportForm = reactive({ taskNo: '', conclusion: '' })
const reportFiles = ref<{ name: string; path: string }[]>([])
const reportUploading = ref(false)

const sampleImages = ref<{ name: string; path: string }[]>([])

async function sampleImageUpload(options: any) {
  const rawFile = options.file?.raw || options.file
  if (sampleImages.value.length >= 3) {
    ElMessage.warning('最多上传3张图片')
    return
  }
  const formData = new FormData()
  formData.append('file', rawFile)
  try {
    const res = await http.post('/eln/files', formData)
    if (res.data?.code === 0) {
      const data = res.data.data
      sampleImages.value.push({ name: data.fileName || rawFile.name, path: data.filePath || '' })
      ElMessage.success(`图片 ${data.fileName || rawFile.name} 上传成功`)
    } else {
      ElMessage.error(res.data?.message || '上传失败')
    }
  } catch (e: any) {
    ElMessage.error('图片上传失败: ' + (e?.message ?? '未知错误'))
  }
}

function removeSampleImage(idx: number) {
  sampleImages.value.splice(idx, 1)
}

async function reportCustomUpload(options: any) {
  const rawFile = options.file?.raw || options.file
  const formData = new FormData()
  formData.append('file', rawFile)
  reportUploading.value = true
  try {
    const res = await http.post('/eln/files', formData)
    if (res.data?.code === 0) {
      const data = res.data.data
      reportFiles.value.push({ name: data.fileName || rawFile.name, path: data.filePath || '' })
      ElMessage.success(`附件 ${data.fileName || rawFile.name} 上传成功`)
    } else {
      ElMessage.error(res.data?.message || '上传失败')
    }
  } catch (e: any) {
    ElMessage.error('附件上传失败: ' + (e?.message ?? '未知错误'))
  } finally {
    reportUploading.value = false
  }
}

function removeReportFile(idx: number) {
  reportFiles.value.splice(idx, 1)
}

function previewReportFile(file: { name: string; path: string }) {
  window.open(`/api/eln/files/${encodeURIComponent(file.path)}`, '_blank')
}

function previewAttachment(filePath: string) {
  window.open(`/api/eln/files/${encodeURIComponent(filePath.trim())}`, '_blank')
}

const sampleTypeCascaderOptions = computed(() =>
  Object.entries(sampleTypeCategories).map(([key, children]) => ({
    value: key, label: key,
    children: children.map((item) => ({ value: item, label: item })),
  }))
)

const filteredSamples = computed(() => {
  return samples.value.filter((s) => {
    if (searchForm.sampleNo && !(s.sampleNo ?? '').includes(searchForm.sampleNo)) return false
    if (searchForm.sampleName && !(s.sampleName ?? '').includes(searchForm.sampleName)) return false
    if (searchForm.sampleType && !(s.sampleType ?? '').includes(searchForm.sampleType)) return false
    if (searchForm.experimentPersonnel && !(s.experimentPersonnel ?? s.ownerName ?? '').includes(searchForm.experimentPersonnel)) return false
    if (searchForm.createdAt && (s.createdAt ?? '').slice(0, 10) !== searchForm.createdAt) return false
    return true
  })
})

const appSearchForm = reactive({
  applicationNo: '',
  sampleNo: '',
  sampleName: '',
  applicant: '',
  createdAt: '',
})

const filteredApplications = computed(() => {
  return applications.value.filter((a) => {
    if (appSearchForm.applicationNo && !(a.applicationNo ?? '').includes(appSearchForm.applicationNo)) return false
    if (appSearchForm.sampleNo && !(a.sampleNo ?? '').includes(appSearchForm.sampleNo)) return false
    if (appSearchForm.sampleName && !(a.sampleName ?? '').includes(appSearchForm.sampleName)) return false
    if (appSearchForm.applicant && !(a.applicant ?? '').includes(appSearchForm.applicant)) return false
    if (appSearchForm.createdAt && (a.createdAt ?? '').slice(0, 10) !== appSearchForm.createdAt) return false
    return true
  })
})

function resetSearch() {
  searchForm.sampleNo = ''
  searchForm.sampleName = ''
  searchForm.sampleType = ''
  searchForm.experimentPersonnel = ''
  searchForm.createdAt = ''
}

function resetAppSearch() {
  appSearchForm.applicationNo = ''
  appSearchForm.sampleNo = ''
  appSearchForm.sampleName = ''
  appSearchForm.applicant = ''
  appSearchForm.createdAt = ''
}

const taskSearchForm = reactive({
  taskNo: '',
  sampleNo: '',
  assignee: '',
  scheduleDate: '',
  status: '',
})

const taskStatuses = ['pending', 'assigned', 'completed']

const filteredTasks = computed(() => {
  return tasks.value.filter((t) => {
    if (taskSearchForm.taskNo && !(t.taskNo ?? '').includes(taskSearchForm.taskNo)) return false
    if (taskSearchForm.sampleNo && !(t.sampleNo ?? '').includes(taskSearchForm.sampleNo)) return false
    if (taskSearchForm.assignee && !(t.applicant ?? '').includes(taskSearchForm.assignee)) return false
    if (taskSearchForm.scheduleDate && (t.scheduleDate ?? '').slice(0, 10) !== taskSearchForm.scheduleDate) return false
    if (taskSearchForm.status && t.status !== taskSearchForm.status) return false
    return true
  })
})

function resetTaskSearch() {
  taskSearchForm.taskNo = ''
  taskSearchForm.sampleNo = ''
  taskSearchForm.assignee = ''
  taskSearchForm.scheduleDate = ''
  taskSearchForm.status = ''
}

const reportSearchForm = reactive({
  reportNo: '',
  sampleNo: '',
  conclusion: '',
  archivedAt: '',
})

const filteredReports = computed(() => {
  return reports.value.filter((r) => {
    if (reportSearchForm.reportNo && !(r.reportNo ?? '').includes(reportSearchForm.reportNo)) return false
    if (reportSearchForm.sampleNo && !(r.sampleNo ?? '').includes(reportSearchForm.sampleNo)) return false
    if (reportSearchForm.conclusion && !(r.conclusion ?? '').includes(reportSearchForm.conclusion)) return false
    if (reportSearchForm.archivedAt && (r.archivedAt ?? '').slice(0, 10) !== reportSearchForm.archivedAt) return false
    return true
  })
})

function resetReportSearch() {
  reportSearchForm.reportNo = ''
  reportSearchForm.sampleNo = ''
  reportSearchForm.conclusion = ''
  reportSearchForm.archivedAt = ''
}

function showDetail(sample: any) {
  detailSample.value = sample
  detailVisible.value = true
}

function openDialog(key: ActionKey) {
  if (key === 'createSample') {
    sampleForm.sampleName = ''
    sampleForm.sampleType = []
    sampleForm.inspectionItem = ''
    sampleForm.dangerLevel = ''
    sampleForm.storageTemp = ''
    sampleForm.storageLight = ''
    sampleForm.storageSeal = ''
    sampleForm.experiment = ''
    sampleForm.experimentPersonnel = ''
    sampleForm.labRoom = ''
    sampleForm.experimentDate = ''
    sampleImages.value = []
  } else if (key === 'createApplication') {
    applicationForm.sampleId = ''
    applicationForm.inspectionItem = ''
    applicationForm.description = ''
  } else if (key === 'assignTask') {
    taskForm.taskNo = ''
    taskForm.applicant = ''
    taskForm.scheduleDate = ''
  } else if (key === 'createReport') {
    reportForm.taskNo = ''
    reportForm.conclusion = ''
    reportFiles.value = []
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
    reports.value = Array.isArray(r) ? r : []

    // 科研人员、学生、任课教师只看本人数据；管理员、实验室管理员、安全员、学院领导看全部
    if (!canSeeAllData.value) {
      const userName = auth.user?.realName ?? ''
      const userId = auth.user?.userId
      samples.value = samples.value.filter(item => item.ownerId === userId || item.ownerName === userName)
      applications.value = applications.value.filter(item => item.applicant === userName)
      tasks.value = allTasks.value.filter(task => task.applicant === userName)
      reports.value = reports.value.filter(report => {
        // 报告关联的样品属于本人
        const relatedSample = samples.value.find(s => s.sampleNo === report.sampleNo)
        return !!relatedSample
      })
    } else {
      tasks.value = allTasks.value
    }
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
  if (!sampleForm.sampleName.trim()) {
    ElMessage.warning('请填写样品名称')
    return
  }
  if (sampleForm.sampleType.length < 2) {
    ElMessage.warning('请选择样品类型（一级分类和二级分类）')
    return
  }
  await doAction('createSample', () => extensionApi.createSample({
    sampleName: sampleForm.sampleName.trim(),
    sampleType: sampleForm.sampleType.join(' - '),
    inspectionItem: sampleForm.inspectionItem || undefined,
    dangerLevel: sampleForm.dangerLevel || undefined,
    storageCondition: [
      sampleForm.storageTemp && `保存温度 - ${sampleForm.storageTemp}`,
      sampleForm.storageLight && `光照要求 - ${sampleForm.storageLight}`,
      sampleForm.storageSeal && `密封要求 - ${sampleForm.storageSeal}`,
    ].filter(Boolean).join('; ') || undefined,
    experiment: sampleForm.experiment || undefined,
    experimentPersonnel: sampleForm.experimentPersonnel || undefined,
    labRoom: sampleForm.labRoom || undefined,
    experimentDate: sampleForm.experimentDate || undefined,
    imageUrl: sampleImages.value.map(f => f.path).filter(Boolean).join(',') || undefined,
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
  if (!taskForm.taskNo.trim()) {
    ElMessage.warning('请填写任务编号')
    return
  }
  await doAction('assignTask', () => extensionApi.assignInspectionTask({
    taskNo: taskForm.taskNo,
    scheduleDate: taskForm.scheduleDate || undefined,
  } as any))
}

async function submitReport() {
  if (!reportForm.taskNo.trim() || !reportForm.conclusion.trim()) {
    ElMessage.warning('请填写任务编号和检测结论')
    return
  }
  await doAction('createReport', () => extensionApi.createInspectionReport({
    taskNo: reportForm.taskNo.trim(),
    conclusion: reportForm.conclusion.trim(),
    attachmentUrl: reportFiles.value.map(f => f.path).filter(Boolean).join(',') || undefined,
  } as any))
}

onMounted(() => { loadData(); loadUsers() })
</script>

<template>
  <div>
    <template v-if="!auth.hasRole('safety', 'leader')">
    <div class="extension-section-title">快捷操作</div>
    <div class="action-bar">
      <el-button type="primary" @click="openDialog('createSample')">登记样品</el-button>
      <el-button type="primary" @click="openDialog('createApplication')">送检申请</el-button>
    </div>
    </template>

    <!-- 样品列表 -->
    <div class="extension-section-title">样品列表</div>
    <div class="search-bar">
      <span class="search-bar-label">关键词搜索</span>
      <el-input v-model="searchForm.sampleNo" placeholder="样品编号" clearable style="width: 150px" />
      <el-input v-model="searchForm.sampleName" placeholder="样品名称" clearable style="width: 150px" />
      <el-input v-model="searchForm.sampleType" placeholder="样品类别" clearable style="width: 150px" />
      <el-input v-model="searchForm.experimentPersonnel" placeholder="实验人员" clearable style="width: 150px" />
      <el-date-picker v-model="searchForm.createdAt" type="date" placeholder="登记时间" value-format="YYYY-MM-DD" style="width: 160px" />
      <span style="margin-left: 12px; display: flex; gap: 10px;">
        <el-button type="primary" @click="() => {}">查询</el-button>
        <el-button @click="resetSearch">重置</el-button>
      </span>
    </div>
    <el-table v-loading="loading" :data="filteredSamples" border size="small">
      <el-table-column prop="sampleNo" label="样品编号" min-width="170" />
      <el-table-column prop="sampleName" label="样品名称" min-width="150" />
      <el-table-column label="样品类型" min-width="120">
        <template #default="{ row }">{{ (row.sampleType || '').replaceAll(' > ', ' - ') }}</template>
      </el-table-column>
      <el-table-column prop="inspectionItem" label="送检项目" min-width="140" />
      <el-table-column prop="ownerName" label="提交人" min-width="100" />
      <el-table-column prop="createdAt" label="登记时间" min-width="150" />
      <el-table-column label="操作" min-width="140" fixed="right">
        <template #default="{ row }">
          <el-button size="small" type="primary" link @click="showDetail(row)">详情</el-button>
          <el-button size="small" type="success" link @click="showQrcode(row)">二维码</el-button>
          <el-button v-if="auth.hasRole('admin', 'lab_manager')" size="small" type="danger" link @click="deleteSample(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 送检申请列表 -->
    <div class="extension-section-title">送检申请</div>
    <div class="search-bar">
      <span class="search-bar-label">关键词搜索</span>
      <el-input v-model="appSearchForm.applicationNo" placeholder="申请编号" clearable style="width: 150px" />
      <el-input v-model="appSearchForm.sampleNo" placeholder="样品编号" clearable style="width: 150px" />
      <el-input v-model="appSearchForm.sampleName" placeholder="样品名称" clearable style="width: 150px" />
      <el-input v-model="appSearchForm.applicant" placeholder="申请人" clearable style="width: 150px" />
      <el-date-picker v-model="appSearchForm.createdAt" type="date" placeholder="申请时间" value-format="YYYY-MM-DD" style="width: 160px" />
      <span style="margin-left: 12px; display: flex; gap: 10px;">
        <el-button type="primary" @click="() => {}">查询</el-button>
        <el-button @click="resetAppSearch">重置</el-button>
      </span>
    </div>
    <el-table v-loading="loading" :data="filteredApplications" border size="small">
      <el-table-column prop="applicationNo" label="申请编号" min-width="170" />
      <el-table-column prop="sampleNo" label="样品编号" min-width="160" />
      <el-table-column prop="sampleName" label="样品名称" min-width="140" />
      <el-table-column prop="inspectionItem" label="检测项目" min-width="140" />
      <el-table-column prop="description" label="申请说明" min-width="160" />
      <el-table-column prop="applicant" label="申请人" min-width="100" />
      <el-table-column prop="createdAt" label="申请时间" min-width="150" />
    </el-table>

    <!-- 检测任务列表 -->
    <div class="extension-section-title">检测任务</div>
    <div class="search-bar">
      <span class="search-bar-label">关键词搜索</span>
      <el-input v-model="taskSearchForm.taskNo" placeholder="任务编号" clearable style="width: 150px" />
      <el-input v-model="taskSearchForm.sampleNo" placeholder="样品编号" clearable style="width: 150px" />
      <el-input v-model="taskSearchForm.assignee" placeholder="申请人员" clearable style="width: 150px" />
      <el-date-picker v-model="taskSearchForm.scheduleDate" type="date" placeholder="排期日期" value-format="YYYY-MM-DD" style="width: 160px" />
      <el-select v-model="taskSearchForm.status" placeholder="状态" clearable style="width: 130px">
        <el-option label="待分派" value="pending" />
        <el-option label="已分派" value="assigned" />
        <el-option label="已完成" value="completed" />
      </el-select>
      <span style="margin-left: 12px; display: flex; gap: 10px;">
        <el-button type="primary" @click="() => {}">查询</el-button>
        <el-button @click="resetTaskSearch">重置</el-button>
      </span>
    </div>
    <el-table v-loading="loading" :data="filteredTasks" border size="small">
      <el-table-column prop="taskNo" label="任务编号" min-width="170" />
      <el-table-column prop="sampleNo" label="样品编号" min-width="150" />
      <el-table-column prop="applicant" label="申请人员" min-width="100" />
      <el-table-column prop="scheduleDate" label="排期日期" min-width="120" />
      <el-table-column label="状态" min-width="100">
        <template #default="{ row }">
          <el-tag v-if="row.status === 'pending'" type="warning">待分派</el-tag>
          <el-tag v-else-if="row.status === 'assigned'" type="primary">已分派</el-tag>
          <el-tag v-else-if="row.status === 'completed'" type="success">已完成</el-tag>
          <span v-else>{{ row.status }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="创建时间" min-width="150" />
      <el-table-column label="操作" min-width="160" fixed="right">
        <template #default="{ row }">
          <el-button v-if="auth.hasRole('lab_manager', 'admin') && row.status === 'pending'" size="small" type="warning" @click="console.log(row); openDialog('assignTask'); taskForm.taskNo = row.taskNo; taskForm.applicant = row.applicant || ''">
            分派
          </el-button>
          <el-button v-if="auth.hasRole('lab_manager', 'admin') && row.status === 'assigned'" size="small" type="success" @click="openDialog('createReport'); reportForm.taskNo = row.taskNo">
            归档
          </el-button>
          <el-tag v-else-if="row.status === 'completed'" type="info">已完成</el-tag>
          <span v-else-if="row.status === 'pending' && !auth.hasRole('lab_manager', 'admin')">待分派</span>
        </template>
      </el-table-column>
    </el-table>

    <!-- 检测报告列表 -->
    <div class="extension-section-title">检测报告</div>
    <div class="search-bar">
      <span class="search-bar-label">关键词搜索</span>
      <el-input v-model="reportSearchForm.reportNo" placeholder="报告编号" clearable style="width: 150px" />
      <el-input v-model="reportSearchForm.sampleNo" placeholder="样品编号" clearable style="width: 150px" />
      <el-input v-model="reportSearchForm.conclusion" placeholder="检测结论" clearable style="width: 150px" />
      <el-date-picker v-model="reportSearchForm.archivedAt" type="date" placeholder="归档时间" value-format="YYYY-MM-DD" style="width: 160px" />
      <span style="margin-left: 12px; display: flex; gap: 10px;">
        <el-button type="primary" @click="() => {}">查询</el-button>
        <el-button @click="resetReportSearch">重置</el-button>
      </span>
    </div>
    <el-table v-loading="loading" :data="filteredReports" border size="small">
      <el-table-column prop="reportNo" label="报告编号" min-width="140" />
      <el-table-column prop="sampleNo" label="样品编号" min-width="140" />
      <el-table-column prop="conclusion" label="检测结论" min-width="220" />
      <el-table-column label="附件" min-width="180">
        <template #default="{ row }">
          <template v-if="row.attachmentUrl">
            <el-button
              v-for="(file, idx) in row.attachmentUrl.split(',').filter(Boolean)"
              :key="idx"
              size="small"
              link
              type="primary"
              @click="previewAttachment(file)"
            >{{ file.trim() }}</el-button>
          </template>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column prop="archivedAt" label="归档时间" min-width="150" />
    </el-table>

    <el-dialog v-model="dialogVisible.createSample" title="样品登记" width="620px">
      <el-form :model="sampleForm" label-width="100px">
        <el-form-item label="样品名称">
          <el-input v-model="sampleForm.sampleName" placeholder="请输入样品名称" />
        </el-form-item>
        <el-form-item label="样品类型">
          <el-cascader
            v-model="sampleForm.sampleType"
            :options="sampleTypeCascaderOptions"
            :props="{ expandTrigger: 'hover' }"
            placeholder="请选择样品类型"
            style="width: 100%"
            clearable
          />
        </el-form-item>
        <el-form-item label="送检项目">
          <el-input v-model="sampleForm.inspectionItem" placeholder="如：耐腐蚀测试" />
        </el-form-item>
        <el-form-item label="危险等级">
          <el-select v-model="sampleForm.dangerLevel" placeholder="请选择危险等级" style="width: 100%">
            <el-option v-for="item in dangerLevels" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
        <el-form-item label="保存条件">
          <div style="display: flex; gap: 8px; width: 100%;">
            <el-select v-model="sampleForm.storageTemp" placeholder="保存温度" style="flex: 1" clearable>
              <el-option v-for="item in storageConditionCategories['保存温度']" :key="item" :label="item" :value="item" />
            </el-select>
            <el-select v-model="sampleForm.storageLight" placeholder="光照要求" style="flex: 1" clearable>
              <el-option v-for="item in storageConditionCategories['光照要求']" :key="item" :label="item" :value="item" />
            </el-select>
            <el-select v-model="sampleForm.storageSeal" placeholder="密封要求" style="flex: 1" clearable>
              <el-option v-for="item in storageConditionCategories['密封要求']" :key="item" :label="item" :value="item" />
            </el-select>
          </div>
        </el-form-item>
        <el-form-item label="所属实验">
          <el-input v-model="sampleForm.experiment" placeholder="请输入所属实验名称" />
        </el-form-item>
        <el-form-item label="实验人员">
          <el-input v-model="sampleForm.experimentPersonnel" placeholder="请输入实验人员姓名" />
        </el-form-item>
        <el-form-item label="实验室">
          <el-select v-model="sampleForm.labRoom" placeholder="请选择实验室" style="width: 100%">
            <el-option v-for="item in labRooms" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
        <el-form-item label="实验日期">
          <el-date-picker v-model="sampleForm.experimentDate" type="date" value-format="YYYY-MM-DD" placeholder="选择或输入日期" style="width: 100%" placement="bottom-start" teleported />
        </el-form-item>
        <el-form-item label="样品图片">
          <div class="sample-image-upload">
            <el-upload
              :http-request="sampleImageUpload"
              :show-file-list="false"
              accept="image/*"
              drag
              :disabled="sampleImages.length >= 3"
            >
              <div v-if="sampleImages.length === 0">
                <el-icon><UploadFilled /></el-icon>
                <div>上传样品图片（最多3张）</div>
              </div>
              <div v-else class="sample-image-grid">
                <div v-for="(img, idx) in sampleImages" :key="idx" class="sample-image-item">
                  <img :src="'/api/eln/files/' + encodeURIComponent(img.path)" :alt="img.name" />
                  <div class="sample-image-mask">
                    <el-button size="small" link type="primary" @click.stop="previewAttachment(img.path)">预览</el-button>
                    <el-button size="small" link type="danger" @click.stop="removeSampleImage(idx)">删除</el-button>
                  </div>
                </div>
                <div v-if="sampleImages.length < 3" class="sample-image-add">
                  <el-icon><UploadFilled /></el-icon>
                  <span>继续上传</span>
                </div>
              </div>
            </el-upload>
          </div>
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
        <el-form-item label="申请人员">
          <el-input v-model="taskForm.applicant" placeholder="自动匹配申请人" readonly />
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

    <el-dialog v-model="qrcodeVisible" title="样品二维码" width="360px" align-center>
      <div style="text-align: center;">
        <img v-if="qrcodeUrl" :src="qrcodeUrl" alt="样品二维码" style="max-width: 260px;" />
        <p style="margin-top: 12px; color: var(--el-text-color-secondary); font-size: 13px;">扫描二维码查看样品完整信息</p>
      </div>
      <template #footer>
        <el-button @click="qrcodeVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="detailVisible" title="样品详情" width="560px">
      <el-descriptions v-if="detailSample" :column="2" border size="small">
        <el-descriptions-item label="样品编号">{{ detailSample.sampleNo }}</el-descriptions-item>
        <el-descriptions-item label="样品名称">{{ detailSample.sampleName }}</el-descriptions-item>
        <el-descriptions-item label="样品类型" :span="2">{{ (detailSample.sampleType || '').replaceAll(' > ', ' - ') }}</el-descriptions-item>
        <el-descriptions-item label="送检项目">{{ detailSample.inspectionItem || '-' }}</el-descriptions-item>
        <el-descriptions-item label="危险等级">{{ detailSample.dangerLevel || '-' }}</el-descriptions-item>
        <el-descriptions-item label="保存条件" :span="2">{{ (detailSample.storageCondition || '').replaceAll(' > ', ' - ') || '-' }}</el-descriptions-item>
        <el-descriptions-item label="所属实验">{{ detailSample.experiment || '-' }}</el-descriptions-item>
        <el-descriptions-item label="实验人员">{{ detailSample.experimentPersonnel || detailSample.ownerName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="实验室">{{ detailSample.labRoom || '-' }}</el-descriptions-item>
        <el-descriptions-item label="实验日期">{{ detailSample.experimentDate || '-' }}</el-descriptions-item>
        <el-descriptions-item label="提交人">{{ detailSample.ownerName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="登记时间">{{ detailSample.createdAt || '-' }}</el-descriptions-item>
        <el-descriptions-item v-if="detailSample.imageUrl" label="样品图片" :span="2">
          <div class="detail-image-list">
            <img
              v-for="(img, idx) in detailSample.imageUrl.split(',').filter(Boolean)"
              :key="idx"
              :src="'/api/eln/files/' + encodeURIComponent(img.trim())"
              :alt="img.trim()"
              class="detail-image-thumb"
              @click="previewAttachment(img.trim())"
            />
          </div>
        </el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="dialogVisible.createReport" title="报告归档" width="520px">
      <el-form :model="reportForm" label-width="100px">
        <el-form-item label="任务编号">
          <el-input v-model="reportForm.taskNo" placeholder="如：IT-20260710203045-A1B2C3" />
        </el-form-item>
        <el-form-item label="检测结论">
          <el-input v-model="reportForm.conclusion" type="textarea" :rows="3" placeholder="请输入检测结论" />
        </el-form-item>
        <el-form-item label="附件">
          <div class="report-upload-box">
            <el-upload
              :http-request="reportCustomUpload"
              :show-file-list="false"
              accept="*"
              drag
              class="report-upload-dragger"
            >
              <div v-if="reportFiles.length === 0">
                <el-icon><UploadFilled /></el-icon>
                <div>拖拽文件到此处或点击上传</div>
              </div>
              <div v-else class="report-file-list">
                <div v-for="(f, idx) in reportFiles" :key="idx" class="report-file-item">
                  <span class="report-file-name">{{ f.name }}</span>
                  <span class="report-file-actions">
                    <el-button size="small" link type="primary" @click.stop="previewReportFile(f)">预览</el-button>
                    <el-button size="small" link type="danger" @click.stop="removeReportFile(idx)">删除</el-button>
                  </span>
                </div>
                <div class="report-upload-more">
                  <el-icon><UploadFilled /></el-icon>
                  <span>继续上传</span>
                </div>
              </div>
            </el-upload>
          </div>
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

.search-bar {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  align-items: center;
  margin-bottom: 14px;
  padding: 12px 14px;
  background: var(--el-fill-color-lighter);
  border-radius: 8px;
}

.search-bar-label {
  font-size: 14px;
  font-weight: 600;
  color: var(--el-text-color-secondary);
  white-space: nowrap;
}

.report-upload-box {
  width: 100%;
}

.report-upload-dragger :deep(.el-upload-dragger) {
  padding: 16px;
}

.report-file-list {
  width: 100%;
}

.report-file-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 12px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.report-file-item:last-child {
  border-bottom: none;
}

.report-file-name {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 13px;
  text-align: left;
}

.report-file-actions {
  flex-shrink: 0;
  margin-left: 12px;
  display: flex;
  gap: 4px;
}

.report-upload-more {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  padding: 10px 0 4px;
  color: var(--el-color-primary);
  font-size: 13px;
  cursor: pointer;
  border-top: 1px dashed var(--el-border-color-light);
}

.sample-image-upload :deep(.el-upload-dragger) {
  padding: 12px;
}

.sample-image-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  width: 100%;
}

.sample-image-item {
  width: 100px;
  height: 100px;
  border-radius: 6px;
  overflow: hidden;
  position: relative;
  border: 1px solid var(--el-border-color-lighter);
}

.sample-image-item img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.sample-image-mask {
  position: absolute;
  inset: 0;
  background: rgba(0,0,0,0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  opacity: 0;
  transition: opacity 0.2s;
}

.sample-image-item:hover .sample-image-mask {
  opacity: 1;
}

.sample-image-add {
  width: 100px;
  height: 100px;
  border: 2px dashed var(--el-border-color);
  border-radius: 6px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  color: var(--el-color-primary);
  font-size: 12px;
  cursor: pointer;
}

.detail-image-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.detail-image-thumb {
  width: 120px;
  height: 90px;
  object-fit: cover;
  border-radius: 6px;
  border: 1px solid var(--el-border-color-lighter);
  cursor: pointer;
  transition: transform 0.2s;
}

.detail-image-thumb:hover {
  transform: scale(1.05);
}
</style>
