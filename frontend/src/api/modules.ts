import type {
  AiChatRequest,
  AiChatResponse,
  AiCapabilityResponse,
  AiActionPreview,
  AiActionPreviewRequest,
  AiWorkflow,
  ApprovalPayload,
  BorrowPayload,
  BusinessRecord,
  CurrentUser,
  EfficiencyOverview,
  EquipmentMaintenanceHistory,
  EquipmentRepairPayload,
  EquipmentRepairResult,
  EquipmentScanInfo,
  ExperimentSubmission,
  ExperimentSubmissionPayload,
  ExperimentTask,
  IotRealtime,
  LoginRequest,
  LoginResult,
  MaintenancePayload,
  MaterialApplicationPayload,
  Metric,
  NoticeItem,
  PageResult,
  RegisterPayload,
  RegisterResult,
  ReservationPayload,
  ReportExportPayload,
  SafetyEventPayload,
  SensorReadingPayload,
  TrendPoint,
} from '../types/api'
import type {
  ApiClient,
  ApiLog,
  ApiToken,
  BackupRecord,
  DataDictionary,
  DeployConfig,
  ElnEntry,
  ElnNotebook,
  ElnReview,
  ElnVersion,
  ExtensionModuleOverview,
  InspectionApplication,
  InspectionReport,
  InspectionTask,
  PanoramaHotspot,
  PanoramaScene,
  ResearchActivity,
  ResearchActivityCreatePayload,
  ResearchMinutes,
  ResearchMinutesCreatePayload,
  ResearchOutput,
  ResearchOutputCreatePayload,
  ResearchProject,
  ResearchProjectOption,
  ResearchProjectCreatePayload,
  SampleRecord,
  ServerNode,
  SystemLog,
  VisitLog,
} from '../types/api'
import { http, unwrapApiResponse } from './client'

type BusinessModule = 'equipment' | 'rooms' | 'safety' | 'materials'

export const aiApi = {
  async chat(payload: AiChatRequest): Promise<AiChatResponse> {
    const response = await http.post('/ai/chat', payload)
    return unwrapApiResponse(response.data)
  },
  async capabilities(): Promise<AiCapabilityResponse> {
    const response = await http.get('/ai/capabilities')
    return unwrapApiResponse(response.data)
  },
  async previewAction(payload: AiActionPreviewRequest): Promise<AiActionPreview> {
    const response = await http.post('/ai/actions/preview', payload)
    return unwrapApiResponse(response.data)
  },
  async confirmAction(id: number): Promise<AiActionPreview> {
    const response = await http.post(`/ai/actions/${id}/confirm`)
    return unwrapApiResponse(response.data)
  },
  async cancelAction(id: number): Promise<{ id: number; status: string }> {
    const response = await http.post(`/ai/actions/${id}/cancel`)
    return unwrapApiResponse(response.data)
  },
  async workflows(): Promise<Array<Pick<AiWorkflow, 'id' | 'workflowNo' | 'title' | 'status' | 'currentStep'>>> {
    const response = await http.get('/ai/workflows')
    return unwrapApiResponse(response.data)
  },
  async createWorkflow(payload: { title: string; input?: Record<string, unknown> }): Promise<AiWorkflow> {
    const response = await http.post('/ai/workflows', payload)
    return unwrapApiResponse(response.data)
  },
  async workflow(id: number): Promise<AiWorkflow> {
    const response = await http.get(`/ai/workflows/${id}`)
    return unwrapApiResponse(response.data)
  },
  async confirmSafety(id: number): Promise<AiWorkflow> {
    const response = await http.post(`/ai/workflows/${id}/safety-check`, { confirmedSafe: true })
    return unwrapApiResponse(response.data)
  },
  async cancelWorkflow(id: number): Promise<{ id: number; status: string }> {
    const response = await http.post(`/ai/workflows/${id}/cancel`)
    return unwrapApiResponse(response.data)
  },
}

function normalizeUser(user: Partial<CurrentUser>): CurrentUser {
  return {
    id: user.id ?? 0,
    username: user.username ?? '',
    realName: user.realName ?? user.username ?? '',
    userType: user.userType ?? 'admin',
    dept: user.dept ?? '',
    status: user.status ?? 'enabled',
    roles: user.roles ?? [],
  }
}

