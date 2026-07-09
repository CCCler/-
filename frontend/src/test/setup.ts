import { config } from '@vue/test-utils'
import { beforeEach, vi } from 'vitest'

config.global.renderStubDefaultSlot = true

beforeEach(() => {
  vi.unstubAllEnvs()
})

if (typeof window !== 'undefined' && typeof window.localStorage?.getItem !== 'function') {
  const storage = new Map<string, string>()
  Object.defineProperty(window, 'localStorage', {
    value: {
      getItem: (key: string) => storage.get(key) ?? null,
      setItem: (key: string, value: string) => storage.set(key, value),
      removeItem: (key: string) => storage.delete(key),
      clear: () => storage.clear(),
    },
    configurable: true,
  })
}
