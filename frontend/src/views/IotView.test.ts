import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import IotView from './IotView.vue'

describe('IotView', () => {
  beforeEach(() => {
    vi.stubEnv('VITE_USE_MOCK', 'true')
    vi.stubEnv('VITE_REAL_API_MODULES', '')
  })

  it('renders realtime monitoring metrics', async () => {
    vi.useFakeTimers()
    const wrapper = mount(IotView, {
      global: {
        directives: {
          loading: {},
        },
        stubs: {
          TrendChart: true,
          ElButton: true,
          ElOption: true,
          ElSelect: true,
        },
      },
    })

    await vi.advanceTimersByTimeAsync(80)
    await flushPromises()

    expect(wrapper.text()).toContain('实时环境看板')
    expect(wrapper.text()).toContain('PM2.5')
    expect(wrapper.text()).toContain('VOC')
    vi.useRealTimers()
  })
})
