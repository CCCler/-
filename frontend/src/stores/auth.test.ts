import { createPinia, setActivePinia } from 'pinia'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { useAuthStore } from './auth'

const apiMocks = vi.hoisted(() => ({
  login: vi.fn(),
  me: vi.fn(),
}))

vi.mock('../api/modules', () => ({
  authApi: apiMocks,
}))

const authResult = {
  token: 'jwt-token',
  user: { id: 1, username: 'admin', realName: '管理员', userType: 'admin', dept: '实验中心', status: 'enabled' },
  permissions: ['system:view'],
  menus: [{ path: '/system', title: '系统管理', icon: 'Setting', permission: 'system:view' }],
}

describe('auth store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
    apiMocks.login.mockReset()
    apiMocks.me.mockReset()
    apiMocks.login.mockResolvedValue(authResult)
    apiMocks.me.mockResolvedValue({ user: authResult.user, permissions: authResult.permissions, menus: authResult.menus })
  })

  it('stores token, user, permissions, and menus after login', async () => {
    const auth = useAuthStore()

    await auth.login({ username: 'admin', password: '123456' })

    expect(auth.token).toBe('jwt-token')
    expect(auth.user?.username).toBe('admin')
    expect(auth.permissions).toContain('system:view')
    expect(auth.menus.some((menu) => menu.path === '/system')).toBe(true)
  })

  it('clears session on logout', async () => {
    const auth = useAuthStore()
    await auth.login({ username: 'admin', password: '123456' })

    auth.logout()

    expect(auth.token).toBe('')
    expect(auth.user).toBeNull()
  })

  it('restores user, permissions, and menus from a persisted real token', async () => {
    localStorage.setItem('lab-platform-token', 'jwt-token')
    const auth = useAuthStore()

    await auth.restoreSession()

    expect(apiMocks.me).toHaveBeenCalled()
    expect(auth.user?.username).toBe('admin')
    expect(auth.permissions).toContain('system:view')
    expect(auth.menus.some((menu) => menu.path === '/system')).toBe(true)
  })
})
