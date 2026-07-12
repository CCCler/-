import { mount } from '@vue/test-utils'
import { nextTick } from 'vue'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import MonitorSummaryCarousel from './MonitorSummaryCarousel.vue'
import type { MonitorOverview } from '../../types/monitor'

const overview = (cpu = 45): MonitorOverview => ({
  nodeKey: 'node-a',
  collectedAt: '2026-07-12T12:00:00',
  partial: false,
  errors: [],
  metrics: [
    { metricCode: 'system.cpu.usage.percent', metricValue: cpu, unit: '%', category: 'system', dimensionType: 'application', dimensionKey: 'current' },
    { metricCode: 'system.memory.usage.percent', metricValue: 62, unit: '%', category: 'system', dimensionType: 'application', dimensionKey: 'current' },
    { metricCode: 'system.load.average', metricValue: 1.25, unit: 'load', category: 'system', dimensionType: 'application', dimensionKey: 'current' },
    { metricCode: 'process.uptime.ms', metricValue: 43_200_000, unit: 'ms', category: 'system', dimensionType: 'application', dimensionKey: 'current' },
    { metricCode: 'jvm.heap.usage.percent', metricValue: 51, unit: '%', category: 'jvm', dimensionType: 'application', dimensionKey: 'current', healthy: true },
    { metricCode: 'jvm.thread.live.count', metricValue: 28, category: 'jvm', dimensionType: 'application', dimensionKey: 'current' },
    { metricCode: 'jvm.gc.collection.count', metricValue: 9, category: 'jvm', dimensionType: 'application', dimensionKey: 'current' },
    { metricCode: 'jvm.thread.deadlocked.count', metricValue: 0, category: 'jvm', dimensionType: 'application', dimensionKey: 'current', healthy: true },
    { metricCode: 'database.ping.success', metricValue: 1, category: 'datasource', dimensionType: 'database', dimensionKey: 'primary', healthy: true },
    { metricCode: 'datasource.connections.capacity.usage.percent', metricValue: 15, unit: '%', category: 'datasource', dimensionType: 'pool', dimensionKey: 'primary' },
    { metricCode: 'datasource.connections.active', metricValue: 3, category: 'datasource', dimensionType: 'pool', dimensionKey: 'primary' },
    { metricCode: 'datasource.connections.max', metricValue: 20, category: 'datasource', dimensionType: 'pool', dimensionKey: 'primary' },
    { metricCode: 'datasource.connections.awaiting', metricValue: 0, category: 'datasource', dimensionType: 'pool', dimensionKey: 'primary' },
    { metricCode: 'business.iot.online.count', metricValue: 12, category: 'business', dimensionType: 'business', dimensionKey: 'current' },
    { metricCode: 'business.environment.alarm.count', metricValue: 1, category: 'business', dimensionType: 'business', dimensionKey: 'current' },
    { metricCode: 'business.maintenance.pending.count', metricValue: 2, category: 'business', dimensionType: 'business', dimensionKey: 'current' },
    { metricCode: 'business.borrow.overdue.candidate.count', metricValue: 3, category: 'business', dimensionType: 'business', dimensionKey: 'current' },
    { metricCode: 'alert.active.count', metricValue: 4, category: 'alert', dimensionType: 'status', dimensionKey: 'current' },
    { metricCode: 'alert.severity.count', metricValue: 3, category: 'alert', dimensionType: 'severity', dimensionKey: 'WARNING' },
    { metricCode: 'alert.severity.count', metricValue: 1, category: 'alert', dimensionType: 'severity', dimensionKey: 'CRITICAL' },
  ],
})

describe('MonitorSummaryCarousel', () => {
  beforeEach(() => vi.useFakeTimers())
  afterEach(() => vi.useRealTimers())

  it('renders five summary cards from overview metrics', () => {
    const wrapper = mount(MonitorSummaryCarousel, { props: { monitorOverview: overview(), loading: false } })
    expect(wrapper.text()).toContain('系统资源')
    expect(wrapper.text()).toContain('JVM 状态')
    expect(wrapper.text()).toContain('数据库与连接池')
    expect(wrapper.text()).toContain('业务健康')
    expect(wrapper.text()).toContain('系统告警')
    expect(wrapper.text()).toContain('45%')
    expect(wrapper.text()).toContain('3 / 20')
  })

  it('advances one card with a translated track every 4000ms', async () => {
    const wrapper = mount(MonitorSummaryCarousel, { props: { monitorOverview: overview(), loading: false } })
    const initial = wrapper.get('[data-testid="carousel-track"]').attributes('style')
    await vi.advanceTimersByTimeAsync(4000)
    const advanced = wrapper.get('[data-testid="carousel-track"]').attributes('style')
    expect(advanced).not.toBe(initial)
    expect(advanced).toContain('translateX')
  })

  it('pauses autoplay on hover and resumes after leaving', async () => {
    const wrapper = mount(MonitorSummaryCarousel, { props: { monitorOverview: overview(), loading: false } })
    const viewport = wrapper.get('[data-testid="carousel-viewport"]')
    await viewport.trigger('mouseenter')
    const paused = wrapper.get('[data-testid="carousel-track"]').attributes('style')
    await vi.advanceTimersByTimeAsync(8000)
    expect(wrapper.get('[data-testid="carousel-track"]').attributes('style')).toBe(paused)
    await viewport.trigger('mouseleave')
    await vi.advanceTimersByTimeAsync(4000)
    expect(wrapper.get('[data-testid="carousel-track"]').attributes('style')).not.toBe(paused)
  })

  it('keeps its current position when overview data refreshes', async () => {
    const wrapper = mount(MonitorSummaryCarousel, { props: { monitorOverview: overview(), loading: false } })
    await vi.advanceTimersByTimeAsync(4000)
    const position = wrapper.get('[data-testid="carousel-track"]').attributes('style')
    await wrapper.setProps({ monitorOverview: overview(72) })
    await nextTick()
    expect(wrapper.get('[data-testid="carousel-track"]').attributes('style')).toBe(position)
    expect(wrapper.text()).toContain('72%')
  })

  it('shows a visible warning when collection is partial', () => {
    const partial = { ...overview(), partial: true, errors: ['database unavailable'] }
    const wrapper = mount(MonitorSummaryCarousel, { props: { monitorOverview: partial, loading: false } })
    expect(wrapper.text()).toContain('部分监控指标暂不可用')
  })
})
