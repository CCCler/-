import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import EnergyAnalysisView from './EnergyAnalysisView.vue'

const api = vi.hoisted(() => ({
  energyRealtime: vi.fn(), energyRanking: vi.fn(), energyAbnormal: vi.fn(),
}))
const setOption = vi.hoisted(() => vi.fn())

vi.mock('../api/monitor', () => ({ monitorApi: api }))
vi.mock('../composables/useMonitorSocket', () => ({ useMonitorSocket: () => ({ connected: { value: true }, connect: vi.fn(), disconnect: vi.fn() }) }))
vi.mock('echarts', () => ({
  init: () => ({ setOption, resize: vi.fn(), dispose: vi.fn(), clear: vi.fn() }),
  graphic: { LinearGradient: class { constructor(..._args: unknown[]) {} } },
}))

const global = {
  directives: { loading: () => undefined },
  stubs: {
    'el-tag': { template: '<span><slot /></span>' },
    'el-button': { template: '<button><slot /></button>' },
    'el-empty': { props: ['description'], template: '<div>{{ description }}</div>' },
    'el-table': { template: '<div><slot /></div>' },
    'el-table-column': true,
  },
}

describe('EnergyAnalysisView', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    api.energyRealtime.mockResolvedValue([{ laboratory_id: 2, unit: 'kWh', collect_time: '2026-07-13 10:00:00' }])
    api.energyRanking.mockResolvedValue([{ target_id: 2, total_consume: '156.80', unit: 'kWh' }])
    api.energyAbnormal.mockResolvedValue([{ laboratory_id: 2, abnormal_type: 'TODAY_SURGE' }])
  })

  it('renders real statistics and uses a named laboratory category', async () => {
    const wrapper = mount(EnergyAnalysisView, { global })
    await flushPromises()
    expect(wrapper.text()).toContain('156.8 kWh')
    expect(wrapper.text()).toContain('实验室 2')
    expect(wrapper.text()).toContain('异常记录数')
    expect(setOption).toHaveBeenCalled()
    expect(api.energyRanking).toHaveBeenCalledWith({ targetType: 'LABORATORY', energyType: 'ELECTRICITY' })
  })

  it('shows a stable empty state without misleading numeric summaries', async () => {
    api.energyRealtime.mockResolvedValue([])
    api.energyRanking.mockResolvedValue([])
    api.energyAbnormal.mockResolvedValue([])
    const wrapper = mount(EnergyAnalysisView, { global })
    await flushPromises()
    expect(wrapper.text()).toContain('暂无能耗数据')
    expect(wrapper.text()).toContain('--')
    expect(setOption).not.toHaveBeenCalled()
  })

  it('shows a friendly error and allows retrying the real request', async () => {
    api.energyRanking.mockRejectedValueOnce(new Error('backend stack'))
    const wrapper = mount(EnergyAnalysisView, { global })
    await flushPromises()
    expect(wrapper.text()).toContain('能耗数据暂时无法加载，请稍后重试。')
    expect(wrapper.text()).not.toContain('backend stack')
    await wrapper.get('button').trigger('click')
    await flushPromises()
    expect(api.energyRanking).toHaveBeenCalledTimes(2)
  })
})
