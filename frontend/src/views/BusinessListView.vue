<script setup lang="ts">
import * as Icons from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import type { ComponentPublicInstance } from 'vue'
import { useRoute } from 'vue-router'
import { ApiBusinessError } from '../api/client'
import { businessApi, equipmentApi, memberCApi } from '../api/modules'
import PermissionButton from '../components/PermissionButton.vue'
import SearchPanel from '../components/SearchPanel.vue'
import StatusTag from '../components/StatusTag.vue'
import { useAuthStore } from '../stores/auth'
import { useAiDraftStore } from '../stores/aiDraft'
import type { AiDraftApplyRequest } from '../stores/aiDraft'
import type { BusinessRecord, PageResult } from '../types/api'
import {
  buildReservationRange,
  getReservationDayOptions,
  getReservationMonthOptions,
  reservationTimeSlots,
} from '../utils/reservationTime'
import { publishAiPageFacts } from '../utils/aiPageContext'

type BusinessModule = 'equipment' | 'rooms' | 'safety' | 'materials'
type ManagedModule = 'equipment' | 'rooms'

const route = useRoute()
const auth = useAuthStore()
const aiDraftStore = useAiDraftStore()
const currentYear = new Date().getFullYear()
const initialMonth = new Date().getMonth() + 1
const initialDay = new Date().getDate()
const loading = ref(false)
const actionLoading = ref(false)
const page = ref<PageResult<BusinessRecord>>({ records: [], total: 0, page: 1, size: 10 })
let loadRequestId = 0
const moduleName = computed(() => (route.meta.module as BusinessModule | undefined) ?? 'equipment')
const isManagedModule = computed(() => moduleName.value === 'equipment' || moduleName.value === 'rooms')
const managedModule = computed(() => moduleName.value as ManagedModule)
const userType = computed(() => auth.user?.userType ?? 'admin')
const canRequestResource = computed(() => ['admin', 'manager', 'teacher', 'student', 'researcher'].includes(userType.value))
const canManageEquipment = computed(() => ['admin', 'manager'].includes(userType.value))
const canManageSafety = computed(() => ['admin', 'manager', 'safety'].includes(userType.value))
const canApproveCurrent = computed(() => {
  if (moduleName.value === 'equipment' || moduleName.value === 'rooms') return canManageEquipment.value
  if (moduleName.value === 'materials') return ['admin', 'manager', 'safety'].includes(userType.value)
  return false
})
const canCreateCurrent = computed(() => {
  if (moduleName.value === 'safety') return canManageSafety.value
  return canRequestResource.value
})

const query = reactive({ keyword: '', status: '' })
const detailVisible = ref(false)
const createVisible = ref(false)
const equipmentActionVisible = ref(false)
const qrcodeVisible = ref(false)
const qrcodeLoading = ref(false)
const qrcodeImageUrl = ref('')
const qrcodeRow = ref<BusinessRecord | null>(null)
const approvalVisible = ref(false)
const approvalComment = ref('')
const approvalDraftLoading = ref(false)
const detail = ref<Record<string, unknown>>({})
const currentRow = ref<BusinessRecord | null>(null)
const pendingApprovals = ref<BusinessRecord[]>([])
const selectedApprovalId = ref<number>()
const aiDraftTargetVisible = ref(false)
const aiDraftTargetId = ref<number>()
const aiDraftTargetKind = ref<'equipment' | 'room' | 'material' | 'approval'>('equipment')
const pendingAiDraft = ref<AiDraftApplyRequest | null>(null)
const confirmedAiDraftIntent = ref<string>()
const roomOptions = ref<BusinessRecord[]>([])
const roomOptionsLoading = ref(false)
const roomCalendar = ref<Record<string, unknown>[]>([])
const roomCalendarLoading = ref(false)
const materialOptions = ref<BusinessRecord[]>([])
const materialOptionsLoading = ref(false)
const globalActionScroll = reactive({ left: 0, max: 0 })
const actionViewports = new Map<string, HTMLElement>()

const borrowForm = reactive({
  purpose: '',
})

const reservationForm = reactive({
  roomId: 0,
  month: initialMonth,
  day: initialDay,
  slotIndex: 0,
  purpose: '课程实验预约',
  participantCount: 1,
})

const equipmentForm = reactive({
  status: 'available',
  faultDesc: '',
  priority: 'normal',
})

const safetyForm = reactive({
  roomId: 2,
  eventType: 'environment',
  level: 'important',
  source: 'manual',
  description: 'B402 温度异常，需要安全员复核。',
})

const materialForm = reactive({
  materialId: 1,
  quantity: 1,
  purpose: '教学实验领用',
})

const statusOptions = computed(() => {
  if (moduleName.value === 'equipment') {
    return [
      { label: '全部', value: '' },
      { label: '可用', value: 'available' },
      { label: '借用中', value: 'borrowed' },
      { label: '维修中', value: 'maintenance' },
      { label: '已报废', value: 'scrapped' },
    ]
  }
  if (moduleName.value === 'rooms') {
    return [
      { label: '全部', value: '' },
      { label: '开放', value: 'open' },
      { label: '关闭', value: 'closed' },
    ]
  }
  return [
    { label: '全部', value: '' },
    { label: '待审批', value: 'pending' },
    { label: '预警', value: 'warning' },
  ]
})

const createTitle = computed(() => {
  if (moduleName.value === 'equipment') return '设备借用申请'
  if (moduleName.value === 'rooms') return '场地预约申请'
  if (moduleName.value === 'safety') return '新增安全事件'
  return '耗材领用申请'
})
const detailTitle = computed(() => {
  if (moduleName.value === 'equipment') return '设备详情'
  if (moduleName.value === 'rooms') return '实验室详情'
  if (moduleName.value === 'safety') return '安全事件详情'
  return '耗材详情'
})
const approvalTitle = computed(() => {
  if (moduleName.value === 'equipment') return '设备借用审批'
  if (moduleName.value === 'rooms') return '场地预约审批'
  return '耗材领用审批'
})

