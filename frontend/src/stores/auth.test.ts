import { createPinia, setActivePinia } from 'pinia'
import { beforeEach, describe, expect, it } from 'vitest'
import { useAuthStore } from './auth'

describe('auth store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
  })

  it('stores token, user, permissions, and menus after login', async () => {
    const auth = useAuthStore()

    await auth.login({ username: 'admin', password: 'demo' })

    expect(auth.token).toContain('mock-token-admin')
    expect(auth.user?.username).toBe('admin')
    expect(auth.permissions).toContain('system:view')
    expect(auth.menus.some((menu) => menu.path === '/system')).toBe(true)
  })

  it('clears session on logout', async () => {
    const auth = useAuthStore()
    await auth.login({ username: 'admin', password: 'demo' })

    auth.logout()

    expect(auth.token).toBe('')
    expect(auth.user).toBeNull()
  })

  it('restores user, permissions, and menus from a persisted mock token', async () => {
    localStorage.setItem('lab-platform-token', 'mock-token-admin')
    const auth = useAuthStore()

    await auth.restoreSession()

    expect(auth.user?.username).toBe('admin')
    expect(auth.permissions).toContain('system:view')
    expect(auth.menus.some((menu) => menu.path === '/system')).toBe(true)
  })
})
