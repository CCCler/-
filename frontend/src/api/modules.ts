import type {
  ApprovalPayload,
  BorrowPayload,
  BusinessRecord,
  CurrentUser,
  EfficiencyOverview,
  ExperimentSubmission,
  ExperimentSubmissionPayload,
  ExperimentTask,
  IotRealtime,
  LoginRequest,
  LoginResult,
  MaintenancePayload,
  MaterialApplicationPayload,
  Metric,
  PageResult,
  ReservationPayload,
  ReportExportPayload,
  SafetyEventPayload,
  SensorReadingPayload,
  TrendPoint,
} from '../types/api'
import { http, unwrapApiResponse } from './client'

type BusinessModule = 'equipment' | 'rooms' | 'safety' | 'materials'

function normalizeUser(user: Partial<CurrentUser>): CurrentUser {
  return {
    id: user.id ?? 0,
    username: user.username ?? '',
    realName: user.realName ?? user.username ?? '',
    userType: user.userType ?? 'admin',
    dept: user.dept ?? '',
    status: user.status ?? 'enabled',
  }
}

function normalizeLoginResult(result: LoginResult): LoginResult {
  return {
    ...result,
    user: normalizeUser(result.user),
    permissions: result.permissions ?? [],
    menus: result.menus ?? [],
  }
}

function normalizeBusinessRecord(module: BusinessModule, item: Record<string, any>): BusinessRecord {
  const fallbackName = item.name ?? item.title ?? item.description ?? item.materialName ?? '-'
  const fallbackCode = item.code ?? item.assetNo ?? item.roomCode ?? item.eventNo ?? item.materialCode ?? item.applyNo ?? item.id

  if (module === 'safety') {
    return {
      id: item.id,
      code: fallbackCode,
      name: item.description ?? fallbackName,
      status: item.status,
      owner: item.reporterName ?? item.ownerName ?? '安全员',
      updatedAt: item.reportedAt ?? item.updatedAt ?? '',
      ...item,
    }
  }

  if (module === 'materials') {
    return {
      id: item.id,
      code: fallbackCode,
      name: fallbackName,
      status: item.status,
      owner: item.applicantName ?? item.category ?? '实验中心',
      updatedAt: item.updatedAt ?? item.createdAt ?? '',
      ...item,
    }
  }

  return {
    id: item.id,
    code: fallbackCode,
    name: fallbackName,
    status: item.status ?? item.openStatus ?? '',
    owner: item.owner ?? item.managerName ?? item.roomName ?? '实验中心',
    updatedAt: item.updatedAt ?? item.createdAt ?? '',
    ...item,
  }
}

function normalizeBusinessPage(module: BusinessModule, result: PageResult<Record<string, any>>): PageResult<BusinessRecord> {
  return {
    ...result,
    records: result.records.map((item) => normalizeBusinessRecord(module, item)),
  }
}

function normalizePageArray<T>(result: PageResult<T> | T[]): T[] {
  return Array.isArray(result) ? result : result.records
}

export const authApi = {
  async login(request: LoginRequest): Promise<LoginResult> {
    const response = await http.post('/auth/login', request)
    return normalizeLoginResult(unwrapApiResponse(response.data))
  },
  async me(): Promise<Omit<LoginResult, 'token'>> {
    const response = await http.get('/auth/me')
    const result = unwrapApiResponse<Omit<LoginResult, 'token'>>(response.data)
    return normalizeLoginResult({ ...result, token: '' })
  },
}

export const dashboardApi = {
  async metrics(): Promise<Metric[]> {
    const response = await http.get('/dashboard/summary')
    return unwrapApiResponse(response.data)
  },
  async trend(): Promise<TrendPoint[]> {
    const response = await http.get('/dashboard/trends')
    return unwrapApiResponse(response.data)
  },
}

