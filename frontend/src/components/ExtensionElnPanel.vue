<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { UploadFilled } from '@element-plus/icons-vue'
import { extensionApi } from '../api/modules'
import { http } from '../api/client'
import { useAuthStore } from '../stores/auth'

type ActionKey = 'createNotebook' | 'createEntry' | 'createReview' | 'viewVersions' | 'editEntry'

const auth = useAuthStore()
const actionLoading = ref<ActionKey | null>(null)
const loading = ref(false)
const notebooks = ref<any[]>([])
const entries = ref<any[]>([])
const templates = ref<any[]>([])
const versionData = ref<any>(null)
const selectedHistoryVersion = ref<any>(null)

const dialogVisible = reactive<Record<ActionKey, boolean>>({
  createNotebook: false,
  createEntry: false,
  createReview: false,
  viewVersions: false,
  editEntry: false,
})

const notebookForm = reactive({ title: '', experiment: '', templateId: '' })
const entryForm = reactive({ notebookNo: '', title: '', content: '', attachmentUrl: '' })
const uploadedFiles = ref<{ name: string; path: string }[]>([])

function openEntryDialog() {
  uploadedFiles.value = []
  entryForm.notebookNo = ''
  entryForm.title = ''
  entryForm.content = ''
  dialogVisible.createEntry = true
}

async function loadTemplateForEntry() {
  const notebookNo = entryForm.notebookNo.trim()
  if (!notebookNo) return
  try {
    const res = await http.get(`/eln/notebooks/${encodeURIComponent(notebookNo)}`)
    if (res.data?.code !== 0 || !res.data?.data) return
    const nb = res.data.data
    if (nb.templateSections) {
      const sections = JSON.parse(nb.templateSections)
      const lines = sections.map((s: any) => `【${s.title}】\n${s.hint ? `（${s.hint}）\n` : ''}`)
      entryForm.content = lines.join('\n\n')
      ElMessage.success(`已加载模板「${nb.templateName}」`)
    }
  } catch { /* ignore */ }
}

function removeFile(index: number) {
  uploadedFiles.value.splice(index, 1)
}

function previewFile(file: { name: string; path: string }) {
  window.open(`/api/eln/files/${encodeURIComponent(file.path)}`, '_blank')
}

async function customUpload(options: any) {
  const rawFile = options.file?.raw || options.file
  const formData = new FormData()
  formData.append('file', rawFile)
  try {
    const res = await http.post('/eln/files', formData)
    if (res.data?.code === 0) {
      const data = res.data.data
      uploadedFiles.value.push({ name: data.fileName || rawFile.name, path: data.filePath || '' })
      ElMessage.success(`附件 ${data.fileName || rawFile.name} 上传成功`)
    } else {
      ElMessage.error(res.data?.message || '上传失败')
    }
  } catch (e: any) {
    ElMessage.error('附件上传失败: ' + (e?.message ?? '未知错误'))
  }
}
const reviewForm = reactive({ entryNo: '', comment: '', conclusion: '' })
const editForm = reactive({ entryNo: '', title: '', content: '' })
const editUploadedFiles = ref<{ name: string; path: string }[]>([])

function openDialog(key: ActionKey) {
  if (key === 'createNotebook') {
    notebookForm.title = ''
    notebookForm.experiment = ''
    notebookForm.templateId = ''
  } else if (key === 'createReview') {
    reviewForm.entryNo = ''
    reviewForm.comment = ''
    reviewForm.conclusion = ''
  }
  dialogVisible[key] = true
}

function openReviewDialog(entryNo: string) {
  reviewForm.entryNo = entryNo
  reviewForm.comment = ''
  reviewForm.conclusion = ''
  dialogVisible.createReview = true
}

async function openEditDialog(row: any) {
  editForm.entryNo = row.entryNo
  editForm.title = ''
  editForm.content = ''
  editUploadedFiles.value = []
  dialogVisible.editEntry = true
  try {
    const res = await http.get(`/eln/entries/${encodeURIComponent(row.entryNo)}/versions`)
    if (res.data?.code === 0 && res.data?.data) {
      editForm.title = res.data.data.title || ''
      editForm.content = res.data.data.content || ''
      const existing = res.data.data.attachments || []
      existing.forEach((a: any) => {
        editUploadedFiles.value.push({ name: a.fileName, path: a.filePath })
      })
    }
  } catch { /* fallback */ }
}

