<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import PermissionButton from '../../components/PermissionButton.vue'
import SearchPanel from '../../components/SearchPanel.vue'
import SubmissionStatusTag from '../../components/teaching/SubmissionStatusTag.vue'
import { teachingApi } from '../../api/teaching'
import { saveBlobAsFile } from '../../utils/download'
import { useAuthStore } from '../../stores/auth'
import type { SubmissionFile, TeachingSubmission, TeachingSubmissionDetail, TeachingTask, UploadedSubmissionFile } from '../../types/teaching'

const auth = useAuthStore()
const router = useRouter()
const loading = ref(false)
const error = ref('')
const tasks = ref<TeachingTask[]>([])
const submissions = ref<TeachingSubmission[]>([])
const selectedTaskId = ref<number>()
const selected = ref<TeachingSubmissionDetail>()
const dialogVisible = ref(false)
const returnDialogVisible = ref(false)
const returning = ref(false)
const returnTarget = ref<TeachingSubmission>()
const attachmentInputRef = ref<HTMLInputElement | null>(null)
const uploadingAttachment = ref(false)
const uploadedFiles = ref<UploadedSubmissionFile[]>([])
const form = reactive({ content: '' })
const returnForm = reactive({ comment: '请根据实验要求补充并重新提交' })
const MAX_ATTACHMENT_COUNT = 5
const MAX_ATTACHMENT_SIZE = 20 * 1024 * 1024
const submissionStatusLabels: Record<string, string> = {
  not_submitted: '未提交',
  draft: '草稿',
  submitted: '已提交',
  returned: '已退回',
  resubmitted: '重新提交',
  reviewing: '批阅中',
  reviewed: '已批阅',
  late_submitted: '迟交',
  withdrawn: '已撤回',
}
const submissionStatusLabel = (status: string) => submissionStatusLabels[status] ?? status

const isStudent = computed(() => auth.hasRole('student') || auth.hasRole('ROLE_STUDENT') || auth.user?.userType === 'student')
const canView = computed(() => auth.can('teaching:submission:view'))
const canReturnReport = computed(() =>
  auth.can('teaching:submission:return') || auth.can('teaching:review:manage') || auth.hasRole('teacher') || auth.hasRole('ROLE_TEACHER'),
)
const selectedTask = computed(() => tasks.value.find((item) => item.id === selectedTaskId.value))
const hasSubmitted = computed(() => submissions.value.some((item) => item.id))

function fileIds() {
  return uploadedFiles.value.map((item) => item.fileId)
}

function formatFileSize(size: number) {
  if (size >= 1024 * 1024) return `${(size / 1024 / 1024).toFixed(1)} MB`
  if (size >= 1024) return `${Math.ceil(size / 1024)} KB`
  return `${size} B`
}

async function downloadAttachment(file: SubmissionFile) {
  try {
    if (!selected.value?.id) return
    const blob = await teachingApi.downloadSubmissionFile(selected.value.id, file.fileId)
    saveBlobAsFile(blob, file.fileName)
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '附件下载失败')
  }
}

function canReturn(item: TeachingSubmission) {
  return ['submitted', 'resubmitted', 'late_submitted', 'reviewing'].includes(item.status)
}

function reviewActionText(item: TeachingSubmission) {
  if (item.status === 'reviewed') return '修改'
  if (item.status === 'reviewing') return '继续批阅'
  return '批阅'
}

async function loadTasks() {
  const result = await teachingApi.getTasks({ page: 1, size: 100, status: isStudent.value ? 'published' : undefined })
  tasks.value = result.records
  if (isStudent.value) selectedTaskId.value ||= tasks.value[0]?.id
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    if (isStudent.value && !selectedTaskId.value) {
      submissions.value = []
      selected.value = undefined
      return
    }
    if (canView.value && !isStudent.value) {
      submissions.value = selectedTaskId.value
        ? (await teachingApi.getTaskSubmissions(selectedTaskId.value, { page: 1, size: 100 })).records
        : (await teachingApi.getSubmissions({ page: 1, size: 100 })).records
    } else if (selectedTaskId.value) {
      const mine = await teachingApi.getMySubmission(selectedTaskId.value)
      submissions.value = mine?.id ? [mine] : []
      selected.value = mine?.id ? mine : undefined
    } else {
      submissions.value = []
    }
  } catch (e) {
    error.value = e instanceof Error ? e.message : '提交记录加载失败'
  } finally {
    loading.value = false
  }
}

