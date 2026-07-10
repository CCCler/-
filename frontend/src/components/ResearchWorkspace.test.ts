import { enableAutoUnmount, flushPromises, mount } from '@vue/test-utils'
import ElementPlus from 'element-plus'
import { createPinia, setActivePinia } from 'pinia'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import ResearchWorkspace from './ResearchWorkspace.vue'
import { useAuthStore } from '../stores/auth'
import type { UserType } from '../types/api'

const apiMocks = vi.hoisted(() => ({
  researchProjects: vi.fn(),
  researchProjectOptions: vi.fn(),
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
    apiMocks.researchProjectOptions.mockResolvedValue([{ id: 1, projectNo: 'RP-001', projectName: '环境感知' }])
    apiMocks.researchActivities.mockResolvedValue([{ id: 2, activityNo: 'RA-001', projectNo: 'RP-001', activityName: '阶段研讨', resources: ['LAB-A302'], status: 'pending', scheduledAt: '2026-07-12 14:00' }])
    apiMocks.researchMinutes.mockResolvedValue([])
    apiMocks.researchOutputs.mockResolvedValue([])
  })

  function mountWorkspace(userType: UserType) {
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

  it('shows only activities to a laboratory manager and loads limited project options', async () => {
    const wrapper = mountWorkspace('manager')
    await flushPromises()

    expect(wrapper.findAll('.el-tabs__item')).toHaveLength(1)
    expect(wrapper.text()).toContain('活动申请')
    expect(apiMocks.researchProjects).not.toHaveBeenCalled()
    expect(apiMocks.researchProjectOptions).toHaveBeenCalledOnce()
    expect(wrapper.find('.research-approval-action').exists()).toBe(true)
  })

  it('does not render research tabs or request research data for an unauthorized user', async () => {
    const wrapper = mountWorkspace('student')
    await flushPromises()

    expect(wrapper.text()).toContain('当前身份暂无科研功能权限')
    expect(wrapper.findAll('.el-tabs__item')).toHaveLength(0)
    expect(apiMocks.researchProjects).not.toHaveBeenCalled()
    expect(apiMocks.researchActivities).not.toHaveBeenCalled()
  })

  it('keeps the activity list available when another research list fails to load', async () => {
    apiMocks.researchProjects.mockRejectedValueOnce(new Error('projects unavailable'))
    const wrapper = mountWorkspace('researcher')
    await flushPromises()

    await wrapper.findAll('.el-tabs__item')[1].trigger('click')
    await flushPromises()
    expect(wrapper.text()).toContain('阶段研讨')
  })
})
