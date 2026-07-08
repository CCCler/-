import { dashboardMetrics, menuItems, permissionsByType, records, trend, users } from '../mock/data'
import type {
  ApprovalPayload,
  BorrowPayload,
  BusinessRecord,
  CurrentUser,
  EfficiencyOverview,
  ExperimentSubmission,
  ExperimentTask,
  ExperimentSubmissionPayload,
  IotRealtime,
  LoginRequest,
  LoginResult,
  MaintenancePayload,
  MaterialApplicationPayload,
  Metric,
  PageResult,
  ReservationPayload,
  SafetyEventPayload,
  SensorReadingPayload,
  TrendPoint,
} from '../types/api'
import { http, isMockMode, makeMockResponse, mockDelay, unwrapApiResponse } from './client'

function page<T>(items: T[], pageNumber = 1, size = 10): PageResult<T> {
  return { records: items.slice(0, size), total: items.length, page: pageNumber, size }
}

function normalizeUser(user: Partial<CurrentUser>): CurrentUser {
  return {
    id: user.id ?? 0,
    username: user.username ?? '',
    realName: user.realName ?? user.username ?? '',
    userType: user.userType ?? 'admin',
    dept: user.dept ?? '计算机学院',
    status: user.status ?? 'enabled',
  }
}

function normalizeLoginResult(result: LoginResult): LoginResult {
  const permissions = result.permissions ?? []
  return {
    ...result,
    user: normalizeUser(result.user),
    permissions,
    menus: result.menus ?? menuItems.filter((item) => !item.permission || permissions.includes(item.permission)),
  }
}

function normalizeBusinessRecord(module: keyof typeof records, item: Record<string, any>): BusinessRecord {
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
      materialId: item.materialId,
      purpose: item.purpose,
      quantity: item.quantity,
    }
  }

  return {
    id: item.id,
    code: fallbackCode,
    name: fallbackName,
    status: item.status ?? item.openStatus ?? '',
    owner: item.owner ?? item.managerName ?? item.roomName ?? '实验中心',
    updatedAt: item.updatedAt ?? item.createdAt ?? '',
  }
}

function normalizeBusinessPage(module: keyof typeof records, result: PageResult<Record<string, any>>): PageResult<BusinessRecord> {
  return {
    ...result,
    records: result.records.map((item) => normalizeBusinessRecord(module, item)),
  }
}

const mockRealtime: IotRealtime = {
  roomCode: 'LAB-B402',
  metrics: [
    { metric: '温度', value: '24.8', unit: '°C' },
    { metric: '湿度', value: '47', unit: '%' },
    { metric: '烟雾', value: '正常', unit: '' },
    { metric: 'PM2.5', value: '37', unit: '' },
    { metric: 'VOC', value: '预警', unit: '', alarmFlag: true },
    { metric: '用电', value: '12.4', unit: 'kW' },
  ],
}

const mockExperimentTasks: ExperimentTask[] = [
  {
    id: 1,
    taskNo: 'EXP-001',
    title: '物联网传感器采集实验',
    courseName: '软件工程实践',
    roomName: '物联网安全实验室B402',
    deadline: '2026-07-12 18:00',
    status: '进行中',
  },
]

const mockExperimentSubmissions: ExperimentSubmission[] = [
  {
    id: 1,
    taskTitle: '物联网传感器采集实验',
    studentName: '学生张三',
    content: '已完成传感器数据采集、清洗和趋势分析。',
    status: 'submitted',
    submittedAt: '2026-07-08 16:20',
  },
]

export const authApi = {
  async login(request: LoginRequest): Promise<LoginResult> {
    if (!isMockMode('auth')) {
      const response = await http.post('/auth/login', request)
      return normalizeLoginResult(unwrapApiResponse(response.data))
    }

    const user = users[request.username] ?? users.admin
    const permissions = permissionsByType[user.userType]

    return mockDelay(
      unwrapApiResponse(
        makeMockResponse({
          token: `mock-token-${user.username}`,
          user,
          permissions,
          menus: menuItems.filter((item) => !item.permission || permissions.includes(item.permission)),
        }),
      ),
    )
  },
  async me(): Promise<Omit<LoginResult, 'token'>> {
    if (!isMockMode('auth')) {
      const response = await http.get('/auth/me')
      const result = unwrapApiResponse<Omit<LoginResult, 'token'>>(response.data)
      return normalizeLoginResult({ ...result, token: '' })
    }

    return mockDelay(
      unwrapApiResponse(
        makeMockResponse({
          user: users.admin,
          permissions: permissionsByType.admin,
          menus: menuItems.filter((item) => !item.permission || permissionsByType.admin.includes(item.permission)),
        }),
      ),
    )
  },
}

export const dashboardApi = {
  async metrics(): Promise<Metric[]> {
    if (!isMockMode('dashboard')) {
      const response = await http.get('/dashboard/summary')
      return unwrapApiResponse(response.data)
    }

    return mockDelay(unwrapApiResponse(makeMockResponse(dashboardMetrics)))
  },
  async trend(): Promise<TrendPoint[]> {
    if (!isMockMode('dashboard')) {
      const response = await http.get('/dashboard/trends')
      return unwrapApiResponse(response.data)
    }

    return mockDelay(unwrapApiResponse(makeMockResponse(trend)))
  },
}

