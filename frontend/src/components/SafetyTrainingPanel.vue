<script setup lang="ts">
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { extensionApi } from '../api/modules'
import { useAuthStore } from '../stores/auth'

type Dialog = 'confirm' | 'publish'

const auth = useAuthStore()
const loading = ref(false)
const actionLoading = ref<Dialog | null>(null)
const materials = ref<any[]>([])
const records = ref<any[]>([])
const summary = ref<Record<string, any>>({})
const selected = ref<any | null>(null)
const activeStudyId = ref<number | null>(null)
let studyTimer: ReturnType<typeof setInterval> | null = null
const STUDY_SESSION_KEY = 'safety-access-active-study'
const dialogs = reactive<Record<Dialog, boolean>>({ confirm: false, publish: false })
const pledgeText = ref('我已阅读并理解本培训资料及其参考来源说明，承诺遵守实验室安全管理要求；如发现异常情况，将及时停止操作并报告实验室管理人员。')
const publishForm = reactive({
  title: '',
  category: '准入流程',
  riskLevel: 'general',
  applicableScope: '全体学生',
  content: '',
  sourceUrl: '',
  sourceNote: '',
  requiredMinutes: 360,
  validDays: 180,
  deadline: '',
})

const isStudent = computed(() => auth.user?.userType === 'student' || auth.hasRole('student'))
const canPublish = computed(() => auth.hasRole('admin', 'manager', 'safety'))
const canReview = computed(() => !isStudent.value)
const gateMaterials = computed(() => materials.value.filter((item) => requiredMinutesOf(item) > 0))
const pendingCount = computed(() => gateMaterials.value.filter((item) => item.accessStatus === 'not_started' || item.accessStatus === 'expired').length)
const pageTitle = computed(() => isStudent.value ? '知识学习与资格准入' : '安全准入资格审查')
const pageDesc = computed(() => isStudent.value
  ? '进入学校安全学习和知识库入口，累计完成 6 小时在线学习后在本系统进行承诺确认。'
  : '查看学生安全学习确认、承诺签收与有效期，形成实验室准入资格台账。')
const qualified = computed(() => gateMaterials.value.length > 0 && pendingCount.value === 0)
const totalStudyMaterial = computed(() => materials.value.find((item) => isTotalStudyItem(item)) ?? gateMaterials.value[0] ?? null)
const totalStudyRequiredMinutes = computed(() => requiredMinutesOf(totalStudyMaterial.value))
const totalStudyMinutes = computed(() => Number(totalStudyMaterial.value?.studiedMinutes ?? 0))
const totalStudyRemainingMinutes = computed(() => Math.max(totalStudyRequiredMinutes.value - totalStudyMinutes.value, 0))
const totalStudyPercent = computed(() => {
  const required = totalStudyRequiredMinutes.value
  if (required <= 0) return 100
  return Math.min(100, Math.round((totalStudyMinutes.value / required) * 100))
})
const totalStudyCompleted = computed(() => Boolean(totalStudyMaterial.value) && totalStudyMinutes.value >= totalStudyRequiredMinutes.value)
const totalStudyActive = computed(() => Boolean(totalStudyMaterial.value && activeStudyId.value === Number(totalStudyMaterial.value.id)))
const learningLinks = [
  { title: '安全学习中心', desc: '完成学校规定的在线学习与考试', url: 'https://aqks.csu.edu.cn/lab-study-front/home' },
  { title: '安全知识库', desc: '查看实验室安全知识参考资料', url: 'https://aqks.csu.edu.cn/lab-study-front/security/safetyknowledgeList/-1/4/0' },
]

type StudySession = {
  materialId: number
  lastTickAt: number
}

function isTotalStudyItem(item: any) {
  const trainingNo = String(item?.trainingNo ?? '')
  const title = String(item?.title ?? '')
  return trainingNo === 'SAFE-TPL-ONLINE-STUDY' || title.includes('在线学习总时长') || title.includes('6小时')
}

function requiredMinutesOf(item: any) {
  const required = Number(item?.requiredMinutes ?? 0)
  if (required > 0) return required
  if (isTotalStudyItem(item)) return 360
  return 0
}

function statusLabel(status: string) {
  return ({
    not_started: '未学习',
    confirmed: '已确认',
    expiring: '即将过期',
    expired: '已过期',
    published: '已发布',
  } as Record<string, string>)[status] ?? status
}

function statusType(status: string) {
  if (status === 'confirmed' || status === 'published') return 'success'
  if (status === 'expiring') return 'warning'
  if (status === 'expired') return 'danger'
  return 'info'
}