export const businessApi = {
  async list(module: BusinessModule, params?: Record<string, string | number>): Promise<PageResult<BusinessRecord>> {
    const endpoints: Record<BusinessModule, string> = {
      equipment: '/equipment',
      rooms: '/rooms',
      safety: '/safety/events',
      materials: '/material-applications',
    }
    const response = await http.get(endpoints[module], { params })
    return normalizeBusinessPage(module, unwrapApiResponse(response.data))
  },
  async detail(module: 'equipment' | 'rooms', id: number): Promise<Record<string, unknown>> {
    const response = await http.get(`/${module}/${id}`)
    return unwrapApiResponse(response.data)
  },
  async pendingApprovals(module: 'equipment' | 'rooms', id: number): Promise<BusinessRecord[]> {
    const endpoint = module === 'equipment' ? '/equipment/borrow/pending' : '/reservations/pending'
    const params = module === 'equipment' ? { equipmentId: id } : { roomId: id }
    const response = await http.get(endpoint, { params })
    return unwrapApiResponse(response.data)
  },
  async approve(module: 'equipment' | 'rooms', id: number, payload: ApprovalPayload): Promise<Record<string, unknown>> {
    const endpoint = module === 'equipment' ? `/equipment/borrow/${id}/approve` : `/reservations/${id}/approve`
    const response = await http.put(endpoint, payload)
    return unwrapApiResponse(response.data)
  },
  async createBorrow(payload: BorrowPayload): Promise<Record<string, unknown>> {
    const response = await http.post('/equipment/borrow', payload)
    return unwrapApiResponse(response.data)
  },
  async createMaintenanceOrder(payload: MaintenancePayload): Promise<Record<string, unknown>> {
    const response = await http.post('/maintenance-orders', payload)
    return unwrapApiResponse(response.data)
  },
  async createReservation(payload: ReservationPayload): Promise<Record<string, unknown>> {
    const response = await http.post('/reservations', payload)
    return unwrapApiResponse(response.data)
  },
  async updateEquipmentStatus(id: number, status: string): Promise<Record<string, unknown>> {
    const response = await http.put(`/equipment/${id}/status`, { status })
    return unwrapApiResponse(response.data)
  },
}

export const systemApi = {
  async users(): Promise<Record<string, unknown>[]> {
    const response = await http.get('/users')
    return unwrapApiResponse(response.data)
  },
  async createUser(payload: Record<string, unknown>): Promise<Record<string, unknown>> {
    const response = await http.post('/users', payload)
    return unwrapApiResponse(response.data)
  },
  async roles(): Promise<Record<string, unknown>[]> {
    const response = await http.get('/roles')
    return unwrapApiResponse(response.data)
  },
  async permissions(): Promise<Record<string, unknown>[]> {
    const response = await http.get('/permissions')
    return unwrapApiResponse(response.data)
  },
  async apiLogs(): Promise<Record<string, unknown>[]> {
    const response = await http.get('/api-logs')
    return unwrapApiResponse(response.data)
  },
  async health(): Promise<Record<string, unknown>> {
    const response = await http.get('/system/health')
    return unwrapApiResponse(response.data)
  },
}

export const memberCApi = {
  async iotRealtime(roomCode = 'LAB-B402'): Promise<IotRealtime> {
    const response = await http.get('/iot/realtime', { params: { roomCode } })
    return unwrapApiResponse(response.data)
  },
  async iotHistory(metric = 'voc'): Promise<TrendPoint[]> {
    const response = await http.get('/iot/history', { params: { metric, page: 1, size: 7 } })
    const result = unwrapApiResponse<PageResult<Record<string, any>>>(response.data)
    return result.records
      .slice()
      .reverse()
      .map((item) => ({
        label: String(item.collectedAt ?? '').slice(5, 10) || String(item.id),
        value: Number(item.value ?? 0),
      }))
  },
  async createIotReading(payload: SensorReadingPayload): Promise<Record<string, unknown>> {
    const response = await http.post('/iot/readings', payload)
    return unwrapApiResponse(response.data)
  },
  async experimentTasks(): Promise<PageResult<ExperimentTask>> {
    const response = await http.get('/experiment-tasks')
    return unwrapApiResponse(response.data)
  },
  async experimentSubmissions(): Promise<PageResult<ExperimentSubmission>> {
    const response = await http.get('/experiment-submissions')
    return unwrapApiResponse(response.data)
  },
  async submitExperiment(payload: ExperimentSubmissionPayload): Promise<Record<string, unknown>> {
    const response = await http.post('/experiment-submissions', payload)
    return unwrapApiResponse(response.data)
  },
  async createSafetyEvent(payload: SafetyEventPayload): Promise<Record<string, unknown>> {
    const response = await http.post('/safety/events', payload)
    return unwrapApiResponse(response.data)
  },
  async createMaterialApplication(payload: MaterialApplicationPayload): Promise<Record<string, unknown>> {
    const response = await http.post('/material-applications', payload)
    return unwrapApiResponse(response.data)
  },
  async approveMaterialApplication(id: number, payload: ApprovalPayload): Promise<Record<string, unknown>> {
    const response = await http.put(`/material-applications/${id}/approve`, payload)
    return unwrapApiResponse(response.data)
  },
  async materialItems(params?: Record<string, string | number>): Promise<PageResult<BusinessRecord>> {
    const response = await http.get('/materials', { params })
    return normalizeBusinessPage('materials', unwrapApiResponse(response.data))
  },
  async efficiencyOverview(): Promise<EfficiencyOverview> {
    const response = await http.get('/efficiency/overview')
    return unwrapApiResponse(response.data)
  },
  async efficiencyTrend(): Promise<TrendPoint[]> {
    const [equipmentResponse, roomResponse] = await Promise.all([http.get('/efficiency/equipment'), http.get('/efficiency/rooms')])
    const equipment = unwrapApiResponse<Record<string, number>>(equipmentResponse.data)
    const rooms = unwrapApiResponse<Record<string, number>>(roomResponse.data)
    return [
      { label: '设备可用', value: Number(equipment.availableCount ?? 0) },
      { label: '设备借用', value: Number(equipment.borrowedCount ?? 0) },
      { label: '维修中', value: Number(equipment.maintenanceCount ?? 0) },
      { label: '开放场地', value: Number(rooms.openRoomCount ?? 0) },
      { label: '预约总量', value: Number(rooms.reservationCount ?? 0) },
      { label: '待审批', value: Number(rooms.pendingReservationCount ?? 0) },
    ]
  },
  async exportReport(payload: ReportExportPayload): Promise<Record<string, unknown>> {
    const response = await http.post('/reports/export', payload)
    return unwrapApiResponse(response.data)
  },
}

