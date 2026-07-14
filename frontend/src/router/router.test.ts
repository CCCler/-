import { createPinia, setActivePinia } from 'pinia'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import router from './index'

const apiMocks = vi.hoisted(() => ({
  me: vi.fn(),
}))

vi.mock('../api/modules', () => ({
  authApi: apiMocks,
}))

describe('router guard', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
    apiMocks.me.mockReset()
    apiMocks.me.mockResolvedValue({
      user: { id: 1, username: 'admin', realName: '管理员', userType: 'admin', dept: '实验中心', status: 'enabled' },
      permissions: ['system:view'],
      menus: [{ path: '/system', title: '系统管理', icon: 'Setting', permission: 'system:view' }],
    })
  })

  it('redirects unauthenticated protected routes to login', async () => {
    await router.replace('/dashboard')
    await router.isReady()

    expect(router.currentRoute.value.path).toBe('/login')
  }, 20000)

  it('restores permissions from persisted token before checking protected routes', async () => {
    localStorage.setItem('lab-platform-token', 'jwt-token')

    await router.replace('/system')
    await router.isReady()

    expect(router.currentRoute.value.path).toBe('/system')
  }, 20000)

  it('registers all Phase 9A teaching routes', () => {
    const paths = router.getRoutes().map((route) => route.path)

    expect(paths).toEqual(expect.arrayContaining([
      '/teaching/tasks',
      '/teaching/tasks/:id',
      '/teaching/submissions',
      '/teaching/reviews/:id',
      '/teaching/process/:id',
      '/teaching/dashboard',
      '/teaching/analytics',
    ]))
  })

  it('routes the teaching module entry to the new dashboard', () => {
    const teachingEntry = router.getRoutes().find((route) => route.path === '/teaching')

    expect(teachingEntry?.redirect).toBe('/teaching/dashboard')
  })

  it('does not register the retired teaching reservation page', () => {
    const reservationRoute = router.getRoutes().find((route) => route.path === '/teaching/reservations')

    expect(reservationRoute).toBeUndefined()
  })
})