const reservationMonthOptions = computed(() => getReservationMonthOptions())
const aiDraftTargetTitle = computed(() => ({
  equipment: '请选择设备', room: '请选择实验室', material: '请选择耗材', approval: '请选择待审批记录',
}[aiDraftTargetKind.value]))
const aiDraftTargetOptions = computed<BusinessRecord[]>(() => {
  if (aiDraftTargetKind.value === 'equipment') return page.value.records
  if (aiDraftTargetKind.value === 'room') return roomOptions.value
  if (aiDraftTargetKind.value === 'material') return materialOptions.value
  return moduleName.value === 'materials' ? page.value.records.filter((item) => item.status === 'pending') : page.value.records
})
const reservationDayOptions = computed(() => getReservationDayOptions(currentYear, reservationForm.month))
const selectedReservationSlot = computed(() => reservationTimeSlots[reservationForm.slotIndex])
const unavailableReservationSlotIndexes = computed(() => {
  if (moduleName.value !== 'rooms') return new Set<number>()
  const unavailable = new Set<number>()
  reservationTimeSlots.forEach((slot, index) => {
    const range = buildReservationRange(currentYear, reservationForm.month, reservationForm.day, slot)
    if (roomCalendar.value.some((reservation) => reservationConflicts(reservation, range.startTime, range.endTime))) {
      unavailable.add(index)
    }
  })
  return unavailable
})
const detailItems = computed(() =>
  Object.entries(detail.value)
    .filter(([, value]) => value !== undefined && value !== null && value !== '')
    .map(([key, value]) => ({
      key,
      label: detailLabel(key),
      value: formatDetailValue(value),
    })),
)

function businessRowKey(row: BusinessRecord) {
  return `${moduleName.value}:${row.id}:${row.code}`
}

function setActionViewport(row: BusinessRecord, element: Element | ComponentPublicInstance | null) {
  const key = businessRowKey(row)
  if (element instanceof HTMLElement) {
    if (actionViewports.get(key) === element) return
    actionViewports.set(key, element)
    updateGlobalActionSlider()
  } else {
    actionViewports.delete(key)
    updateGlobalActionSlider()
  }
}

function updateGlobalActionSlider() {
  nextTick(() => {
    const max = Math.max(
      0,
      ...Array.from(actionViewports.values()).map((viewport) => viewport.scrollWidth - viewport.clientWidth),
    )
    const left = Math.min(globalActionScroll.left, max)
    if (globalActionScroll.left !== left) {
      globalActionScroll.left = left
    }
    if (globalActionScroll.max !== max) {
      globalActionScroll.max = max
    }
    applyGlobalActionScroll(left)
  })
}

function applyGlobalActionScroll(left = globalActionScroll.left) {
  actionViewports.forEach((viewport) => {
    const max = Math.max(0, viewport.scrollWidth - viewport.clientWidth)
    const nextLeft = Math.min(left, max)
    if (Math.abs(viewport.scrollLeft - nextLeft) > 1) {
      viewport.scrollTo({ left: nextLeft, behavior: 'auto' })
    }
  })
}

function syncActionSlider(event: Event) {
  const viewport = event.currentTarget as HTMLElement
  const nextLeft = Math.min(viewport.scrollLeft, globalActionScroll.max)
  if (Math.abs(globalActionScroll.left - nextLeft) <= 1) return
  globalActionScroll.left = nextLeft
  applyGlobalActionScroll(nextLeft)
}

function slideAllActionRows(event: Event) {
  const value = Number((event.target as HTMLInputElement).value)
  globalActionScroll.left = value
  applyGlobalActionScroll(value)
}

function toTime(value: unknown) {
  if (!value) return Number.NaN
  return new Date(String(value).replace(' ', 'T')).getTime()
}

function reservationConflicts(reservation: Record<string, unknown>, startTime: string, endTime: string) {
  const status = String(reservation.status ?? '')
  if (status && !['pending', 'approved'].includes(status)) return false
  const reservationStart = toTime(reservation.startTime)
  const reservationEnd = toTime(reservation.endTime)
  const requestStart = toTime(startTime)
  const requestEnd = toTime(endTime)
  if ([reservationStart, reservationEnd, requestStart, requestEnd].some(Number.isNaN)) return false
  return reservationStart < requestEnd && reservationEnd > requestStart
}

function isReservationSlotUnavailable(index: number) {
  return unavailableReservationSlotIndexes.value.has(index)
}

function detailLabel(key: string) {
  const labels: Record<string, string> = {
    code: '编号',
    name: '名称',
    status: '状态',
    owner: '负责人',
    managerName: '负责人',
    roomName: '实验室',
    roomCode: '实验室编号',
    purpose: '用途',
    startTime: '开始时间',
    endTime: '结束时间',
    participantCount: '人数',
    updatedAt: '更新时间',
    createdAt: '创建时间',
    latestReservationSummary: '最新预约',
    latestReservationNo: '预约编号',
    latestReservationStatus: '预约状态',
    schedules: '课程安排',
    stations: '工位',
    reservations: '预约记录',
  }
  return labels[key] ?? key
}

function formatDetailValue(value: unknown): string {
  if (Array.isArray(value)) {
    if (!value.length) return '暂无'
    return value
      .map((item) => {
        if (typeof item !== 'object' || item === null) return String(item)
        const record = item as Record<string, unknown>
        return String(record.name ?? record.title ?? record.code ?? record.purpose ?? Object.values(record).join(' / '))
      })
      .join('；')
  }

  if (typeof value === 'object' && value !== null) {
    return Object.entries(value as Record<string, unknown>)
      .filter(([, itemValue]) => itemValue !== undefined && itemValue !== null && itemValue !== '')
      .map(([itemKey, itemValue]) => `${detailLabel(itemKey)}：${String(itemValue)}`)
      .join('，')
  }

  return String(value)
}

function getDefaultReservationSelection(now = new Date()) {
  for (const month of getReservationMonthOptions(now)) {
    for (const day of getReservationDayOptions(currentYear, month.value, now)) {
      const slotIndex = reservationTimeSlots.findIndex((slot) => {
        const range = buildReservationRange(currentYear, month.value, day.value, slot)
        return new Date(range.startTime).getTime() > now.getTime()
      })
      if (slotIndex >= 0) {
        return { month: month.value, day: day.value, slotIndex }
      }
    }
  }
  return { month: initialMonth, day: initialDay, slotIndex: 0 }
}

function isFutureDateTime(value: string) {
  return new Date(value).getTime() > Date.now()
}

function getErrorMessage(error: unknown, fallback: string) {
  if (error instanceof ApiBusinessError || error instanceof Error) {
    return error.message || fallback
  }
  if (typeof error === 'object' && error !== null && 'response' in error) {
    const response = (error as { response?: { data?: { message?: string } } }).response
    if (response?.data?.message) {
      return response.data.message
    }
  }
  return fallback
}

