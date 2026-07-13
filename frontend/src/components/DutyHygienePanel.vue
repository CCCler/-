<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { extensionApi, systemApi } from '../api/modules'
import { useAuthStore } from '../stores/auth'

type Action = 'schedule' | 'checkin' | 'score'
const MAX_PHOTOS = 5
const auth = useAuthStore()
const loading = ref(false)
const actionLoading = ref<Action | null>(null)
const areas = ref<any[]>([])
const users = ref<any[]>([])
const schedules = ref<any[]>([])
const checkins = ref<any[]>([])
const scores = ref<any[]>([])
const rectifications = ref<any[]>([])
const dialogs = reactive<Record<Action, boolean>>({ schedule: false, checkin: false, score: false })
const scheduleForm = reactive({ areaId: '', userId: '', dutyDate: '' })
const checkinForm = reactive({ scheduleId: '', photoUrls: [] as string[], remark: '' })
const scoreForm = reactive({ scheduleId: '', score: 100, comment: '' })
const scheduleStatus = ref('')
const photoUploading = ref(false)
const photoInputRef = ref<HTMLInputElement | null>(null)
const replacingPhotoIndex = ref<number | null>(null)
const canInspect = () => auth.hasRole('admin', 'manager', 'safety')
const pendingMine = computed(() => schedules.value.filter((item) => item.userId === auth.user?.id && item.status === 'scheduled').length)
const scheduleRows = computed(() => {
  const rows = scheduleStatus.value ? schedules.value.filter((item) => item.status === scheduleStatus.value) : schedules.value.slice()
  if (canInspect()) return rows
  return rows.sort((a, b) => Number(b.userId === auth.user?.id) - Number(a.userId === auth.user?.id))
})

