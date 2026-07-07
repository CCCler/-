import { describe, expect, it, vi } from 'vitest'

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

describe('main bootstrap', () => {
  it('installs router before mounting the app', async () => {
    await import('./main')

    expect(appMock.use).toHaveBeenCalledWith('router')
    expect(appMock.mount).toHaveBeenCalledWith('#app')
  })
})
