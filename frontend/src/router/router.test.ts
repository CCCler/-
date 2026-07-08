import { createPinia, setActivePinia } from 'pinia'
import { beforeEach, describe, expect, it } from 'vitest'
import router from './index'

describe('router guard', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
  })

  it('redirects unauthenticated protected routes to login', async () => {
    await router.replace('/dashboard')
    await router.isReady()

    expect(router.currentRoute.value.path).toBe('/login')
  }, 10000)

  it('restores permissions from persisted token before checking protected routes', async () => {
    localStorage.setItem('lab-platform-token', 'mock-token-admin')

    await router.replace('/system')
    await router.isReady()

    expect(router.currentRoute.value.path).toBe('/system')
  }, 10000)
})
