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
    auth.menus = [
      { path: '/dashboard', title: '工作台', icon: 'DataBoard', permission: 'dashboard:view' },
      { path: '/equipment', title: '设备管理', icon: 'Cpu', permission: 'equipment:view' },
      { path: '/iot', title: '环境监测', icon: 'Monitor', permission: 'iot:view' },
      { path: '/teaching', title: '教学管理', icon: 'Reading', permission: 'teaching:view' },
      { path: '/system', title: '系统管理', icon: 'Setting', permission: 'system:view' },
    ]
  })

  it('renders grouped left navigation for the research console shell', () => {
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
  })
})
