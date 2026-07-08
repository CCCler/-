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
    vi.stubEnv('VITE_USE_MOCK', 'true')
    vi.stubEnv('VITE_REAL_API_MODULES', '')
    vi.useRealTimers()
  })

  it('renders empty username and password fields without captcha', () => {
    const wrapper = mount(LoginView, {
      global: {
        plugins: [ElementPlus],
        stubs: ['RouterLink'],
      },
    })

    const username = wrapper.find('input[placeholder="用户名"]')
    const password = wrapper.find('input[placeholder="密码"]')

    expect(wrapper.text()).toContain('智慧实验室运行及管理平台')
    expect(username.exists()).toBe(true)
    expect(password.exists()).toBe(true)
    expect((username.element as HTMLInputElement).value).toBe('')
    expect((password.element as HTMLInputElement).value).toBe('')
    expect(wrapper.text()).not.toContain('验证码')
  })

  it('logs in and redirects when the login form is submitted', async () => {
    vi.useFakeTimers()
    const wrapper = mount(LoginView, {
      global: {
        plugins: [ElementPlus],
      },
    })

    await wrapper.find('input[placeholder="用户名"]').setValue('admin')
    await wrapper.find('input[placeholder="密码"]').setValue('demo')
    await wrapper.get('form').trigger('submit')
    await vi.runAllTimersAsync()

    expect(localStorage.getItem('lab-platform-token')).toBe('mock-token-admin')
    expect(routerMocks.push).toHaveBeenCalledWith('/dashboard')
    vi.useRealTimers()
  })
})