async function loadRoomOptions() {
  if (roomOptions.value.length || roomOptionsLoading.value) return
  roomOptionsLoading.value = true
  try {
    const roomPage = await businessApi.list('rooms', { page: 1, size: 100 })
    roomOptions.value = roomPage.records
    if (roomOptions.value.length && !roomOptions.value.some((room) => room.id === reservationForm.roomId)) {
      reservationForm.roomId = roomOptions.value[0].id
    }
    if (roomOptions.value.length && !roomOptions.value.some((room) => room.id === safetyForm.roomId)) {
      safetyForm.roomId = roomOptions.value[0].id
    }
  } finally {
    roomOptionsLoading.value = false
  }
}

async function loadRoomCalendar() {
  if (moduleName.value !== 'rooms' || !reservationForm.roomId) {
    roomCalendar.value = []
    return
  }
  roomCalendarLoading.value = true
  try {
    roomCalendar.value = await businessApi.roomCalendar(reservationForm.roomId)
    ensureAvailableReservationSlot()
  } finally {
    roomCalendarLoading.value = false
  }
}

function ensureAvailableReservationSlot() {
  if (!isReservationSlotUnavailable(reservationForm.slotIndex)) return
  const nextSlotIndex = reservationTimeSlots.findIndex((_, index) => !isReservationSlotUnavailable(index))
  reservationForm.slotIndex = nextSlotIndex >= 0 ? nextSlotIndex : 0
}

async function loadMaterialOptions() {
  if (materialOptions.value.length || materialOptionsLoading.value) return
  materialOptionsLoading.value = true
  try {
    const materialPage = await memberCApi.materialItems({ page: 1, size: 100 })
    materialOptions.value = materialPage.records
    if (
      materialOptions.value.length &&
      !materialOptions.value.some((material) => material.id === materialForm.materialId)
    ) {
      materialForm.materialId = materialOptions.value[0].id
    }
  } finally {
    materialOptionsLoading.value = false
  }
}

async function load(targetPage = page.value.page || 1, forceRefresh = false) {
  const requestId = ++loadRequestId
  const requestedModule = moduleName.value
  const requestedPage = Math.max(Number(targetPage) || 1, 1)
  loading.value = true
  try {
    const nextPage = await businessApi.list(requestedModule, {
      keyword: query.keyword,
      status: query.status,
      page: requestedPage,
      size: 10,
      ...(forceRefresh ? { _: Date.now() } : {}),
    })
    if (requestId === loadRequestId && requestedModule === moduleName.value) {
      page.value = nextPage
      publishAiPageFacts(route.fullPath, {
        module: moduleName.value,
        total: nextPage.total,
        filters: { keyword: query.keyword, status: query.status },
        visibleRecords: nextPage.records.slice(0, 10).map((record) => ({
          id: record.id,
          code: record.code,
          name: record.name,
          status: record.status,
          latestReservation: record.latestReservationSummary,
          latestBorrow: record.latestBorrowSummary,
        })),
      })
      updateGlobalActionSlider()
    }
  } finally {
    if (requestId === loadRequestId) {
      loading.value = false
    }
  }
}

function search() {
  load(1)
}

function reset() {
  query.keyword = ''
  query.status = ''
  load(1)
}

function handlePageChange(nextPage: number) {
  load(nextPage)
}

function resetForms() {
  borrowForm.purpose = ''
  const defaultReservation = getDefaultReservationSelection()
  reservationForm.roomId = moduleName.value === 'rooms' ? Number(currentRow.value?.id ?? 0) : 0
  reservationForm.month = defaultReservation.month
  reservationForm.day = defaultReservation.day
  reservationForm.slotIndex = defaultReservation.slotIndex
  reservationForm.purpose = '课程实验预约'
  reservationForm.participantCount = 1
  equipmentForm.status = 'available'
  equipmentForm.faultDesc = ''
  equipmentForm.priority = 'normal'
  safetyForm.roomId = 2
  safetyForm.eventType = 'environment'
  safetyForm.level = 'important'
  safetyForm.source = 'manual'
  safetyForm.description = 'B402 温度异常，需要安全员复核。'
  materialForm.materialId = Number(currentRow.value?.materialId ?? currentRow.value?.id ?? 1)
  materialForm.quantity = 1
  materialForm.purpose = '教学实验领用'
}

function markRoomReservationSubmitted(result: Record<string, unknown>, startTime: string, endTime: string) {
  const roomId = reservationForm.roomId
  const submittedAt = Date.now()
  const reservationNo = String(result.reservationNo ?? result.code ?? '预约已提交')
  const summary = `${reservationNo} / ${reservationForm.purpose} / ${startTime.replace('T', ' ')}-${endTime.slice(11, 16)}`
  const patch = {
    status: 'pending',
    updatedAt: new Date().toLocaleString(),
    submittedAt,
    latestReservationSummary: summary,
    latestReservationNo: reservationNo,
    latestReservationStatus: 'pending',
    purpose: reservationForm.purpose,
    startTime,
    endTime,
    participantCount: reservationForm.participantCount,
  }
  roomCalendar.value = [
    {
      id: result.id ?? reservationNo,
      reservationNo,
      roomId,
      status: 'pending',
      purpose: reservationForm.purpose,
      startTime,
      endTime,
      participantCount: reservationForm.participantCount,
    },
    ...roomCalendar.value,
  ]

  const hasRoom = page.value.records.some((row) => row.id === roomId)
  const records = hasRoom
    ? page.value.records.map((row) => (row.id === roomId ? { ...row, ...patch } : row))
    : [
        {
          ...(roomOptions.value.find((room) => room.id === roomId) ?? {
            id: roomId,
            code: String(roomId),
            name: '已预约实验室',
            owner: '当前用户',
          }),
          ...patch,
        },
        ...page.value.records,
      ]

  page.value = {
    ...page.value,
    total: hasRoom ? page.value.total : page.value.total + 1,
    records: [...records].sort((a, b) => Number(b.submittedAt ?? 0) - Number(a.submittedAt ?? 0)),
  }
}

async function openQrcode(row: BusinessRecord) {
  qrcodeRow.value = row
  qrcodeVisible.value = true
  qrcodeLoading.value = true
  if (qrcodeImageUrl.value) {
    URL.revokeObjectURL(qrcodeImageUrl.value)
    qrcodeImageUrl.value = ''
  }
  try {
    qrcodeImageUrl.value = await equipmentApi.generateQRCode(row.id)
  } catch (error) {
    ElMessage.error(getErrorMessage(error, '二维码生成失败，请稍后重试'))
  } finally {
    qrcodeLoading.value = false
  }
}

