import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import TeachingAnalyticsChart from './TeachingAnalyticsChart.vue'

const mocks = vi.hoisted(() => ({ init: vi.fn(), setOption: vi.fn(), resize: vi.fn(), dispose: vi.fn() }))
vi.mock('echarts', () => ({ init: mocks.init }))

let resizeCallback: ResizeObserverCallback = () => undefined

describe('TeachingAnalyticsChart', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    mocks.init.mockReturnValue({ setOption: mocks.setOption, resize: mocks.resize, dispose: mocks.dispose })
    vi.stubGlobal('ResizeObserver', class {
      constructor(callback: ResizeObserverCallback) { resizeCallback = callback }
      observe() {}
      disconnect() {}
    })
  })

  it.each(['line', 'bar', 'pie'] as const)('renders %s statistics with the existing ECharts stack', async (type) => {
    const wrapper = mount(TeachingAnalyticsChart, { props: { type, title: '教学统计', data: [{ label: '已完成', value: 6 }] } })
    await flushPromises()
    expect(wrapper.find('[data-test="teaching-analytics-chart"]').exists()).toBe(true)
    expect(mocks.setOption).toHaveBeenCalled()
  })

  it('shows an empty state when the backend returns no series', () => {
    const wrapper = mount(TeachingAnalyticsChart, { props: { type: 'bar', title: '空统计', data: [] } })
    expect(wrapper.text()).toContain('暂无统计数据')
  })

  it('renders when statistics arrive after the empty state was mounted', async () => {
    const wrapper = mount(TeachingAnalyticsChart, { props: { type: 'line', title: '任务状态', data: [] } })

    await wrapper.setProps({ data: [{ label: '进行中', value: 2 }] })
    await flushPromises()

    expect(mocks.init).toHaveBeenCalledTimes(1)
    expect(mocks.setOption).toHaveBeenCalled()
  })

  it('resizes after a hidden tab becomes visible', async () => {
    mount(TeachingAnalyticsChart, { props: { type: 'bar', title: '成绩分布', data: [{ label: '80-89', value: 5 }] } })
    await flushPromises()

    resizeCallback([], {} as ResizeObserver)

    expect(mocks.resize).toHaveBeenCalled()
  })

  it('keeps pie tooltip and legend inside the full chart panel', async () => {
    mount(TeachingAnalyticsChart, { props: { type: 'pie', title: '提交状态', data: [{ label: '已提交', value: 6 }] } })
    await flushPromises()

    expect(mocks.setOption).toHaveBeenCalledWith(expect.objectContaining({
      tooltip: expect.objectContaining({ confine: true }),
      legend: expect.objectContaining({ orient: 'vertical', right: 24 }),
      series: [expect.objectContaining({ center: ['38%', '50%'] })],
    }), true)
  })

  it('uses rounded alternating violet bars with value labels', async () => {
    mount(TeachingAnalyticsChart, {
      props: {
        type: 'bar',
        title: '成绩分布',
        data: [
          { label: '70-79', value: 2 },
          { label: '80-89', value: 4 },
        ],
      },
    })
    await flushPromises()

    expect(mocks.setOption).toHaveBeenCalledWith(expect.objectContaining({
      yAxis: expect.objectContaining({ show: false }),
      series: [expect.objectContaining({
        barMaxWidth: 36,
        label: expect.objectContaining({ show: true, position: 'top' }),
        itemStyle: expect.objectContaining({ borderRadius: [12, 12, 12, 12] }),
        data: [
          expect.objectContaining({ value: 2, itemStyle: { color: '#7657e8' } }),
          expect.objectContaining({ value: 4, itemStyle: { color: '#c9beff' } }),
        ],
      })],
    }), true)
  })

  it('shows ungraded score submissions as pending review in Chinese', async () => {
    mount(TeachingAnalyticsChart, {
      props: { type: 'bar', title: '成绩分布', data: [{ label: 'ungraded', value: 5 }] },
    })
    await flushPromises()

    expect(mocks.setOption).toHaveBeenCalledWith(expect.objectContaining({
      xAxis: expect.objectContaining({ data: ['待评分'] }),
    }), true)
  })
})
