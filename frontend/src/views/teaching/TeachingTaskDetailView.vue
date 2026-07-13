<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { teachingApi } from '../../api/teaching'
import TeachingStatusTag from '../../components/teaching/TeachingStatusTag.vue'
import SubmissionStatusTag from '../../components/teaching/SubmissionStatusTag.vue'
import type { TeachingProcess, TeachingReservation, TeachingSubmission, TeachingTaskDetail } from '../../types/teaching'

const route = useRoute(); const router = useRouter(); const id = Number(route.params.id)
const loading = ref(false); const error = ref(''); const detail = ref<TeachingTaskDetail>()
const submissions = ref<TeachingSubmission[]>([]); const processes = ref<TeachingProcess[]>([]); const reservations = ref<TeachingReservation[]>([])
async function load() { loading.value = true; error.value = ''; try { detail.value = await teachingApi.getTask(id) } catch (e) { error.value = e instanceof Error ? e.message : '任务详情加载失败' } finally { loading.value = false } }
async function loadRelations() {
  const results = await Promise.allSettled([teachingApi.getTaskSubmissions(id, { page: 1, size: 100 }), teachingApi.getTaskProcesses(id, { page: 1, size: 100 }), teachingApi.getMyReservations({ page: 1, size: 100 })])
  if (results[0].status === 'fulfilled') submissions.value = results[0].value.records
  if (results[1].status === 'fulfilled') processes.value = results[1].value.records
  if (results[2].status === 'fulfilled') reservations.value = results[2].value.records.filter((item) => item.taskId === id)
}
onMounted(() => Promise.all([load(), loadRelations()]))
</script>

<template>
  <section class="teaching-page" data-test="task-detail-page">
    <header class="lab-page-header"><div><p class="teaching-page__eyebrow">Task Record / {{ detail?.taskNo || id }}</p><h1>{{ detail?.title || '实验任务详情' }}</h1><p>{{ detail?.courseCode }} · {{ detail?.courseName }}</p></div><div class="teaching-actions"><TeachingStatusTag v-if="detail" :status="detail.status" /><el-button @click="router.push('/teaching/tasks')">返回列表</el-button></div></header>
    <div v-if="error" class="teaching-error">{{ error }} <el-button link @click="load">重试</el-button></div>
    <div v-loading="loading">
      <template v-if="detail">
        <div class="teaching-kv"><div><small>截止时间</small><strong>{{ detail.deadline }}</strong></div><div><small>实验室</small><strong>{{ detail.roomName || '未指定' }}</strong></div><div><small>任务版本</small><strong>V{{ detail.version }}</strong></div></div>
        <el-tabs style="margin-top:18px">
          <el-tab-pane label="基本信息"><div class="teaching-panel"><div class="teaching-panel__head"><h2>实验要求</h2></div><div style="padding:20px;white-space:pre-wrap;line-height:1.8">{{ detail.content || '暂无实验要求' }}</div></div></el-tab-pane>
          <el-tab-pane :label="`教学附件 ${detail.attachments.length}`"><el-table :data="detail.attachments"><el-table-column prop="fileName" label="文件名" /><el-table-column prop="fileType" label="类型" width="140" /><el-table-column prop="fileSize" label="大小（字节）" width="140" /></el-table><el-empty v-if="!detail.attachments.length" description="暂无教学附件" /></el-tab-pane>
          <el-tab-pane :label="`设备要求 ${detail.equipmentRequirements.length}`"><el-table :data="detail.equipmentRequirements"><el-table-column prop="equipmentName" label="设备" /><el-table-column prop="equipmentType" label="类型" /><el-table-column prop="requiredQuantity" label="数量" /><el-table-column prop="remark" label="说明" /></el-table><el-empty v-if="!detail.equipmentRequirements.length" description="暂无设备要求" /></el-tab-pane>
          <el-tab-pane :label="`提交情况 ${submissions.length}`"><el-table :data="submissions"><el-table-column prop="studentName" label="学生" /><el-table-column prop="currentVersion" label="版本" /><el-table-column label="状态"><template #default="scope"><SubmissionStatusTag :status="scope.row.status" :late="scope.row.late" /></template></el-table-column><el-table-column label="操作"><template #default="scope"><el-button link type="primary" @click="router.push(`/teaching/reviews/${scope.row.id}`)">查看/批阅</el-button></template></el-table-column></el-table><el-empty v-if="!submissions.length" description="暂无提交记录或无权查看" /></el-tab-pane>
          <el-tab-pane :label="`实验过程 ${processes.length}`"><el-table :data="processes"><el-table-column prop="studentName" label="学生" /><el-table-column prop="processNo" label="过程编号" /><el-table-column prop="roomName" label="实验室" /><el-table-column label="状态"><template #default="scope"><TeachingStatusTag :status="scope.row.status" /></template></el-table-column><el-table-column label="操作"><template #default="scope"><el-button link type="primary" @click="router.push(`/teaching/process/${scope.row.id}`)">查看过程</el-button></template></el-table-column></el-table><el-empty v-if="!processes.length" description="暂无实验过程或无权查看" /></el-tab-pane>
          <el-tab-pane :label="`预约安排 ${reservations.length}`"><el-table :data="reservations"><el-table-column prop="reservationNo" label="预约编号" /><el-table-column prop="roomName" label="实验室" /><el-table-column prop="startTime" label="开始时间" /><el-table-column label="状态"><template #default="scope"><TeachingStatusTag :status="scope.row.status" /></template></el-table-column></el-table><el-empty v-if="!reservations.length" description="暂无相关预约或无权查看" /></el-tab-pane>
        </el-tabs>
      </template>
    </div>
  </section>
</template>

<style scoped>@import '../../styles/teaching.css';</style>
