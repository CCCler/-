import { mount } from '@vue/test-utils'
import { describe, expect, it, vi } from 'vitest'
import TeachingAnalyticsChart from './TeachingAnalyticsChart.vue'

const setOption = vi.fn()
vi.mock('echarts', () => ({ init: () => ({ setOption, dispose: vi.fn(), resize: vi.fn() }) }))

describe('TeachingAnalyticsChart', () => {
  it.each(['line', 'bar', 'pie'] as const)('renders %s statistics with the existing ECharts stack', async (type) => {
    const wrapper = mount(TeachingAnalyticsChart, { props: { type, title: '教学统计', data: [{ label: '已完成', value: 6 }] } })
    await wrapper.vm.$nextTick()
    expect(wrapper.find('[data-test="teaching-analytics-chart"]').exists()).toBe(true)
    expect(setOption).toHaveBeenCalled()
  })

  it('shows an empty state when the backend returns no series', () => {
    const wrapper = mount(TeachingAnalyticsChart, { props: { type: 'bar', title: '空统计', data: [] } })
    expect(wrapper.text()).toContain('暂无统计数据')
  })
})
