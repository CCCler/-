import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia } from 'pinia'
import MonitorDashboardView from './MonitorDashboardView.vue'

const api = vi.hoisted(() => ({ dashboard: vi.fn(), map: vi.fn(), mapDetail: vi.fn() }))
vi.mock('../api/monitor', () => ({ monitorApi: api }))
vi.mock('../composables/useMonitorSocket', () => ({ useMonitorSocket: () => ({ connected: false, connect: vi.fn(), disconnect: vi.fn() }) }))
vi.mock('echarts', () => ({ init: () => ({ setOption: vi.fn(), resize: vi.fn(), dispose: vi.fn() }) }))

describe('P1.5 monitor views', () => {
  beforeEach(() => {
    api.dashboard.mockResolvedValue({ laboratoryCount: 2, onlineDeviceCount: 1, alarmCount: 0, energyToday: 5, systemHealth: 90, laboratories: [], deviceRanking: [], alarmTrend: [], energyTrend: Array.from({ length: 7 }, (_, index) => ({ label: `2026-07-${String(index + 8).padStart(2, '0')}`, value: index + 1 })), environmentStatus: [] })
    api.map.mockResolvedValue({ summary: { total: 1, normal: 1 }, buildings: [{ value: 'BUILDING-A' }], floors: [{ value: '3F' }], updateTime: '2026-07-12T10:30:25', laboratories: [{ id: 1, laboratory_id: 1, room_code: 'A201', name: 'A201实验室', building_id: 'BUILDING-A', floor: '3F', runtime_status: 'NORMAL', coordinate_x: 10, coordinate_y: 10, width: 20, height: 20, online_device_count: 1, device_total_count: 2, running_device_count: 1, fault_device_count: 0, alarm_count: 0, temperature: null, humidity: null, utilization_rate: null, last_report_time: null }] })
    api.mapDetail.mockResolvedValue({ name: 'A201', occupancy: { occupancy_status: 'UNKNOWN' } })
  })
  it('loads the independent dashboard from the real API wrapper', async () => {
    const wrapper = mount(MonitorDashboardView, { global: { plugins: [createPinia()], stubs: { 'el-empty': true } } })
    await flushPromises()
    expect(api.dashboard).toHaveBeenCalled()
    expect(api.map).toHaveBeenCalled()
    expect(wrapper.text()).toContain('智慧实验室运行监控中心')
    expect(wrapper.text()).toContain('A201实验室')
    expect(wrapper.text()).not.toMatch(/[📍🚨⚠🌡📊📈⚡🔧]/u)
    await wrapper.get('.room').trigger('click')
    await flushPromises()
    expect(api.mapDetail).toHaveBeenCalledWith(1)
    wrapper.unmount()
  })
})