function downloadQrcode() {
  if (!qrcodeImageUrl.value || !qrcodeRow.value) return
  const link = document.createElement('a')
  link.href = qrcodeImageUrl.value
  link.download = `${qrcodeRow.value.code || qrcodeRow.value.id}-qrcode.png`
  link.click()
}

function printQrcodeLabel() {
  window.print()
}

async function openDetail(row: BusinessRecord) {
  currentRow.value = row
  if (isManagedModule.value) {
    detail.value = { ...(await businessApi.detail(managedModule.value, row.id)), ...row }
  } else {
    detail.value = row
  }
  detailVisible.value = true
}

async function openCreate() {
  if (!canCreateCurrent.value) {
    ElMessage.info(moduleName.value === 'safety' ? '当前角色不能新增安全事件' : '当前角色不能提交申请')
    return
  }
  if (moduleName.value === 'equipment' && !currentRow.value) {
    ElMessage.info('请先在列表中选择一台设备')
    return
  }
  resetForms()
  createVisible.value = true
  if (moduleName.value === 'rooms' || moduleName.value === 'safety') {
    await loadRoomOptions()
    if (moduleName.value === 'rooms') {
      await loadRoomCalendar()
    }
  } else if (moduleName.value === 'materials') {
    await loadMaterialOptions()
  }
}

function openEquipmentAction(row: BusinessRecord) {
  if (moduleName.value !== 'equipment') {
    ElMessage.info('场地信息暂不支持编辑，请使用预约和审批流程')
    return
  }
  currentRow.value = row
  equipmentForm.status = row.status
  equipmentForm.faultDesc = ''
  equipmentForm.priority = 'normal'
  equipmentActionVisible.value = true
}

async function openApproval(row: BusinessRecord) {
  if (!canApproveCurrent.value) {
    ElMessage.info('当前角色不能审批')
    return
  }
  currentRow.value = row
  if (moduleName.value === 'materials') {
    pendingApprovals.value = [row]
    selectedApprovalId.value = row.id
    approvalComment.value = ''
    approvalVisible.value = true
    return
  }
  if (!isManagedModule.value) return
  pendingApprovals.value = await businessApi.pendingApprovals(managedModule.value, row.id)
  if (!pendingApprovals.value.length) {
    ElMessage.info('当前记录没有待审批申请')
    return
  }
  selectedApprovalId.value = pendingApprovals.value[0].id
  approvalComment.value = ''
  approvalVisible.value = true
}

function generateApprovalDraft() {
  const approval = pendingApprovals.value.find((item) => item.id === selectedApprovalId.value)
  if (!approval) {
    ElMessage.info('请先选择一条待审批记录')
    return
  }
  approvalDraftLoading.value = true
  const purpose = String(approval.purpose ?? '')
  window.dispatchEvent(new CustomEvent('ai-approval-draft-request', {
    detail: {
      prompt: `请为待审批记录起草审批意见：编号 ${approval.code}，名称 ${approval.name}，申请人 ${approval.owner}${purpose ? `，用途 ${purpose}` : ''}。请给出简洁、可直接提交的审批意见。`,
      onComplete: () => {
        approvalDraftLoading.value = false
      },
    },
  }))
}

async function submitCreate() {
  if (moduleName.value === 'equipment' && !currentRow.value) {
    return
  }
  actionLoading.value = true
  let materialApplicationSubmitted = false
  try {
    if (moduleName.value === 'equipment') {
      if (!currentRow.value) return
      if (!selectedReservationSlot.value) {
        ElMessage.warning('请选择借用时段')
        return
      }
      if (!borrowForm.purpose.trim()) {
        ElMessage.warning('请填写借用用途')
        return
      }
      const borrowRange = buildReservationRange(
        currentYear,
        reservationForm.month,
        reservationForm.day,
        selectedReservationSlot.value,
      )
      if (!isFutureDateTime(borrowRange.startTime)) {
        ElMessage.warning('借用开始时间必须晚于当前时间')
        return
      }
      await businessApi.createBorrow({
        equipmentId: currentRow.value.id,
        startTime: borrowRange.startTime,
        endTime: borrowRange.endTime,
        purpose: borrowForm.purpose.trim(),
      })
      ElMessage.success('设备借用申请已提交')
    } else if (moduleName.value === 'rooms') {
      if (!reservationForm.roomId) {
        ElMessage.warning('请选择预约实验室')
        return
      }
      if (!selectedReservationSlot.value) {
        ElMessage.warning('请选择预约时段')
        return
      }
      if (isReservationSlotUnavailable(reservationForm.slotIndex)) {
        ElMessage.warning('该时段已被预约，请选择其他时段')
        return
      }
      if (!reservationForm.purpose.trim()) {
        ElMessage.warning('请填写预约用途')
        return
      }
      const reservationRange = buildReservationRange(
        currentYear,
        reservationForm.month,
        reservationForm.day,
        selectedReservationSlot.value,
      )
      const reservationResult = await businessApi.createReservation({
        roomId: reservationForm.roomId,
        startTime: reservationRange.startTime,
        endTime: reservationRange.endTime,
        purpose: reservationForm.purpose,
        participantCount: reservationForm.participantCount,
      })
      markRoomReservationSubmitted(reservationResult, reservationRange.startTime, reservationRange.endTime)
      ElMessage.success('场地预约申请已提交')
    } else if (moduleName.value === 'safety') {
      await memberCApi.createSafetyEvent({
        roomId: safetyForm.roomId,
        eventType: safetyForm.eventType,
        level: safetyForm.level,
        source: safetyForm.source,
        description: safetyForm.description,
      })
      ElMessage.success('安全事件已创建')
    } else if (moduleName.value === 'materials') {
      await memberCApi.createMaterialApplication({
        materialId: materialForm.materialId,
        quantity: materialForm.quantity,
        purpose: materialForm.purpose,
      })
      materialApplicationSubmitted = true
    }
    createVisible.value = false
    try {
      await load(1, true)
      if (moduleName.value === 'rooms') {
        await loadRoomCalendar()
      }
    } catch (error) {
      if (!materialApplicationSubmitted) throw error
      ElMessage.warning('耗材申请已提交，但列表刷新失败，请手动刷新')
      return
    }
    if (materialApplicationSubmitted) ElMessage.success('耗材申请已提交')
  } catch (error) {
    ElMessage.error(getErrorMessage(error, '提交失败，请稍后重试'))
  } finally {
    actionLoading.value = false
  }
}

