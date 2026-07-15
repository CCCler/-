import { createPinia, setActivePinia } from 'pinia'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import router from './index'

const apiMocks = vi.hoisted(() => ({
  me: vi.fn(),
  qualification: vi.fn(),
}))

vi.mock('../api/modules', () => ({
  authApi: apiMocks,
  extensionApi: { safetyTrainingQualification: apiMocks.qualification },
}))

describe('router guard', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
    apiMocks.me.mockReset()
    apiMocks.qualification.mockReset()
    apiMocks.qualification.mockResolvedValue({ qualified: false })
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

  it('registers important notices as a separate dashboard-authorized page', () => {
    const noticeRoute = router.getRoutes().find((route) => route.path === '/notices')

    expect(noticeRoute?.meta.title).toBe('重要通知')
    expect(noticeRoute?.meta.permission).toBe('dashboard:view')
  })

  it('allows an unqualified student to view important notices', async () => {
    localStorage.setItem('lab-platform-token', 'student-jwt-token')
    apiMocks.me.mockResolvedValue({
      user: { id: 23, username: 'student23', realName: '学生', userType: 'student', status: 'enabled' },
      roles: ['ROLE_STUDENT'],
      permissions: ['dashboard:view'],
      menus: [{ path: '/dashboard', title: '工作台', icon: 'DataBoard', permission: 'dashboard:view' }],
    })

    await router.replace('/notices')

    expect(router.currentRoute.value.path).toBe('/notices')
    expect(apiMocks.qualification).not.toHaveBeenCalled()
  })

  it('does not register the retired teaching reservation page', () => {
    const reservationRoute = router.getRoutes().find((route) => route.path === '/teaching/reservations')

    expect(reservationRoute).toBeUndefined()
  })
})
