import { mount } from '@vue/test-utils'
import ElementPlus from 'element-plus'
import { createPinia, setActivePinia } from 'pinia'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { nextTick } from 'vue'
import LoginView from './LoginView.vue'

const routerMocks = vi.hoisted(() => ({
  push: vi.fn(),
}))

const apiMocks = vi.hoisted(() => ({
  login: vi.fn(),
}))

vi.mock('vue-router', () => ({
  useRoute: () => ({ query: {} }),
  useRouter: () => ({ push: routerMocks.push }),
}))

vi.mock('../api/modules', () => ({
  authApi: apiMocks,
}))

describe('LoginView', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
    sessionStorage.clear()
    routerMocks.push.mockClear()
    apiMocks.login.mockReset()
    apiMocks.login.mockResolvedValue({
      token: 'jwt-token',
      user: { id: 1, username: 'admin', realName: '管理员', userType: 'admin', dept: '实验中心', status: 'enabled' },
      permissions: ['dashboard:view'],
      menus: [{ path: '/dashboard', title: '工作台', icon: 'DataBoard', permission: 'dashboard:view' }],
    })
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
    expect(wrapper.text()).toContain('还没有账号？')
    expect(wrapper.find('[data-test="login-character-stage"]').exists()).toBe(true)
  })

  it('passes username and password focus states to the character stage', async () => {
    const wrapper = mount(LoginView, {
      global: {
        plugins: [ElementPlus],
      },
    })
    const stage = wrapper.get('[data-test="login-character-stage"]')
    const username = wrapper.find('input[placeholder="用户名"]')
    const password = wrapper.find('input[placeholder="密码"]')

    await username.trigger('focusin')
    await nextTick()

    expect(stage.classes()).toContain('is-username-focus')

    await username.trigger('focusout')
    await password.trigger('focusin')
    await nextTick()

    expect(stage.classes()).toContain('is-password-focus')

    await password.trigger('focusout')
    await nextTick()

    expect(stage.classes()).not.toContain('is-password-focus')
  })

  it('logs in and redirects when the login form is submitted', async () => {
    vi.useFakeTimers()
    const wrapper = mount(LoginView, {
      global: {
        plugins: [ElementPlus],
        stubs: ['RouterLink'],
      },
    })

    await wrapper.find('input[placeholder="用户名"]').setValue('admin')
    await wrapper.find('input[placeholder="密码"]').setValue('demo')
    await wrapper.get('form').trigger('submit')
    await vi.advanceTimersByTimeAsync(320)

    expect(localStorage.getItem('lab-platform-token')).toBe('jwt-token')
    expect(routerMocks.push).toHaveBeenCalledWith('/dashboard')
    wrapper.unmount()
    vi.useRealTimers()
  })

  it('shows an error mood when login fails', async () => {
    vi.useFakeTimers()
    apiMocks.login.mockRejectedValueOnce(new Error('密码错误'))
    const wrapper = mount(LoginView, {
      global: {
        plugins: [ElementPlus],
      },
    })

    await wrapper.find('input[placeholder="用户名"]').setValue('admin')
    await wrapper.find('input[placeholder="密码"]').setValue('bad-password')
    await wrapper.get('form').trigger('submit')
    await vi.advanceTimersByTimeAsync(0)

    expect(wrapper.get('[data-test="login-character-stage"]').classes()).toContain('is-login-error')

    await vi.advanceTimersByTimeAsync(900)

    expect(wrapper.get('[data-test="login-character-stage"]').classes()).not.toContain('is-login-error')

    wrapper.unmount()
    vi.useRealTimers()
  })

  it('redirects an administrator challenge without storing a bearer token', async () => {
    apiMocks.login.mockResolvedValueOnce({ requiresFaceVerification: true, faceTicket: 'face-ticket', livenessAction: 'BLINK', expiresIn: 120 })
    const wrapper = mount(LoginView, { global: { plugins: [ElementPlus], stubs: ['RouterLink'] } })
    await wrapper.find('input[placeholder="用户名"]').setValue('admin')
    await wrapper.find('input[placeholder="密码"]').setValue('demo')

    await wrapper.get('form').trigger('submit')
    await nextTick()

    expect(routerMocks.push).toHaveBeenCalledWith('/face-verify')
    expect(localStorage.getItem('lab-platform-token')).toBeNull()
    expect(sessionStorage.getItem('lab-platform-face-ticket')).toBe('face-ticket')
  })
})