function openCreateForRow(row: BusinessRecord) {
  currentRow.value = row
  openCreate()
}

async function submitEquipmentAction() {
  if (!currentRow.value) return
  if (!canManageEquipment.value && !equipmentForm.faultDesc.trim()) {
    ElMessage.warning('请填写故障描述')
    return
  }
  actionLoading.value = true
  try {
    if (equipmentForm.faultDesc.trim()) {
      await businessApi.createMaintenanceOrder({
        equipmentId: currentRow.value.id,
        faultDesc: equipmentForm.faultDesc,
        priority: equipmentForm.priority,
      })
      ElMessage.success('维修工单已创建')
    } else {
      await businessApi.updateEquipmentStatus(currentRow.value.id, equipmentForm.status)
      ElMessage.success('设备状态已更新')
    }
    equipmentActionVisible.value = false
    await load()
  } finally {
    actionLoading.value = false
  }
}

async function submitApproval(approved: boolean) {
  if (!selectedApprovalId.value || !canApproveCurrent.value) return
  const selectedApproval = pendingApprovals.value.find((item) => item.id === selectedApprovalId.value)
  actionLoading.value = true
  try {
    const payload = {
      status: approved ? 'approved' : 'rejected',
      comment: approvalComment.value,
    } as const
    if (moduleName.value === 'materials') {
      await memberCApi.approveMaterialApplication(selectedApprovalId.value, payload)
    } else {
      await businessApi.approve(managedModule.value, selectedApprovalId.value, payload)
    }
    if (moduleName.value === 'materials') {
      page.value = {
        ...page.value,
        records: page.value.records.map((row) => row.id === selectedApprovalId.value ? { ...row, status: payload.status } : row),
      }
    } else if (moduleName.value === 'rooms' && currentRow.value && selectedApproval?.code) {
      page.value = {
        ...page.value,
        records: page.value.records.map((row) => (
          row.id === currentRow.value?.id && row.latestReservationNo === selectedApproval.code
            ? { ...row, latestReservationStatus: payload.status }
            : row
        )),
      }
    } else if (moduleName.value === 'equipment' && currentRow.value && selectedApproval?.code) {
      page.value = {
        ...page.value,
        records: page.value.records.map((row) => (
          row.id === currentRow.value?.id && row.latestBorrowNo === selectedApproval.code
            ? { ...row, latestBorrowStatus: payload.status }
            : row
        )),
      }
    }
    ElMessage.success(approved ? '审批已通过' : '审批已驳回')
    approvalVisible.value = false
    await load(undefined, true)
    if (import.meta.env.MODE !== 'test') window.location.reload()
  } catch (error) {
    const message = error instanceof ApiBusinessError ? error.message : '审批提交失败，请稍后重试'
    ElMessage.error(message === 'material stock is insufficient'
      ? '库存不足，无法通过该耗材申请。请补充库存后再审批，或选择驳回。'
      : message)
  } finally {
    actionLoading.value = false
  }
}

function refreshAfterAiAction() {
  load()
}

function requestAiTargetSelection(event: Event) {
  const detail = (event as CustomEvent<{ intent: AiDraftApplyRequest['intent']; prompt: string }>).detail
  const kind = detail.intent === 'draft_repair' || (detail.intent === 'draft_reservation' && moduleName.value === 'equipment') ? 'equipment'
    : detail.intent === 'draft_material' ? 'material'
      : detail.intent === 'draft_approval' ? 'approval'
        : 'room'
  void openAiDraftTargetSelector({ id: Date.now(), intent: detail.intent, module: moduleName.value, content: detail.prompt, fields: {} }, kind)
}

onMounted(() => {
  window.addEventListener('ai-action-completed', refreshAfterAiAction)
  window.addEventListener('ai-target-select-request', requestAiTargetSelection)
})

onBeforeUnmount(() => {
  window.removeEventListener('ai-action-completed', refreshAfterAiAction)
  window.removeEventListener('ai-target-select-request', requestAiTargetSelection)
})

async function applyAiDraft(request: AiDraftApplyRequest) {
  if (request.module && request.module !== moduleName.value) {
    ElMessage.info('该草稿仅能填入对应业务页面')
    return
  }
  const fields = request.fields ?? {}
  if (request.intent === 'draft_repair') {
    if (moduleName.value !== 'equipment') {
      ElMessage.info('当前页面不支持填入报修草稿')
      return
    }
    if (confirmedAiDraftIntent.value !== request.intent) {
      await openAiDraftTargetSelector(request, 'equipment')
      return
    }
    openEquipmentAction(currentRow.value!)
    equipmentForm.faultDesc = String(fields.faultDesc ?? '')
    equipmentForm.priority = String(fields.priority ?? 'normal')
    return
  }
  if (request.intent === 'draft_reservation') {
    if (moduleName.value === 'equipment') {
      if (confirmedAiDraftIntent.value !== request.intent) {
        await openAiDraftTargetSelector(request, 'equipment')
        return
      }
      await openCreate()
      if (createVisible.value) borrowForm.purpose = String(fields.purpose ?? '')
      return
    }
    if (moduleName.value === 'rooms') {
      if (confirmedAiDraftIntent.value !== request.intent) {
        await openAiDraftTargetSelector(request, 'room')
        return
      }
      await openCreate()
      if (createVisible.value) {
        reservationForm.purpose = String(fields.purpose ?? '')
        const participantCount = Number(fields.participantCount)
        if (Number.isFinite(participantCount) && participantCount > 0) reservationForm.participantCount = participantCount
      }
      return
    }
  }
  if (request.intent === 'draft_safety' && moduleName.value === 'safety') {
    if (confirmedAiDraftIntent.value !== request.intent) {
      await openAiDraftTargetSelector(request, 'room')
      return
    }
    await openCreate()
    if (createVisible.value) {
      safetyForm.roomId = currentRow.value!.id
      safetyForm.description = String(fields.description ?? '')
      safetyForm.level = String(fields.level ?? 'important')
      safetyForm.eventType = String(fields.eventType ?? 'environment')
    }
    return
  }
  if (request.intent === 'draft_material' && moduleName.value === 'materials') {
    if (confirmedAiDraftIntent.value !== request.intent) {
      await openAiDraftTargetSelector(request, 'material')
      return
    }
    await openCreate()
    if (createVisible.value) materialForm.purpose = String(fields.purpose ?? '')
    return
  }
  if (request.intent === 'draft_approval') {
    if (!canApproveCurrent.value) {
      ElMessage.info('当前角色不能填入审批意见')
      return
    }
    if (confirmedAiDraftIntent.value !== request.intent) {
      await openAiDraftTargetSelector(request, 'approval')
      return
    }
    await openApproval(currentRow.value!)
    if (approvalVisible.value) approvalComment.value = String(fields.approvalComment ?? '')
    return
  }
  ElMessage.info('当前页面暂不支持填入这类草稿')
}