function labelStatus(status: string) {
  return ({ scheduled: '待打卡', checked_in: '待评分', scored: '已完成', rectification: '待整改', passed: '合格', rectification_required: '不合格', pending: '待整改' } as Record<string, string>)[status] ?? status
}
function tagType(status: string) {
  if (['scored', 'passed'].includes(status)) return 'success'
  if (['rectification', 'rectification_required', 'pending'].includes(status)) return 'danger'
  if (['checked_in'].includes(status)) return 'warning'
  return 'info'
}
function scheduleRowClassName({ row }: { row: any }) {
  return row.userId === auth.user?.id ? 'mine-row' : ''
}
async function load() {
  loading.value = true
  try {
    const [a, s, c, sc, r] = await Promise.all([extensionApi.dutyAreas(), extensionApi.dutySchedules(), extensionApi.dutyCheckins(), extensionApi.hygieneScores(), extensionApi.hygieneRectifications()])
    const u = canInspect() ? await systemApi.users() : []
    areas.value = a as any[]; users.value = u as any[]; schedules.value = s as any[]; checkins.value = c as any[]; scores.value = sc as any[]; rectifications.value = r as any[]
  } catch (error: any) { ElMessage.error(error?.message ?? '加载卫生值日数据失败') } finally { loading.value = false }
}
function open(action: Action, row?: any) {
  if (action === 'schedule') Object.assign(scheduleForm, { areaId: '', userId: '', dutyDate: '' })
  if (action === 'checkin') Object.assign(checkinForm, { scheduleId: row?.id ?? '', photoUrls: [], remark: '' })
  if (action === 'score') Object.assign(scoreForm, { scheduleId: row?.id ?? '', score: 100, comment: '' })
  dialogs[action] = true
}
async function submit(action: Action, task: () => Promise<unknown>) {
  actionLoading.value = action
  try { await task(); ElMessage.success(action === 'score' && scoreForm.score < 60 ? '评分完成，已自动生成整改任务' : '操作成功'); dialogs[action] = false; await load() }
  catch (error: any) { ElMessage.error(error?.message ?? '操作失败') }
  finally { actionLoading.value = null }
}
function submitSchedule() {
  if (!scheduleForm.areaId || !scheduleForm.userId || !scheduleForm.dutyDate) return ElMessage.warning('请填写区域、值日人员和日期')
  return submit('schedule', () => extensionApi.createDutySchedule({ areaId: Number(scheduleForm.areaId), userId: Number(scheduleForm.userId), dutyDate: scheduleForm.dutyDate }))
}
function submitCheckin() {
  if (!checkinForm.scheduleId || checkinForm.photoUrls.length === 0) return ElMessage.warning('请至少上传 1 张打卡照片')
  return submit('checkin', () => extensionApi.createDutyCheckin({ scheduleId: Number(checkinForm.scheduleId), photoUrl: JSON.stringify(checkinForm.photoUrls), remark: checkinForm.remark.trim() || undefined }))
}
function parsePhotoUrls(value: unknown) {
  if (!value) return []
  if (Array.isArray(value)) return value.map(String).filter(Boolean)
  const text = String(value)
  try {
    const parsed = JSON.parse(text)
    return Array.isArray(parsed) ? parsed.map(String).filter(Boolean) : [text]
  } catch {
    return [text]
  }
}
function triggerPhotoSelect(index: number | null = null) {
  if (index === null && checkinForm.photoUrls.length >= MAX_PHOTOS) return ElMessage.warning(`最多上传 ${MAX_PHOTOS} 张照片`)
  replacingPhotoIndex.value = index
  photoInputRef.value?.click()
}
function removePhoto(index: number) {
  checkinForm.photoUrls.splice(index, 1)
}
async function uploadPhoto(event: Event) {
  const input = event.target as HTMLInputElement
  const files = Array.from(input.files ?? [])
  if (files.length === 0) return
  const selected = replacingPhotoIndex.value === null ? files.slice(0, MAX_PHOTOS - checkinForm.photoUrls.length) : files.slice(0, 1)
  if (selected.length === 0) return ElMessage.warning(`最多上传 ${MAX_PHOTOS} 张照片`)
  photoUploading.value = true
  try {
    const uploaded = []
    for (const file of selected) uploaded.push((await extensionApi.uploadDutyPhoto(file)).photoUrl)
    if (replacingPhotoIndex.value === null) checkinForm.photoUrls.push(...uploaded)
    else checkinForm.photoUrls.splice(replacingPhotoIndex.value, 1, uploaded[0])
    ElMessage.success('照片上传成功')
  }
  catch (error: any) { ElMessage.error(error?.message ?? '照片上传失败') }
  finally { photoUploading.value = false; replacingPhotoIndex.value = null; input.value = '' }
}
function submitScore() { return submit('score', () => extensionApi.createHygieneScore({ scheduleId: Number(scoreForm.scheduleId), score: Number(scoreForm.score), comment: scoreForm.comment.trim() || undefined })) }
onMounted(load)
</script>