async function openDetail(item: TeachingSubmission) {
  if (!item.id) return
  selected.value = await teachingApi.getSubmission(item.id)
}

function openSubmit() {
  if (!selectedTaskId.value) {
    ElMessage.warning('请先选择实验任务')
    return
  }
  form.content = selected.value?.status === 'returned' ? selected.value.content || '' : ''
  uploadedFiles.value = []
  dialogVisible.value = true
}

function triggerAttachmentSelect() {
  attachmentInputRef.value?.click()
}

async function handleAttachmentSelect(event: Event) {
  const input = event.target as HTMLInputElement
  const files = Array.from(input.files ?? [])
  input.value = ''
  if (!files.length) return
  const available = MAX_ATTACHMENT_COUNT - uploadedFiles.value.length
  if (available <= 0) return ElMessage.warning(`最多上传 ${MAX_ATTACHMENT_COUNT} 个附件`)
  const selectedFiles = files.slice(0, available)
  if (files.length > available) ElMessage.warning(`最多上传 ${MAX_ATTACHMENT_COUNT} 个附件，已自动忽略多余文件`)
  const oversized = selectedFiles.find((file) => file.size > MAX_ATTACHMENT_SIZE)
  if (oversized) return ElMessage.warning(`附件 ${oversized.name} 超过 20MB`)

  uploadingAttachment.value = true
  try {
    for (const file of selectedFiles) {
      const uploaded = await teachingApi.uploadSubmissionFile(file)
      uploadedFiles.value.push(uploaded)
    }
    ElMessage.success('附件上传成功')
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '附件上传失败')
  } finally {
    uploadingAttachment.value = false
  }
}

function removeAttachment(index: number) {
  uploadedFiles.value.splice(index, 1)
}

async function submit() {
  if (!selectedTaskId.value) return ElMessage.warning('请先选择实验任务')
  try {
    if (selected.value?.id && selected.value.status === 'returned') {
      await teachingApi.resubmit(selected.value.id, {
        content: form.content,
        fileIds: fileIds(),
        expectedVersion: selected.value.currentVersion,
      })
    } else {
      await teachingApi.createSubmission(selectedTaskId.value, { content: form.content, fileIds: fileIds() })
    }
    dialogVisible.value = false
    selected.value = undefined
    ElMessage.success('实验报告已提交')
    await load()
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '提交失败')
  }
}

function openReturn(item: TeachingSubmission) {
  returnTarget.value = item
  returnForm.comment = '请根据实验要求补充并重新提交'
  returnDialogVisible.value = true
}

async function confirmReturn() {
  if (!returnTarget.value || returning.value) return
  if (!returnForm.comment.trim()) return ElMessage.warning('请填写退回理由')
  returning.value = true
  try {
    await teachingApi.returnSubmission(returnTarget.value.id, returnForm.comment.trim())
    ElMessage.success('已退回')
    returnDialogVisible.value = false
    await load()
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '退回失败')
  } finally {
    returning.value = false
  }
}

function reset() {
  selectedTaskId.value = isStudent.value ? tasks.value[0]?.id : undefined
  selected.value = undefined
  load()
}

onMounted(async () => {
  try {
    await loadTasks()
    await load()
  } catch (e) {
    error.value = e instanceof Error ? e.message : '页面加载失败'
  }
})
</script>

