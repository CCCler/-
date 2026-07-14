import { flushPromises, mount } from '@vue/test-utils'
import { describe, expect, it, vi } from 'vitest'
import MonitorRealtimeView from './MonitorRealtimeView.vue'

const api = vi.hoisted(() => ({ realtimeOverview: vi.fn() }))
vi.mock('../api/monitor', () => ({ monitorApi: api }))
vi.mock('vue-router', () => ({ useRouter: () => ({ push: vi.fn() }), useRoute: () => ({ query: {} }) }))

describe('MonitorRealtimeView', () => {
  it('loads all monitoring sections from the backend aggregate endpoint', async () => {
    api.realtimeOverview.mockResolvedValue({
      summary: { laboratoryTotal: 10, onlineDeviceCount: 3 }, laboratories: [], metrics: [],
      environment: { items: [], trend: [] }, devices: { items: [], trend: [] },
      efficiency: { laboratoryRanking: [], deviceRanking: [] }, abnormal: { items: [] }, updateTime: '2026-07-12T02:00:00',
    })
    const wrapper = mount(MonitorRealtimeView, { global: { stubs: { TrendChart: true, ElTable: { template: '<div><slot /></div>' }, ElTableColumn: { template: '<div />' }, ElSelect: true, ElOption: true, ElDatePicker: true, ElButton: true, ElEmpty: true, ElTag: true } } })
    await flushPromises()
    expect(api.realtimeOverview).toHaveBeenCalledWith({})
    expect(wrapper.findAll('.metric')).toHaveLength(14)
    expect(wrapper.text()).toContain('实验室运行总览')
    expect(wrapper.findAll('.table-viewport')).toHaveLength(5)
    expect(wrapper.findAll('.table-viewport el-empty-stub')).toHaveLength(5)
    expect(wrapper.findAll('.table-viewport el-table-stub')).toHaveLength(0)
    expect(wrapper.text()).toContain('实验室总数')
    expect(wrapper.text()).toContain('未关闭告警')
    expect(wrapper.text()).toContain('环境状态')
    expect(wrapper.text()).toContain('设备状态')
    expect(wrapper.text()).toContain('效能概览')
    expect(wrapper.text()).toContain('异常与告警')
    expect(wrapper.attributes('data-active-section')).toBe('environment')
    const deviceTab = wrapper.findAll('.section-nav button').find(button => button.text().includes('设备状态'))
    await deviceTab?.trigger('click')
    expect(wrapper.attributes('data-active-section')).toBe('devices')
  })
})