function qualificationStatus(row: any) {
  if (!row?.confirmedAt) return { label: '未通过', type: 'info' }
  if (row?.expiresAt && new Date(`${row.expiresAt}T23:59:59`).getTime() < Date.now()) {
    return { label: '已过期', type: 'danger' }
  }
  return { label: '已通过', type: 'success' }
}

function progressPercent(item: any) {
  const required = requiredMinutesOf(item)
  if (required <= 0) return 100
  return Math.min(100, Math.round((Number(item.studiedMinutes ?? 0) / required) * 100))
}

function formatStudyHours(minutes: number) {
  const safeMinutes = Math.max(Number(minutes ?? 0), 0)
  const hours = Math.floor(safeMinutes / 60)
  const mins = safeMinutes % 60
  if (!hours) return `${mins} 分钟`
  if (!mins) return `${hours} 小时`
  return `${hours} 小时 ${mins} 分钟`
}

function canConfirm(item: any) {
  const required = requiredMinutesOf(item)
  return required <= 0 || Number(item.studiedMinutes ?? 0) >= required
}

function needsStudy(item: any) {
  return requiredMinutesOf(item) > 0 && !canConfirm(item)
}

function updateMaterialProgress(materialId: number, result: Record<string, any>) {
  materials.value = materials.value.map((item) => item.id === materialId ? { ...item, studiedMinutes: result.studiedMinutes } : item)
}

async function recordStudyMinute(materialId: number) {
  const result = await extensionApi.recordSafetyTrainingProgress({ materialId, minutes: 1 })
  updateMaterialProgress(materialId, result)
}

function saveStudySession(materialId: number, lastTickAt = Date.now()) {
  localStorage.setItem(STUDY_SESSION_KEY, JSON.stringify({ materialId, lastTickAt }))
}

function readStudySession(): StudySession | null {
  try {
    const raw = localStorage.getItem(STUDY_SESSION_KEY)
    return raw ? JSON.parse(raw) as StudySession : null
  } catch {
    return null
  }
}

function startStudyTimer(materialId: number) {
  if (studyTimer) clearInterval(studyTimer)
  activeStudyId.value = materialId
  saveStudySession(materialId)
  studyTimer = setInterval(() => {
    if (activeStudyId.value) {
      recordStudyMinute(activeStudyId.value)
        .then(() => saveStudySession(activeStudyId.value as number))
        .catch((error: any) => ElMessage.error(error?.message ?? '学习时长记录失败'))
    }
  }, 60_000)
}

function startStudy(item: any, silent = false) {
  const materialId = Number(item.id)
  if (!materialId) return
  if (!needsStudy(item)) return
  if (activeStudyId.value === materialId) return
  stopStudy()
  startStudyTimer(materialId)
  if (!silent) ElMessage.success('已打开学习入口，保持本页打开将自动累计学习时长')
}

function startTotalStudyFromLink() {
  if (totalStudyMaterial.value && needsStudy(totalStudyMaterial.value)) {
    startStudy(totalStudyMaterial.value)
  }
}

async function resumeStudySession() {
  const session = readStudySession()
  if (!session?.materialId) return
  const item = materials.value.find((material) => Number(material.id) === Number(session.materialId))
  if (!item || !needsStudy(item)) {
    localStorage.removeItem(STUDY_SESSION_KEY)
    return
  }
  startStudyTimer(session.materialId)
}

function openLearningLink(url: string) {
  startTotalStudyFromLink()
  window.open(url, '_blank', 'noopener,noreferrer')
}

function openMaterialSource(item: any) {
  if (learningLinks.some((link) => item.sourceUrl === link.url)) startTotalStudyFromLink()
  if (item.sourceUrl) window.open(item.sourceUrl, '_blank', 'noopener,noreferrer')
}

function stopStudy(clearSession = true) {
  if (studyTimer) {
    clearInterval(studyTimer)
    studyTimer = null
  }
  activeStudyId.value = null
  if (clearSession) localStorage.removeItem(STUDY_SESSION_KEY)
}

async function load() {
  loading.value = true
  try {
    const tasks: Promise<unknown>[] = [isStudent.value ? extensionApi.safetyTrainingMaterials() : Promise.resolve([]), extensionApi.safetyTrainingRecords()]
    if (canReview.value) tasks.push(extensionApi.safetyTrainingSummary())
    const [m, r, s] = await Promise.all(tasks)
    materials.value = m as any[]
    records.value = r as any[]
    summary.value = (s as Record<string, any>) ?? {}
    if (isStudent.value) {
      await resumeStudySession()
    }
  } catch (error: any) {
    ElMessage.error(error?.message ?? '加载安全培训数据失败')
  } finally {
    loading.value = false
  }
}