export const iotApi = {
  async devices(): Promise<Record<string, unknown>[]> {
    const response = await http.get('/iot/devices')
    return normalizePageArray(unwrapApiResponse(response.data))
  },
  async realtime(): Promise<{ label: string; value: string | number }[]> {
    const response = await http.get('/iot/realtime')
    const realtime = unwrapApiResponse<IotRealtime>(response.data)
    return realtime.metrics.map((item) => ({ label: item.metric, value: `${item.value}${item.unit ?? ''}` }))
  },
  async history(): Promise<TrendPoint[]> {
    return memberCApi.iotHistory()
  },
}

export const teachingApi = {
  async courses(): Promise<Record<string, unknown>[]> {
    const response = await http.get('/courses')
    return normalizePageArray(unwrapApiResponse(response.data))
  },
  async experimentTasks(): Promise<Record<string, unknown>[]> {
    const result = await memberCApi.experimentTasks()
    return result.records.map((item) => ({
      id: item.id,
      code: item.taskNo,
      title: item.title,
      course: item.courseName,
      status: item.status,
    }))
  },
  async submitExperiment(payload: Record<string, unknown>): Promise<Record<string, unknown>> {
    return memberCApi.submitExperiment(payload as unknown as ExperimentSubmissionPayload)
  },
}

export const efficiencyApi = {
  async overview(): Promise<Metric[]> {
    const response = await http.get('/efficiency/overview')
    const result = unwrapApiResponse<EfficiencyOverview>(response.data)
    return [
      { label: '在线设备', value: result.summary.onlineIotDeviceCount, delta: `${result.summary.iotDeviceCount} 总数`, tone: 'good' },
      { label: '安全事件', value: result.summary.openSafetyEventCount, delta: '待闭环', tone: 'risk' },
      { label: '耗材申请', value: result.summary.pendingMaterialApplyCount, delta: '待处理', tone: 'warn' },
      { label: '活跃课程', value: result.summary.activeCourseCount, delta: result.snapshotDate, tone: 'neutral' },
    ]
  },
  async equipment(): Promise<TrendPoint[]> {
    const response = await http.get('/efficiency/equipment')
    const result = unwrapApiResponse<Record<string, number>>(response.data)
    return [
      { label: '可用', value: Number(result.availableCount ?? 0) },
      { label: '借用', value: Number(result.borrowedCount ?? 0) },
      { label: '维修', value: Number(result.maintenanceCount ?? 0) },
    ]
  },
  async rooms(): Promise<TrendPoint[]> {
    const response = await http.get('/efficiency/rooms')
    const result = unwrapApiResponse<Record<string, number>>(response.data)
    return [
      { label: '开放', value: Number(result.openRoomCount ?? 0) },
      { label: '预约', value: Number(result.reservationCount ?? 0) },
      { label: '待审批', value: Number(result.pendingReservationCount ?? 0) },
    ]
  },
}
