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
})