function openConfirm(row: any) {
  selected.value = row
  pledgeText.value = '我已阅读并理解本培训资料及其参考来源说明，承诺遵守实验室安全管理要求；如发现异常情况，将及时停止操作并报告实验室管理人员。'
  dialogs.confirm = true
}

function openPublish() {
  Object.assign(publishForm, {
    title: '',
    category: '准入流程',
    riskLevel: 'general',
    applicableScope: '全体学生',
    content: '',
    sourceUrl: '',
    sourceNote: '',
    requiredMinutes: 360,
    validDays: 180,
    deadline: '',
  })
  dialogs.publish = true
}

async function submitConfirm() {
  if (!selected.value?.id || !pledgeText.value.trim()) return ElMessage.warning('请确认承诺文本')
  actionLoading.value = 'confirm'
  try {
    await extensionApi.confirmSafetyTraining({ materialId: selected.value.id, pledgeText: pledgeText.value.trim() })
    ElMessage.success('安全承诺确认成功')
    dialogs.confirm = false
    await load()
  } catch (error: any) {
    ElMessage.error(error?.message ?? '确认失败')
  } finally {
    actionLoading.value = null
  }
}

async function submitPublish() {
  if (!publishForm.title.trim() || !publishForm.content.trim()) return ElMessage.warning('请填写标题和内容')
  actionLoading.value = 'publish'
  try {
    await extensionApi.createSafetyTrainingMaterial({ ...publishForm, deadline: publishForm.deadline || undefined })
    ElMessage.success('培训资料已发布')
    dialogs.publish = false
    await load()
  } catch (error: any) {
    ElMessage.error(error?.message ?? '发布失败')
  } finally {
    actionLoading.value = null
  }
}

onMounted(load)
onUnmounted(() => stopStudy())
</script>

