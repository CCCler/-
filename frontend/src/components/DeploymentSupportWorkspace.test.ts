import { enableAutoUnmount, flushPromises, mount } from '@vue/test-utils'
import ElementPlus from 'element-plus'
import { createPinia, setActivePinia } from 'pinia'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import DeploymentSupportWorkspace from './DeploymentSupportWorkspace.vue'
import { useAuthStore } from '../stores/auth'
import type { UserType } from '../types/api'

const apiMocks = vi.hoisted(() => ({
  systemHealth: vi.fn(), systemNodes: vi.fn(), systemLogs: vi.fn(), systemBackups: vi.fn(), createSystemBackup: vi.fn(),
}))

vi.mock('../api/modules', () => ({ extensionApi: apiMocks }))
enableAutoUnmount(afterEach)

describe('DeploymentSupportWorkspace', () => {
  beforeEach(() => {
    Object.values(apiMocks).forEach((mock) => mock.mockReset())
    apiMocks.systemHealth.mockResolvedValue({ status: 'UP', database: 'UP', redis: 'NOT_CONFIGURED', version: '0.1.0' })
    apiMocks.systemNodes.mockResolvedValue([{ id: 1, nodeNo: 'api-01', nodeName: '应用节点', ip: '127.0.0.1', role: 'api', serviceStatus: 'UP' }])
    apiMocks.systemLogs.mockResolvedValue([{ id: 1, level: 'INFO', serviceName: 'backend-api', message: 'Application started', loggedAt: '2026-07-11 10:00:00' }])
    apiMocks.systemBackups.mockResolvedValue([{ id: 1, backupNo: 'BK-001', backupType: 'mysql', target: '/backup/lab.sql', backupStatus: '成功', createdAt: '2026-07-11 10:00:00' }])
    apiMocks.createSystemBackup.mockResolvedValue({ id: 2, backupNo: 'BK-002', backupStatus: '成功' })
  })

  function mountWorkspace(userType: UserType, permissions = ['system:monitor:view', 'system:monitor:log:view', 'system:monitor:backup:record']) {
    const pinia = createPinia()
    setActivePinia(pinia)
    const auth = useAuthStore(pinia)
    auth.user = { id: 1, username: 'tester', realName: '测试用户', userType, dept: '实验中心', status: 'enabled' }
    auth.permissions = permissions
    return mount(DeploymentSupportWorkspace, { global: { plugins: [pinia, ElementPlus] } })
  }

  it('loads deployment health, node, log and backup data', async () => {
    const wrapper = mountWorkspace('admin')
    await flushPromises()
    expect(apiMocks.systemHealth).toHaveBeenCalledOnce()
    expect(apiMocks.systemNodes).toHaveBeenCalledOnce()
    expect(apiMocks.systemLogs).toHaveBeenCalledOnce()
    expect(apiMocks.systemBackups).toHaveBeenCalledOnce()
    expect(wrapper.text()).toContain('应用节点')
    expect(wrapper.text()).toContain('Application started')
  })

  it('only requests and renders sections allowed by concrete permissions', async () => {
    const wrapper = mountWorkspace('teacher', ['system:monitor:log:view'])
    await flushPromises()
    expect(apiMocks.systemLogs).toHaveBeenCalledOnce()
    expect(apiMocks.systemHealth).not.toHaveBeenCalled()
    expect(apiMocks.systemNodes).not.toHaveBeenCalled()
    expect(apiMocks.systemBackups).not.toHaveBeenCalled()
    expect(wrapper.text()).not.toContain('登记备份记录')
  })

  it('does not submit an incomplete backup form', async () => {
    const wrapper = mountWorkspace('admin')
    await flushPromises()
    await wrapper.findAll('button').find((button) => button.text().includes('登记备份记录'))!.trigger('click')
    await wrapper.findAll('button').find((button) => button.text().includes('确认登记'))!.trigger('click')
    expect(apiMocks.createSystemBackup).not.toHaveBeenCalled()
  })

  it('validates and submits backup registration for authorized users', async () => {
    const wrapper = mountWorkspace('admin')
    await flushPromises()
    await wrapper.findAll('button').find((button) => button.text().includes('登记备份记录'))!.trigger('click')
    await wrapper.find('input[placeholder="例如 /backup/lab_management.sql"]').setValue('/backup/lab_management.sql')
    await wrapper.findAll('button').find((button) => button.text().includes('确认登记'))!.trigger('click')
    await flushPromises()
    expect(apiMocks.createSystemBackup).toHaveBeenCalledWith({ backupType: 'mysql', filePath: '/backup/lab_management.sql' })
    expect(apiMocks.systemBackups).toHaveBeenCalledTimes(2)
    expect(apiMocks.systemNodes).toHaveBeenCalledTimes(1)
  })
})
