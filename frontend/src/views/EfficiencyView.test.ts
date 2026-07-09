import { flushPromises, mount } from '@vue/test-utils'
import ElementPlus from 'element-plus'
import { describe, expect, it, vi } from 'vitest'
import EfficiencyView from './EfficiencyView.vue'

const apiMocks = vi.hoisted(() => ({
  efficiencyOverview: vi.fn(),
  efficiencyTrend: vi.fn(),
  exportReport: vi.fn(),
}))

vi.mock('../api/modules', () => ({
  memberCApi: apiMocks,
}))

describe('EfficiencyView', () => {
  it('exports reports through the real backend api', async () => {
    apiMocks.efficiencyOverview.mockResolvedValue({
      snapshotDate: '2026-07-09',
      summary: {
        iotDeviceCount: 10,
        onlineIotDeviceCount: 8,
        openSafetyEventCount: 1,
        pendingMaterialApplyCount: 2,
        activeCourseCount: 3,
      },
      metrics: [],
    })
    apiMocks.efficiencyTrend.mockResolvedValue([{ label: 'available', value: 6 }])
    apiMocks.exportReport.mockResolvedValue({ exportNo: 'RP-001', status: 'finished' })

    const wrapper = mount(EfficiencyView, {
      global: {
        plugins: [ElementPlus],
        stubs: {
          MetricCard: { template: '<div />' },
          TrendChart: { template: '<div />' },
        },
      },
    })

    await flushPromises()
    await wrapper.find('.efficiency-export-button').trigger('click')
    await flushPromises()

    expect(apiMocks.exportReport).toHaveBeenCalledWith({
      reportType: 'efficiency',
      period: 'daily',
      date: '2026-07-09',
    })
  })
})
