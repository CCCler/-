import { mount } from '@vue/test-utils'
import ElementPlus from 'element-plus'
import { describe, expect, it, vi } from 'vitest'
import RegisterView from './RegisterView.vue'

const routerMocks = vi.hoisted(() => ({
  push: vi.fn(),
}))

const apiMocks = vi.hoisted(() => ({
  register: vi.fn(),
}))

vi.mock('vue-router', () => ({
  useRouter: () => ({ push: routerMocks.push }),
}))

vi.mock('../api/modules', () => ({
  authApi: apiMocks,
}))

describe('RegisterView', () => {
  it('does not expose role selection and blocks mismatched passwords', async () => {
    const wrapper = mount(RegisterView, {
      global: {
        plugins: [ElementPlus],
        stubs: ['RouterLink'],
      },
    })

    expect(wrapper.text()).toContain('注册账号默认为学生账号')
    expect(wrapper.text()).not.toContain('角色选择')
    expect(wrapper.find('select').exists()).toBe(false)

    await wrapper.find('input[placeholder="请输入用户名"]').setValue('zhangsan')
    await wrapper.find('input[placeholder="请输入真实姓名"]').setValue('张三')
    await wrapper.find('input[placeholder="至少 6 位"]').setValue('123456')
    await wrapper.find('input[placeholder="请再次输入密码"]').setValue('123457')
    await wrapper.get('form').trigger('submit')

    expect(apiMocks.register).not.toHaveBeenCalled()
  })
})