<template>
  <div v-loading="loading">
    <div class="duty-head"><div><h2>卫生值日安排</h2><span v-if="!canInspect() && pendingMine" class="duty-note">你有 {{ pendingMine }} 项待打卡</span></div><el-button v-if="canInspect()" type="primary" @click="open('schedule')">安排值日</el-button></div>
    <div class="duty-toolbar"><h3>值日排班</h3><el-radio-group v-model="scheduleStatus" size="small"><el-radio-button label="">全部</el-radio-button><el-radio-button label="scheduled">待打卡</el-radio-button><el-radio-button label="checked_in">待评分</el-radio-button><el-radio-button label="scored">已完成</el-radio-button><el-radio-button label="rectification">待整改</el-radio-button></el-radio-group></div>
    <el-table :data="scheduleRows" border size="small" empty-text="暂无排班" :row-class-name="scheduleRowClassName">
      <el-table-column prop="scheduleNo" label="排班编号" min-width="180" /><el-table-column prop="areaName" label="卫生区域" min-width="120" /><el-table-column prop="userName" label="值日人员" min-width="100" /><el-table-column prop="dutyDate" label="日期" min-width="110" />
      <el-table-column label="状态" width="100"><template #default="{ row }"><el-tag :type="tagType(row.status)">{{ labelStatus(row.status) }}</el-tag></template></el-table-column>
      <el-table-column label="操作" min-width="170" fixed="right"><template #default="{ row }"><el-button v-if="row.status === 'scheduled' && row.userId === auth.user?.id" size="small" type="primary" @click="open('checkin', row)">照片打卡</el-button><el-button v-if="row.status === 'checked_in' && canInspect()" size="small" type="warning" @click="open('score', row)">检查评分</el-button></template></el-table-column>
    </el-table>
    <h3>{{ canInspect() ? '打卡记录' : '我的打卡记录' }}</h3>
    <el-table :data="checkins" border size="small" empty-text="暂无打卡记录"><el-table-column prop="scheduleNo" label="排班编号" min-width="180" /><el-table-column prop="areaName" label="区域" min-width="110" /><el-table-column prop="userName" label="值日人员" min-width="100" /><el-table-column label="照片" min-width="230"><template #default="{ row }"><div class="photo-links"><el-image v-for="url in parsePhotoUrls(row.photoUrl)" :key="url" class="record-photo" :src="url" :preview-src-list="parsePhotoUrls(row.photoUrl)" fit="cover" preview-teleported /></div></template></el-table-column><el-table-column prop="remark" label="备注" min-width="160" /><el-table-column prop="checkedInAt" label="打卡时间" min-width="150" /></el-table>
    <template v-if="canInspect()">
      <h3>卫生评分</h3>
      <el-table :data="scores" border size="small" empty-text="暂无评分"><el-table-column prop="scheduleNo" label="排班编号" min-width="180" /><el-table-column prop="areaName" label="区域" min-width="110" /><el-table-column prop="dutyUserName" label="值日人员" min-width="100" /><el-table-column prop="inspectorName" label="检查人员" min-width="100" /><el-table-column prop="score" label="分数" width="80" /><el-table-column prop="comment" label="评语" min-width="180" /><el-table-column label="结果" width="100"><template #default="{ row }"><el-tag :type="tagType(row.result)">{{ labelStatus(row.result) }}</el-tag></template></el-table-column></el-table>
      <h3>整改任务</h3>
      <el-table :data="rectifications" border size="small" empty-text="暂无待整改任务"><el-table-column prop="taskNo" label="任务编号" min-width="180" /><el-table-column prop="areaName" label="区域" min-width="110" /><el-table-column prop="ownerName" label="责任人" min-width="100" /><el-table-column prop="description" label="整改要求" min-width="220" /><el-table-column prop="deadline" label="截止日期" min-width="110" /><el-table-column label="状态" width="100"><template #default="{ row }"><el-tag type="danger">{{ labelStatus(row.status) }}</el-tag></template></el-table-column></el-table>
    </template>
    <el-dialog v-model="dialogs.schedule" title="安排卫生值日" width="460px"><el-form label-width="90px"><el-form-item label="卫生区域"><el-select v-model="scheduleForm.areaId" style="width:100%"><el-option v-for="area in areas" :key="area.id" :label="`${area.name}（${area.location}）`" :value="String(area.id)" /></el-select></el-form-item><el-form-item label="值日人员"><el-select v-model="scheduleForm.userId" style="width:100%"><el-option v-for="user in users" :key="user.id" :label="`${user.realName}（${user.username}）`" :value="String(user.id)" /></el-select></el-form-item><el-form-item label="值日日期"><el-date-picker v-model="scheduleForm.dutyDate" value-format="YYYY-MM-DD" type="date" style="width:100%" /></el-form-item></el-form><template #footer><el-button @click="dialogs.schedule=false">取消</el-button><el-button type="primary" :loading="actionLoading==='schedule'" @click="submitSchedule">保存</el-button></template></el-dialog>
    <el-dialog v-model="dialogs.checkin" title="卫生照片打卡" width="560px"><el-form label-width="90px"><el-form-item label="打卡照片"><div class="photo-uploader"><input ref="photoInputRef" class="photo-input" type="file" accept="image/*" multiple :disabled="photoUploading" @change="uploadPhoto" /><div v-for="(url, index) in checkinForm.photoUrls" :key="url" class="photo-tile"><img :src="url" alt="卫生打卡照片" /><div class="photo-actions"><button type="button" @click="triggerPhotoSelect(index)">替换</button><button type="button" @click="removePhoto(index)">删除</button></div></div><button v-if="checkinForm.photoUrls.length < MAX_PHOTOS" class="photo-add" type="button" :disabled="photoUploading" @click="triggerPhotoSelect()">+<span>{{ photoUploading ? '上传中' : `最多 ${MAX_PHOTOS} 张` }}</span></button></div></el-form-item><el-form-item label="备注"><el-input v-model="checkinForm.remark" type="textarea" :rows="3" placeholder="说明已完成的清洁内容（可选）" /></el-form-item></el-form><template #footer><el-button @click="dialogs.checkin=false">取消</el-button><el-button type="primary" :loading="actionLoading==='checkin'" @click="submitCheckin">提交打卡</el-button></template></el-dialog>
    <el-dialog v-model="dialogs.score" title="卫生检查评分" width="460px"><el-form label-width="90px"><el-form-item label="评分"><el-input-number v-model="scoreForm.score" :min="0" :max="100" /></el-form-item><el-alert type="info" :closable="false" title="低于 60 分会自动生成整改任务，并分派给当日值日人员。" /><el-form-item label="检查评语" style="margin-top:16px"><el-input v-model="scoreForm.comment" type="textarea" :rows="3" placeholder="请填写问题与改进要求" /></el-form-item></el-form><template #footer><el-button @click="dialogs.score=false">取消</el-button><el-button type="primary" :loading="actionLoading==='score'" @click="submitScore">提交评分</el-button></template></el-dialog>
  </div>