export function normalizeLoginResult(result: LoginResult): LoginResult {
  const roles = result.roles ?? result.user?.roles ?? []
  return {
    ...result,
    roles,
    user: normalizeUser({ ...result.user, roles }),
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

export const extensionApi = {
  async modules(): Promise<ExtensionModuleOverview[]> {
    const response = await http.get('/extensions/modules')
    return unwrapApiResponse(response.data)
  },
  async samples(): Promise<SampleRecord[]> {
    const response = await http.get('/samples')
    return unwrapApiResponse(response.data)
  },
  async createSample(payload: Partial<SampleRecord>): Promise<SampleRecord> {
    const response = await http.post('/samples', payload)
    return unwrapApiResponse(response.data)
  },
  async deleteSample(sampleNo: string): Promise<void> {
    await http.delete('/samples/' + encodeURIComponent(sampleNo))
  },
  async inspectionApplications(): Promise<InspectionApplication[]> {
    const response = await http.get('/inspection-applications')
    return unwrapApiResponse(response.data)
  },
  async createInspectionApplication(payload: Partial<InspectionApplication>): Promise<InspectionApplication> {
    const response = await http.post('/inspection-applications', payload)
    return unwrapApiResponse(response.data)
  },
  async inspectionTasks(): Promise<InspectionTask[]> {
    const response = await http.get('/inspection-tasks')
    return unwrapApiResponse(response.data)
  },
  async assignInspectionTask(payload: Record<string, unknown>): Promise<InspectionTask> {
    const response = await http.put('/inspection-tasks/assign', payload)
    return unwrapApiResponse(response.data)
  },
  async inspectionReports(): Promise<InspectionReport[]> {
    const response = await http.get('/inspection-reports')
    return unwrapApiResponse(response.data)
  },
  async createInspectionReport(payload: Partial<InspectionReport>): Promise<InspectionReport> {
    const response = await http.post('/inspection-reports', payload)
    return unwrapApiResponse(response.data)
  },
  async elnNotebooks(): Promise<ElnNotebook[]> {
    const response = await http.get('/eln/notebooks')
    return unwrapApiResponse(response.data)
  },
  async createElnNotebook(payload: Partial<ElnNotebook>): Promise<ElnNotebook> {
    const response = await http.post('/eln/notebooks', payload)
    return unwrapApiResponse(response.data)
  },
  async elnEntries(): Promise<ElnEntry[]> {
    const response = await http.get('/eln/entries')
    return unwrapApiResponse(response.data)
  },
  async createElnEntry(payload: Partial<ElnEntry>): Promise<ElnEntry> {
    const response = await http.post('/eln/entries', payload)
    return unwrapApiResponse(response.data)
  },
  async createElnReview(payload: Partial<ElnReview>): Promise<ElnReview> {
    const response = await http.post('/eln/reviews', payload)
    return unwrapApiResponse(response.data)
  },
  async elnVersions(entryNo: string): Promise<Record<string, unknown>> {
    const response = await http.get(`/eln/entries/${encodeURIComponent(entryNo)}/versions`)
    return unwrapApiResponse(response.data)
  },
  async researchProjects(): Promise<ResearchProject[]> {
    const response = await http.get('/research/projects')
    return unwrapApiResponse(response.data)
  },
  async researchProjectOptions(): Promise<ResearchProjectOption[]> {
    const response = await http.get('/research/project-options')
    return unwrapApiResponse(response.data)
  },
  async createResearchProject(payload: ResearchProjectCreatePayload): Promise<ResearchProject> {
    const response = await http.post('/research/projects', payload)
    return unwrapApiResponse(response.data)
  },
  async researchActivities(): Promise<ResearchActivity[]> {
    const response = await http.get('/research/activities')
    return unwrapApiResponse(response.data)
  },
  async createResearchActivity(payload: Partial<ResearchActivityCreatePayload>): Promise<ResearchActivity> {
    const response = await http.post('/research/activities', payload)
    return unwrapApiResponse(response.data)
  },
  async approveResearchActivity(id: number, payload: ApprovalPayload): Promise<ResearchActivity> {
    const response = await http.put(`/research/activities/${id}/approve`, payload)
    return unwrapApiResponse(response.data)
  },
  async researchOutputs(): Promise<ResearchOutput[]> {
    const response = await http.get('/research/outputs')
    return unwrapApiResponse(response.data)
  },
  async createResearchOutput(payload: Partial<ResearchOutputCreatePayload>): Promise<ResearchOutput> {
    const response = await http.post('/research/outputs', payload)
    return unwrapApiResponse(response.data)
  },
  async researchMinutes(): Promise<ResearchMinutes[]> {
    const response = await http.get('/research/minutes')
    return unwrapApiResponse(response.data)
  },
  async createResearchMinutes(payload: ResearchMinutesCreatePayload): Promise<ResearchMinutes> {
    const response = await http.post('/research/minutes', payload)
    return unwrapApiResponse(response.data)
  },
  async panoramas(): Promise<PanoramaScene[]> {
    const response = await http.get('/panoramas')
    return unwrapApiResponse(response.data)
  },
  async createPanoramaHotspot(id: number, payload: Partial<PanoramaHotspot>): Promise<PanoramaHotspot> {
    const response = await http.post(`/panoramas/${id}/hotspots`, payload)
    return unwrapApiResponse(response.data)
  },
  async panoramaScene(id: number): Promise<PanoramaScene & { hotspots: PanoramaHotspot[] }> {
    const response = await http.get(`/panoramas/${id}/scene`)
    return unwrapApiResponse(response.data)
  },
  async createVisitLog(payload: Partial<VisitLog>): Promise<VisitLog> {
    const response = await http.post('/visit-logs', payload)
    return unwrapApiResponse(response.data)
  },
  async openAuthToken(payload: Record<string, string>): Promise<ApiToken> {
    const response = await http.post('/open/auth/token', payload)
    return unwrapApiResponse(response.data)
  },
  async openLabs(openToken?: string): Promise<Record<string, unknown>[]> {
    const response = openToken
      ? await http.get('/open/labs', { headers: { Authorization: `Bearer ${openToken}` } })
      : await http.get('/open/labs')
    return unwrapApiResponse(response.data)
  },
  async openIotReadings(payload: SensorReadingPayload, openToken?: string): Promise<Record<string, unknown>> {
    const response = openToken
      ? await http.post('/open/iot/readings', payload, { headers: { Authorization: `Bearer ${openToken}` } })
      : await http.post('/open/iot/readings', payload)
    return unwrapApiResponse(response.data)
  },
  async apiLogs(): Promise<ApiLog[]> {
    const response = await http.get('/api-logs')
    return unwrapApiResponse(response.data)
  },
  async apiClients(): Promise<ApiClient[]> {
    const response = await http.get('/api-clients')
    return unwrapApiResponse(response.data)
  },
  async dataDictionaries(): Promise<DataDictionary[]> {
    const response = await http.get('/data-dictionaries')
    return unwrapApiResponse(response.data)
  },
  async systemHealth(): Promise<Record<string, unknown>> {
    const response = await http.get('/system/health')
    return unwrapApiResponse(response.data)
  },
  async systemLogs(): Promise<SystemLog[]> {
    const response = await http.get('/system/logs')
    return unwrapApiResponse(response.data)
  },
  async createSystemBackup(payload: { backupType: string; filePath: string }): Promise<BackupRecord> {
    const response = await http.post('/system/backups', payload)
    return unwrapApiResponse(response.data)
  },
  async systemBackups(): Promise<BackupRecord[]> {
    const response = await http.get('/system/backups')
    return unwrapApiResponse(response.data)
  },
  async systemNodes(): Promise<ServerNode[]> {
    const response = await http.get('/system/nodes')
    return unwrapApiResponse(response.data)
  },
  async dutyAreas(): Promise<Record<string, unknown>[]> {
    return unwrapApiResponse((await http.get('/duty/areas')).data)
  },
  async dutySchedules(): Promise<Record<string, unknown>[]> {
    return unwrapApiResponse((await http.get('/duty/schedules')).data)
  },
  async createDutySchedule(payload: Record<string, unknown>): Promise<Record<string, unknown>> {
    return unwrapApiResponse((await http.post('/duty/schedules', payload)).data)
  },
  async dutyCheckins(): Promise<Record<string, unknown>[]> {
    return unwrapApiResponse((await http.get('/duty/checkins')).data)
  },
  async createDutyCheckin(payload: Record<string, unknown>): Promise<Record<string, unknown>> {
    return unwrapApiResponse((await http.post('/duty/checkins', payload)).data)
  },
  async uploadDutyPhoto(file: File): Promise<{ photoUrl: string }> {
    const form = new FormData(); form.append('file', file)
    return unwrapApiResponse((await http.post('/duty/photos', form)).data)
  },
  async hygieneScores(): Promise<Record<string, unknown>[]> {
    return unwrapApiResponse((await http.get('/hygiene/scores')).data)
  },
  async createHygieneScore(payload: Record<string, unknown>): Promise<Record<string, unknown>> {
    return unwrapApiResponse((await http.post('/hygiene/scores', payload)).data)
  },
  async hygieneRectifications(): Promise<Record<string, unknown>[]> {
    return unwrapApiResponse((await http.get('/hygiene/rectifications')).data)
  },
  async safetyTrainingMaterials(): Promise<Record<string, unknown>[]> {
    return unwrapApiResponse((await http.get('/safety-training/materials')).data)
  },
  async safetyTrainingRecords(): Promise<Record<string, unknown>[]> {
    return unwrapApiResponse((await http.get('/safety-training/records')).data)
  },
  async safetyTrainingSummary(): Promise<Record<string, unknown>> {
    return unwrapApiResponse((await http.get('/safety-training/summary')).data)
  },
  async safetyTrainingQualification(): Promise<Record<string, unknown>> {
    return unwrapApiResponse((await http.get('/safety-training/qualification')).data)
  },
  async recordSafetyTrainingProgress(payload: Record<string, unknown>): Promise<Record<string, unknown>> {
    return unwrapApiResponse((await http.post('/safety-training/progress', payload)).data)
  },
  async createSafetyTrainingMaterial(payload: Record<string, unknown>): Promise<Record<string, unknown>> {
    return unwrapApiResponse((await http.post('/safety-training/materials', payload)).data)
  },
  async confirmSafetyTraining(payload: Record<string, unknown>): Promise<Record<string, unknown>> {
    return unwrapApiResponse((await http.post('/safety-training/confirm', payload)).data)
  },
}

export const authApi = {
  async login(request: LoginRequest): Promise<LoginResult> {
    const response = await http.post('/auth/login', request)
    return normalizeLoginResult(unwrapApiResponse(response.data))
  },
  async register(payload: RegisterPayload): Promise<RegisterResult> {
    const response = await http.post('/auth/register', payload)
    return unwrapApiResponse(response.data)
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

export const equipmentApi = {
  async generateQRCode(id: number): Promise<string> {
    const response = await http.get(`/equipment/${id}/qrcode`, { responseType: 'blob' })
    return URL.createObjectURL(response.data)
  },
  async scanEquipment(token: string): Promise<EquipmentScanInfo> {
    const response = await http.get(`/equipment/scan/${token}`)
    return unwrapApiResponse(response.data)
  },
  async maintenanceHistory(id: number): Promise<EquipmentMaintenanceHistory[]> {
    const response = await http.get(`/equipment/${id}/maintenance-history`)
    return unwrapApiResponse(response.data)
  },
  async createRepair(id: number, payload: EquipmentRepairPayload): Promise<EquipmentRepairResult> {
    const response = await http.post(`/equipment/${id}/repair`, payload)
    return unwrapApiResponse(response.data)
  },
  async createBorrow(payload: BorrowPayload): Promise<Record<string, unknown>> {
    const response = await http.post('/equipment/borrow', payload)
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
  async roomCalendar(id: number): Promise<Record<string, unknown>[]> {
    const response = await http.get(`/rooms/${id}/calendar`)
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

export const noticeApi = {
  async list(): Promise<NoticeItem[]> {
    return unwrapApiResponse((await http.get('/notices')).data)
  },
  async unreadCount(): Promise<number> {
    const result = unwrapApiResponse<{ count: number }>((await http.get('/notices/unread-count')).data)
    return Number(result.count ?? 0)
  },
  async markRead(id: number): Promise<void> {
    await http.put(`/notices/${id}/read`)
  },
  async markAllRead(): Promise<void> {
    await http.put('/notices/read-all')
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
