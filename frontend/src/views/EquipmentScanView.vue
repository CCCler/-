<script setup lang="ts">
import * as Icons from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { equipmentApi } from '../api/modules'
import { ApiBusinessError } from '../api/client'
import type { EquipmentMaintenanceHistory, EquipmentScanInfo } from '../types/api'
import {
  buildReservationRange,
  getReservationDayOptions,
  getReservationMonthOptions,
  reservationTimeSlots,
} from '../utils/reservationTime'

const route = useRoute()
const router = useRouter()
const currentYear = new Date().getFullYear()
const initialMonth = new Date().getMonth() + 1
const initialDay = new Date().getDate()
const loading = ref(false)
const historyLoading = ref(false)
const historyVisible = ref(false)
const borrowVisible = ref(false)
const borrowLoading = ref(false)
const equipment = ref<EquipmentScanInfo | null>(null)
const histories = ref<EquipmentMaintenanceHistory[]>([])
const borrowForm = reactive({
  purpose: '',
})
const reservationForm = reactive({
  month: initialMonth,
  day: initialDay,
  slotIndex: 0,
})

const token = computed(() => String(route.params.token ?? ''))
const reservationMonthOptions = computed(() => getReservationMonthOptions())
const reservationDayOptions = computed(() => getReservationDayOptions(currentYear, reservationForm.month))
const selectedReservationSlot = computed(() => reservationTimeSlots[reservationForm.slotIndex])

const statusMeta = computed(() => {
  const status = equipment.value?.status
  if (status === 'available' || status === '正常') return { label: '正常', type: 'success' as const }
  if (status === 'maintenance' || status === '维保中') return { label: '维保中', type: 'warning' as const }
  if (status === 'borrowed') return { label: '借用中', type: 'info' as const }
  if (status === 'scrapped') return { label: '已报废', type: 'danger' as const }
  return { label: status || '未知', type: 'info' as const }
})

async function loadEquipment() {
  loading.value = true
  try {
    equipment.value = await equipmentApi.scanEquipment(token.value)
  } catch (error) {
    const message = error instanceof Error ? error.message : '设备信息加载失败'
    ElMessage.error(message)
  } finally {
    loading.value = false
  }
}

async function showHistory() {
  if (!equipment.value) return
  historyVisible.value = true
  historyLoading.value = true
  try {
    histories.value = await equipmentApi.maintenanceHistory(equipment.value.id)
  } finally {
    historyLoading.value = false
  }
}

function isUnreadableRepairText(value?: string) {
  return !value || /^[?\s-]+$/.test(value.trim())
}

function repairTitle(item: EquipmentMaintenanceHistory) {
  if (!isUnreadableRepairText(item.faultDesc)) {
    return item.faultDesc
  }
  return item.orderNo ? `维修工单 ${item.orderNo}` : '维修记录'
}

function repairHandler(item: EquipmentMaintenanceHistory) {
  return item.handler || '待分配'
}

function goRepair() {
  if (!equipment.value) return
  router.push(`/device/repair/${equipment.value.id}`)
}

function openBorrow() {
  reservationForm.month = initialMonth
  reservationForm.day = initialDay
  reservationForm.slotIndex = 0
  borrowForm.purpose = ''
  borrowVisible.value = true
}

function isUnauthorizedError(error: unknown) {
  if (error instanceof ApiBusinessError && error.code === 401) {
    return true
  }
  return typeof error === 'object' && error !== null && 'response' in error
    && (error as { response?: { status?: number } }).response?.status === 401
}

watch(
  () => reservationForm.month,
  () => {
    if (!reservationDayOptions.value.some((option) => option.value === reservationForm.day)) {
      reservationForm.day = reservationDayOptions.value[0]?.value ?? initialDay
    }
  },
)

