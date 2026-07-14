import { enableAutoUnmount, flushPromises, mount } from '@vue/test-utils'
import ElementPlus from 'element-plus'
import { createPinia } from 'pinia'
import { afterEach, describe, expect, it, vi } from 'vitest'
import ExtensionsView from './ExtensionsView.vue'

const apiMocks = vi.hoisted(() => ({
  modules: vi.fn(),
  samples: vi.fn().mockResolvedValue([]),
  inspectionApplications: vi.fn().mockResolvedValue([]),
  inspectionTasks: vi.fn().mockResolvedValue([]),
  inspectionReports: vi.fn().mockResolvedValue([]),
  elnEntries: vi.fn().mockResolvedValue([]),
  researchActivities: vi.fn().mockResolvedValue([]),
  panoramas: vi.fn().mockResolvedValue([]),
  apiClients: vi.fn().mockResolvedValue([]),
  apiLogs: vi.fn().mockResolvedValue([]),
  systemNodes: vi.fn().mockResolvedValue([]),
  systemBackups: vi.fn().mockResolvedValue([]),
}))

vi.mock('../api/modules', () => ({
  extensionApi: apiMocks,
  systemApi: { users: vi.fn().mockResolvedValue([]) },
}))

enableAutoUnmount(afterEach)

describe('ExtensionsView', () => {
  it('renders the research workspace without module documentation blocks', async () => {
    apiMocks.modules.mockResolvedValue([{
      key: 'research',
      name: '科研活动',
      subsystem: '科研活动管理子系统',
      description: '科研业务',
      roles: [],
      statuses: [],
      features: [],
      flow: [],
      tables: [],
      endpoints: [],
    }])

    const wrapper = mount(ExtensionsView, {
      global: {
        plugins: [createPinia(), ElementPlus],
        stubs: { ResearchWorkspace: { template: '<div>科研工作台</div>' } },
      },
    })
    await flushPromises()

    expect(wrapper.text()).toContain('科研工作台')
    expect(wrapper.text()).not.toContain('参与角色')
    expect(wrapper.text()).not.toContain('核心数据表')
    expect(wrapper.text()).not.toContain('典型流程')
    expect(wrapper.text()).not.toContain('核心功能项')
    expect(wrapper.text()).not.toContain('接口清单')
  })

  it('does not duplicate the sample workspace after it moved to a standalone route', async () => {
    apiMocks.modules.mockResolvedValue([{
      key: 'sample',
      name: '样品送检',
      subsystem: '样品送检子系统',
      description: '样品业务',
      roles: ['科研人员'],
      statuses: ['已接入'],
      features: [{ title: '样品登记', description: '登记样品' }],
      flow: ['登记样品'],
      tables: ['sample'],
      endpoints: [{ feature: '样品登记', method: 'POST', path: '/api/samples' }],
    }])

    const wrapper = mount(ExtensionsView, {
      global: {
        plugins: [createPinia(), ElementPlus],
        stubs: { ExtensionSamplePanel: { template: '<div>样品业务工作台</div>' } },
      },
    })
    await flushPromises()

    expect(wrapper.text()).toContain('扩展业务工作台')
    expect(wrapper.text()).not.toContain('样品业务工作台')
    expect(wrapper.text()).not.toContain('参与角色')
    expect(wrapper.text()).not.toContain('核心数据表')
    expect(wrapper.text()).not.toContain('典型流程')
    expect(wrapper.text()).not.toContain('核心功能项')
    expect(wrapper.text()).not.toContain('接口清单')
    expect(wrapper.text()).not.toContain('样品送检数据')
  })

  it('hides the 3D panorama module from extension secondary navigation', async () => {
    apiMocks.modules.mockResolvedValue([
      {
        key: 'sample',
        name: '样品送检',
        subsystem: '样品送检子系统',
        description: '样品业务',
        roles: [],
        statuses: [],
        features: [],
        flow: [],
        tables: [],
        endpoints: [],
      },
      {
        key: 'panorama',
        name: '3D 全景展示',
        subsystem: '3D 全景展示子系统',
        description: '全景业务',
        roles: [],
        statuses: [],
        features: [],
        flow: [],
        tables: [],
        endpoints: [],
      },
    ])

    const wrapper = mount(ExtensionsView, {
      global: {
        plugins: [createPinia(), ElementPlus],
        stubs: { ResearchWorkspace: { template: '<div />' } },
      },
    })
    await flushPromises()

    const navigation = wrapper.find('.extension-tabs').text()
    expect(navigation).not.toContain('样品送检')
    expect(navigation).not.toContain('3D 全景展示')
  })
})
