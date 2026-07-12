import { mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import MonitorTrendChart from './MonitorTrendChart.vue'

const chart = vi.hoisted(() => ({ setOption: vi.fn(), resize: vi.fn(), dispose: vi.fn() }))
vi.mock('echarts', () => ({ init: vi.fn(() => chart) }))

describe('MonitorTrendChart', () => {
  beforeEach(() => Object.values(chart).forEach(fn => fn.mockReset()))

  it('renders supplied points and resizes when its container becomes visible', async () => {
    let resizeCallback: ResizeObserverCallback = () => undefined
    vi.stubGlobal('ResizeObserver', class { constructor(callback: ResizeObserverCallback){ resizeCallback=callback } observe(){} disconnect(){} })
    mount(MonitorTrendChart, { props: { title: 'JVM', unit: '%', points: [{ collectedAt: '2026-07-12T22:00:00', value: 12.5 }] } })
    expect(chart.setOption).toHaveBeenCalled()
    resizeCallback([], {} as ResizeObserver)
    expect(chart.resize).toHaveBeenCalled()
  })
})
