import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import AiAssistantPanel from './AiAssistantPanel.vue'

const chatMock = vi.hoisted(() => vi.fn())

vi.mock('../api/modules', () => ({
  aiApi: {
    chat: chatMock,
  },
}))

describe('AiAssistantPanel', () => {
  beforeEach(() => {
    chatMock.mockReset()
  })

  it('opens the floating panel and sends page-aware chat requests', async () => {
    chatMock.mockResolvedValue({ content: '可以先查看设备状态，再填写报修说明。', model: 'deepseek-v4-flash' })
    const wrapper = mount(AiAssistantPanel, {
      props: {
        pageContext: {
          route: '/equipment',
          title: '设备管理',
          module: 'equipment',
          recordSummary: { userType: 'admin', permissions: ['equipment:view'] },
        },
      },
      global: {
        stubs: {
          ElIcon: { template: '<i><slot /></i>' },
        },
      },
    })

    await wrapper.find('[data-test="ai-trigger"]').trigger('click')
    expect(wrapper.find('[data-test="ai-panel"]').exists()).toBe(true)
    expect(wrapper.text()).toContain('设备管理')

    await wrapper.find('[data-test="ai-input"]').setValue('帮我起草报修说明')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(chatMock).toHaveBeenCalledWith({
      message: '帮我起草报修说明',
      history: [{ role: 'assistant', content: expect.stringContaining('你好') }],
      pageContext: {
        route: '/equipment',
        title: '设备管理',
        module: 'equipment',
        recordSummary: { userType: 'admin', permissions: ['equipment:view'] },
      },
    })
    expect(wrapper.text()).toContain('可以先查看设备状态')
  })

  it('shows a friendly error when ai service fails', async () => {
    chatMock.mockRejectedValue(new Error('network'))
    const wrapper = mount(AiAssistantPanel, {
      props: {
        pageContext: { route: '/dashboard', title: '工作台' },
      },
      global: {
        stubs: {
          ElIcon: { template: '<i><slot /></i>' },
        },
      },
    })

    await wrapper.find('[data-test="ai-trigger"]').trigger('click')
    await wrapper.find('[data-test="ai-input"]').setValue('解释星图')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(wrapper.find('[data-test="ai-error"]').text()).toContain('AI 服务暂不可用')
  })

  it('shows backend business errors directly', async () => {
    const { ApiBusinessError } = await import('../api/client')
    chatMock.mockRejectedValue(new ApiBusinessError('AI 服务暂未配置 API Key，请联系管理员配置 DEEPSEEK_API_KEY', 50000, ''))
    const wrapper = mount(AiAssistantPanel, {
      props: {
        pageContext: { route: '/dashboard', title: '工作台' },
      },
      global: {
        stubs: {
          ElIcon: { template: '<i><slot /></i>' },
        },
      },
    })

    await wrapper.find('[data-test="ai-trigger"]').trigger('click')
    await wrapper.find('[data-test="ai-input"]').setValue('解释星图')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(wrapper.find('[data-test="ai-error"]').text()).toContain('DEEPSEEK_API_KEY')
  })
})
