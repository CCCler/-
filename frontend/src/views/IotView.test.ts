import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import IotView from './IotView.vue'

const apiMocks = vi.hoisted(() => ({
  iotRealtime: vi.fn(),
  iotHistory: vi.fn(),
  createIotReading: vi.fn(),
}))

const authState = vi.hoisted(() => ({
  userType: 'admin',
}))

vi.mock('../api/modules', () => ({
  memberCApi: apiMocks,
}))

vi.mock('../stores/auth', () => ({
  useAuthStore: () => ({
    user: { userType: authState.userType },
  }),
}))

describe('IotView', () => {
  beforeEach(() => {
    apiMocks.iotRealtime.mockReset()
    apiMocks.iotHistory.mockReset()
    apiMocks.createIotReading.mockReset()
    apiMocks.iotRealtime.mockResolvedValue({
      roomCode: 'LAB-B402',
      metrics: [
        { metric: 'temperature', value: 24.8, unit: 'C' },
        { metric: 'pm25', value: 37, unit: '' },
        { metric: 'voc', value: 0.42, unit: '', alarmFlag: true },
      ],
    })
    apiMocks.iotHistory.mockResolvedValue([{ label: '07-09', value: 24.8 }])
    authState.userType = 'admin'
  })

  it('renders realtime monitoring metrics', async () => {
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

    await flushPromises()

    expect(wrapper.text()).toContain('实时环境看板')
    expect(wrapper.text()).toContain('PM2.5')
    expect(wrapper.text()).toContain('VOC')
  })

  it('hides simulated reporting for student users', async () => {
    authState.userType = 'student'
    const wrapper = mount(IotView, {
      global: {
        directives: {
          loading: {},
        },
        stubs: {
          TrendChart: true,
          ElButton: { template: '<button><slot /></button>' },
          ElOption: true,
          ElSelect: true,
        },
      },
    })

    await flushPromises()

    expect(wrapper.text()).toContain('刷新')
    expect(wrapper.text()).not.toContain('模拟上报')
  })
})