<template>
  <section class="teaching-page" data-test="submission-management-page">
    <header class="lab-page-header">
      <div>
        <p class="teaching-page__eyebrow">Submission Desk / 02</p>
        <h1>{{ isStudent ? '我的实验报告' : '实验报告批阅' }}</h1>
        <p>{{ isStudent ? '选择已发布的实验任务，提交或重新提交实验报告。' : '默认展示全部提交记录，也可按实验任务筛选后批阅、修改或退回。' }}</p>
      </div>
      <el-button v-if="isStudent" type="primary" data-test="submit-report" :disabled="!selectedTaskId" @click="openSubmit">
        {{ selected?.status === 'returned' ? '重新提交' : '提交报告' }}
      </el-button>
    </header>

    <SearchPanel @search="load" @reset="reset">
      <el-form-item label="实验任务">
        <el-select
          v-model="selectedTaskId"
          :clearable="!isStudent"
          filterable
          :placeholder="isStudent ? '选择任务' : '全部任务'"
          style="width: 320px"
          @change="selected = undefined; load()"
        >
          <el-option v-for="task in tasks" :key="task.id" :label="task.title" :value="task.id" />
        </el-select>
      </el-form-item>
    </SearchPanel>

    <div v-if="error" class="teaching-error">
      {{ error }}
      <el-button link @click="load">重试</el-button>
    </div>

    <div v-if="isStudent && selectedTaskId && !hasSubmitted && !loading" class="teaching-panel student-submit-card">
      <div>
        <h2>{{ selectedTask?.title || '当前实验任务' }}</h2>
        <p class="teaching-muted">你还没有提交该任务的实验报告。</p>
      </div>
      <el-button type="primary" data-test="empty-submit-report" @click="openSubmit">提交报告</el-button>
    </div>

    <div class="teaching-panel" v-loading="loading">
      <div class="teaching-panel__head">
        <h2>{{ selectedTaskId ? '当前任务提交记录' : '全部提交记录' }}</h2>
        <span class="teaching-muted">共 {{ submissions.length }} 条</span>
      </div>
      <el-table v-if="submissions.length" :data="submissions" @row-click="openDetail">
        <el-table-column prop="studentName" label="学生" />
        <el-table-column prop="taskTitle" label="任务" min-width="220" />
        <el-table-column prop="currentVersion" label="版本" width="90" />
        <el-table-column prop="submittedAt" label="提交时间" min-width="180" />
        <el-table-column label="状态" width="150">
          <template #default="scope">
            <SubmissionStatusTag :status="scope.row.status" :late="scope.row.late" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="260">
          <template #default="scope">
            <div class="submission-actions" data-test="submission-row-actions">
              <el-button link @click.stop="openDetail(scope.row)">详情</el-button>
              <PermissionButton v-if="canView && !isStudent" permission="teaching:review:view" type="primary" @click.stop="router.push(`/teaching/reviews/${scope.row.id}`)">
                {{ reviewActionText(scope.row) }}
              </PermissionButton>
              <el-button v-if="canReturnReport && canReturn(scope.row)" type="warning" link @click.stop="openReturn(scope.row)">
                退回
              </el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-else-if="!loading" :description="isStudent ? '当前任务暂无提交记录' : '暂无提交记录'" />
    </div>

    <el-drawer v-model="selected" title="提交详情" size="520px">
      <template v-if="selected">
        <SubmissionStatusTag :status="selected.status" :late="selected.late" />
        <h3>{{ selected.taskTitle }}</h3>
        <p class="report-content">{{ selected.content || '未填写报告正文' }}</p>
        <el-alert v-if="selected.returnComment" type="warning" :closable="false" :title="`退回理由：${selected.returnComment}`" />
        <el-divider>附件</el-divider>
        <div v-if="selected.files.length" class="attachment-readonly-list">
          <div v-for="file in selected.files" :key="file.id" class="attachment-readonly-item">
            <div>
              <span>{{ file.fileName }}</span>
              <small>{{ formatFileSize(file.fileSize) }}</small>
            </div>
            <el-button link type="primary" data-test="download-submission-file" @click="downloadAttachment(file)">下载</el-button>
          </div>
        </div>
        <span v-else class="teaching-muted">暂无附件</span>
        <el-divider>版本历史</el-divider>
        <el-timeline>
          <el-timeline-item v-for="item in selected.history" :key="item.id" :timestamp="item.submittedAt">
            V{{ item.versionNo }} · {{ submissionStatusLabel(item.status) }}
          </el-timeline-item>
        </el-timeline>
      </template>
    </el-drawer>

    <el-dialog v-model="returnDialogVisible" title="退回实验报告" width="520px">
      <el-form label-position="top">
        <el-form-item label="退回理由" required>
          <el-input v-model="returnForm.comment" type="textarea" :rows="5" maxlength="1000" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="returnDialogVisible = false">取消</el-button>
        <el-button type="warning" :loading="returning" @click="confirmReturn">确认退回</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="dialogVisible" :title="selected?.status === 'returned' ? '重新提交实验报告' : '提交实验报告'" width="620px">
      <el-form label-position="top">
        <el-form-item label="报告正文">
          <el-input v-model="form.content" type="textarea" :rows="10" maxlength="50000" show-word-limit />
        </el-form-item>
        <el-form-item label="附件">
          <div class="submission-uploader">
            <input
              ref="attachmentInputRef"
              class="submission-uploader__input"
              type="file"
              multiple
              @change="handleAttachmentSelect"
            >
            <button
              class="submission-uploader__add"
              type="button"
              :disabled="uploadingAttachment || uploadedFiles.length >= MAX_ATTACHMENT_COUNT"
              @click="triggerAttachmentSelect"
            >
              <span>+</span>
              <strong>{{ uploadingAttachment ? '上传中...' : '添加附件' }}</strong>
              <small>最多 {{ MAX_ATTACHMENT_COUNT }} 个，单个不超过 20MB</small>
            </button>
            <div v-for="(file, index) in uploadedFiles" :key="file.fileId" class="submission-uploader__file">
              <div>
                <strong>{{ file.fileName }}</strong>
                <small>{{ formatFileSize(file.fileSize) }}</small>
              </div>
              <el-button link type="danger" @click="removeAttachment(index)">删除</el-button>
            </div>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" data-test="confirm-submit" @click="submit">确认提交</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<style scoped>
