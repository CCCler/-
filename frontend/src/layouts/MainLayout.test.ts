import { mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { useAuthStore } from '../stores/auth'
import MainLayout from './MainLayout.vue'

vi.mock('vue-router', () => ({
  RouterView: { template: '<main data-test="router-view" />' },
  useRoute: () => ({ meta: { title: '运行工作台' } }),
  useRouter: () => ({ push: vi.fn() }),
}))

describe('MainLayout', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    const auth = useAuthStore()
    auth.user = {
      id: 1,
      username: 'admin',
      realName: '系统管理员',
      userType: 'admin',
      dept: '计算机学院',
      status: 'enabled',
    }
    auth.permissions = ['dashboard:view', 'equipment:view', 'iot:view', 'teaching:view', 'system:view']
    auth.menus = []
  })

  it('renders grouped left navigation from permissions when backend menus are absent', () => {
    const wrapper = mount(MainLayout, {
      global: {
        stubs: {
          ElButton: { template: '<button><slot /></button>' },
          ElIcon: { template: '<i><slot /></i>' },
          ElInput: { template: '<input />' },
          ElMenu: { template: '<nav><slot /></nav>' },
          ElMenuItem: { template: '<a><slot name="title" /></a>' },
        },
      },
    })

    expect(wrapper.text()).toContain('智慧实验室运行及管理平台')
    expect(wrapper.text()).toContain('核心业务')
    expect(wrapper.text()).toContain('运行监控')
    expect(wrapper.text()).toContain('教学科研')
    expect(wrapper.text()).toContain('系统管理')
    expect(wrapper.text()).toContain('设备管理')
  })
})
