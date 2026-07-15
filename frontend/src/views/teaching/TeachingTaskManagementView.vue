<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useRouter } from 'vue-router'
import PermissionButton from '../../components/PermissionButton.vue'
import SearchPanel from '../../components/SearchPanel.vue'
import TeachingTaskCard from '../../components/teaching/TeachingTaskCard.vue'
import { teachingApi } from '../../api/teaching'
import { useAuthStore } from '../../stores/auth'
import type { TeachingClass, TeachingCourse, TeachingTask, TeachingTaskPayload } from '../../types/teaching'

const router = useRouter()
const auth = useAuthStore()
const loading = ref(false)
const error = ref('')
const tasks = ref<TeachingTask[]>([])
const courses = ref<TeachingCourse[]>([])
const classes = ref<TeachingClass[]>([])
const courseClasses = ref<TeachingClass[]>([])
const classLoading = ref(false)
const selectedClassIds = ref<number[]>([])
const total = ref(0)
const query = reactive({ page: 1, size: 8, keyword: '', status: '', courseId: undefined as number | undefined })
const dialogVisible = ref(false)
const editingId = ref<number>()
const form = reactive<TeachingTaskPayload>({ courseId: 0, title: '', content: '', deadline: '', attachmentIds: [], equipmentRequirements: [] })
const canManage = computed(() => auth.can('teaching:task:manage'))
const taskStatusOptions = [
  { label: '草稿', value: 'draft' },
  { label: '已发布', value: 'published' },
  { label: '进行中', value: 'in_progress' },
  { label: '已关闭', value: 'closed' },
  { label: '已归档', value: 'archived' },
]

async function load() {
  loading.value = true; error.value = ''
  try {
    const result = await teachingApi.getTasks({ ...query, courseId: query.courseId || undefined, keyword: query.keyword || undefined, status: query.status || undefined })
    tasks.value = result.records; total.value = result.total
  } catch (e) { error.value = e instanceof Error ? e.message : '任务加载失败' } finally { loading.value = false }
}
async function loadCourses() {
  try { courses.value = (await teachingApi.getCourses({ page: 1, size: 100 })).records } catch { courses.value = [] }
}
async function loadClasses() {
  try { classes.value = await teachingApi.getClasses() } catch { classes.value = [] }
}
async function loadCourseClasses(courseId: number) {
  courseClasses.value = []
  selectedClassIds.value = []
  if (!courseId) return
  classLoading.value = true
  try {
    courseClasses.value = await teachingApi.getCourseClasses(courseId)
    selectedClassIds.value = courseClasses.value.map((item) => item.id)
  } catch {
    courseClasses.value = []
  } finally {
    classLoading.value = false
  }
}
function reset() { Object.assign(query, { page: 1, keyword: '', status: '', courseId: undefined }); load() }
function openCreate() {
  editingId.value = undefined
  Object.assign(form, { courseId: courses.value[0]?.id ?? 0, title: '', content: '', deadline: '', roomId: undefined, attachmentIds: [], equipmentRequirements: [] })
  dialogVisible.value = true
  loadCourseClasses(form.courseId)
}
async function openEdit(task: TeachingTask) {
  const detail = await teachingApi.getTask(task.id); editingId.value = task.id
  Object.assign(form, { courseId: detail.courseId, title: detail.title, content: detail.content || '', deadline: detail.deadline, roomId: detail.roomId, attachmentIds: detail.attachments.map((item) => item.fileId), equipmentRequirements: detail.equipmentRequirements })
  dialogVisible.value = true
  await loadCourseClasses(detail.courseId)
}
async function save() {
  if (!form.courseId || !form.title || !form.deadline) return ElMessage.warning('请填写课程、标题和截止时间')
  if (!selectedClassIds.value.length) return ElMessage.warning('请选择至少一个有效班级')
  try {
    await teachingApi.updateCourseClasses(form.courseId, selectedClassIds.value)
    courseClasses.value = classes.value.filter((item) => selectedClassIds.value.includes(item.id))
    if (editingId.value) { const { courseId: _courseId, ...payload } = form; await teachingApi.updateTask(editingId.value, payload) }
    else await teachingApi.createTask(form)
    dialogVisible.value = false; ElMessage.success('任务已保存'); await load()
  } catch (e) { ElMessage.error(e instanceof Error ? e.message : '保存失败') }
}
async function transition(task: TeachingTask, action: 'publish' | 'close' | 'archive') {
  if (action === 'publish') {
    const classes = await teachingApi.getCourseClasses(task.courseId).catch(() => [])
    if (!classes.length) return ElMessage.warning('该任务所属课程未关联有效班级，暂不能发布')
  }
  await ElMessageBox.confirm(`确认执行“${{ publish: '发布', close: '关闭', archive: '归档' }[action]}”操作？`, '状态确认')
  const actions = { publish: teachingApi.publishTask, close: teachingApi.closeTask, archive: teachingApi.archiveTask }
  try { await actions[action](task.id); ElMessage.success('状态已更新'); await load() } catch (e) { ElMessage.error(e instanceof Error ? e.message : '操作失败') }
}
onMounted(() => Promise.all([load(), loadCourses(), loadClasses()]))
watch(() => form.courseId, (courseId) => {
  if (dialogVisible.value) loadCourseClasses(courseId)
})
</script>