</template>

<style scoped>
.duty-head { display:flex; justify-content:space-between; align-items:center; gap:16px; } .duty-head h2 { margin:0; } .duty-note { display:inline-block; margin-top:6px; color:var(--el-color-primary); font-size:13px; } h3 { margin:24px 0 12px; font-size:16px; }
.duty-toolbar { display:flex; align-items:center; justify-content:space-between; gap:12px; flex-wrap:wrap; }
:deep(.mine-row) { --el-table-tr-bg-color: var(--el-color-primary-light-9); }
.photo-links { display:flex; flex-wrap:wrap; gap:8px; }
.record-photo { width:48px; height:48px; border-radius:6px; border:1px solid var(--el-border-color-lighter); cursor:pointer; }
.photo-uploader { display:grid; grid-template-columns:repeat(5, 76px); gap:10px; }
.photo-input { display:none; }
.photo-tile, .photo-add { position:relative; width:76px; height:76px; border:1px dashed var(--el-border-color); border-radius:8px; overflow:hidden; background:var(--el-fill-color-lighter); }
.photo-tile img { width:100%; height:100%; object-fit:cover; display:block; }
.photo-actions { position:absolute; inset:0; display:flex; flex-direction:column; justify-content:center; gap:6px; padding:8px; background:rgba(0,0,0,.48); opacity:0; transition:opacity .16s ease; }
.photo-tile:hover .photo-actions { opacity:1; }
.photo-actions button { border:0; border-radius:4px; padding:4px 0; color:#fff; background:rgba(255,255,255,.22); cursor:pointer; }
.photo-add { display:grid; place-items:center; align-content:center; gap:4px; color:var(--el-text-color-secondary); cursor:pointer; font-size:22px; }
.photo-add span { font-size:12px; }
.photo-add:disabled { cursor:not-allowed; opacity:.65; }
</style>
