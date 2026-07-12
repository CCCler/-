import { enableAutoUnmount, flushPromises, mount } from '@vue/test-utils'
import ElementPlus from 'element-plus'
import { createPinia } from 'pinia'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import SystemView from './SystemView.vue'
import systemViewSource from './SystemView.vue?raw'

const api = vi.hoisted(() => ({
  users: vi.fn(), roles: vi.fn(), permissionTree: vi.fn(), createUser: vi.fn(),
  updateUserStatus: vi.fn(), deleteUser: vi.fn(), assignUserRoles: vi.fn(),
  createRole: vi.fn(), updateRoleStatus: vi.fn(), deleteRole: vi.fn(),
  rolePermissionTree: vi.fn(), assignRolePermissions: vi.fn(),
}))
vi.mock('../api/system-rbac', () => ({ systemRbacApi: api }))
enableAutoUnmount(afterEach)

describe('SystemView RBAC center', () => {
  beforeEach(() => {
    Object.values(api).forEach((mock) => mock.mockReset())
    api.users.mockResolvedValue({ records: [{ id: 1, username: 'admin', realName: '系统管理员', dept: '实验中心', status: 'enabled', roleNames: '系统管理员' }], total: 1, page: 1, size: 10 })
    api.roles.mockResolvedValue({ records: [{ id: 1, roleCode: 'ROLE_ADMIN', roleName: '系统管理员', userCount: 1, permissionCount: 15, status: 'enabled', isSystem: true }], total: 1, page: 1, size: 10 })
    api.permissionTree.mockResolvedValue([])
  })

  it('loads enterprise user and role management without legacy health panels', async () => {
    const wrapper = mount(SystemView, { global: { plugins: [createPinia(), ElementPlus] } })
    await flushPromises()
    expect(wrapper.text()).toContain('RBAC 管理中心')
    expect(wrapper.text()).toContain('用户管理')
    expect(wrapper.text()).toContain('角色管理')
    expect(wrapper.text()).not.toContain('接口日志')
    expect(wrapper.text()).not.toContain('系统健康')
    expect(api.users).toHaveBeenCalled()
    expect(api.roles).toHaveBeenCalled()
  })

  it('constrains the grid and table viewport so columns cannot grow the page continuously', () => {
    expect(systemViewSource).toMatch(/\.rbac-shell\{[^}]*min-width:0/)
    expect(systemViewSource).toMatch(/\.rbac-tabs\{[^}]*min-width:0/)
    expect(systemViewSource).toMatch(/\.rbac-table\{[^}]*width:100%/)
  })
})
