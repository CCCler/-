<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import PermissionButton from '../../components/PermissionButton.vue'
import SearchPanel from '../../components/SearchPanel.vue'
import SubmissionStatusTag from '../../components/teaching/SubmissionStatusTag.vue'
import { teachingApi } from '../../api/teaching'
import { useAuthStore } from '../../stores/auth'
import type { TeachingSubmission, TeachingSubmissionDetail, TeachingTask } from '../../types/teaching'

const auth = useAuthStore(); const router = useRouter(); const loading = ref(false); const error = ref('')
const tasks = ref<TeachingTask[]>([]); const submissions = ref<TeachingSubmission[]>([]); const selectedTaskId = ref<number>(); const selected = ref<TeachingSubmissionDetail>()
const dialogVisible = ref(false); const form = reactive({ content: '', fileIdsText: '' })
const isStudent = computed(() => auth.hasRole('student') || auth.user?.userType === 'student')
const canView = computed(() => auth.can('teaching:submission:view'))

function fileIds() { return form.fileIdsText.split(',').map(Number).filter((id) => Number.isInteger(id) && id > 0) }
async function loadTasks() { const result = await teachingApi.getTasks({ page: 1, size: 100, status: isStudent.value ? 'published' : undefined }); tasks.value = result.records; selectedTaskId.value ||= tasks.value[0]?.id }
async function load() {
  loading.value = true; error.value = ''
  try {
    if (!selectedTaskId.value) { submissions.value = []; return }
    if (isStudent.value) {
      const mine = await teachingApi.getMySubmission(selectedTaskId.value)
      submissions.value = mine ? [mine] : []
    } else if (canView.value) submissions.value = (await teachingApi.getTaskSubmissions(selectedTaskId.value, { page: 1, size: 100 })).records
    else submissions.value = []
  } catch (e) { error.value = e instanceof Error ? e.message : '提交记录加载失败' } finally { loading.value = false }
}
async function openDetail(item: TeachingSubmission) { selected.value = await teachingApi.getSubmission(item.id) }
function openSubmit() { form.content = selected.value?.content || ''; form.fileIdsText = ''; dialogVisible.value = true }
async function submit() {
  if (!selectedTaskId.value) return
  try {
    if (selected.value?.status === 'returned') await teachingApi.resubmit(selected.value.id, { content: form.content, fileIds: fileIds(), expectedVersion: selected.value.currentVersion })
    else await teachingApi.createSubmission(selectedTaskId.value, { content: form.content, fileIds: fileIds() })
    dialogVisible.value = false; selected.value = undefined; ElMessage.success('实验报告已提交'); await load()
  } catch (e) { ElMessage.error(e instanceof Error ? e.message : '提交失败') }
}
async function returnItem(item: TeachingSubmission) {
  try { await teachingApi.returnSubmission(item.id, '请根据实验要求补充并重新提交'); ElMessage.success('已退回'); await load() } catch (e) { ElMessage.error(e instanceof Error ? e.message : '退回失败') }
}
onMounted(async () => { try { await loadTasks(); await load() } catch (e) { error.value = e instanceof Error ? e.message : '页面加载失败' } })
</script>

<template>
  <section class="teaching-page" data-test="submission-management-page">
    <header class="lab-page-header"><div><p class="teaching-page__eyebrow">Submission Desk / 02</p><h1>{{ isStudent ? '我的实验报告' : '实验报告提交' }}</h1><p>{{ isStudent ? '按任务提交报告并跟踪退回与版本记录。' : '按课程任务查看提交进度与批阅入口。' }}</p></div><PermissionButton v-if="isStudent" permission="teaching:submission:submit" type="primary" data-test="submit-report" @click="openSubmit">{{ selected?.status === 'returned' ? '重新提交' : '提交报告' }}</PermissionButton></header>
    <SearchPanel @search="load" @reset="selectedTaskId = tasks[0]?.id; load()"><el-form-item label="实验任务"><el-select v-model="selectedTaskId" filterable placeholder="选择任务" style="width:280px" @change="selected = undefined; load()"><el-option v-for="task in tasks" :key="task.id" :label="task.title" :value="task.id" /></el-select></el-form-item></SearchPanel>
    <div v-if="error" class="teaching-error">{{ error }} <el-button link @click="load">重试</el-button></div>
    <div class="teaching-panel" v-loading="loading"><div class="teaching-panel__head"><h2>提交记录</h2><span class="teaching-muted">共 {{ submissions.length }} 条</span></div>
      <el-table v-if="submissions.length" :data="submissions" @row-click="openDetail"><el-table-column prop="studentName" label="学生" /><el-table-column prop="taskTitle" label="任务" min-width="220" /><el-table-column prop="currentVersion" label="版本" width="90" /><el-table-column prop="submittedAt" label="提交时间" min-width="180" /><el-table-column label="状态" width="150"><template #default="scope"><SubmissionStatusTag :status="scope.row.status" :late="scope.row.late" /></template></el-table-column><el-table-column label="操作" width="240"><template #default="scope"><div class="submission-actions" data-test="submission-row-actions"><el-button link @click.stop="openDetail(scope.row)">详情</el-button><PermissionButton v-if="canView" permission="teaching:review:view" type="primary" @click.stop="router.push(`/teaching/reviews/${scope.row.id}`)">批阅</PermissionButton><PermissionButton v-if="canView" permission="teaching:submission:return" type="warning" @click.stop="returnItem(scope.row)">退回</PermissionButton></div></template></el-table-column></el-table>
      <el-empty v-else-if="!loading" description="当前任务暂无提交记录" />
    </div>
    <el-drawer v-model="selected" title="提交详情" size="520px"><template v-if="selected"><SubmissionStatusTag :status="selected.status" :late="selected.late" /><h3>{{ selected.taskTitle }}</h3><p class="report-content">{{ selected.content || '未填写报告正文' }}</p><el-divider>版本历史</el-divider><el-timeline><el-timeline-item v-for="item in selected.history" :key="item.id" :timestamp="item.submittedAt">V{{ item.versionNo }} · {{ item.status }}</el-timeline-item></el-timeline></template></el-drawer>
    <el-dialog v-model="dialogVisible" title="提交实验报告" width="620px"><el-form label-position="top"><el-form-item label="报告正文"><el-input v-model="form.content" type="textarea" :rows="10" maxlength="50000" show-word-limit /></el-form-item><el-form-item label="已有文件 ID"><el-input v-model="form.fileIdsText" placeholder="复用文件中心上传结果，多个 ID 用逗号分隔" /></el-form-item></el-form><template #footer><el-button @click="dialogVisible = false">取消</el-button><el-button type="primary" data-test="confirm-submit" @click="submit">确认提交</el-button></template></el-dialog>
  </section>
</template>

<style scoped>@import '../../styles/teaching.css';.report-content{white-space:pre-wrap;line-height:1.8;padding:16px;background:#f7faf8;border-left:3px solid #2b7662}.submission-actions{display:flex;align-items:center;flex-wrap:nowrap;white-space:nowrap;gap:8px}.submission-actions :deep(.el-button + .el-button){margin-left:0}</style>
