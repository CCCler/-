import { enableAutoUnmount, flushPromises, mount } from '@vue/test-utils'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import AiAssistantPanel from './AiAssistantPanel.vue'

enableAutoUnmount(afterEach)

const chatMock = vi.hoisted(() => vi.fn())
const capabilitiesMock = vi.hoisted(() => vi.fn())
const workflowsMock = vi.hoisted(() => vi.fn())
const createWorkflowMock = vi.hoisted(() => vi.fn())
const previewActionMock = vi.hoisted(() => vi.fn())
const confirmActionMock = vi.hoisted(() => vi.fn())
const workflowMock = vi.hoisted(() => vi.fn())
const cancelWorkflowMock = vi.hoisted(() => vi.fn())
const businessListMock = vi.hoisted(() => vi.fn())
const materialItemsMock = vi.hoisted(() => vi.fn())
const safetyTrainingQualificationMock = vi.hoisted(() => vi.fn())

vi.mock('../api/modules', () => ({
  aiApi: {
    chat: chatMock,
    capabilities: capabilitiesMock,
    workflows: workflowsMock,
    createWorkflow: createWorkflowMock,
    previewAction: previewActionMock,
    confirmAction: confirmActionMock,
    workflow: workflowMock,
    cancelWorkflow: cancelWorkflowMock,
  },
  businessApi: {
    list: businessListMock,
  },
  memberCApi: {
    materialItems: materialItemsMock,
  },
  extensionApi: {
    safetyTrainingQualification: safetyTrainingQualificationMock,
  },
}))

