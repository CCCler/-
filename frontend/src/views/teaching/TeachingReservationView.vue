<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PermissionButton from '../../components/PermissionButton.vue'
import SearchPanel from '../../components/SearchPanel.vue'
import TeachingStatusTag from '../../components/teaching/TeachingStatusTag.vue'
import { teachingApi } from '../../api/teaching'
import { useAuthStore } from '../../stores/auth'
import type { TeachingReservation, TeachingTask } from '../../types/teaching'

const auth = useAuthStore(); const loading = ref(false); const error = ref(''); const mine = ref<TeachingReservation[]>([]); const pending = ref<TeachingReservation[]>([]); const tasks = ref<TeachingTask[]>([])
const activeTab = ref('mine'); const status = ref(''); const dialogVisible = ref(false)
const form = reactive({ taskId: 0, classId: undefined as number | undefined, roomId: undefined as number | undefined, startTime: '', endTime: '', studentCount: 1, applyReason: '', equipments: [] })
const canApprove = computed(() => auth.can('teaching:reservation:approve'))
async function load() {
  loading.value = true; error.value = ''
  try { mine.value = (await teachingApi.getMyReservations({ page: 1, size: 100, status: status.value || undefined })).records; if (canApprove.value) pending.value = (await teachingApi.getPendingReservations({ page: 1, size: 100 })).records }
  catch (e) { error.value = e instanceof Error ? e.message : '预约加载失败' } finally { loading.value = false }
}
async function create() {
  if (!form.taskId || !form.roomId || !form.startTime || !form.endTime || !form.applyReason) return ElMessage.warning('请完整填写任务、实验室、时间和申请原因')
  try { await teachingApi.createReservation({ ...form, roomId: form.roomId }); dialogVisible.value = false; ElMessage.success('预约申请已提交'); await load() } catch (e) { ElMessage.error(e instanceof Error ? e.message : '预约创建失败') }
}
async function approve(item: TeachingReservation, accepted: boolean) {
  const comment = await ElMessageBox.prompt(accepted ? '请输入审批意见（可选）' : '请输入驳回原因', accepted ? '通过预约' : '驳回预约', { inputPattern: accepted ? undefined : /\S+/, inputErrorMessage: '驳回原因不能为空' }).then((result) => result.value).catch(() => undefined)
  if (comment === undefined) return
  try { accepted ? await teachingApi.approveReservation(item.id, comment) : await teachingApi.rejectReservation(item.id, comment); ElMessage.success('审批已完成'); await load() } catch (e) { ElMessage.error(e instanceof Error ? e.message : '审批失败') }
}
async function cancel(item: TeachingReservation) {
  await ElMessageBox.confirm('取消后将同步释放尚未使用的实验室预约，是否继续？', '取消预约')
  try { await teachingApi.cancelReservation(item.id); ElMessage.success('预约已取消'); await load() } catch (e) { ElMessage.error(e instanceof Error ? e.message : '取消失败') }
}
onMounted(async () => { try { tasks.value = (await teachingApi.getTasks({ page: 1, size: 100 })).records } finally { await load() } })
</script>

<template>
  <section class="teaching-page" data-test="teaching-reservation-page">
    <header class="lab-page-header"><div><p class="teaching-page__eyebrow">Resource Schedule / 03</p><h1>实验预约排课</h1><p>教学预约与实验室真实占用保持关联，审批后统一锁定资源。</p></div><PermissionButton permission="teaching:reservation:create" type="primary" data-test="create-reservation" @click="dialogVisible = true">申请预约</PermissionButton></header>
    <SearchPanel @search="load" @reset="status = ''; load()"><el-form-item label="状态"><el-select v-model="status" clearable placeholder="全部状态" style="width:170px"><el-option v-for="item in ['pending','approved','in_use','completed','rejected','cancelled']" :key="item" :label="item" :value="item" /></el-select></el-form-item></SearchPanel>
    <div v-if="error" class="teaching-error">{{ error }} <el-button link @click="load">重试</el-button></div>
    <el-tabs v-model="activeTab" v-loading="loading"><el-tab-pane label="我的预约" name="mine"><el-table :data="mine"><el-table-column prop="reservationNo" label="预约编号" min-width="160" /><el-table-column prop="taskTitle" label="实验任务" min-width="220" /><el-table-column prop="roomName" label="实验室" /><el-table-column prop="startTime" label="开始时间" min-width="180" /><el-table-column prop="endTime" label="结束时间" min-width="180" /><el-table-column label="状态"><template #default="scope"><TeachingStatusTag :status="scope.row.status" /></template></el-table-column><el-table-column label="操作"><template #default="scope"><PermissionButton v-if="['pending','approved'].includes(scope.row.status)" permission="teaching:reservation:create" type="danger" @click="cancel(scope.row)">取消</PermissionButton></template></el-table-column></el-table><el-empty v-if="!mine.length && !loading" description="暂无教学预约" /></el-tab-pane>
      <el-tab-pane v-if="canApprove" label="待审批" name="pending"><el-table :data="pending"><el-table-column prop="teacherName" label="申请教师" /><el-table-column prop="taskTitle" label="实验任务" min-width="220" /><el-table-column prop="roomName" label="实验室" /><el-table-column prop="studentCount" label="人数" /><el-table-column prop="startTime" label="开始时间" min-width="180" /><el-table-column label="操作" width="180"><template #default="scope"><PermissionButton permission="teaching:reservation:approve" type="success" data-test="approve-reservation" @click="approve(scope.row, true)">通过</PermissionButton><PermissionButton permission="teaching:reservation:approve" type="danger" @click="approve(scope.row, false)">驳回</PermissionButton></template></el-table-column></el-table><el-empty v-if="!pending.length && !loading" description="没有待审批预约" /></el-tab-pane>
    </el-tabs>
    <el-dialog v-model="dialogVisible" title="申请教学实验预约" width="660px"><el-form label-position="top"><el-form-item label="实验任务" required><el-select v-model="form.taskId" style="width:100%"><el-option v-for="task in tasks" :key="task.id" :label="task.title" :value="task.id" /></el-select></el-form-item><div class="form-grid"><el-form-item label="实验室 ID" required><el-input-number v-model="form.roomId" :min="1" /></el-form-item><el-form-item label="班级 ID"><el-input-number v-model="form.classId" :min="1" /></el-form-item><el-form-item label="学生人数" required><el-input-number v-model="form.studentCount" :min="1" /></el-form-item></div><el-form-item label="教学时间" required><el-date-picker v-model="form.startTime" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" placeholder="开始时间" /><span style="margin:0 10px">至</span><el-date-picker v-model="form.endTime" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" placeholder="结束时间" /></el-form-item><el-form-item label="申请原因" required><el-input v-model="form.applyReason" type="textarea" :rows="4" maxlength="500" show-word-limit /></el-form-item></el-form><template #footer><el-button @click="dialogVisible = false">取消</el-button><el-button type="primary" data-test="confirm-reservation" @click="create">提交申请</el-button></template></el-dialog>
  </section>
</template>

<style scoped>@import '../../styles/teaching.css';.form-grid{display:grid;grid-template-columns:repeat(3,1fr);gap:12px}@media(max-width:700px){.form-grid{grid-template-columns:1fr}}</style>
