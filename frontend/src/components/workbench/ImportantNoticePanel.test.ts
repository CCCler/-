import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { workbenchApi } from '../../api/workbench'
import ImportantNoticePanel from './ImportantNoticePanel.vue'

const push = vi.fn()
vi.mock('vue-router', () => ({ useRouter: () => ({ push }) }))
vi.mock('../../api/workbench', () => ({ workbenchApi: { notices: vi.fn() } }))

const response = {
  generatedAt: '2026-07-15T10:00:00',
  total: 2,
  summary: { critical: 1, warning: 1, info: 0 },
  items: [
    {
      key: 'ALARM_ACTIVE:1:9', category: 'monitor', type: 'ALARM_ACTIVE', level: 'critical' as const,
      title: '运行告警需要关注', content: '化学实验室 · 温度超限', sourceType: 'alarm_event', sourceId: 1,
      occurredAt: '2026-07-15T09:58:00', dueAt: null, route: '/monitor/alarms', actionLabel: '查看告警',
      requiredPermission: 'monitor:alarm:view', overdue: false, actionRequired: true,
    },
    {
      key: 'REPORT_MISSING:1001:23', category: 'teaching', type: 'REPORT_MISSING', level: 'warning' as const,
      title: '实验报告待提交', content: '《离心机实验》将在07月20日 18:00截止', sourceType: 'experiment_task', sourceId: 1001,
      occurredAt: '2026-07-15T08:00:00', dueAt: '2026-07-20T18:00:00', route: '/teaching/tasks/1001', actionLabel: '去提交',
      requiredPermission: 'teaching:submission:submit', overdue: false, actionRequired: true,
    },
  ],
}

describe('ImportantNoticePanel', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    vi.mocked(workbenchApi.notices).mockResolvedValue(response)
  })

  it('renders summary and important notices', async () => {
    const wrapper = mount(ImportantNoticePanel)
    await flushPromises()

    expect(wrapper.text()).toContain('重要通知')
    expect(wrapper.text()).toContain('运行告警需要关注')
    expect(wrapper.text()).toContain('实验报告待提交')
    expect(wrapper.get('[data-testid="notice-critical-count"]').text()).toContain('1')
    expect(wrapper.findAll('[data-testid="notice-item"]')).toHaveLength(2)
  })

  it('shows an empty state when there is nothing important', async () => {
    vi.mocked(workbenchApi.notices).mockResolvedValue({ ...response, total: 0, items: [], summary: { critical: 0, warning: 0, info: 0 } })
    const wrapper = mount(ImportantNoticePanel)
    await flushPromises()

    expect(wrapper.text()).toContain('当前没有需要重点关注的信息')
  })

  it('shows a loading state before the request resolves', async () => {
    vi.mocked(workbenchApi.notices).mockReturnValue(new Promise(() => {}))
    const wrapper = mount(ImportantNoticePanel)

    expect(wrapper.find('[data-testid="notice-loading"]').exists()).toBe(true)
  })

  it('shows a retry action when loading fails', async () => {
    vi.mocked(workbenchApi.notices).mockRejectedValue(new Error('network unavailable'))
    const wrapper = mount(ImportantNoticePanel)
    await flushPromises()

    expect(wrapper.text()).toContain('重要通知暂时无法加载')
    expect(wrapper.find('[data-testid="notice-retry"]').exists()).toBe(true)
  })

  it('navigates to the original business page instead of handling inline', async () => {
    const wrapper = mount(ImportantNoticePanel)
    await flushPromises()

    await wrapper.findAll('[data-testid="notice-action"]')[0].trigger('click')
    expect(push).toHaveBeenCalledWith('/monitor/alarms')
    expect(wrapper.find('form').exists()).toBe(false)
  })
})