async function submitBorrow() {
  if (!equipment.value) return
  const equipmentId = Number(equipment.value.id)
  if (!equipmentId) {
    ElMessage.error('扫码设备信息异常，请重新扫码')
    return
  }
  if (!selectedReservationSlot.value || !borrowForm.purpose.trim()) {
    ElMessage.warning('请选择借用时段并填写用途')
    return
  }
  const borrowRange = buildReservationRange(
    currentYear,
    reservationForm.month,
    reservationForm.day,
    selectedReservationSlot.value,
  )
  borrowLoading.value = true
  try {
    await equipmentApi.createBorrow({
      equipmentId,
      startTime: borrowRange.startTime,
      endTime: borrowRange.endTime,
      purpose: borrowForm.purpose.trim(),
    })
    ElMessage.success('借用申请已提交，请等待管理员审批。')
    borrowVisible.value = false
    await loadEquipment()
  } catch (error) {
    if (isUnauthorizedError(error)) {
      ElMessage.warning('请先登录后再提交设备借用申请')
      await router.push({ path: '/login', query: { redirect: route.fullPath } })
      return
    }
    const message = error instanceof Error ? error.message : '借用申请提交失败'
    ElMessage.error(message)
  } finally {
    borrowLoading.value = false
  }
}

onMounted(loadEquipment)
</script>

