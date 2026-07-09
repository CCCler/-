import { mount } from '@vue/test-utils'
import { describe, expect, it, vi } from 'vitest'
import DashboardView from './DashboardView.vue'

vi.mock('../api/modules', () => ({
  dashboardApi: {
    metrics: vi.fn().mockResolvedValue([
      { label: '设备可用率', value: '86%', delta: '+4.2%', tone: 'good' },
      { label: '今日预约', value: 18, delta: '6 待审批', tone: 'neutral' },
    ]),
    trend: vi.fn().mockResolvedValue([{ label: '07-09', value: 12 }]),
  },
}))

describe('DashboardView', () => {
  it('renders refreshed dashboard title and operational sections', async () => {
    const wrapper = mount(DashboardView, {
      global: {
        stubs: {
          MetricCard: true,
          TrendChart: true,
          ElButton: { template: '<button><slot /></button>' },
          ElCard: { template: '<section><slot name="header" /><slot /></section>' },
          ElTag: { template: '<span><slot /></span>' },
          ElTimeline: { template: '<ol><slot /></ol>' },
          ElTimelineItem: { template: '<li><slot /></li>' },
        },
      },
    })

    expect(wrapper.text()).toContain('运行工作台')
    expect(wrapper.text()).toContain('今日运行摘要')
    expect(wrapper.text()).toContain('实验室实时态势')
    expect(wrapper.text()).toContain('待办流转')
    expect(wrapper.text()).toContain('近 7 日预约与告警趋势')
  })
})
