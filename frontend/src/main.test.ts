import { describe, expect, it, vi } from 'vitest'

const styleState = vi.hoisted(() => ({ themeLoaded: false }))
const appMock = {
  use: vi.fn(() => appMock),
  mount: vi.fn(),
}

vi.mock('vue', () => ({
  createApp: vi.fn(() => appMock),
}))

vi.mock('pinia', () => ({
  createPinia: vi.fn(() => 'pinia'),
}))

vi.mock('element-plus', () => ({
  default: 'element-plus',
}))

vi.mock('./router', () => ({
  default: 'router',
}))

vi.mock('./styles/theme.css', () => {
  styleState.themeLoaded = true
  return {}
})

describe('main bootstrap', () => {
  it('loads the visual theme and installs router before mounting the app', async () => {
    await import('./main')

    expect(styleState.themeLoaded).toBe(true)
    expect(appMock.use).toHaveBeenCalledWith('router')
    expect(appMock.mount).toHaveBeenCalledWith('#app')
  })
})
