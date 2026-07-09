<script setup lang="ts">
import * as Icons from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { computed, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { businessApi, memberCApi } from '../api/modules'
import PermissionButton from '../components/PermissionButton.vue'
import SearchPanel from '../components/SearchPanel.vue'
import StatusTag from '../components/StatusTag.vue'
import type { BusinessRecord, PageResult } from '../types/api'
import {
  buildReservationRange,
  getReservationDayOptions,
  getReservationMonthOptions,
  reservationTimeSlots,
} from '../utils/reservationTime'

type BusinessModule = 'equipment' | 'rooms' | 'safety' | 'materials'
type ManagedModule = 'equipment' | 'rooms'

const route = useRoute()
const currentYear = new Date().getFullYear()
const initialMonth = new Date().getMonth() + 1
const initialDay = new Date().getDate()
const loading = ref(false)
const actionLoading = ref(false)
const page = ref<PageResult<BusinessRecord>>({ records: [], total: 0, page: 1, size: 10 })
let loadRequestId = 0
const moduleName = computed(() => (route.meta.module as BusinessModule | undefined) ?? 'equipment')
const isManagedModule = computed(() => moduleName.value === 'equipment' || moduleName.value === 'rooms')
const isApprovalModule = computed(() => isManagedModule.value || moduleName.value === 'materials')
const managedModule = computed(() => moduleName.value as ManagedModule)

const query = reactive({ keyword: '', status: '' })
const detailVisible = ref(false)
const createVisible = ref(false)
const equipmentActionVisible = ref(false)
const approvalVisible = ref(false)
const approvalComment = ref('')
const detail = ref<Record<string, unknown>>({})
const currentRow = ref<BusinessRecord | null>(null)
const pendingApprovals = ref<BusinessRecord[]>([])
const selectedApprovalId = ref<number>()
const roomOptions = ref<BusinessRecord[]>([])
const roomOptionsLoading = ref(false)
const materialOptions = ref<BusinessRecord[]>([])
const materialOptionsLoading = ref(false)

const borrowForm = reactive({
  startTime: '',
  endTime: '',
  purpose: '',
})

const reservationForm = reactive({
  month: initialMonth,
  day: initialDay,
  slotIndex: 0,
  purpose: '',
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
const reservationDayOptions = computed(() => getReservationDayOptions(currentYear, reservationForm.month))
const selectedReservationSlot = computed(() => reservationTimeSlots[reservationForm.slotIndex])

function businessRowKey(row: BusinessRecord) {
  return `${moduleName.value}:${row.id}:${row.code}`
}

async function loadRoomOptions() {
  if (roomOptions.value.length || roomOptionsLoading.value) return
  roomOptionsLoading.value = true
  try {
    const roomPage = await businessApi.list('rooms', { page: 1, size: 100 })
    roomOptions.value = roomPage.records
    if (roomOptions.value.length && !roomOptions.value.some((room) => room.id === safetyForm.roomId)) {
      safetyForm.roomId = roomOptions.value[0].id
    }
  } finally {
    roomOptionsLoading.value = false
  }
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

async function load() {
  const requestId = ++loadRequestId
  const requestedModule = moduleName.value
  loading.value = true
  try {
    const nextPage = await businessApi.list(requestedModule, {
      keyword: query.keyword,
      status: query.status,
      page: 1,
      size: 10,
    })
    if (requestId === loadRequestId && requestedModule === moduleName.value) {
      page.value = nextPage
    }
  } finally {
    if (requestId === loadRequestId) {
      loading.value = false
    }
  }
}

function reset() {
  query.keyword = ''
  query.status = ''
  load()
}

function resetForms() {
  borrowForm.startTime = ''
  borrowForm.endTime = ''
  borrowForm.purpose = ''
  reservationForm.month = initialMonth
  reservationForm.day = initialDay
  reservationForm.slotIndex = 0
  reservationForm.purpose = ''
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

async function openDetail(row: BusinessRecord) {
  currentRow.value = row
  if (isManagedModule.value) {
    detail.value = await businessApi.detail(managedModule.value, row.id)
  } else {
    detail.value = row
  }
  detailVisible.value = true
}

async function openCreate() {
  if (isManagedModule.value && !currentRow.value) {
    ElMessage.info(moduleName.value === 'equipment' ? '请先在列表中选择一台设备' : '请先在列表中选择一个实验室')
    return
  }
  resetForms()
  if (moduleName.value === 'safety') {
    await loadRoomOptions()
  } else if (moduleName.value === 'materials') {
    await loadMaterialOptions()
  }
  createVisible.value = true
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

async function submitCreate() {
  if (isManagedModule.value && !currentRow.value) {
    return
  }
  actionLoading.value = true
  try {
    if (moduleName.value === 'equipment') {
      if (!currentRow.value) return
      await businessApi.createBorrow({
        equipmentId: currentRow.value.id,
        startTime: borrowForm.startTime,
        endTime: borrowForm.endTime,
        purpose: borrowForm.purpose,
      })
      ElMessage.success('设备借用申请已提交')
    } else if (moduleName.value === 'rooms') {
      if (!currentRow.value) return
      if (!selectedReservationSlot.value) {
        ElMessage.warning('请选择预约时段')
        return
      }
      const reservationRange = buildReservationRange(
        currentYear,
        reservationForm.month,
        reservationForm.day,
        selectedReservationSlot.value,
      )
      await businessApi.createReservation({
        roomId: currentRow.value.id,
        startTime: reservationRange.startTime,
        endTime: reservationRange.endTime,
        purpose: reservationForm.purpose,
        participantCount: reservationForm.participantCount,
      })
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
      ElMessage.success('耗材申请已提交')
    }
    createVisible.value = false
    await load()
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
  if (!selectedApprovalId.value || !isApprovalModule.value) return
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
    ElMessage.success(approved ? '审批已通过' : '审批已驳回')
    approvalVisible.value = false
    await load()
  } finally {
    actionLoading.value = false
  }
}

watch(
  () => reservationForm.month,
  () => {
    if (!reservationDayOptions.value.some((option) => option.value === reservationForm.day)) {
      reservationForm.day = reservationDayOptions.value[0]?.value ?? initialDay
    }
  },
)

watch(moduleName, () => {
  page.value = { records: [], total: 0, page: 1, size: 10 }
  currentRow.value = null
  reset()
})

load()
</script>

<template>
  <div>
    <div class="lab-page-header">
      <div>
        <h1>{{ route.meta.title }}</h1>
        <p>支持查询、状态查看、业务申请与审批处理。</p>
      </div>
      <PermissionButton type="primary" @click="openCreate">
        {{ moduleName === 'equipment' ? '借用申请' : moduleName === 'rooms' ? '预约申请' : moduleName === 'safety' ? '新增事件' : '领用申请' }}
      </PermissionButton>
    </div>

    <SearchPanel @search="load" @reset="reset">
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
        <el-table-column label="操作" fixed="right" width="320">
          <template #default="{ row }">
            <div class="business-actions">
              <el-button plain size="small" type="primary" :icon="Icons.View" @click="openDetail(row)">查看</el-button>
              <el-button
                v-if="moduleName !== 'safety'"
                plain
                size="small"
                type="success"
                :icon="Icons.Plus"
                @click="openCreateForRow(row)"
              >
                {{ moduleName === 'equipment' ? '借用' : moduleName === 'rooms' ? '预约' : '领用' }}
              </el-button>
              <el-button
                v-if="moduleName === 'equipment'"
                plain
                size="small"
                type="primary"
                :icon="Icons.EditPen"
                @click="openEquipmentAction(row)"
              >
                {{ moduleName === 'equipment' ? '状态/维修' : '编辑' }}
              </el-button>
              <el-button
                v-if="isApprovalModule"
                plain
                size="small"
                type="warning"
                :icon="Icons.Finished"
                @click="openApproval(row)"
              >
                审批
              </el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-drawer v-model="detailVisible" :title="detailTitle" size="420px">
      <el-descriptions :column="1" border>
        <el-descriptions-item v-for="(value, key) in detail" :key="key" :label="String(key)">
          <pre v-if="Array.isArray(value)" class="json-preview">{{ JSON.stringify(value, null, 2) }}</pre>
          <span v-else>{{ value }}</span>
        </el-descriptions-item>
      </el-descriptions>
    </el-drawer>

    <el-dialog v-model="createVisible" :title="createTitle" width="520px">
      <el-form label-width="90px">
        <el-form-item label="对象">
          <el-input
            :model-value="currentRow ? `${currentRow.code} / ${currentRow.name}` : isManagedModule ? '请先选择列表记录' : '直接新增'"
            disabled
          />
        </el-form-item>
        <template v-if="moduleName === 'equipment'">
          <el-form-item label="开始时间">
            <el-input v-model="borrowForm.startTime" placeholder="2026-07-12T09:00:00" />
          </el-form-item>
          <el-form-item label="结束时间">
            <el-input v-model="borrowForm.endTime" placeholder="2026-07-12T10:00:00" />
          </el-form-item>
          <el-form-item label="用途">
            <el-input v-model="borrowForm.purpose" type="textarea" />
          </el-form-item>
        </template>
        <template v-else-if="moduleName === 'rooms'">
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
              class="material-item-select"
              placeholder="请选择耗材"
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
        <el-button type="primary" :loading="actionLoading" @click="submitCreate">提交</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="equipmentActionVisible" title="设备状态 / 维修" width="520px">
      <el-form label-width="90px">
        <el-form-item label="设备">
          <el-input :model-value="currentRow ? `${currentRow.code} / ${currentRow.name}` : ''" disabled />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="equipmentForm.status">
            <el-option label="可用" value="available" />
            <el-option label="借用中" value="borrowed" />
            <el-option label="维修中" value="maintenance" />
            <el-option label="已报废" value="scrapped" />
          </el-select>
        </el-form-item>
        <el-form-item label="故障描述">
          <el-input v-model="equipmentForm.faultDesc" type="textarea" placeholder="填写后会创建维修工单；留空则只修改状态" />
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
        <el-button type="primary" :loading="actionLoading" @click="submitEquipmentAction">提交</el-button>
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

@media (max-width: 560px) {
  .reservation-date-grid,
  .reservation-slot-group {
    grid-template-columns: 1fr;
  }
}
</style>