async function openAiDraftTargetSelector(request: AiDraftApplyRequest, kind: 'equipment' | 'room' | 'material' | 'approval') {
  if (kind === 'room') await loadRoomOptions()
  if (kind === 'material') await loadMaterialOptions()
  aiDraftTargetKind.value = kind
  aiDraftTargetId.value = undefined
  pendingAiDraft.value = request
  aiDraftTargetVisible.value = true
}

async function confirmAiDraftTarget() {
  const target = aiDraftTargetOptions.value.find((item) => item.id === aiDraftTargetId.value)
  const request = pendingAiDraft.value
  if (!target || !request) {
    ElMessage.warning('请选择具体对象后再填入草稿')
    return
  }
  const requiredStatus = aiDraftTargetKind.value === 'equipment' ? 'available'
    : aiDraftTargetKind.value === 'room' ? 'open'
      : aiDraftTargetKind.value === 'material' ? 'enabled'
        : undefined
  if (requiredStatus && target.status !== requiredStatus) {
    ElMessage.warning(`所选${aiDraftTargetKind.value === 'room' ? '实验室' : aiDraftTargetKind.value === 'equipment' ? '设备' : '耗材'}当前不可申请，请选择可用对象`)
    return
  }
  if (aiDraftTargetKind.value === 'approval' && moduleName.value !== 'materials') {
    const pending = await businessApi.pendingApprovals(managedModule.value, target.id)
    if (!pending.length) {
      ElMessage.info('所选对象当前没有待审批记录，请选择其他对象')
      return
    }
  }
  currentRow.value = target
  aiDraftTargetVisible.value = false
  pendingAiDraft.value = null
  confirmedAiDraftIntent.value = request.intent
  window.dispatchEvent(new CustomEvent('ai-targeted-draft-request', {
    detail: {
      intent: request.intent,
      prompt: `${request.content}\n\n已选择对象：${target.code} / ${target.name}（状态：${target.status}）。所选对象是唯一依据，必须覆盖此前草稿中提到的任何对象；不得沿用旧对象名称或用途。请只根据该对象生成可直接填入表单的正文。`,
    },
  }))
}

watch(
  () => aiDraftStore.request,
  async (request) => {
    if (!request) return
    try {
      await applyAiDraft(request)
    } finally {
      if (confirmedAiDraftIntent.value === request.intent) confirmedAiDraftIntent.value = undefined
      aiDraftStore.clear(request.id)
    }
  },
)

watch(
  () => reservationForm.month,
  () => {
    if (!reservationDayOptions.value.some((option) => option.value === reservationForm.day)) {
      reservationForm.day = reservationDayOptions.value[0]?.value ?? initialDay
    }
    ensureAvailableReservationSlot()
  },
)

watch(
  () => [reservationForm.roomId, reservationForm.month, reservationForm.day],
  () => {
    if (createVisible.value && moduleName.value === 'rooms') {
      loadRoomCalendar()
    }
  },
)

watch(moduleName, () => {
  page.value = { records: [], total: 0, page: 1, size: 10 }
  currentRow.value = null
  globalActionScroll.left = 0
  globalActionScroll.max = 0
  actionViewports.clear()
  query.keyword = ''
  query.status = ''
  load(1)
})

load(1)
</script>

