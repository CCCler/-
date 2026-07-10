import { enableAutoUnmount, flushPromises, mount } from '@vue/test-utils'
import ElementPlus from 'element-plus'
import { createPinia, setActivePinia } from 'pinia'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import ResearchWorkspace from './ResearchWorkspace.vue'
import { useAuthStore } from '../stores/auth'

const apiMocks = vi.hoisted(() => ({
  researchProjects: vi.fn(),
  researchActivities: vi.fn(),
  researchMinutes: vi.fn(),
  researchOutputs: vi.fn(),
  createResearchProject: vi.fn(),
  createResearchActivity: vi.fn(),
  approveResearchActivity: vi.fn(),
  createResearchMinutes: vi.fn(),
  createResearchOutput: vi.fn(),
}))

vi.mock('../api/modules', () => ({ extensionApi: apiMocks }))

enableAutoUnmount(afterEach)

describe('ResearchWorkspace', () => {
  beforeEach(() => {
    Object.values(apiMocks).forEach((mock) => mock.mockReset())
    apiMocks.researchProjects.mockResolvedValue([{ id: 1, projectNo: 'RP-001', projectName: '环境感知', leader: '李明', period: '2026.07-2026.12', status: 'active' }])
    apiMocks.researchActivities.mockResolvedValue([{ id: 2, activityNo: 'RA-001', projectNo: 'RP-001', activityName: '阶段研讨', resources: ['LAB-A302'], status: 'pending', scheduledAt: '2026-07-12 14:00' }])
    apiMocks.researchMinutes.mockResolvedValue([])
    apiMocks.researchOutputs.mockResolvedValue([])
  })

  function mountWorkspace(userType: 'leader' | 'researcher') {
    const pinia = createPinia()
    setActivePinia(pinia)
    const auth = useAuthStore(pinia)
    auth.user = { id: 1, username: 'tester', realName: '测试用户', userType, dept: '实验中心', status: 'enabled' }
    return mount(ResearchWorkspace, { global: { plugins: [pinia, ElementPlus] } })
  }

  it('loads real research lists and shows approval to a leader', async () => {
    const wrapper = mountWorkspace('leader')
    await flushPromises()

    expect(apiMocks.researchProjects).toHaveBeenCalledOnce()
    expect(wrapper.text()).toContain('环境感知')

    await wrapper.findAll('.el-tabs__item')[1].trigger('click')
    await flushPromises()
    expect(wrapper.find('.research-approval-action').exists()).toBe(true)
  })

  it('hides approval from a researcher', async () => {
    const wrapper = mountWorkspace('researcher')
    await flushPromises()

    await wrapper.findAll('.el-tabs__item')[1].trigger('click')
    await flushPromises()
    expect(wrapper.find('.research-approval-action').exists()).toBe(false)
  })
})
