import { afterEach, describe, expect, it, vi } from 'vitest'
import { ApiBusinessError, makeApiResponse, unwrapApiResponse } from './client'

vi.mock('axios', () => ({
  default: {
    create: vi.fn(() => ({
      get: vi.fn(),
      post: vi.fn(),
      put: vi.fn(),
      interceptors: {
        request: {
          use: vi.fn(),
        },
        response: {
          use: vi.fn(),
        },
      },
    })),
  },
}))

afterEach(() => {
  vi.unstubAllEnvs()
  vi.resetModules()
})

describe('api client helpers', () => {
  it('unwraps successful standard responses', () => {
    const result = unwrapApiResponse(makeApiResponse({ value: 7 }))

    expect(result).toEqual({ value: 7 })
  })

  it('throws business errors with message and traceId', () => {
    expect(() =>
      unwrapApiResponse({
        code: 403,
        message: 'No permission',
        data: null,
        traceId: 'trace-403',
      }),
    ).toThrow(ApiBusinessError)
  })

  it('calls the real login endpoint', async () => {
    const { authApi } = await import('./modules')
    const { http } = await import('./client')
    vi.mocked(http.post).mockResolvedValue({
      data: makeApiResponse({
        token: 'jwt-token',
        user: { id: 1, username: 'admin', realName: '管理员', userType: 'admin', dept: '计算机学院', status: 'enabled' },
        permissions: ['dashboard:view'],
        menus: [{ path: '/dashboard', title: '工作台', icon: 'DataBoard', permission: 'dashboard:view' }],
      }),
    })

    const result = await authApi.login({ username: 'admin', password: '123456' })

    expect(http.post).toHaveBeenCalledWith('/auth/login', { username: 'admin', password: '123456' })
    expect(result.token).toBe('jwt-token')
  })

  it('normalizes a face verification response before storing session state', async () => {
    const { faceAuthApi } = await import('./faceAuth')
    const { http } = await import('./client')
    vi.mocked(http.post).mockResolvedValue({
      data: makeApiResponse({
        token: 'face-jwt',
        user: { id: 1, username: 'admin', realName: '管理员', userType: 'admin', status: 'enabled' },
        roles: ['ROLE_ADMIN'],
        permissions: ['dashboard:view'],
        faceVerified: true,
      }),
    })

    const result = await faceAuthApi.verify('face-ticket', [new Blob(['frame'], { type: 'image/jpeg' })])

    expect(result.token).toBe('face-jwt')
    expect(result.menus).toEqual([])
    expect(result.user.roles).toEqual(['ROLE_ADMIN'])
  })

  it('calls the real register endpoint when auth uses real API mode', async () => {
    const { authApi } = await import('./modules')
    const { http } = await import('./client')
    const payload = {
      username: 'zhangsan',
      password: '123456',
      confirmPassword: '123456',
      realName: '张三',
      phone: '13800000000',
      email: 'zhangsan@example.com',
    }
    vi.mocked(http.post).mockResolvedValue({
      data: makeApiResponse({ id: 10, username: 'zhangsan', realName: '张三', role: 'student', status: 'enabled' }),
    })

    const result = await authApi.register(payload)

    expect(http.post).toHaveBeenCalledWith('/auth/register', payload)
    expect(result.status).toBe('enabled')
  })

  it('calls the ai chat endpoint with page context', async () => {
    const { aiApi } = await import('./modules')
    const { http } = await import('./client')
    const payload = {
      message: '解释当前设备状态',
      history: [{ role: 'assistant' as const, content: '我先看当前页面。' }],
      pageContext: { route: '/equipment', title: '设备管理', module: 'equipment' },
    }
    vi.mocked(http.post).mockResolvedValue({
      data: makeApiResponse({ content: '设备状态正常。', model: 'deepseek-v4-flash' }),
    })

    const result = await aiApi.chat(payload)

    expect(http.post).toHaveBeenCalledWith('/ai/chat', payload)
    expect(result.content).toBe('设备状态正常。')
  })

  it('maps member A system module requests to real backend endpoints', async () => {
    const { systemApi } = await import('./modules')
    const { http } = await import('./client')
    vi.mocked(http.get).mockResolvedValue({ data: makeApiResponse([]) })
    vi.mocked(http.post).mockResolvedValue({ data: makeApiResponse({ id: 9, username: 'teacher_new' }) })

    await systemApi.users()
    await systemApi.createUser({
      username: 'teacher_new',
      realName: '新教师',
      dept: '实验中心',
      userType: 'teacher',
    })
    await systemApi.roles()
    await systemApi.permissions()
    await systemApi.apiLogs()
    await systemApi.health()

    expect(http.get).toHaveBeenCalledWith('/users')
    expect(http.post).toHaveBeenCalledWith('/users', {
      username: 'teacher_new',
      realName: '新教师',
      dept: '实验中心',
      userType: 'teacher',
    })
    expect(http.get).toHaveBeenCalledWith('/roles')
    expect(http.get).toHaveBeenCalledWith('/permissions')
    expect(http.get).toHaveBeenCalledWith('/api-logs')
    expect(http.get).toHaveBeenCalledWith('/system/health')
  })

  it('maps member C display modules to real backend endpoints', async () => {
    const { efficiencyApi, iotApi, teachingApi } = await import('./modules')
    const { http } = await import('./client')
    vi.mocked(http.get).mockResolvedValue({ data: makeApiResponse({ records: [], total: 0, page: 1, size: 10, metrics: [], summary: {} }) })

    await iotApi.devices()
    await iotApi.realtime()
    await iotApi.history()
    await teachingApi.courses()
    await teachingApi.experimentTasks()
    await efficiencyApi.overview()
    await efficiencyApi.equipment()
    await efficiencyApi.rooms()

    expect(http.get).toHaveBeenCalledWith('/iot/devices')
    expect(http.get).toHaveBeenCalledWith('/iot/realtime')
    expect(http.get).toHaveBeenCalledWith('/iot/history', { params: { metric: 'voc', page: 1, size: 7 } })
    expect(http.get).toHaveBeenCalledWith('/courses')
    expect(http.get).toHaveBeenCalledWith('/experiment-tasks')
    expect(http.get).toHaveBeenCalledWith('/efficiency/overview')
    expect(http.get).toHaveBeenCalledWith('/efficiency/equipment')
    expect(http.get).toHaveBeenCalledWith('/efficiency/rooms')
  })

  it('maps P1 material approval and report export to real backend endpoints', async () => {
    const { memberCApi } = await import('./modules')
    const { http } = await import('./client')
    vi.mocked(http.put).mockResolvedValue({ data: makeApiResponse({ id: 11, status: 'approved' }) })
    vi.mocked(http.post).mockResolvedValue({ data: makeApiResponse({ exportNo: 'RP-001', status: 'finished' }) })

    await memberCApi.approveMaterialApplication(11, { status: 'approved', comment: 'ok' })
    await memberCApi.exportReport({ reportType: 'efficiency', period: 'daily', date: '2026-07-09' })

    expect(http.put).toHaveBeenCalledWith('/material-applications/11/approve', { status: 'approved', comment: 'ok' })
    expect(http.post).toHaveBeenCalledWith('/reports/export', {
      reportType: 'efficiency',
      period: 'daily',
      date: '2026-07-09',
    })
  })

  it('maps all equipment QR workflow methods to real backend endpoints', async () => {
    vi.stubGlobal('URL', { createObjectURL: vi.fn(() => 'blob:qrcode') })
    const { equipmentApi } = await import('./modules')
    const { http } = await import('./client')
    vi.mocked(http.get)
      .mockResolvedValueOnce({ data: new Blob(['png']) })
      .mockResolvedValueOnce({
        data: makeApiResponse({
          id: 1,
          name: 'AI训练服务器',
          assetNo: 'GPU-001',
          type: '服务器',
          roomName: 'A302',
          status: 'available',
          manager: '张老师',
        }),
      })
      .mockResolvedValueOnce({
        data: makeApiResponse([
          { id: 8, maintenanceNo: 'MR-001', faultDesc: 'Power indicator abnormal', status: 'processing' },
        ]),
      })
    vi.mocked(http.post)
      .mockResolvedValueOnce({ data: makeApiResponse({ maintenanceNo: 'MR-002', status: 'pending' }) })
      .mockResolvedValueOnce({ data: makeApiResponse({ borrowNo: 'BR-001', status: 'pending' }) })

    await equipmentApi.generateQRCode(1)
    await equipmentApi.scanEquipment('token-001')
    await equipmentApi.maintenanceHistory(1)
    await equipmentApi.createRepair(1, { faultDesc: 'Power indicator abnormal', priority: 'normal' })
    await equipmentApi.createBorrow({
      equipmentId: 1,
      startTime: '2026-07-12T09:00:00',
      endTime: '2026-07-12T11:00:00',
      purpose: '课程实验',
    })

    expect(http.get).toHaveBeenCalledWith('/equipment/1/qrcode', { responseType: 'blob' })
    expect(http.get).toHaveBeenCalledWith('/equipment/scan/token-001')
    expect(http.get).toHaveBeenCalledWith('/equipment/1/maintenance-history')
    expect(http.post).toHaveBeenCalledWith('/equipment/1/repair', {
      faultDesc: 'Power indicator abnormal',
      priority: 'normal',
    })
    expect(http.post).toHaveBeenCalledWith('/equipment/borrow', {
      equipmentId: 1,
      startTime: '2026-07-12T09:00:00',
      endTime: '2026-07-12T11:00:00',
      purpose: '课程实验',
    })
  })

  it('maps extension API methods to specification endpoints', async () => {
    const { extensionApi } = await import('./modules')
    const { http } = await import('./client')
    vi.mocked(http.get).mockResolvedValue({ data: makeApiResponse([]) })
    vi.mocked(http.post).mockResolvedValue({ data: makeApiResponse({ id: 1 }) })
    vi.mocked(http.put).mockResolvedValue({ data: makeApiResponse({ id: 1, status: 'approved' }) })

    await extensionApi.createSample({ sampleName: '传感器封装材料样品' })
    await extensionApi.createInspectionApplication({ sampleNo: 'SMP-2026-001' })
    await extensionApi.assignInspectionTask({ taskNo: 'IT-2026-003', assigneeId: 7, scheduleDate: '2026-07-12' })
    await extensionApi.createInspectionReport({ sampleNo: 'SMP-2026-001' })
    await extensionApi.createElnNotebook({ title: '物联网实验记录本' })
    await extensionApi.createElnEntry({ title: '物联网传感器采集实验记录' })
    await extensionApi.createElnReview({ entryNo: 'ELN-2026-001' })
    await extensionApi.elnVersions('ELN-2026-001')
    await extensionApi.createResearchProject({ projectName: '智慧实验室环境感知研究' })
    await extensionApi.createResearchActivity({ activityName: '阶段成果研讨会' })
    await extensionApi.approveResearchActivity(9, { status: 'approved' })
    await extensionApi.createResearchOutput({ title: '环境感知阶段报告' })
    await extensionApi.researchProjects()
    await extensionApi.researchActivities()
    await extensionApi.researchMinutes()
    await extensionApi.researchOutputs()
    await extensionApi.createResearchMinutes({ activityId: 9, title: '阶段结论', content: '确认后续验证安排' })
    await extensionApi.panoramas()
    await extensionApi.createPanoramaHotspot(2, { name: '教师演示工作站' })
    await extensionApi.panoramaScene(2)
    await extensionApi.createVisitLog({ sceneNo: 'PANO-2026-001' })
    await extensionApi.openAuthToken({ clientId: 'client-lab-iot', clientSecret: 'secret' })
    await extensionApi.openLabs()
    await extensionApi.openIotReadings({ deviceCode: 'IOT-001', metric: 'temperature', value: 24.6, unit: '℃' })
    await extensionApi.apiLogs()
    await extensionApi.systemHealth()
    await extensionApi.systemLogs()
    await extensionApi.createSystemBackup({ backupType: 'mysql', filePath: '/backup/lab_management.sql' })
    await extensionApi.systemBackups()
    await extensionApi.systemNodes()

    expect(http.post).toHaveBeenCalledWith('/samples', { sampleName: '传感器封装材料样品' })
    expect(http.post).toHaveBeenCalledWith('/inspection-applications', { sampleNo: 'SMP-2026-001' })
    expect(http.put).toHaveBeenCalledWith('/inspection-tasks/assign', { taskNo: 'IT-2026-003', assigneeId: 7, scheduleDate: '2026-07-12' })
    expect(http.post).toHaveBeenCalledWith('/inspection-reports', { sampleNo: 'SMP-2026-001' })
    expect(http.post).toHaveBeenCalledWith('/eln/notebooks', { title: '物联网实验记录本' })
    expect(http.post).toHaveBeenCalledWith('/eln/entries', { title: '物联网传感器采集实验记录' })
    expect(http.post).toHaveBeenCalledWith('/eln/reviews', { entryNo: 'ELN-2026-001' })
    expect(http.get).toHaveBeenCalledWith('/eln/entries/ELN-2026-001/versions')
    expect(http.post).toHaveBeenCalledWith('/research/projects', { projectName: '智慧实验室环境感知研究' })
    expect(http.post).toHaveBeenCalledWith('/research/activities', { activityName: '阶段成果研讨会' })
    expect(http.put).toHaveBeenCalledWith('/research/activities/9/approve', { status: 'approved' })
    expect(http.post).toHaveBeenCalledWith('/research/outputs', { title: '环境感知阶段报告' })
    expect(http.get).toHaveBeenCalledWith('/research/projects')
    expect(http.get).toHaveBeenCalledWith('/research/activities')
    expect(http.get).toHaveBeenCalledWith('/research/minutes')
    expect(http.get).toHaveBeenCalledWith('/research/outputs')
    expect(http.post).toHaveBeenCalledWith('/research/minutes', { activityId: 9, title: '阶段结论', content: '确认后续验证安排' })
    expect(http.get).toHaveBeenCalledWith('/panoramas')
    expect(http.post).toHaveBeenCalledWith('/panoramas/2/hotspots', { name: '教师演示工作站' })
    expect(http.get).toHaveBeenCalledWith('/panoramas/2/scene')
    expect(http.post).toHaveBeenCalledWith('/visit-logs', { sceneNo: 'PANO-2026-001' })
    expect(http.post).toHaveBeenCalledWith('/open/auth/token', { clientId: 'client-lab-iot', clientSecret: 'secret' })
    expect(http.get).toHaveBeenCalledWith('/open/labs')
    expect(http.post).toHaveBeenCalledWith('/open/iot/readings', { deviceCode: 'IOT-001', metric: 'temperature', value: 24.6, unit: '℃' })
    expect(http.get).toHaveBeenCalledWith('/api-logs')
    expect(http.get).toHaveBeenCalledWith('/system/health')
    expect(http.get).toHaveBeenCalledWith('/system/logs')
    expect(http.post).toHaveBeenCalledWith('/system/backups', { backupType: 'mysql', filePath: '/backup/lab_management.sql' })
    expect(http.get).toHaveBeenCalledWith('/system/backups')
    expect(http.get).toHaveBeenCalledWith('/system/nodes')
  })
})
