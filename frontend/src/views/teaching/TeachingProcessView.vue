<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'
import PermissionButton from '../../components/PermissionButton.vue'
import ProcessTimeline from '../../components/teaching/ProcessTimeline.vue'
import TeachingStatusTag from '../../components/teaching/TeachingStatusTag.vue'
import { teachingApi } from '../../api/teaching'
import { useAuthStore } from '../../stores/auth'
import type { AttendanceNotice, ProcessAttendancePayload, ProcessDetail } from '../../types/teaching'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const id = Number(route.params.id)
const loading = ref(false)
const locating = ref(false)
const error = ref('')
const detail = ref<ProcessDetail>()
const attendanceNotices = ref<AttendanceNotice[]>([])
const equipment = reactive({ equipmentId: undefined as number | undefined, quantity: 1, remark: '' })

const canOperate = computed(() => auth.can('teaching:process:start') || auth.can('teaching:process:manage'))
const isStudent = computed(() => auth.hasRole('student') || auth.hasRole('ROLE_STUDENT') || auth.user?.userType === 'student')
const hasAttendanceRequest = computed(() => attendanceNotices.value.some((item) => item.processId === id))

async function load() {
  loading.value = true
  error.value = ''
  try {
    detail.value = await teachingApi.getProcessDetail(id) as unknown as ProcessDetail
    if (isStudent.value) attendanceNotices.value = await teachingApi.getAttendanceNotices()
  } catch (e) {
    error.value = e instanceof Error ? e.message : '实验过程加载失败'
  } finally {
    loading.value = false
  }
}

function getCurrentPosition(): Promise<ProcessAttendancePayload> {
  return new Promise((resolve, reject) => {
    if (!navigator.geolocation) {
      reject(new Error('当前浏览器不支持定位签到'))
      return
    }
    navigator.geolocation.getCurrentPosition(
      (position) => resolve({
        latitude: Number(position.coords.latitude.toFixed(6)),
        longitude: Number(position.coords.longitude.toFixed(6)),
        accuracy: Math.round(position.coords.accuracy),
      }),
      () => reject(new Error('未获取到定位权限，无法完成定位签到')),
      { enableHighAccuracy: true, timeout: 10000, maximumAge: 30000 },
    )
  })
}

async function recordGeoAttendance() {
  if (locating.value) return
  locating.value = true
  try {
    await ElMessageBox.confirm('系统将获取当前位置用于本次实验签到，是否继续？', '定位签到', {
      confirmButtonText: '开始定位',
      cancelButtonText: '取消',
      type: 'info',
    })
    const payload = await getCurrentPosition()
    detail.value = await teachingApi.recordAttendance(id, payload)
    ElMessage.success(`签到成功，定位精度约 ${payload.accuracy ?? '-'} 米`)
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e instanceof Error ? e.message : '定位签到失败')
  } finally {
    locating.value = false
  }
}

async function finishProcess() {
  try {
    detail.value = await teachingApi.finishProcess(id)
    ElMessage.success('实验过程已结束')
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '操作失败')
  }
}

async function equipmentAction(kind: 'start' | 'end') {
  if (!equipment.equipmentId) return ElMessage.warning('请输入设备 ID')
  try {
    const payload = { equipmentId: equipment.equipmentId, quantity: equipment.quantity, remark: equipment.remark }
    detail.value = kind === 'start'
      ? await teachingApi.startProcessEquipment(id, payload)
      : await teachingApi.endProcessEquipment(id, payload)
    ElMessage.success(kind === 'start' ? '设备使用已开始' : '设备使用已结束')
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '设备记录失败')
  }
}

onMounted(load)
</script>

