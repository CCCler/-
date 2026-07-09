import { enableAutoUnmount, flushPromises, mount } from '@vue/test-utils'
import ElementPlus from 'element-plus'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import SystemView from './SystemView.vue'

const apiMocks = vi.hoisted(() => ({
  users: vi.fn(),
  roles: vi.fn(),
  permissions: vi.fn(),
  apiLogs: vi.fn(),
  health: vi.fn(),
  createUser: vi.fn(),
}))

vi.mock('../api/modules', () => ({
  systemApi: apiMocks,
}))

enableAutoUnmount(afterEach)

describe('SystemView', () => {
  beforeEach(() => {
    apiMocks.users.mockReset()
    apiMocks.roles.mockReset()
    apiMocks.permissions.mockReset()
    apiMocks.apiLogs.mockReset()
    apiMocks.health.mockReset()
    apiMocks.createUser.mockReset()
    apiMocks.users.mockResolvedValue([{ id: 1, username: 'admin', realName: '管理员', dept: '实验中心', status: 'enabled' }])
    apiMocks.roles.mockResolvedValue([])
    apiMocks.permissions.mockResolvedValue([])
    apiMocks.apiLogs.mockResolvedValue([])
    apiMocks.health.mockResolvedValue({ status: 'UP' })
    apiMocks.createUser.mockResolvedValue({ username: 'teacher_new', status: 'enabled' })
  })

  it('creates a user from the system management dialog and refreshes the list', async () => {
    const wrapper = mount(SystemView, {
      global: {
        plugins: [ElementPlus],
      },
    })

    await flushPromises()
    await wrapper.find('.system-create-user').trigger('click')
    await flushPromises()

    expect(wrapper.find('.system-user-dialog').exists()).toBe(true)

    const inputs = wrapper.findAll('.system-user-dialog input')
    await inputs[0].setValue('teacher_new')
    await inputs[1].setValue('新教师')
    await inputs[2].setValue('实验中心')
    await wrapper.find('.system-user-submit').trigger('click')
    await flushPromises()

    expect(apiMocks.createUser).toHaveBeenCalledWith({
      username: 'teacher_new',
      realName: '新教师',
      dept: '实验中心',
      userType: 'teacher',
      phone: '',
      email: '',
    })
    expect(apiMocks.users).toHaveBeenCalledTimes(2)
  })
})
