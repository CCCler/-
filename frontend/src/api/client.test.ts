import { afterEach, describe, expect, it, vi } from 'vitest'
import { ApiBusinessError, isMockMode, makeMockResponse, unwrapApiResponse } from './client'

vi.mock('axios', () => ({
  default: {
    create: vi.fn(() => ({
      get: vi.fn(),
      post: vi.fn(),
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
    const result = unwrapApiResponse(makeMockResponse({ value: 7 }))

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

  it('mock requests resolve asynchronously', async () => {
    vi.useFakeTimers()
    try {
      const { authApi } = await import('./modules')
      let settled = false
      const promise = authApi.login({ username: 'admin', password: 'demo' }).then((response) => {
        settled = true
        return response
      })

      await Promise.resolve()
      expect(settled).toBe(false)

      await vi.advanceTimersByTimeAsync(80)
      const response = await promise
      expect(response.user.username).toBe('admin')
    } finally {
      vi.useRealTimers()
    }
  })

  it('uses mock mode unless VITE_USE_MOCK is explicitly false or the module is enabled', () => {
    expect(isMockMode()).toBe(true)
    expect(isMockMode('equipment')).toBe(true)

    vi.stubEnv('VITE_USE_MOCK', 'false')

    expect(isMockMode()).toBe(false)
    expect(isMockMode('equipment')).toBe(false)
  })

  it('can switch a single module to the real api while other modules stay mocked', () => {
    vi.stubEnv('VITE_REAL_API_MODULES', 'auth,equipment')

    expect(isMockMode('auth')).toBe(false)
    expect(isMockMode('equipment')).toBe(false)
    expect(isMockMode('dashboard')).toBe(true)
  })

  it('calls the real login endpoint when mock mode is disabled', async () => {
    vi.stubEnv('VITE_USE_MOCK', 'false')
    const { authApi } = await import('./modules')
    const { http } = await import('./client')
    vi.mocked(http.post).mockResolvedValue({
      data: makeMockResponse({
        token: 'jwt-token',
        user: { id: 1, username: 'admin', realName: '系统管理员', userType: 'admin', dept: '计算机学院', status: 'enabled' },
        permissions: ['dashboard:view'],
        menus: [{ path: '/dashboard', title: '工作台', icon: 'DataBoard', permission: 'dashboard:view' }],
      }),
    })

    const result = await authApi.login({ username: 'admin', password: '123456' })

    expect(http.post).toHaveBeenCalledWith('/auth/login', { username: 'admin', password: '123456' })
    expect(result.token).toBe('jwt-token')
  })
})
