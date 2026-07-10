import { enableAutoUnmount, flushPromises, mount } from '@vue/test-utils'
import ElementPlus from 'element-plus'
import { createPinia } from 'pinia'
import { afterEach, describe, expect, it, vi } from 'vitest'
import ExtensionsView from './ExtensionsView.vue'

const apiMocks = vi.hoisted(() => ({
  modules: vi.fn(),
}))

vi.mock('../api/modules', () => ({
  extensionApi: apiMocks,
  extensionMockData: {
    samples: [],
    elnEntries: [],
    researchActivities: [],
    panoramas: [],
    panoramaHotspots: [],
    apiClients: [],
    apiLogs: [],
    serverNodes: [],
    backupRecords: [],
  },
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

    expect(wrapper.text()).toContain('样品送检')
    expect(wrapper.text()).not.toContain('3D 全景展示')
  })
})