<template>
  <section class="teaching-page" data-test="teaching-process-page">
    <header class="lab-page-header">
      <div>
        <p class="teaching-page__eyebrow">Experiment Run / {{ detail?.processNo || id }}</p>
        <h1>{{ detail?.taskTitle || '实验过程记录' }}</h1>
        <p>{{ detail?.studentName }} · {{ detail?.roomName }}</p>
      </div>
      <div class="teaching-actions">
        <TeachingStatusTag v-if="detail" :status="detail.status" />
        <el-button @click="router.back()">返回</el-button>
      </div>
    </header>

    <div v-if="error" class="teaching-error">
      {{ error }}
      <el-button link @click="load">重试</el-button>
    </div>

    <div v-loading="loading">
      <template v-if="detail">
        <div class="teaching-kv">
          <div><small>实际开始</small><strong>{{ detail.actualStartTime || '未开始' }}</strong></div>
          <div><small>签到状态</small><strong>{{ detail.attendance?.checkInAt ? '已签到' : '未签到' }}</strong></div>
          <div><small>实际结束</small><strong>{{ detail.actualEndTime || '进行中' }}</strong></div>
          <div><small>关联预约</small><strong>{{ detail.reservationId || '兼容免预约' }}</strong></div>
        </div>

        <div class="process-layout">
          <main class="teaching-panel">
            <div class="teaching-panel__head">
              <h2>过程时间线</h2>
              <span class="teaching-muted">{{ detail.logs.length }} 条日志</span>
            </div>
            <div style="padding: 20px">
              <ProcessTimeline :logs="detail.logs" />
            </div>
          </main>

          <aside class="teaching-panel">
            <div class="teaching-panel__head"><h2>现场操作</h2></div>
            <div class="operation-stack">
              <div>
                <strong>定位签到与结束</strong>
                <p class="teaching-muted">
                  {{ isStudent ? '收到老师签到通知后，定位签到将记录当前位置到过程日志。' : '签到发起已移至教师工作台，可批量设置签到时间范围。' }}
                </p>
                <div class="teaching-actions">
                  <PermissionButton
                    v-if="isStudent && canOperate && detail.status === 'running' && !detail.attendance?.checkInAt && hasAttendanceRequest"
                    permission="teaching:process:start"
                    type="primary"
                    data-test="process-attendance"
                    :loading="locating"
                    @click="recordGeoAttendance"
                  >
                    定位签到
                  </PermissionButton>
                  <el-tag v-else-if="isStudent && detail.status === 'running' && !detail.attendance?.checkInAt" type="info">
                    等待老师发起签到
                  </el-tag>
                  <el-tag v-else-if="detail.attendance?.checkInAt" type="success">
                    {{ detail.attendance.source === 'geo' ? '已定位签到' : '已签到' }}
                  </el-tag>
                  <PermissionButton
                    v-if="canOperate && detail.status === 'running'"
                    permission="teaching:process:start"
                    type="success"
                    data-test="finish-process"
                    @click="finishProcess"
                  >
                    结束实验
                  </PermissionButton>
                </div>
              </div>

              <el-divider />

              <div>
                <strong>设备使用</strong>
                <el-form label-position="top" style="margin-top: 12px">
                  <el-form-item label="设备 ID"><el-input-number v-model="equipment.equipmentId" :min="1" /></el-form-item>
                  <el-form-item label="数量"><el-input-number v-model="equipment.quantity" :min="1" /></el-form-item>
                  <el-form-item label="说明"><el-input v-model="equipment.remark" /></el-form-item>
                </el-form>
                <div class="teaching-actions">
                  <PermissionButton permission="teaching:process:start" @click="equipmentAction('start')">开始使用</PermissionButton>
                  <PermissionButton permission="teaching:process:start" @click="equipmentAction('end')">结束使用</PermissionButton>
                </div>
              </div>

              <el-divider />
              <el-button type="primary" plain @click="router.push({ path: '/extensions/panorama', query: { processId: id } })">
                进入 3D 全景实验模式
              </el-button>
            </div>
          </aside>
        </div>

        <div class="teaching-panel">
          <div class="teaching-panel__head"><h2>设备使用记录</h2></div>
          <el-table :data="detail.equipments">
            <el-table-column prop="assetNo" label="资产编号" />
            <el-table-column prop="equipmentName" label="设备" />
            <el-table-column prop="quantity" label="数量" />
            <el-table-column prop="status" label="状态" />
            <el-table-column prop="startTime" label="开始时间" />
            <el-table-column prop="endTime" label="结束时间" />
          </el-table>
          <el-empty v-if="!detail.equipments.length" description="暂无设备使用记录" />
        </div>
      </template>
    </div>
  </section>
</template>

<style scoped>
@import '../../styles/teaching.css';
.process-layout {
  display: grid;
  grid-template-columns: minmax(0, 1.5fr) minmax(320px, 0.65fr);
  gap: 18px;
  margin: 18px 0;
}
.operation-stack {
  padding: 20px;
}
@media (max-width: 960px) {
  .process-layout {
    grid-template-columns: 1fr;
  }
}
</style>
