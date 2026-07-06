import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import DashboardView from './DashboardView.vue'

describe('DashboardView', () => {
  it('renders dashboard title and operational sections', async () => {
    const wrapper = mount(DashboardView, {
      global: {
        stubs: {
          MetricCard: true,
          TrendChart: true,
          ElCard: { template: '<section><slot name="header" /><slot /></section>' },
          ElTimeline: { template: '<ol><slot /></ol>' },
          ElTimelineItem: { template: '<li><slot /></li>' },
        },
      },
    })

    expect(wrapper.text()).toContain('运行工作台')
    expect(wrapper.text()).toContain('待办事项')
  })
})