export const businessApi = {
  async list(module: keyof typeof records, params?: Record<string, string | number>): Promise<PageResult<BusinessRecord>> {
    if (!isMockMode(module)) {
      const endpoints: Record<keyof typeof records, string> = {
        equipment: '/equipment',
        rooms: '/rooms',
        safety: '/safety/events',
        materials: '/material-applications',
      }
      const response = await http.get(endpoints[module], { params })
      return normalizeBusinessPage(module, unwrapApiResponse(response.data))
    }

    return mockDelay(unwrapApiResponse(makeMockResponse(page(records[module] ?? []))))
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

export const memberCApi = {
  async iotRealtime(roomCode = 'LAB-B402'): Promise<IotRealtime> {
    if (!isMockMode('iot')) {
      const response = await http.get('/iot/realtime', { params: { roomCode } })
      return unwrapApiResponse(response.data)
    }

    return mockDelay(unwrapApiResponse(makeMockResponse(mockRealtime)))
  },
  async iotHistory(metric = 'voc'): Promise<TrendPoint[]> {
    if (!isMockMode('iot')) {
      const response = await http.get('/iot/history', { params: { metric, page: 1, size: 7 } })
      const result = unwrapApiResponse<PageResult<Record<string, any>>>(response.data)
      return result.records
        .slice()
        .reverse()
        .map((item) => ({
          label: String(item.collectedAt ?? '').slice(5, 10) || String(item.id),
          value: Number(item.value ?? 0),
        }))
    }

    return mockDelay(unwrapApiResponse(makeMockResponse(trend)))
  },
  async createIotReading(payload: SensorReadingPayload): Promise<Record<string, unknown>> {
    if (!isMockMode('iot')) {
      const response = await http.post('/iot/readings', payload)
      return unwrapApiResponse(response.data)
    }

    return mockDelay(unwrapApiResponse(makeMockResponse({ id: Date.now(), alarmFlag: false })))
  },
  async experimentTasks(): Promise<PageResult<ExperimentTask>> {
    if (!isMockMode('teaching')) {
      const response = await http.get('/experiment-tasks')
      return unwrapApiResponse(response.data)
    }

    return mockDelay(unwrapApiResponse(makeMockResponse(page(mockExperimentTasks))))
  },
  async experimentSubmissions(): Promise<PageResult<ExperimentSubmission>> {
    if (!isMockMode('teaching')) {
      const response = await http.get('/experiment-submissions')
      return unwrapApiResponse(response.data)
    }

    return mockDelay(unwrapApiResponse(makeMockResponse(page(mockExperimentSubmissions))))
  },
  async submitExperiment(payload: ExperimentSubmissionPayload): Promise<Record<string, unknown>> {
    if (!isMockMode('teaching')) {
      const response = await http.post('/experiment-submissions', payload)
      return unwrapApiResponse(response.data)
    }

    const task = mockExperimentTasks.find((item) => item.id === payload.taskId)
    const submission: ExperimentSubmission = {
      id: Date.now(),
      taskTitle: task?.title ?? '实验任务',
      studentName: '演示学生',
      content: payload.content,
      status: 'submitted',
      submittedAt: new Date().toLocaleString('zh-CN', { hour12: false }),
    }
    mockExperimentSubmissions.unshift(submission)
    return mockDelay(unwrapApiResponse(makeMockResponse({ id: submission.id, status: submission.status })))
  },
  async createSafetyEvent(payload: SafetyEventPayload): Promise<Record<string, unknown>> {
    if (!isMockMode('safety')) {
      const response = await http.post('/safety/events', payload)
      return unwrapApiResponse(response.data)
    }

    return mockDelay(unwrapApiResponse(makeMockResponse({ id: Date.now(), eventNo: `SE-${Date.now()}` })))
  },
  async createMaterialApplication(payload: MaterialApplicationPayload): Promise<Record<string, unknown>> {
    if (!isMockMode('materials')) {
      const response = await http.post('/material-applications', payload)
      return unwrapApiResponse(response.data)
    }

    return mockDelay(unwrapApiResponse(makeMockResponse({ id: Date.now(), applyNo: `MA-${Date.now()}` })))
  },
  async efficiencyOverview(): Promise<EfficiencyOverview> {
    if (!isMockMode('efficiency')) {
      const response = await http.get('/efficiency/overview')
      return unwrapApiResponse(response.data)
    }

    return mockDelay(
      unwrapApiResponse(
        makeMockResponse({
          snapshotDate: '2026-07-07',
          summary: {
            iotDeviceCount: 16,
            onlineIotDeviceCount: 14,
            openSafetyEventCount: 2,
            pendingMaterialApplyCount: 3,
            activeCourseCount: 5,
          },
          metrics: [],
        }),
      ),
    )
  },
  async efficiencyTrend(): Promise<TrendPoint[]> {
    if (!isMockMode('efficiency')) {
      const [equipmentResponse, roomResponse] = await Promise.all([http.get('/efficiency/equipment'), http.get('/efficiency/rooms')])
      const equipment = unwrapApiResponse<Record<string, number>>(equipmentResponse.data)
      const rooms = unwrapApiResponse<Record<string, number>>(roomResponse.data)
      return [
        { label: '设备可用', value: Number(equipment.availableCount ?? 0) },
        { label: '设备借用', value: Number(equipment.borrowedCount ?? 0) },
        { label: '维保中', value: Number(equipment.maintenanceCount ?? 0) },
        { label: '开放场地', value: Number(rooms.openRoomCount ?? 0) },
        { label: '预约总量', value: Number(rooms.reservationCount ?? 0) },
        { label: '待审批', value: Number(rooms.pendingReservationCount ?? 0) },
      ]
    }

    return mockDelay(unwrapApiResponse(makeMockResponse(trend)))
  },
}