function removeEditFile(index: number) {
  editUploadedFiles.value.splice(index, 1)
}

function previewEditFile(file: { name: string; path: string }) {
  window.open(`/api/eln/files/${encodeURIComponent(file.path)}`, '_blank')
}

async function editCustomUpload(options: any) {
  const rawFile = options.file?.raw || options.file
  const formData = new FormData()
  formData.append('file', rawFile)
  try {
    const res = await http.post('/eln/files', formData)
    if (res.data?.code === 0) {
      const data = res.data.data
      editUploadedFiles.value.push({ name: data.fileName || rawFile.name, path: data.filePath || '' })
      ElMessage.success(`附件 ${data.fileName || rawFile.name} 上传成功`)
    } else {
      ElMessage.error(res.data?.message || '上传失败')
    }
  } catch (e: any) {
    ElMessage.error('附件上传失败: ' + (e?.message ?? '未知错误'))
  }
}

async function loadData() {
  loading.value = true
  try {
    const [n, e] = await Promise.all([
      extensionApi.elnNotebooks(),
      extensionApi.elnEntries(),
    ])
    notebooks.value = Array.isArray(n) ? n : []
    entries.value = Array.isArray(e) ? e : []
  } catch (e: any) {
    console.error('加载实验记录数据失败:', e)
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

async function submitNotebook() {
  actionLoading.value = 'createNotebook'
  try {
    const result: any = await extensionApi.createElnNotebook({
      title: notebookForm.title,
      templateId: notebookForm.templateId ? Number(notebookForm.templateId) : undefined,
      experiment: notebookForm.experiment || undefined,
    } as any)
    ElMessage.success(`记录本创建成功！编号：${result.notebookNo}`)
    dialogVisible.createNotebook = false
    await loadData()
  } catch (e: any) {
    ElMessage.error(e?.message ?? '创建失败')
  } finally {
    actionLoading.value = null
  }
}

async function loadTemplates() {
  try {
    const res = await http.get('/eln/templates')
    if (res.data?.code === 0) {
      templates.value = res.data.data || []
    }
  } catch { /* ignore */ }
}

async function submitEntry() {
  actionLoading.value = 'createEntry'
  try {
    const attachmentUrl = uploadedFiles.value.map(f => f.path).filter(Boolean).join(',') || undefined
    console.log('提交附件:', attachmentUrl, '文件列表:', uploadedFiles.value)
    const result: any = await extensionApi.createElnEntry({
      notebookNo: entryForm.notebookNo,
      title: entryForm.title,
      content: entryForm.content || undefined,
      attachmentUrl,
    } as any)
    ElMessage.success(`记录创建成功！编号：${result.entryNo}，版本：v${result.version}`)
    uploadedFiles.value = []
    dialogVisible.createEntry = false
    await loadData()
  } catch (e: any) {
    ElMessage.error(e?.message ?? '创建失败')
  } finally {
    actionLoading.value = null
  }
}

async function submitEdit() {
  await doAction('editEntry', async () => {
    const attachmentUrl = editUploadedFiles.value.map(f => f.path).filter(Boolean).join(',') || undefined
    const res = await http.put(`/eln/entries/${encodeURIComponent(editForm.entryNo)}`, {
      title: editForm.title,
      content: editForm.content,
      attachmentUrl,
    })
    if (res.data?.code === 0) {
      const v = res.data.data?.version
      ElMessage.success(`修改成功！版本号：v${v}`)
    }
  })
}

async function submitReview() {
  await doAction('createReview', () => extensionApi.createElnReview({
    entryNo: reviewForm.entryNo,
    comment: reviewForm.comment,
    conclusion: reviewForm.conclusion || undefined,
  } as any))
}

function parseAttachments(raw: string): any[] {
  try { return JSON.parse(raw) } catch { return [] }
}

async function viewVersions(entryNo: string) {
  try {
    const data = await extensionApi.elnVersions(entryNo)
    console.log('版本数据:', JSON.stringify(data, null, 2))
    versionData.value = data
    dialogVisible.viewVersions = true
  } catch (e: any) {
    ElMessage.error(e?.message ?? '查询版本失败')
  }
}

onMounted(() => { loadData(); loadTemplates() })
</script>

<template>
  <div>
    <template v-if="!auth.hasRole('safety', 'leader')">
      <div class="extension-section-title">快捷操作</div>
      <div class="action-bar">
        <el-button v-if="auth.hasRole('student', 'researcher', 'admin', 'lab_manager')" type="primary" @click="openDialog('createNotebook')">创建记录本</el-button>
        <el-button v-if="auth.hasRole('student', 'researcher', 'admin', 'lab_manager')" type="primary" @click="openEntryDialog">填写记录</el-button>
        <el-button v-if="auth.hasRole('teacher', 'admin', 'lab_manager')" type="success" @click="openDialog('createReview')">教师批注</el-button>
      </div>
    </template>

    <!-- 记录本列表 -->
    <div class="extension-section-title">实验记录本</div>
    <el-table v-loading="loading" :data="notebooks" border size="small">
      <el-table-column prop="notebookNo" label="记录本编号" min-width="170" />
      <el-table-column prop="title" label="标题" min-width="160" />
      <el-table-column prop="experiment" label="所属实验" min-width="140" />
      <el-table-column prop="owner" label="创建人" min-width="100" />
      <el-table-column prop="status" label="状态" min-width="100" />
      <el-table-column prop="createdAt" label="创建时间" min-width="150" />
    </el-table>

    <!-- 实验记录列表 -->
    <div class="extension-section-title">实验记录</div>
    <el-table v-loading="loading" :data="entries" border size="small">
      <el-table-column prop="entryNo" label="记录编号" min-width="170" />
      <el-table-column prop="title" label="标题" min-width="160" />
      <el-table-column prop="notebookNo" label="记录本编号" min-width="170" />
      <el-table-column prop="notebookTitle" label="所属记录本" min-width="140" />
      <el-table-column prop="author" label="作者" min-width="100" />
      <el-table-column prop="version" label="版本" min-width="70">
        <template #default="{ row }">v{{ row.version }}</template>
      </el-table-column>
      <el-table-column prop="status" label="状态" min-width="100" />
      <el-table-column label="操作" width="180" fixed="right">
        <template #default="{ row }">
          <el-button size="small" text type="primary" @click="viewVersions(row.entryNo)">版本</el-button>
          <el-button v-if="auth.hasRole('student', 'researcher', 'admin', 'lab_manager')" size="small" text type="warning" @click="openEditDialog(row)">编辑</el-button>
          <el-button v-if="auth.hasRole('teacher', 'admin', 'lab_manager') && (row.status === 'draft' || row.status === '已提交')" size="small" text type="success" @click="openReviewDialog(row.entryNo)">批注</el-button>
          <el-tag v-else-if="row.status === 'reviewed'" type="success" size="small">已批注</el-tag>
        </template>
      </el-table-column>
    </el-table>

    <!-- 创建记录本 -->
    <el-dialog v-model="dialogVisible.createNotebook" title="创建实验记录本" width="480px">
      <el-form :model="notebookForm" label-width="100px">
        <el-form-item label="标题" required>
          <el-input v-model="notebookForm.title" placeholder="如：物联网实验记录本" />
        </el-form-item>
        <el-form-item label="选择模板">
          <el-select v-model="notebookForm.templateId" placeholder="请选择记录模板（可选）" style="width: 100%" clearable>
            <el-option v-for="t in templates" :key="t.id" :label="t.templateName" :value="t.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="所属实验">
          <el-input v-model="notebookForm.experiment" placeholder="如：环境感知数据采集实验" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible.createNotebook = false">取消</el-button>
        <el-button type="primary" :loading="actionLoading === 'createNotebook'" @click="submitNotebook">提交</el-button>
      </template>
    </el-dialog>

    <!-- 填写实验记录 -->
    <el-dialog v-model="dialogVisible.createEntry" title="填写实验记录" width="520px">
      <el-form :model="entryForm" label-width="110px">
        <el-form-item label="记录本编号" required>
          <el-input v-model="entryForm.notebookNo" placeholder="如：NB-20260710203045-A1B2C3" @blur="loadTemplateForEntry" />
          <el-button size="small" text type="primary" style="margin-top: 4px" @click="loadTemplateForEntry">
            加载模板到正文
          </el-button>
        </el-form-item>
        <el-form-item label="记录标题" required>
          <el-input v-model="entryForm.title" placeholder="如：传感器采集实验记录" />
        </el-form-item>
        <el-form-item label="正文">
          <el-input v-model="entryForm.content" type="textarea" :rows="4" placeholder="填写实验步骤、数据、结论等" />
        </el-form-item>
        <el-form-item label="附件">
          <div class="report-upload-box">
            <el-upload
              :http-request="customUpload"
              :show-file-list="false"
              accept="*"
              drag
              class="report-upload-dragger"
            >
              <div v-if="uploadedFiles.length === 0">
                <el-icon><UploadFilled /></el-icon>
                <div>拖拽文件到此处或点击上传</div>
              </div>
              <div v-else class="report-file-list">
                <div v-for="(f, i) in uploadedFiles" :key="i" class="report-file-item">
                  <span class="report-file-name">{{ f.name }}</span>
                  <span class="report-file-actions">
                    <el-button size="small" link type="primary" @click.stop="previewFile(f)">预览</el-button>
                    <el-button size="small" link type="danger" @click.stop="removeFile(i)">删除</el-button>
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
        <el-button @click="dialogVisible.createEntry = false">取消</el-button>
        <el-button type="primary" :loading="actionLoading === 'createEntry'" @click="submitEntry">提交</el-button>
      </template>
    </el-dialog>

    <!-- 教师批注 -->
    <el-dialog v-model="dialogVisible.createReview" title="教师批注" width="520px">
      <el-form :model="reviewForm" label-width="100px">
        <el-form-item label="记录编号" required>
          <el-input v-model="reviewForm.entryNo" placeholder="如：ELN-20260710203045-A1B2C3" readonly />
        </el-form-item>
        <el-form-item label="批注意见" required>
          <el-input v-model="reviewForm.comment" type="textarea" :rows="3" placeholder="请输入批注意见" />
        </el-form-item>
        <el-form-item label="结论">
          <el-select v-model="reviewForm.conclusion" placeholder="请选择结论" style="width: 100%">
            <el-option label="通过" value="approved" />
            <el-option label="驳回" value="rejected" />
            <el-option label="需修改" value="revision" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible.createReview = false">取消</el-button>
        <el-button type="primary" :loading="actionLoading === 'createReview'" @click="submitReview">提交</el-button>
      </template>
    </el-dialog>

    <!-- 编辑记录 -->
    <el-dialog v-model="dialogVisible.editEntry" title="编辑实验记录" width="520px">
      <el-form :model="editForm" label-width="100px">
        <el-form-item label="记录编号">
          <el-input :model-value="editForm.entryNo" readonly />
        </el-form-item>
        <el-form-item label="标题">
          <el-input v-model="editForm.title" placeholder="记录标题" />
        </el-form-item>
        <el-form-item label="正文">
          <el-input v-model="editForm.content" type="textarea" :rows="6" placeholder="编辑实验内容" />
        </el-form-item>
        <el-form-item label="附件">
          <div class="report-upload-box">
            <el-upload
              :http-request="editCustomUpload"
              :show-file-list="false"
              accept="*"
              drag
              class="report-upload-dragger"
            >
              <div v-if="editUploadedFiles.length === 0">
                <el-icon :size="28"><UploadFilled /></el-icon>
                <div style="margin-top: 4px">拖拽文件到此处或点击上传</div>
              </div>
              <div v-else class="report-file-list">
                <div v-for="(f, i) in editUploadedFiles" :key="i" class="report-file-item">
                  <span class="report-file-name">{{ f.name }}</span>
                  <span class="report-file-actions">
                    <el-button size="small" link type="primary" @click.stop="previewEditFile(f)">预览</el-button>
                    <el-button size="small" link type="danger" @click.stop="removeEditFile(i)">删除</el-button>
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
        <el-button @click="dialogVisible.editEntry = false">取消</el-button>
        <el-button type="primary" :loading="actionLoading === 'editEntry'" @click="submitEdit">保存（版本+1）</el-button>
      </template>
    </el-dialog>

    <!-- 版本记录 -->
    <el-dialog v-model="dialogVisible.viewVersions" title="版本记录" width="600px">
      <template v-if="versionData">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="记录编号">{{ versionData.entryNo }}</el-descriptions-item>
          <el-descriptions-item label="版本">v{{ versionData.version }}</el-descriptions-item>
          <el-descriptions-item label="标题">{{ versionData.title }}</el-descriptions-item>
          <el-descriptions-item label="状态">{{ versionData.status }}</el-descriptions-item>
          <el-descriptions-item label="作者">{{ versionData.author }}</el-descriptions-item>
          <el-descriptions-item label="更新时间">{{ versionData.updatedAt }}</el-descriptions-item>
          <el-descriptions-item label="正文" :span="2">
            <div style="white-space: pre-wrap; line-height: 1.7">{{ versionData.content || '（无内容）' }}</div>
          </el-descriptions-item>
          <el-descriptions-item label="附件" :span="2">
            <template v-if="versionData.attachments?.length">
              <div v-for="a in versionData.attachments" :key="a.id" style="margin-bottom: 4px; display: flex; align-items: center; gap: 8px">
                <el-link :href="`/api/eln/files/${a.filePath}`" target="_blank">📎 {{ a.fileName || a.filePath }}</el-link>
                <el-link :href="`/api/eln/files/${a.filePath}?download=1`">⬇ 下载</el-link>
              </div>
            </template>
            <span v-else style="color: var(--el-text-color-placeholder)">（无附件）</span>
          </el-descriptions-item>
        </el-descriptions>
        <div v-if="versionData.versionHistory?.length" class="extension-section-title">版本历史（点击查看内容）</div>
        <el-timeline v-if="versionData.versionHistory?.length">
          <el-timeline-item
            v-for="h in versionData.versionHistory"
            :key="h.id"
            :timestamp="h.createdAt"
            placement="top"
            :type="h.version === versionData.version ? 'primary' : 'info'"
          >
            <el-link type="primary" @click="selectedHistoryVersion = selectedHistoryVersion?.id === h.id ? null : h">
              <strong>v{{ h.version }}</strong>
            </el-link>
            <span style="margin-left: 8px; color: var(--el-text-color-secondary)">{{ h.changeSummary }}</span>
            <div v-if="selectedHistoryVersion?.id === h.id" style="margin-top: 8px; padding: 10px 12px; background: var(--el-fill-color-lighter); border-radius: 6px; white-space: pre-wrap; font-size: 13px; line-height: 1.7">
              <div style="font-weight: 600; margin-bottom: 6px">标题：{{ h.title }}</div>
              <div>{{ h.content || '（无正文）' }}</div>
              <div v-if="h.attachments" style="margin-top: 8px; padding-top: 8px; border-top: 1px dashed var(--el-border-color-lighter)">
                <div style="font-weight: 600; margin-bottom: 4px">附件：</div>
                <div v-for="(att, ai) in parseAttachments(h.attachments)" :key="ai" style="margin-bottom: 2px; display: flex; align-items: center; gap: 8px">
                  <el-link :href="`/api/eln/files/${att.filePath}`" target="_blank" style="font-size: 12px">📎 {{ att.fileName }}</el-link>
                  <el-link :href="`/api/eln/files/${att.filePath}?download=1`" style="font-size: 12px">⬇</el-link>
                </div>
              </div>
            </div>
          </el-timeline-item>
        </el-timeline>

        <div v-if="versionData.reviews?.length" class="extension-section-title">批注记录</div>
        <div v-for="r in (versionData.reviews || [])" :key="r.id" style="margin-bottom: 8px">
          <el-tag size="small" type="warning">v{{ r.entryVersion }}</el-tag>
          <el-tag size="small" style="margin-left: 4px">{{ r.reviewer }}</el-tag>
          <span style="margin-left: 8px; color: var(--el-text-color-regular)">{{ r.comment }}</span>
        </div>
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
</style>