<template>
  <div v-loading="loading" class="safety-training">
    <div class="training-head">
      <div>
        <h2>{{ pageTitle }}</h2>
        <p>{{ pageDesc }}</p>
      </div>
      <el-button v-if="canPublish" type="primary" @click="openPublish">发布资料</el-button>
    </div>

    <el-alert
      v-if="isStudent"
      type="info"
      :closable="false"
      title="流程参考：在线学习及学院教育（在线学习时间须达到 6 小时）→ 在线考试 → 合格后签订安全责任承诺书并取得学分 → 准入实验室。"
    />

    <div v-if="isStudent" class="access-portal-grid">
      <el-card v-for="link in learningLinks" :key="link.url" shadow="never" class="access-portal-card">
        <strong>{{ link.title }}</strong>
        <p>{{ link.desc }}</p>
        <el-link type="primary" @click="openLearningLink(link.url)">打开入口</el-link>
      </el-card>
      <el-card shadow="never" class="access-portal-card access-status-card">
        <strong>我的准入资格</strong>
        <p>{{ qualified ? '当前资料已确认，资格状态可用于准入留痕。' : '仍有学习资料待确认或已过期，请完成后再准入实验室。' }}</p>
        <el-tag :type="qualified ? 'success' : 'warning'">{{ qualified ? '已通过' : '待完成' }}</el-tag>
      </el-card>
    </div>

    <el-card v-if="isStudent" shadow="never" class="total-study-card">
      <div class="total-study-head">
        <div>
          <span class="eyebrow">ONLINE LEARNING</span>
          <h3>在线学习总时长</h3>
          <p>需累计完成 6 小时在线学习后，方可进行安全责任承诺确认。</p>
        </div>
        <el-tag :type="totalStudyCompleted ? 'success' : totalStudyActive ? 'warning' : 'info'">
          {{ !totalStudyMaterial ? '未配置' : totalStudyCompleted ? '已达标' : totalStudyActive ? '计时中' : '待学习' }}
        </el-tag>
      </div>
      <el-progress :percentage="totalStudyPercent" :stroke-width="12" />
      <div class="total-study-meta">
        <span>已累计：{{ formatStudyHours(totalStudyMinutes) }}</span>
        <span>目标：{{ formatStudyHours(totalStudyRequiredMinutes) }}</span>
        <span>剩余：{{ formatStudyHours(totalStudyRemainingMinutes) }}</span>
      </div>
      <div class="total-study-actions">
        <el-alert v-if="!totalStudyMaterial" type="warning" :closable="false" title="未找到在线学习总时长任务，请导入安全准入迁移 SQL 后再计时。" />
        <span v-else-if="totalStudyCompleted" class="auto-study-note">已达到 6 小时学习要求，可以进行安全责任承诺确认。</span>
        <span v-else-if="totalStudyActive" class="auto-study-note active">已打开学习入口，本页面保持打开期间正在自动累计学习时长。</span>
        <span v-else class="auto-study-note">点击上方“安全学习中心”或“安全知识库”入口后开始累计学习时长。</span>
      </div>
    </el-card>

    <div v-if="canReview" class="summary-grid">
      <el-card shadow="never"><span>培训资料</span><strong>{{ summary.materialCount ?? 0 }}</strong></el-card>
      <el-card shadow="never"><span>确认记录</span><strong>{{ summary.confirmedCount ?? 0 }}</strong></el-card>
      <el-card shadow="never"><span>已过期</span><strong>{{ summary.expiredCount ?? 0 }}</strong></el-card>
      <el-card shadow="never"><span>学生人数</span><strong>{{ summary.studentCount ?? 0 }}</strong></el-card>
    </div>

    <div v-else-if="pendingCount" class="student-tip">你有 {{ pendingCount }} 项安全学习资料待确认或需重新确认。</div>

    <div v-if="isStudent" class="extension-section-title">安全培训资料</div>
    <div v-if="isStudent" class="training-list">
      <el-card v-for="item in materials" :key="item.id" shadow="never" class="training-card">
        <template #header>
          <div class="card-head">
            <div>
              <strong>{{ item.title }}</strong>
              <p>{{ item.category }} · {{ item.applicableScope || '全体学生' }}</p>
            </div>
            <el-tag :type="statusType(item.accessStatus)">{{ statusLabel(item.accessStatus) }}</el-tag>
          </div>
        </template>
        <p class="training-content">{{ item.content }}</p>
        <div class="source-line">
          <span>来源：{{ item.sourceNote || '实验室内部安全管理资料' }}</span>
          <el-link v-if="item.sourceUrl" type="primary" @click="openMaterialSource(item)">打开参考链接</el-link>
        </div>
        <div class="meta-line">
          <template v-if="requiredMinutesOf(item) > 0">
            <span>要求学习：{{ requiredMinutesOf(item) }} 分钟</span>
            <span>已学习：{{ item.studiedMinutes ?? 0 }} 分钟</span>
          </template>
          <span>确认有效期：{{ item.validDays ?? 180 }} 天</span>
          <span v-if="item.confirmedAt">确认时间：{{ item.confirmedAt }}</span>
          <span v-if="item.expiresAt">有效期至：{{ item.expiresAt }}</span>
        </div>
        <el-progress v-if="requiredMinutesOf(item) > 0" :percentage="progressPercent(item)" :stroke-width="8" />
        <div class="card-actions">
          <el-button type="primary" :disabled="item.accessStatus === 'confirmed' || item.accessStatus === 'expiring' || !canConfirm(item)" @click="openConfirm(item)">
            {{ item.accessStatus === 'expired' ? '重新确认' : item.accessStatus === 'confirmed' || item.accessStatus === 'expiring' ? '已确认' : '阅读并承诺' }}
          </el-button>
        </div>
      </el-card>
      <el-empty v-if="!materials.length" description="暂无安全培训资料" />
    </div>

    <div class="extension-section-title">{{ canReview ? '学生准入资格审查' : '我的确认记录' }}</div>
    <el-table :data="records" border size="small" empty-text="暂无确认记录">
      <el-table-column prop="trainingNo" label="培训编号" min-width="160" />
      <el-table-column prop="title" label="培训标题" min-width="180" />
      <el-table-column v-if="canReview" prop="userName" label="确认人" min-width="100" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }"><el-tag :type="statusType(row.status)">{{ statusLabel(row.status) }}</el-tag></template>
      </el-table-column>
      <el-table-column v-if="canReview" label="资格状态" width="110">
        <template #default="{ row }">
          <el-tag :type="qualificationStatus(row).type">{{ qualificationStatus(row).label }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="confirmedAt" label="确认时间" min-width="150" />
      <el-table-column prop="expiresAt" label="有效期至" min-width="110" />
    </el-table>

    <el-dialog v-model="dialogs.confirm" title="安全责任承诺确认" width="620px">
      <el-alert type="warning" :closable="false" title="请先完成外部安全学习/考试要求。本系统只记录承诺确认，不代替考试成绩。" />
      <h3>{{ selected?.title }}</h3>
      <p class="training-content">{{ selected?.content }}</p>
      <el-form label-width="90px">
        <el-form-item label="承诺文本">
          <el-input v-model="pledgeText" type="textarea" :rows="5" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogs.confirm=false">取消</el-button>
        <el-button type="primary" :loading="actionLoading==='confirm'" @click="submitConfirm">确认并签收</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="dialogs.publish" title="发布安全培训资料" width="640px">
      <el-form label-width="100px">
        <el-form-item label="标题"><el-input v-model="publishForm.title" /></el-form-item>
        <el-form-item label="分类"><el-input v-model="publishForm.category" /></el-form-item>
        <el-form-item label="适用范围"><el-input v-model="publishForm.applicableScope" /></el-form-item>
        <el-form-item label="内容"><el-input v-model="publishForm.content" type="textarea" :rows="5" placeholder="请粘贴有依据的培训内容，不建议手写无来源的题库或规范。" /></el-form-item>
        <el-form-item label="参考链接"><el-input v-model="publishForm.sourceUrl" placeholder="可选，如学校安全学习中心链接" /></el-form-item>
        <el-form-item label="来源说明"><el-input v-model="publishForm.sourceNote" placeholder="如：学院实验室安全培训材料" /></el-form-item>
        <el-form-item label="学习分钟"><el-input-number v-model="publishForm.requiredMinutes" :min="0" /></el-form-item>
        <el-form-item label="有效天数"><el-input-number v-model="publishForm.validDays" :min="1" /></el-form-item>
        <el-form-item label="截止日期"><el-date-picker v-model="publishForm.deadline" value-format="YYYY-MM-DD" type="date" style="width:100%" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogs.publish=false">取消</el-button>
        <el-button type="primary" :loading="actionLoading==='publish'" @click="submitPublish">发布</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.training-head { display:flex; justify-content:space-between; align-items:flex-start; gap:16px; margin-bottom:14px; }
.training-head h2 { margin:0 0 6px; }
.training-head p { margin:0; color:var(--el-text-color-secondary); }
.summary-grid { display:grid; grid-template-columns:repeat(4, minmax(120px, 1fr)); gap:12px; margin:16px 0; }
.summary-grid :deep(.el-card__body) { display:flex; flex-direction:column; gap:6px; }
.summary-grid span, .meta-line, .source-line, .student-tip { color:var(--el-text-color-secondary); font-size:13px; }
.summary-grid strong { font-size:24px; color:var(--el-color-primary); }
.student-tip { margin:14px 0; color:var(--el-color-primary); }
.access-portal-grid { display:grid; grid-template-columns:repeat(auto-fit, minmax(220px, 1fr)); gap:12px; margin:16px 0; }
.access-portal-card :deep(.el-card__body) { min-height:112px; display:flex; flex-direction:column; gap:8px; }
.access-portal-card strong { color:var(--el-text-color-primary); }
.access-portal-card p { margin:0; color:var(--el-text-color-secondary); font-size:13px; line-height:1.6; }
.access-status-card { border-color:var(--el-color-primary-light-7); background:var(--el-color-primary-light-9); }
.total-study-card { margin:16px 0; border-color:var(--el-color-success-light-7); background:linear-gradient(135deg, #f4fbf7, #fff); }
.total-study-head { display:flex; justify-content:space-between; align-items:flex-start; gap:16px; margin-bottom:14px; }
.total-study-head h3 { margin:4px 0 6px; font-size:20px; }
.total-study-head p { margin:0; color:var(--el-text-color-secondary); line-height:1.6; }
.eyebrow { font-size:11px; letter-spacing:.16em; color:var(--el-color-success); font-weight:700; }
.total-study-meta { display:flex; flex-wrap:wrap; gap:14px; margin-top:12px; color:var(--el-text-color-secondary); font-size:13px; }
.total-study-actions { display:flex; justify-content:flex-end; gap:10px; margin-top:14px; }
.auto-study-note { color:var(--el-text-color-secondary); font-size:13px; }
.auto-study-note.active { color:var(--el-color-success); font-weight:600; }
.training-list { display:grid; grid-template-columns:repeat(auto-fit, minmax(300px, 1fr)); gap:14px; }
.training-card { min-height:260px; }
.card-head { display:flex; justify-content:space-between; align-items:flex-start; gap:12px; }
.card-head p { margin:5px 0 0; color:var(--el-text-color-secondary); font-size:13px; }
.training-content { white-space:pre-line; line-height:1.7; color:var(--el-text-color-regular); }
.source-line, .meta-line { display:flex; flex-wrap:wrap; gap:12px; margin-top:10px; }
.card-actions { margin-top:16px; text-align:right; }
h3 { margin:16px 0 8px; }
@media (max-width: 900px) { .summary-grid { grid-template-columns:repeat(2, 1fr); } }
</style>