<template>
  <div>
    <div class="lab-page-header">
      <div>
        <h1>{{ route.meta.title }}</h1>
        <p>{{ canApproveCurrent ? '管理员可查看列表并处理审批流转。' : '学生端可查看资源并提交业务申请。' }}</p>
      </div>
      <PermissionButton v-if="canCreateCurrent" type="primary" @click="openCreate">
        {{ moduleName === 'equipment' ? '借用申请' : moduleName === 'rooms' ? '预约申请' : moduleName === 'safety' ? '新增事件' : '领用申请' }}
      </PermissionButton>
    </div>

    <SearchPanel @search="search" @reset="reset">
      <el-form-item label="关键词">
        <el-input v-model="query.keyword" placeholder="编号 / 名称 / 负责人" />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="query.status" placeholder="全部" style="width: 140px">
          <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
    </SearchPanel>

    <el-card shadow="never">
      <el-table v-loading="loading" :data="page.records" :row-key="businessRowKey">
        <el-table-column prop="code" label="编号" min-width="150" />
        <el-table-column prop="name" label="名称" min-width="180" />
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <StatusTag :status="row.status" />
          </template>
        </el-table-column>
        <el-table-column prop="owner" label="负责人" width="140" />
        <el-table-column prop="updatedAt" label="更新时间" width="180" />
        <el-table-column v-if="moduleName === 'rooms'" prop="latestReservationSummary" label="最新预约" min-width="260">
          <template #default="{ row }">
            <div class="latest-request">
              <span>{{ row.latestReservationSummary || '暂无预约' }}</span>
              <StatusTag v-if="row.latestReservationStatus" :status="String(row.latestReservationStatus)" />
            </div>
          </template>
        </el-table-column>
        <el-table-column v-if="moduleName === 'equipment'" prop="latestBorrowSummary" label="最新借用" min-width="260">
          <template #default="{ row }">
            <div class="latest-request">
              <span>{{ row.latestBorrowSummary || '暂无借用' }}</span>
              <StatusTag v-if="row.latestBorrowStatus" :status="String(row.latestBorrowStatus)" />
            </div>
          </template>
        </el-table-column>
        <el-table-column label="操作" fixed="right" width="300">
          <template #default="{ row }">
            <div class="business-actions-shell">
              <div
                :ref="(element) => setActionViewport(row, element)"
                class="business-actions-viewport"
                @scroll="syncActionSlider($event)"
              >
                <div class="business-actions">
                  <el-button plain size="small" type="primary" :icon="Icons.View" @click="openDetail(row)">查看</el-button>
                  <el-button
                    v-if="moduleName !== 'safety' && canRequestResource"
                    plain
                    size="small"
                    type="success"
                    :icon="Icons.Plus"
                    @click="openCreateForRow(row)"
                  >
                    {{ moduleName === 'equipment' ? '借用' : moduleName === 'rooms' ? '预约' : '领用' }}
                  </el-button>
                  <el-button
                    v-if="moduleName === 'equipment' && canRequestResource"
                    plain
                    size="small"
                    type="primary"
                    :icon="Icons.EditPen"
                    @click="openEquipmentAction(row)"
                  >
                    {{ canManageEquipment ? '状态/维修' : '报修' }}
                  </el-button>
                  <el-button
                    v-if="canApproveCurrent"
                    plain
                    size="small"
                    type="warning"
                    :icon="Icons.Finished"
                    @click="openApproval(row)"
                  >
                    审批
                  </el-button>
                  <el-button
                    v-if="moduleName === 'equipment'"
                    plain
                    size="small"
                    type="info"
                    :icon="Icons.Grid"
                    @click="openQrcode(row)"
                  >
                    二维码
                  </el-button>
                </div>
              </div>
            </div>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="moduleName === 'equipment' && globalActionScroll.max > 0" class="business-action-global-slider">
        <input
          aria-label="所有设备操作按钮滑块"
          :max="globalActionScroll.max"
          min="0"
          type="range"
          :value="globalActionScroll.left"
          @input="slideAllActionRows($event)"
        />
      </div>
      <div class="business-pagination">
        <span class="business-pagination__total">共 {{ page.total }} 条</span>
        <el-pagination
          background
          layout="prev, pager, next, jumper"
          :current-page="page.page"
          :page-size="10"
          :total="page.total"
          :hide-on-single-page="false"
          @current-change="handlePageChange"
        />
      </div>
    </el-card>

    <el-drawer v-model="detailVisible" :title="detailTitle" size="420px">
      <el-descriptions :column="1" border>
        <el-descriptions-item v-for="item in detailItems" :key="item.key" :label="item.label">
          <span>{{ item.value }}</span>
        </el-descriptions-item>
      </el-descriptions>
    </el-drawer>

    <el-dialog v-model="qrcodeVisible" title="设备二维码" width="420px">
      <div v-loading="qrcodeLoading" class="qrcode-panel">
        <div class="qrcode-device-name">{{ qrcodeRow ? `${qrcodeRow.code} / ${qrcodeRow.name}` : '' }}</div>
        <img v-if="qrcodeImageUrl" class="qrcode-image" :src="qrcodeImageUrl" alt="设备二维码" />
        <el-empty v-else-if="!qrcodeLoading" description="暂无二维码" />
      </div>
      <template #footer>
        <el-button @click="qrcodeVisible = false">关闭</el-button>
        <el-button :disabled="!qrcodeImageUrl" @click="downloadQrcode">下载</el-button>
        <el-button type="primary" :disabled="!qrcodeImageUrl" @click="printQrcodeLabel">打印</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="aiDraftTargetVisible" :title="aiDraftTargetTitle" width="460px">
      <el-form label-width="90px">
        <el-form-item label="对象">
          <el-select v-model="aiDraftTargetId" class="ai-draft-target-select" filterable placeholder="请选择具体对象" style="width: 100%">
            <el-option v-for="item in aiDraftTargetOptions" :key="item.id" :label="`${item.code} / ${item.name}`" :value="item.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="aiDraftTargetVisible = false; pendingAiDraft = null">取消</el-button>
        <el-button type="primary" @click="confirmAiDraftTarget">确认并填入</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="createVisible" :title="createTitle" width="520px">
      <el-form label-width="90px">
        <el-form-item label="对象">
          <el-input
            :model-value="currentRow ? `${currentRow.code} / ${currentRow.name}` : isManagedModule ? '请先选择列表记录' : '直接新增'"
            disabled
          />
        </el-form-item>
        <template v-if="moduleName === 'equipment'">
          <el-form-item label="借用日期">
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
          <el-form-item label="借用时段">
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
          <el-form-item label="用途">
            <el-input v-model="borrowForm.purpose" type="textarea" />
          </el-form-item>
        </template>
        <template v-else-if="moduleName === 'rooms'">
          <el-form-item label="实验室">
            <el-select
              v-model="reservationForm.roomId"
              class="reservation-room-select lab-glass-select"
              placeholder="请选择实验室"
              popper-class="lab-glass-select-popper"
              :loading="roomOptionsLoading"
              style="width: 100%"
            >
              <el-option
                v-for="room in roomOptions"
                :key="room.id"
                :label="`${room.code} / ${room.name}`"
                :value="room.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="开始时间">
            <template #label>预约日期</template>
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
          <el-form-item label="结束时间">
            <template #label>预约时段</template>
            <div class="reservation-slot-group room-reservation-slot-group">
              <button
                v-for="(slot, index) in reservationTimeSlots"
                :key="slot.label"
                class="reservation-slot-button"
                :class="{
                  'is-active': reservationForm.slotIndex === index,
                  'is-disabled': isReservationSlotUnavailable(index),
                }"
                type="button"
                :disabled="isReservationSlotUnavailable(index) || roomCalendarLoading"
                @click="reservationForm.slotIndex = index"
              >
                {{ slot.label }}{{ isReservationSlotUnavailable(index) ? ' 已约满' : '' }}
              </button>
            </div>
          </el-form-item>
          <el-form-item label="人数">
            <el-input-number v-model="reservationForm.participantCount" :min="1" />
          </el-form-item>
          <el-form-item label="用途">
            <el-input v-model="reservationForm.purpose" type="textarea" />
          </el-form-item>
        </template>
        <template v-else-if="moduleName === 'safety'">
          <el-form-item label="实验室ID">
            <el-select
              v-model="safetyForm.roomId"
              class="safety-room-select"
              placeholder="请选择实验室"
              :loading="roomOptionsLoading"
              style="width: 100%"
            >
              <el-option
                v-for="room in roomOptions"
                :key="room.id"
                :label="`${room.code} / ${room.name}`"
                :value="room.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="事件类型">
            <el-select v-model="safetyForm.eventType" style="width: 100%">
              <el-option label="环境异常" value="environment" />
              <el-option label="设备异常" value="equipment" />
              <el-option label="操作风险" value="operation" />
            </el-select>
          </el-form-item>
          <el-form-item label="等级">
            <el-select v-model="safetyForm.level" style="width: 100%">
              <el-option label="普通" value="normal" />
              <el-option label="重要" value="important" />
              <el-option label="紧急" value="critical" />
            </el-select>
          </el-form-item>
          <el-form-item label="描述">
            <el-input v-model="safetyForm.description" type="textarea" :rows="4" />
          </el-form-item>
        </template>
        <template v-else>
          <el-form-item label="耗材ID">
            <el-select
              v-model="materialForm.materialId"
              class="material-item-select lab-glass-select"
              placeholder="请选择耗材"
              popper-class="lab-glass-select-popper"
              :loading="materialOptionsLoading"
              style="width: 100%"
            >
              <el-option
                v-for="material in materialOptions"
                :key="material.id"
                :label="`${material.code} / ${material.name}`"
                :value="material.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="数量">
            <el-input-number v-model="materialForm.quantity" :min="0.01" :step="1" />
          </el-form-item>
          <el-form-item label="用途">
            <el-input v-model="materialForm.purpose" type="textarea" :rows="4" />
          </el-form-item>
        </template>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button class="create-submit-button" type="primary" :loading="actionLoading" @click="submitCreate">提交</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="equipmentActionVisible" :title="canManageEquipment ? '设备状态 / 维修' : '设备报修'" width="520px">
      <el-form label-width="90px">
        <el-form-item label="设备">
          <el-input :model-value="currentRow ? `${currentRow.code} / ${currentRow.name}` : ''" disabled />
        </el-form-item>
        <el-form-item v-if="canManageEquipment" label="状态">
          <el-select v-model="equipmentForm.status">
            <el-option label="可用" value="available" />
            <el-option label="维修中" value="maintenance" />
            <el-option label="已报废" value="scrapped" />
          </el-select>
        </el-form-item>
        <el-form-item label="故障描述">
          <el-input
            v-model="equipmentForm.faultDesc"
            type="textarea"
            :placeholder="canManageEquipment ? '填写后会创建维修工单；留空则只修改状态' : '请描述设备故障，提交后生成维修工单'"
          />
        </el-form-item>
        <el-form-item label="优先级">
          <el-select v-model="equipmentForm.priority">
            <el-option label="普通" value="normal" />
            <el-option label="高" value="high" />
            <el-option label="紧急" value="urgent" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="equipmentActionVisible = false">取消</el-button>
        <el-button class="equipment-action-submit-button" type="primary" :loading="actionLoading" @click="submitEquipmentAction">提交</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="approvalVisible" :title="approvalTitle" width="560px">
      <el-form label-width="90px">
        <el-form-item label="待审批">
          <el-select v-model="selectedApprovalId" style="width: 100%">
            <el-option
              v-for="item in pendingApprovals"
              :key="item.id"
              :label="`${item.code} / ${item.owner} / ${String(item.purpose ?? '')}`"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="审批意见">
          <el-input v-model="approvalComment" type="textarea" placeholder="填写审批意见" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="approvalVisible = false">取消</el-button>
        <el-button class="approval-ai-draft-button" :loading="approvalDraftLoading" @click="generateApprovalDraft">AI 生成意见</el-button>
        <el-button :loading="actionLoading" @click="submitApproval(false)">驳回</el-button>
        <el-button class="approval-pass-button" type="primary" :loading="actionLoading" @click="submitApproval(true)">通过</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.json-preview {
  margin: 0;
  white-space: pre-wrap;
  word-break: break-word;
  font-family: inherit;
}