@import '../../styles/teaching.css';
.student-submit-card {
  padding: 20px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}
.student-submit-card h2 {
  margin: 0 0 6px;
  color: #1f3b34;
}
.report-content {
  white-space: pre-wrap;
  line-height: 1.8;
  padding: 16px;
  background: #f7faf8;
  border-left: 3px solid #2b7662;
}
.submission-actions {
  display: flex;
  align-items: center;
  flex-wrap: nowrap;
  white-space: nowrap;
  gap: 8px;
}
.submission-actions :deep(.el-button + .el-button) {
  margin-left: 0;
}
.submission-uploader {
  width: 100%;
  display: grid;
  gap: 10px;
}
.submission-uploader__input {
  display: none;
}
.submission-uploader__add {
  border: 1px dashed rgba(43, 118, 98, 0.45);
  border-radius: 16px;
  padding: 18px;
  background: linear-gradient(135deg, #f8fffc, #ffffff);
  color: #2b7662;
  display: grid;
  place-items: center;
  gap: 4px;
  cursor: pointer;
  transition: border-color 0.16s ease, box-shadow 0.16s ease, transform 0.16s ease;
}
.submission-uploader__add:hover:not(:disabled) {
  border-color: #2b7662;
  box-shadow: 0 10px 22px rgba(39, 83, 69, 0.1);
  transform: translateY(-1px);
}
.submission-uploader__add:disabled {
  cursor: not-allowed;
  opacity: 0.58;
}
.submission-uploader__add span {
  width: 34px;
  height: 34px;
  border-radius: 999px;
  display: grid;
  place-items: center;
  background: rgba(43, 118, 98, 0.1);
  font-size: 26px;
  line-height: 1;
}
.submission-uploader__add strong,
.submission-uploader__add small {
  display: block;
}
.submission-uploader__add small {
  color: #71817b;
}
.submission-uploader__file,
.attachment-readonly-item {
  border: 1px solid rgba(43, 118, 98, 0.12);
  border-radius: 12px;
  padding: 10px 12px;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
.submission-uploader__file strong,
.attachment-readonly-item span {
  display: block;
  color: #1f3b34;
  word-break: break-all;
}
.submission-uploader__file small,
.attachment-readonly-item small {
  color: #71817b;
}
.attachment-readonly-list {
  display: grid;
  gap: 8px;
}
</style>