<template>
  <section class="teaching-page" data-test="task-management-page">
    <header class="lab-page-header"><div><p class="teaching-page__eyebrow">Teaching Operations / 01</p><h1>实验任务管理</h1><p>统一编排课程实验、资源要求与发布生命周期。</p></div><PermissionButton permission="teaching:task:manage" type="primary" data-test="create-task" @click="openCreate">新建任务</PermissionButton></header>
    <SearchPanel @search="query.page = 1; load()" @reset="reset">
      <el-form-item label="关键词"><el-input v-model="query.keyword" placeholder="任务编号或标题" clearable /></el-form-item>
      <el-form-item label="课程"><el-select v-model="query.courseId" placeholder="全部课程" clearable style="width:180px"><el-option v-for="course in courses" :key="course.id" :label="course.name" :value="course.id" /></el-select></el-form-item>
      <el-form-item label="状态"><el-select v-model="query.status" placeholder="全部状态" clearable style="width:150px"><el-option v-for="item in taskStatusOptions" :key="item.value" :label="item.label" :value="item.value" /></el-select></el-form-item>
    </SearchPanel>
    <div v-if="error" class="teaching-error">{{ error }} <el-button link @click="load">重试</el-button></div>
    <div v-loading="loading">
      <div v-if="tasks.length" class="teaching-grid">
        <div v-for="task in tasks" :key="task.id" class="task-card-shell">
          <TeachingTaskCard :task="task" @detail="router.push(`/teaching/tasks/${task.id}`)" />
          <div v-if="canManage" class="teaching-actions task-card-actions">
            <PermissionButton v-if="task.status === 'draft'" permission="teaching:task:manage" @click="openEdit(task)">编辑</PermissionButton>
            <PermissionButton v-if="task.status === 'draft'" permission="teaching:task:publish" type="primary" @click="transition(task, 'publish')">发布</PermissionButton>
            <PermissionButton v-if="['published','in_progress'].includes(task.status)" permission="teaching:task:manage" type="warning" @click="transition(task, 'close')">关闭</PermissionButton>
            <PermissionButton v-if="task.status === 'closed'" permission="teaching:task:manage" @click="transition(task, 'archive')">归档</PermissionButton>
          </div>
        </div>
      </div>
      <el-empty v-else-if="!loading" description="暂无符合条件的实验任务" />
    </div>
    <div class="teaching-pagination"><el-pagination v-model:current-page="query.page" :page-size="query.size" :total="total" layout="prev, pager, next, total" @current-change="load" /></div>
    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑实验任务' : '新建实验任务'" width="640px">
      <el-form label-position="top">
        <el-form-item label="所属课程" required><el-select v-model="form.courseId" :disabled="Boolean(editingId)" style="width:100%"><el-option v-for="course in courses" :key="course.id" :label="`${course.courseCode} · ${course.name}`" :value="course.id" /></el-select></el-form-item>
        <el-form-item label="关联有效班级" required>
          <div v-loading="classLoading" class="course-class-box">
            <el-select
              v-if="classes.length"
              v-model="selectedClassIds"
              multiple
              filterable
              collapse-tags
              collapse-tags-tooltip
              placeholder="请选择任务面向的教学班级"
              style="width:100%"
            >
              <el-option
                v-for="item in classes"
                :key="item.id"
                :label="`${item.grade ? `${item.grade} · ` : ''}${item.className}`"
                :value="item.id"
              />
            </el-select>
            <el-alert
              v-else
              type="warning"
              :closable="false"
              title="暂无可选有效班级，请先维护教学班级基础数据。"
            />
            <p class="course-class-hint">保存任务时会同步维护当前课程的班级关联；发布前至少需要选择一个有效班级。</p>
          </div>
        </el-form-item>
        <el-form-item label="任务标题" required><el-input v-model="form.title" maxlength="128" show-word-limit /></el-form-item>
        <el-form-item label="实验要求"><el-input v-model="form.content" type="textarea" :rows="6" /></el-form-item>
        <el-form-item label="截止时间" required><el-date-picker v-model="form.deadline" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" style="width:100%" /></el-form-item>
        <el-form-item label="实验室 ID"><el-input-number v-model="form.roomId" :min="1" controls-position="right" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="dialogVisible = false">取消</el-button><el-button type="primary" data-test="save-task" @click="save">保存</el-button></template>
    </el-dialog>
  </section>
</template>

<style scoped>
@import '../../styles/teaching.css';
.teaching-grid{gap:24px 22px}.task-card-shell{min-width:0}.task-card-actions{padding:10px 4px 2px 20px}
.course-class-box{width:100%;min-height:40px;display:flex;gap:8px;align-items:center;flex-wrap:wrap}
.course-class-hint{width:100%;margin:0;color:#71817b;font-size:12px;line-height:1.6}
@media(max-width:680px){.task-card-actions{padding-left:15px}}
</style>