.business-actions-shell {
  display: grid;
  gap: 7px;
  width: 100%;
  min-width: 0;
}

.business-actions-viewport {
  max-width: 100%;
  overflow-x: auto;
  overflow-y: hidden;
  scrollbar-width: none;
  scroll-behavior: auto;
  border-radius: 8px;
}

.business-actions-viewport::-webkit-scrollbar {
  display: none;
}

.business-action-global-slider {
  display: grid;
  grid-template-columns: minmax(180px, 360px);
  align-items: center;
  justify-content: end;
  margin-top: 12px;
  padding: 8px 12px;
  border: 1px solid rgba(17, 24, 39, 0.18);
  border-radius: 999px;
  background: linear-gradient(90deg, rgba(248, 250, 252, 0.96), rgba(229, 231, 235, 0.9));
}

.business-action-global-slider input[type='range'] {
  width: 100%;
  height: 22px;
  margin: 0;
  cursor: pointer;
  appearance: none;
  background: transparent;
}

.business-action-global-slider input[type='range']::-webkit-slider-runnable-track {
  height: 7px;
  border-radius: 999px;
  background: linear-gradient(90deg, #d1d5db, #111827);
}

.business-action-global-slider input[type='range']::-webkit-slider-thumb {
  width: 18px;
  height: 18px;
  margin-top: -5.5px;
  border: 2px solid #ffffff;
  border-radius: 999px;
  appearance: none;
  background: #111827;
  box-shadow: 0 0 0 3px rgba(17, 24, 39, 0.14);
  transition:
    transform 0.16s ease,
    box-shadow 0.16s ease;
}

.business-action-global-slider input[type='range']:hover::-webkit-slider-thumb {
  transform: scale(1.08);
  box-shadow: 0 0 0 5px rgba(17, 24, 39, 0.18);
}

.business-action-global-slider input[type='range']::-moz-range-track {
  height: 7px;
  border-radius: 999px;
  background: linear-gradient(90deg, #d1d5db, #111827);
}

.business-action-global-slider input[type='range']::-moz-range-thumb {
  width: 18px;
  height: 18px;
  border: 2px solid #ffffff;
  border-radius: 999px;
  background: #111827;
  box-shadow: 0 0 0 3px rgba(17, 24, 39, 0.14);
}

.qrcode-panel {
  display: grid;
  justify-items: center;
  gap: 16px;
  min-height: 260px;
}

.qrcode-device-name {
  font-weight: 700;
  color: #1f2a44;
  text-align: center;
}

.qrcode-image {
  width: 240px;
  height: 240px;
  object-fit: contain;
  border: 1px solid #d7dfec;
  border-radius: 8px;
  padding: 10px;
  background: #ffffff;
}

.latest-request {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.latest-request > span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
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

.reservation-slot-button.is-disabled,
.reservation-slot-button:disabled {
  border-color: #d4dae6;
  background: #f3f5f8;
  color: #8a95a8;
  cursor: not-allowed;
  box-shadow: none;
}

.reservation-slot-button.is-disabled:hover,
.reservation-slot-button:disabled:hover {
  border-color: #d4dae6;
  background: #f3f5f8;
  color: #8a95a8;
}

@media (max-width: 560px) {
  .reservation-date-grid,
  .reservation-slot-group {
    grid-template-columns: 1fr;
  }
}
</style>
