import { enableAutoUnmount, flushPromises, mount } from '@vue/test-utils'
import ElementPlus from 'element-plus'
import { createPinia, setActivePinia } from 'pinia'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import ExtensionSamplePanel from './ExtensionSamplePanel.vue'
import { useAuthStore } from '../stores/auth'

const apiMocks = vi.hoisted(() => ({
  samples: vi.fn(), inspectionApplications: vi.fn(), inspectionTasks: vi.fn(), inspectionReports: vi.fn(),
  createSample: vi.fn(), createInspectionApplication: vi.fn(), assignInspectionTask: vi.fn(), createInspectionReport: vi.fn(),
  users: vi.fn(),
}))

vi.mock('../api/modules', () => ({
  extensionApi: {
    samples: apiMocks.samples,
    inspectionApplications: apiMocks.inspectionApplications,
    inspectionTasks: apiMocks.inspectionTasks,
    inspectionReports: apiMocks.inspectionReports,
    createSample: apiMocks.createSample,
    createInspectionApplication: apiMocks.createInspectionApplication,
    assignInspectionTask: apiMocks.assignInspectionTask,
    createInspectionReport: apiMocks.createInspectionReport,
  },
  systemApi: { users: apiMocks.users },
}))

enableAutoUnmount(afterEach)

describe('ExtensionSamplePanel', () => {
  beforeEach(() => {
    Object.values(apiMocks).forEach((mock) => mock.mockReset())
    apiMocks.samples.mockResolvedValue([])
    apiMocks.inspectionApplications.mockResolvedValue([])
    apiMocks.inspectionTasks.mockResolvedValue([])
    apiMocks.inspectionReports.mockResolvedValue([])
    apiMocks.users.mockResolvedValue([])
    apiMocks.createSample.mockResolvedValue({ sampleNo: 'SMP-001' })
  })

  function mountPanel() {
    const pinia = createPinia()
    setActivePinia(pinia)
    const auth = useAuthStore(pinia)
    auth.roles = ['ROLE_ADMIN']
    auth.user = { id: 1, username: 'admin', realName: '系统管理员', userType: 'admin', dept: '实验中心', status: 'enabled' }
    return mount(ExtensionSamplePanel, { global: { plugins: [pinia, ElementPlus] } })
  }

  it('loads sample business lists from the real API client', async () => {
    const wrapper = mountPanel()
    await flushPromises()
    expect(apiMocks.samples).toHaveBeenCalledOnce()
    expect(apiMocks.inspectionApplications).toHaveBeenCalledOnce()
    expect(apiMocks.inspectionTasks).toHaveBeenCalledOnce()
    expect(apiMocks.inspectionReports).toHaveBeenCalledOnce()
    expect(wrapper.text()).toContain('样品列表')
  })

  it('does not submit an incomplete sample form', async () => {
    const wrapper = mountPanel()
    await flushPromises()
    await wrapper.findAll('button').find((button) => button.text().includes('登记样品'))!.trigger('click')
    await wrapper.findAll('button').find((button) => button.text() === '提交')!.trigger('click')
    expect(apiMocks.createSample).not.toHaveBeenCalled()
  })
})