describe('AiAssistantPanel', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    window.localStorage.removeItem('ai-assistant-panel-position-v5')
    chatMock.mockReset()
    capabilitiesMock.mockReset()
    workflowsMock.mockReset()
    createWorkflowMock.mockReset()
    previewActionMock.mockReset()
    confirmActionMock.mockReset()
    workflowMock.mockReset()
    cancelWorkflowMock.mockReset()
    businessListMock.mockReset()
    materialItemsMock.mockReset()
    safetyTrainingQualificationMock.mockReset()
    capabilitiesMock.mockResolvedValue({ actions: [] })
    workflowsMock.mockResolvedValue([])
    businessListMock.mockImplementation((module: string) => Promise.resolve({
      records: module === 'rooms'
        ? [{ id: 2, code: 'LAB-B402', name: '物联网安全实验室B402', status: 'open', owner: '', updatedAt: '' }]
        : [{ id: 4, code: 'EQ-B402-01', name: '环境监测仪', status: 'available', owner: '', updatedAt: '' }],
      total: 1, page: 1, size: 100,
    }))
    materialItemsMock.mockResolvedValue({
      records: [{ id: 6, code: 'MAT-001', name: '防护手套', status: 'enabled', owner: '', updatedAt: '' }],
      total: 1, page: 1, size: 100,
    })
    safetyTrainingQualificationMock.mockResolvedValue({ qualified: false, requiredCount: 1, passedCount: 0, studiedCount: 0 })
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

    expect(chatMock).toHaveBeenCalledWith(expect.objectContaining({
      message: '帮我起草报修说明',
      intent: 'explain_page',
      history: [{ role: 'assistant', content: expect.stringContaining('你好') }],
      pageContext: expect.objectContaining({
        route: '/equipment',
        title: '设备管理',
        module: 'equipment',
        recordSummary: expect.objectContaining({
          userType: 'admin',
          permissions: ['equipment:view'],
          visibleResources: expect.arrayContaining([expect.objectContaining({ name: '环境监测仪' })]),
        }),
      }),
    }))
    expect(wrapper.text()).toContain('可以先查看设备状态')
  })

  it('renders the compact header, scrollable content, fixed footer, feature card and grouped prompts', async () => {
    capabilitiesMock.mockResolvedValue({
      actions: [
        { intent: 'analyze_operations', label: '分析本模块数据', prompt: '分析数据', draft: false },
        { intent: 'explain_page', label: '解释当前页面', prompt: '解释页面', draft: false },
        { intent: 'draft_repair', label: '生成报修说明', module: 'equipment', prompt: '生成报修说明', draft: true },
        { intent: 'draft_reservation', label: '生成借用用途', module: 'equipment', prompt: '生成借用用途', draft: true },
        { intent: 'draft_approval', label: '生成审批意见', module: 'equipment', prompt: '生成审批意见', draft: true },
      ],
    })
    const wrapper = mount(AiAssistantPanel, {
      props: { pageContext: { route: '/equipment', title: '设备管理', module: 'equipment' } },
      global: { stubs: { ElIcon: { template: '<i><slot /></i>' } } },
    })

    await wrapper.find('[data-test="ai-trigger"]').trigger('click')
    await flushPromises()

    const panel = wrapper.find('[data-test="ai-panel"]')
    expect(panel.find(':scope > header').exists()).toBe(true)
    expect(panel.find(':scope > main').exists()).toBe(true)
    expect(panel.find(':scope > footer').exists()).toBe(true)
    expect(wrapper.find('[data-test="ai-welcome"] h2').text()).toBe('你好，有什么可以帮你？')
    expect(wrapper.find('.ai-workflow__feature').text()).toContain('创建实验活动并配置时间、人员和设备')
    expect(wrapper.find('[data-test="ai-quick-actions"] h3').text()).toBe('推荐提问')
    expect(panel.find(':scope > main [data-test="ai-quick-actions"]').exists()).toBe(false)
    expect(panel.find(':scope > footer [data-test="ai-quick-actions"]').exists()).toBe(true)
    expect(wrapper.findAll('.ai-assistant__quick-actions-list').at(0)?.findAll('button')).toHaveLength(3)
    expect(wrapper.find('.ai-assistant__quick-actions-more').exists()).toBe(true)
    expect(wrapper.find('[data-test="ai-input"]').attributes('placeholder')).toBe('输入你的问题，或选择上方推荐提问')
    expect(wrapper.find('[data-test="ai-send"]').attributes('aria-label')).toBe('发送消息')
    expect(wrapper.find('[aria-label="刷新助手"]').exists()).toBe(true)
    expect(wrapper.find('[aria-label="关闭助手"]').exists()).toBe(true)
  })

  it('submits with Enter, keeps Shift+Enter for new lines, and ignores Enter during IME composition', async () => {
    chatMock.mockResolvedValue({ content: '收到。', model: 'deepseek-v4-flash' })
    const wrapper = mount(AiAssistantPanel, {
      props: { pageContext: { route: '/equipment', title: '设备管理', module: 'equipment' } },
      global: { stubs: { ElIcon: { template: '<i><slot /></i>' } } },
    })
    await wrapper.find('[data-test="ai-trigger"]').trigger('click')
    await flushPromises()
    const composer = wrapper.find('[data-test="ai-input"]')
    await composer.setValue('中文问题')
    await composer.trigger('compositionstart')
    await composer.trigger('keydown', { key: 'Enter' })
    expect(chatMock).not.toHaveBeenCalled()
    await composer.trigger('compositionend')
    await composer.trigger('keydown', { key: 'Enter', shiftKey: true })
    expect(chatMock).not.toHaveBeenCalled()
    await composer.trigger('keydown', { key: 'Enter' })
    await flushPromises()
    expect(chatMock).toHaveBeenCalledOnce()
    expect(chatMock).toHaveBeenCalledWith(expect.objectContaining({ message: '中文问题' }))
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

    expect(wrapper.find('[data-test="ai-error"]').text()).toContain('暂时无法获取数据')
    expect(wrapper.find('[data-test="ai-error"]').text()).toContain('请稍后重试')
    expect(wrapper.find('[data-test="ai-error"] button').text()).toBe('重新加载')
  })

  it('explains when the V2 capability endpoint is unavailable', async () => {
    capabilitiesMock.mockRejectedValue(new Error('not found'))
    const wrapper = mount(AiAssistantPanel, {
      props: { pageContext: { route: '/rooms', title: '场地预约', module: 'rooms' } },
      global: { stubs: { ElIcon: { template: '<i><slot /></i>' } } },
    })

    await wrapper.find('[data-test="ai-trigger"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-test="ai-capabilities-error"]').text()).toContain('请稍后重试')
    await wrapper.find('[data-test="ai-error"] button').trigger('click')
    await flushPromises()
    expect(capabilitiesMock).toHaveBeenCalledTimes(2)
  })

  it('keeps internal backend details out of the user-facing error notice', async () => {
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

    expect(wrapper.find('[data-test="ai-error"]').text()).toContain('暂时无法获取数据')
    expect(wrapper.find('[data-test="ai-error"]').text()).not.toContain('DEEPSEEK_API_KEY')
  })

  it('loads quick actions and lets a draft enter the current form bridge', async () => {
    capabilitiesMock.mockResolvedValue({
      actions: [{ intent: 'draft_repair', label: '生成报修说明', module: 'equipment', prompt: '请起草报修说明。', draft: true }],
    })
    chatMock.mockResolvedValue({
      content: '草稿：设备无法启动。',
      model: 'deepseek-v4-flash',
      intent: 'draft_repair',
      draft: { type: 'draft_repair', content: '草稿：设备无法启动。', fields: { faultDesc: '草稿：设备无法启动。' } },
    })
    const wrapper = mount(AiAssistantPanel, {
      props: { pageContext: { route: '/equipment', title: '设备管理', module: 'equipment' } },
      global: { stubs: { ElIcon: { template: '<i><slot /></i>' } } },
    })

    await wrapper.find('[data-test="ai-trigger"]').trigger('click')
    await flushPromises()
    const targetRequest = vi.fn()
    window.addEventListener('ai-target-select-request', targetRequest)
    await wrapper.find('[data-test="ai-quick-actions"] button').trigger('click')
    await flushPromises()

    expect(chatMock).not.toHaveBeenCalled()
    expect(targetRequest).toHaveBeenCalledOnce()
    window.removeEventListener('ai-target-select-request', targetRequest)
  })

  it('keeps recommended prompts in the scrollable content above the fixed composer', async () => {
    capabilitiesMock.mockResolvedValue({
      actions: [{ intent: 'analyze_operations', label: '分析当前运营数据', prompt: '请分析当前运营数据。', draft: false }],
    })
    chatMock.mockResolvedValue({ content: '已完成分析。', model: 'deepseek-v4-flash' })
    const wrapper = mount(AiAssistantPanel, {
      props: { pageContext: { route: '/dashboard', title: '工作台' } },
      global: { stubs: { ElIcon: { template: '<i><slot /></i>' } } },
    })

    await wrapper.find('[data-test="ai-trigger"]').trigger('click')
    await flushPromises()
    const initialActions = wrapper.find('[data-test="ai-quick-actions"]')
    const form = wrapper.find('form')
    expect(initialActions.element.compareDocumentPosition(form.element) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy()

    await wrapper.find('[data-test="ai-input"]').setValue('分析当前情况')
    await form.trigger('submit')
    await flushPromises()
    const actionsAfterConversation = wrapper.find('[data-test="ai-quick-actions"]')
    expect(actionsAfterConversation.element.compareDocumentPosition(form.element) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy()
  })

  it('keeps the panel inside the viewport after dragging and remembers its new position', async () => {
    const originalWidth = window.innerWidth
    const originalHeight = window.innerHeight
    Object.defineProperty(window, 'innerWidth', { configurable: true, value: 900 })
    Object.defineProperty(window, 'innerHeight', { configurable: true, value: 400 })
    const wrapper = mount(AiAssistantPanel, {
      props: { pageContext: { route: '/dashboard', title: '工作台' } },
      global: { stubs: { ElIcon: { template: '<i><slot /></i>' } } },
    })
    await wrapper.find('[data-test="ai-trigger"]').trigger('click')
    const panel = wrapper.find('[data-test="ai-panel"]').element as HTMLElement
    vi.spyOn(panel, 'getBoundingClientRect').mockReturnValue({
      x: 40, y: 40, top: 40, left: 40, right: 240, bottom: 290, width: 200, height: 250, toJSON: () => ({}),
    } as DOMRect)

    await wrapper.find('[data-test="ai-panel-header"]').trigger('pointerdown', { button: 0, clientX: 50, clientY: 50 })
    window.dispatchEvent(new MouseEvent('pointermove', { clientX: 1000, clientY: 600 }))
    window.dispatchEvent(new MouseEvent('pointerup'))
    await flushPromises()

    expect(window.localStorage.getItem('ai-assistant-panel-position-v5')).toContain('684')
    expect(wrapper.find('[data-test="ai-panel"]').attributes('style')).toContain('left: 684px')
    Object.defineProperty(window, 'innerWidth', { configurable: true, value: originalWidth })
    Object.defineProperty(window, 'innerHeight', { configurable: true, value: originalHeight })
  })

  it('restores a saved desktop position, keeps the closed trigger in its default corner, and omits the reset-position button', async () => {
    window.localStorage.setItem('ai-assistant-panel-position-v5', JSON.stringify({ x: 88, y: 66 }))
    const wrapper = mount(AiAssistantPanel, {
      props: { pageContext: { route: '/dashboard', title: '工作台' } },
      global: { stubs: { ElIcon: { template: '<i><slot /></i>' } } },
    })
    await wrapper.find('[data-test="ai-trigger"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-test="ai-panel"]').attributes('style')).toContain('left: 88px')
    await wrapper.find('[aria-label="关闭助手"]').trigger('click')
    expect(wrapper.find('[data-test="ai-panel"]').exists()).toBe(false)
    expect(wrapper.find('.ai-assistant').attributes('style')).toBeUndefined()
    expect(wrapper.find('[aria-label="恢复 AI 助手默认位置"]').exists()).toBe(false)
  })

  it('renders common AI response structures as safe text instead of HTML', async () => {
    chatMock.mockResolvedValue({
      content: '# 操作结论\n**重点**：优先处理待审批事项。\n- 优先处理待审批事项\n> 注意时效\n| 状态 | 当前数量 |\n| --- | --- |\n| **可用** | 10 台 |\n使用 `设备编号` 检索。\n<script>window.bad = true</script>\n```\nconst task = "safe"\n```',
      model: 'deepseek-v4-flash',
    })
    const wrapper = mount(AiAssistantPanel, {
      props: { pageContext: { route: '/dashboard', title: '工作台' } },
      global: { stubs: { ElIcon: { template: '<i><slot /></i>' } } },
    })

    await wrapper.find('[data-test="ai-trigger"]').trigger('click')
    await wrapper.find('[data-test="ai-input"]').setValue('给我建议')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(wrapper.find('.ai-assistant__message-content h4').text()).toBe('操作结论')
    expect(wrapper.find('.ai-assistant__message-content ul').text()).toContain('优先处理待审批事项')
    expect(wrapper.find('.ai-assistant__message-content blockquote').text()).toContain('注意时效')
    expect(wrapper.find('.ai-assistant__message-content strong').text()).toContain('重点')
    expect(wrapper.find('.ai-assistant__table-wrap').text()).toContain('可用')
    expect(wrapper.find('.ai-assistant__table-wrap table').exists()).toBe(true)
    expect(wrapper.find('.ai-assistant__message-content pre').text()).toContain('const task = "safe"')
    expect(wrapper.find('script').exists()).toBe(false)
    expect(wrapper.text()).toContain('<script>window.bad = true</script>')
  })

  it('renders the structured operation analysis returned by the backend', async () => {
    capabilitiesMock.mockResolvedValue({
      actions: [{ intent: 'analyze_operations', label: '分析当前运营数据', prompt: '请分析当前运营数据。', draft: false }],
    })
    chatMock.mockResolvedValue({
      content: '运营数据已分析。',
      model: 'deepseek-v4-flash',
      intent: 'analyze_operations',
      analysis: {
        conclusion: '当前待审批耗材申请需要优先处理。',
        timeRange: '统计范围：当前时点；最近7天。',
        evidence: [{ name: '待审批耗材申请', value: 2, range: '当前实时状态' }],
        risks: ['耗材申请待处理 2 条。'],
        suggestions: ['优先处理耗材申请待办。'],
        scopes: ['耗材'],
      },
    })
    const wrapper = mount(AiAssistantPanel, {
      props: { pageContext: { route: '/dashboard', title: '工作台' } },
      global: { stubs: { ElIcon: { template: '<i><slot /></i>' } } },
    })

    await wrapper.find('[data-test="ai-trigger"]').trigger('click')
    await flushPromises()
    await wrapper.find('[data-test="ai-quick-actions"] button').trigger('click')
    await flushPromises()

    expect(chatMock).toHaveBeenCalledWith(expect.objectContaining({ intent: 'analyze_operations' }))
    expect(wrapper.find('[data-test="ai-analysis-card"]').text()).toContain('结论')
    expect(wrapper.find('[data-test="ai-analysis-card"]').text()).toContain('待审批耗材申请：2')
    expect(wrapper.find('[data-test="ai-analysis-card"]').text()).toContain('建议的下一步')
  })

  it('generates and applies an approval draft requested from the approval dialog', async () => {
    chatMock.mockResolvedValue({
      content: '建议通过。',
      model: 'deepseek-v4-flash',
      intent: 'draft_approval',
      draft: { type: 'draft_approval', content: '建议通过。', fields: { approvalComment: '建议通过。' } },
    })
    const completed = vi.fn()
    mount(AiAssistantPanel, {
      props: { pageContext: { route: '/materials', title: '耗材管理', module: 'materials' } },
      global: { stubs: { ElIcon: { template: '<i><slot /></i>' } } },
    })

    window.dispatchEvent(new CustomEvent('ai-approval-draft-request', {
      detail: { prompt: '请起草审批意见', onComplete: completed },
    }))
    await flushPromises()

    expect(chatMock).toHaveBeenCalledWith(expect.objectContaining({ intent: 'draft_approval', message: '请起草审批意见' }))
    const { useAiDraftStore } = await import('../stores/aiDraft')
    expect(useAiDraftStore().request).toMatchObject({ intent: 'draft_approval', fields: { approvalComment: '建议通过。' } })
    expect(completed).toHaveBeenCalledOnce()
  })

  it('uses borrowing wording for the shared purpose action on equipment pages', async () => {
    capabilitiesMock.mockResolvedValue({
      actions: [{ intent: 'draft_reservation', label: '生成预约用途', module: 'rooms', prompt: '请起草场地预约用途。', draft: true }],
    })
    const wrapper = mount(AiAssistantPanel, {
      props: { pageContext: { route: '/equipment', title: '设备管理', module: 'equipment' } },
      global: { stubs: { ElIcon: { template: '<i><slot /></i>' } } },
    })

    await wrapper.find('[data-test="ai-trigger"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-test="ai-quick-actions"]').text()).toContain('生成借用用途')
    expect(wrapper.find('[data-test="ai-quick-actions"]').text()).not.toContain('生成预约用途')
  })

  it('hides the unsupported approval draft action on the safety page', async () => {
    capabilitiesMock.mockResolvedValue({
      actions: [
        { intent: 'draft_approval', label: '生成审批意见', prompt: '起草审批意见', draft: true },
        { intent: 'draft_safety', label: '生成整改说明', module: 'safety', prompt: '起草整改说明', draft: true },
      ],
    })
    const wrapper = mount(AiAssistantPanel, {
      props: { pageContext: { route: '/safety', title: '安全管理', module: 'safety' } },
      global: { stubs: { ElIcon: { template: '<i><slot /></i>' } } },
    })

    await wrapper.find('[data-test="ai-trigger"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-test="ai-quick-actions"]').text()).toContain('生成整改说明')
    expect(wrapper.find('[data-test="ai-quick-actions"]').text()).not.toContain('生成审批意见')
  })

  it('uses safety self-check wording without adding student-only recommended questions', async () => {
    safetyTrainingQualificationMock.mockResolvedValue({ qualified: true, requiredCount: 1, passedCount: 1, studiedCount: 1 })
    createWorkflowMock.mockResolvedValue({
      id: 10, workflowNo: 'AIW-10', title: '实验活动筹备', status: 'in_progress', currentStep: 'safety_check', input: {},
      steps: [{ id: 13, stepKey: 'safety_check', stepOrder: 4, status: 'in_progress', draft: {} }],
    })
    capabilitiesMock.mockResolvedValue({
      actions: [
        { intent: 'analyze_operations', label: '分析本模块数据', prompt: '分析数据', draft: false },
        { intent: 'explain_page', label: '解释当前页', prompt: '解释页面', draft: false },
      ],
    })
    const wrapper = mount(AiAssistantPanel, {
      props: {
        pageContext: {
          route: '/rooms', title: '场地预约', module: 'rooms', recordSummary: { userType: 'student' },
        },
      },
      global: { stubs: { ElIcon: { template: '<i><slot /></i>' } } },
    })

    await wrapper.find('[data-test="ai-trigger"]').trigger('click')
    await flushPromises()

    const quickActionText = wrapper.find('[data-test="ai-quick-actions"]').text()
    expect(quickActionText).toContain('解释当前页')
    expect(quickActionText).not.toContain('查看我的安全准入')
    expect(quickActionText).not.toContain('生成本次实验安全自查')
    expect(quickActionText).not.toContain('报告安全隐患')
    expect(quickActionText).not.toContain('分析本模块数据')

    await wrapper.find('[data-test="ai-workflow"] button').trigger('click')
    await flushPromises()

    expect(wrapper.find('.ai-workflow__steps').text()).toContain('安全自查（进行中）')
    expect(wrapper.find('[data-test="ai-safety-qualification"]').text()).toContain('安全准入资格已通过')
    const checks = wrapper.findAll('[data-test="ai-safety-self-check"] input')
    expect(checks).toHaveLength(3)
    const confirmButton = wrapper.findAll('[data-test="ai-workflow"] button').find((button) => button.text().includes('确认完成安全自查'))
    expect(confirmButton!.attributes('disabled')).toBeDefined()
    for (const check of checks) await check.setValue(true)
    expect(confirmButton!.attributes('disabled')).toBeUndefined()
  })

  it('does not expose a duplicate direct application entry', async () => {
    const wrapper = mount(AiAssistantPanel, {
      props: { pageContext: { route: '/equipment', title: '设备管理', module: 'equipment' } },
      global: { stubs: { ElIcon: { template: '<i><slot /></i>' } } },
    })
    await wrapper.find('[data-test="ai-trigger"]').trigger('click')
    expect(wrapper.find('[data-test="ai-direct-action"]').exists()).toBe(false)
  })

  it('clears old page history after route changes', async () => {
    chatMock.mockResolvedValue({ content: '设备页面回复', model: 'deepseek-v4-flash' })
    const wrapper = mount(AiAssistantPanel, {
      props: { pageContext: { route: '/equipment', title: '设备管理', module: 'equipment' } },
      global: { stubs: { ElIcon: { template: '<i><slot /></i>' } } },
    })

    await wrapper.find('[data-test="ai-trigger"]').trigger('click')
    await wrapper.find('[data-test="ai-input"]').setValue('设备问题')
    await wrapper.find('form').trigger('submit')
    await flushPromises()
    await wrapper.setProps({ pageContext: { route: '/rooms', title: '场地预约', module: 'rooms' } })
    await flushPromises()
    await wrapper.find('[data-test="ai-input"]').setValue('预约问题')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(chatMock).toHaveBeenLastCalledWith(expect.objectContaining({
      pageContext: expect.objectContaining({ route: '/rooms', title: '场地预约', module: 'rooms' }),
      history: [{ role: 'assistant', content: expect.stringContaining('场地预约') }],
    }))
  })

  it('creates a workflow and previews its current action before execution', async () => {
    createWorkflowMock.mockResolvedValue({
      id: 8, workflowNo: 'AIW-8', title: '实验活动筹备', status: 'in_progress', currentStep: 'room_reservation', input: {},
      steps: [{ id: 11, stepKey: 'room_reservation', stepOrder: 1, status: 'in_progress', draft: {} }],
    })
    previewActionMock.mockResolvedValue({
      id: 12, actionNo: 'AIA-12', actionType: 'room_reservation', fields: {}, summary: '提交场地预约', status: 'pending_confirmation', warnings: ['会再次校验'],
    })
    const wrapper = mount(AiAssistantPanel, {
      props: { pageContext: { route: '/rooms', title: '场地预约', module: 'rooms' } },
      global: { stubs: { ElIcon: { template: '<i><slot /></i>' } } },
    })

    await wrapper.find('[data-test="ai-trigger"]').trigger('click')
    await flushPromises()
    await wrapper.find('[data-test="ai-workflow"] button').trigger('click')
    await flushPromises()
    expect(wrapper.find('[aria-label="选择实验室"]').text()).toContain('LAB-B402 / 物联网安全实验室B402（开放）')
    await wrapper.find('[aria-label="选择实验室"]').setValue('2')
    const numberInputs = wrapper.findAll('[data-test="ai-workflow"] input[type="number"]')
    await numberInputs[0].setValue('3')
    const dateInputs = wrapper.findAll('[data-test="ai-workflow"] input[type="datetime-local"]')
    await dateInputs[0].setValue('2026-07-20T08:00')
    await dateInputs[1].setValue('2026-07-20T10:00')
    await wrapper.find('[data-test="ai-workflow"] textarea').setValue('课程实验')
    const buttons = wrapper.findAll('[data-test="ai-workflow"] button')
    await buttons[buttons.length - 1].trigger('click')
    await flushPromises()

    expect(previewActionMock).toHaveBeenCalledWith(expect.objectContaining({ actionType: 'room_reservation', workflowId: 8 }))
    expect(wrapper.find('.ai-workflow__steps').text()).toContain('场地预约（进行中）')
    expect(wrapper.find('[data-test="ai-action-preview"]').text()).toContain('提交场地预约')
  })

  it('clears a failed confirmation preview so the step can be edited again', async () => {
    createWorkflowMock.mockResolvedValue({
      id: 9, workflowNo: 'AIW-9', title: '实验活动筹备', status: 'in_progress', currentStep: 'equipment_borrow', input: {},
      steps: [{ id: 12, stepKey: 'equipment_borrow', stepOrder: 2, status: 'in_progress', draft: { equipmentId: 3, purpose: '化学实验', startTime: '2026-07-20T08:00', endTime: '2026-07-20T10:00' } }],
    })
    previewActionMock.mockResolvedValue({ id: 13, actionNo: 'AIA-13', actionType: 'equipment_borrow', fields: {}, summary: '提交设备借用', status: 'pending_confirmation', warnings: [] })
    const { ApiBusinessError } = await import('../api/client')
    confirmActionMock.mockRejectedValue(new ApiBusinessError('设备当前不可用', 40000, ''))
    workflowMock.mockResolvedValue({
      id: 9, workflowNo: 'AIW-9', title: '实验活动筹备', status: 'in_progress', currentStep: 'equipment_borrow', input: {},
      steps: [{ id: 12, stepKey: 'equipment_borrow', stepOrder: 2, status: 'in_progress', draft: { equipmentId: 3, purpose: '化学实验', startTime: '2026-07-20T08:00', endTime: '2026-07-20T10:00' } }],
    })
    const wrapper = mount(AiAssistantPanel, {
      props: { pageContext: { route: '/equipment', title: '设备管理', module: 'equipment' } },
      global: { stubs: { ElIcon: { template: '<i><slot /></i>' } } },
    })

    await wrapper.find('[data-test="ai-trigger"]').trigger('click')
    await flushPromises()
    await wrapper.find('[data-test="ai-workflow"] button').trigger('click')
    await flushPromises()
    await wrapper.find('[data-test="ai-workflow"] textarea').setValue('化学实验')
    const previewButton = wrapper.findAll('[data-test="ai-workflow"] button').find((button) => button.text().includes('生成执行预览'))
    await previewButton!.trigger('click')
    await flushPromises()
    await wrapper.find('[data-test="ai-action-preview"] button:last-child').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-test="ai-action-preview"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="ai-error"]').text()).toContain('设备当前不可用')
  })
})
