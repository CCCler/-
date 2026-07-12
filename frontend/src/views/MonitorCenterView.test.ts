import { flushPromises, mount } from '@vue/test-utils'
import ElementPlus from 'element-plus'
import { createPinia } from 'pinia'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import MonitorCenterView from './MonitorCenterView.vue'

const api = vi.hoisted(() => ({ overview: vi.fn(), alerts: vi.fn(), rules: vi.fn(), createRule: vi.fn(), operationPerformance: vi.fn(), openApiPerformance: vi.fn(), trends: vi.fn() }))
vi.mock('../api/monitor', () => ({ monitorApi: api }))

describe('MonitorCenterView', () => {
  beforeEach(() => {
    api.overview.mockReset().mockResolvedValue({ nodeKey: 'node-a', collectedAt: '2026-07-12T12:00:00', partial: false, errors: [], metrics: [] })
    api.alerts.mockReset().mockResolvedValue([])
    api.rules.mockReset().mockResolvedValue([])
    api.createRule.mockReset().mockResolvedValue({ ruleCode: 'heap-high' })
    api.operationPerformance.mockReset().mockResolvedValue({ items: [] })
    api.openApiPerformance.mockReset().mockResolvedValue({ items: [] })
    api.trends.mockReset().mockResolvedValue([])
  })

  it('loads current-process overview and shows backend collection time', async () => {
    const wrapper = mount(MonitorCenterView, { global: { plugins: [createPinia(), ElementPlus] } })
    await flushPromises()
    expect(api.overview).toHaveBeenCalledOnce()
    expect(wrapper.text()).toContain('node-a')
    expect(wrapper.text()).toContain('2026-07-12T12:00:00')
    expect(wrapper.text()).toContain('当前应用进程与所在节点')
  })
})