<template>
  <main class="equipment-scan">
    <section class="equipment-scan__hero">
      <div class="equipment-scan__brand">
        <span>HD LAB</span>
        <strong>智慧实验室</strong>
      </div>
      <div v-if="loading" class="equipment-scan__loading">设备信息加载中...</div>
      <template v-else-if="equipment">
        <div class="equipment-scan__image">
          <img v-if="equipment.image" :src="equipment.image" :alt="equipment.name" />
          <Icons.Cpu v-else />
        </div>
        <h1>{{ equipment.name }}</h1>
        <p>{{ equipment.assetNo }}</p>
        <el-tag :type="statusMeta.type" size="large">状态：{{ statusMeta.label }}</el-tag>
      </template>
      <el-empty v-else description="未找到设备信息" />
    </section>

    <section v-if="equipment" class="equipment-scan__card">
      <h2>设备信息</h2>
      <el-descriptions :column="1" border>
        <el-descriptions-item label="所在实验室">{{ equipment.roomName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="负责人">{{ equipment.manager || equipment.owner || '-' }}</el-descriptions-item>
        <el-descriptions-item label="设备类型">{{ equipment.type || equipment.equipmentType || '-' }}</el-descriptions-item>
        <el-descriptions-item label="型号">{{ equipment.model || '-' }}</el-descriptions-item>
        <el-descriptions-item label="使用说明">{{ equipment.description || '暂无说明' }}</el-descriptions-item>
      </el-descriptions>

      <div class="equipment-scan__actions">
        <el-button :icon="Icons.Document" size="large" @click="showHistory">查看维修记录</el-button>
        <el-button :icon="Icons.TakeawayBox" size="large" type="success" @click="openBorrow">扫码借用</el-button>
        <el-button :icon="Icons.Tools" size="large" type="primary" @click="goRepair">立即报修</el-button>
      </div>
    </section>

    <el-dialog v-model="borrowVisible" title="设备借用申请" width="92%" class="equipment-scan__dialog">
      <el-form label-position="top">
        <el-form-item label="设备">
          <el-input :model-value="equipment ? `${equipment.assetNo} / ${equipment.name}` : ''" disabled />
        </el-form-item>
        <el-form-item label="开始时间" required>
          <div class="reservation-date-grid">
            <el-select v-model="reservationForm.month" aria-label="选择月份">
              <el-option
                v-for="item in reservationMonthOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
            <el-select v-model="reservationForm.day" aria-label="选择日期">
              <el-option
                v-for="item in reservationDayOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </div>
        </el-form-item>
        <el-form-item label="结束时间" required>
          <div class="reservation-slot-group">
            <button
              v-for="(slot, index) in reservationTimeSlots"
              :key="slot.label"
              class="reservation-slot-button"
              :class="{ 'is-active': reservationForm.slotIndex === index }"
              type="button"
              @click="reservationForm.slotIndex = index"
            >
              {{ slot.label }}
            </button>
          </div>
        </el-form-item>
        <el-form-item label="借用用途" required>
          <el-input v-model="borrowForm.purpose" type="textarea" :rows="4" placeholder="请填写课程实验、科研测试或临时使用说明" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="borrowVisible = false">取消</el-button>
        <el-button type="primary" :loading="borrowLoading" @click="submitBorrow">提交借用</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="historyVisible" direction="btt" size="70%" title="维修记录">
      <div v-loading="historyLoading">
        <el-timeline v-if="histories.length">
          <el-timeline-item
            v-for="item in histories"
            :key="`${item.id ?? item.orderNo ?? item.time}-${item.faultDesc}`"
            :timestamp="item.time"
          >
            <strong>{{ repairTitle(item) }}</strong>
            <p>状态：{{ item.status }}；处理人：{{ repairHandler(item) }}</p>
            <p v-if="item.orderNo">工单号：{{ item.orderNo }}</p>
            <p v-if="item.result">结果：{{ item.result }}</p>
          </el-timeline-item>
        </el-timeline>
        <el-empty v-else description="暂无维修记录" />
      </div>
    </el-drawer>
  </main>
</template>

<style scoped>
.equipment-scan {
  min-height: 100vh;
  padding: 18px;
  background:
    radial-gradient(circle at 16% 0%, rgba(37, 99, 235, 0.18), transparent 30%),
    linear-gradient(180deg, #eef7ff 0%, #f8fbff 42%, #eef2f7 100%);
  color: #102033;
}

.equipment-scan__hero,
.equipment-scan__card {
  width: min(100%, 520px);
  margin: 0 auto 16px;
  border: 1px solid rgba(148, 163, 184, 0.28);
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.88);
  box-shadow: 0 22px 50px rgba(15, 23, 42, 0.1);
  backdrop-filter: blur(16px);
}

.equipment-scan__hero {
  padding: 22px 18px 24px;
  text-align: center;
}

.equipment-scan__brand {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 18px;
  color: #2563eb;
  font-size: 12px;
  font-weight: 900;
  letter-spacing: 0;
}

.equipment-scan__brand strong {
  color: #0f172a;
  font-size: 15px;
}

.equipment-scan__image {
  display: grid;
  place-items: center;
  width: 112px;
  height: 112px;
  margin: 0 auto 14px;
  border-radius: 24px;
  background: linear-gradient(135deg, #dbeafe, #cffafe);
  color: #2563eb;
}

.equipment-scan__image img {
  width: 100%;
  height: 100%;
  border-radius: inherit;
  object-fit: cover;
}

.equipment-scan__image svg {
  width: 48px;
  height: 48px;
}

.equipment-scan h1 {
  margin: 0 0 8px;
  font-size: 24px;
  line-height: 1.25;
}

.equipment-scan__hero p {
  margin: 0 0 12px;
  color: #64748b;
  font-weight: 700;
}

.equipment-scan__loading {
  padding: 42px 0;
  color: #64748b;
  font-weight: 700;
}

.equipment-scan__card {
  padding: 18px;
}

.equipment-scan__card h2 {
  margin: 0 0 14px;
  font-size: 18px;
}

.equipment-scan__actions {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
  margin-top: 18px;
}

.equipment-scan__actions :deep(.el-button) {
  min-width: 0;
  margin-left: 0;
}

.reservation-date-grid {
  display: grid;
  grid-template-columns: minmax(120px, 1fr) minmax(120px, 1fr);
  gap: 12px;
  width: 100%;
}

.reservation-slot-group {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
  width: 100%;
}

.reservation-slot-button {
  min-height: 38px;
  border: 1px solid #b8c3d6;
  border-radius: 8px;
  background: #ffffff;
  color: #26364f;
  font-weight: 700;
  cursor: pointer;
  transition:
    border-color 0.16s ease,
    background 0.16s ease,
    color 0.16s ease,
    box-shadow 0.16s ease;
}

.reservation-slot-button:hover,
.reservation-slot-button.is-active {
  border-color: #2563eb;
  background: #eaf1ff;
  color: #123a8c;
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.12);
}

@media (max-width: 420px) {
  .equipment-scan {
    padding: 12px;
  }

  .equipment-scan__actions,
  .reservation-date-grid,
  .reservation-slot-group {
    grid-template-columns: 1fr;
  }
}
</style>
