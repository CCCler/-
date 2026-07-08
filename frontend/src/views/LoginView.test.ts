import { mount } from '@vue/test-utils'
import ElementPlus from 'element-plus'
import { createPinia, setActivePinia } from 'pinia'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import LoginView from './LoginView.vue'

const routerMocks = vi.hoisted(() => ({
  push: vi.fn(),
}))

vi.mock('vue-router', () => ({
  useRoute: () => ({ query: {} }),
  useRouter: () => ({ push: routerMocks.push }),
}))

describe('LoginView', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
    routerMocks.push.mockClear()
    vi.useRealTimers()
  })

  it('renders username and password fields', () => {
    const wrapper = mount(LoginView, {
      global: {
        plugins: [ElementPlus],
        stubs: ['RouterLink'],
      },
    })

    expect(wrapper.text()).toContain('智慧实验室运行及管理平台')
    expect(wrapper.find('input[placeholder="用户名"]').exists()).toBe(true)
    expect(wrapper.find('input[placeholder="密码"]').exists()).toBe(true)
  })

  it('logs in and redirects when the login button is clicked', async () => {
    vi.useFakeTimers()
    const wrapper = mount(LoginView, {
      global: {
        plugins: [ElementPlus],
      },
    })

    await wrapper.find('input[placeholder="密码"]').setValue('demo')
    await wrapper.get('form').trigger('submit')
    await vi.runAllTimersAsync()

    expect(localStorage.getItem('lab-platform-token')).toBe('mock-token-admin')
    expect(routerMocks.push).toHaveBeenCalledWith('/dashboard')
    vi.useRealTimers()
  })
})
