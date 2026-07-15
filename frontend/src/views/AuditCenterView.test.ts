import { mount, flushPromises } from '@vue/test-utils'
import ElementPlus from 'element-plus'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import AuditCenterView from './AuditCenterView.vue'

const apiMocks = vi.hoisted(() => ({
  operations: vi.fn(), statistics: vi.fn(), modules: vi.fn(), detail: vi.fn(), exportOperations: vi.fn(),
}))
vi.mock('../api/audit', () => ({ auditApi: apiMocks }))

describe('AuditCenterView', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    apiMocks.operations.mockResolvedValue({ records: [{ id: 1, auditNo: 'AUD-1', operationName: '分配用户角色', module: 'system', operatorUsername: 'admin', requestMethod: 'PUT', requestUri: '/api/system/rbac/users/8/roles', success: true, costMs: 25, createdAt: '2026-07-12T10:00:00' }], total: 1, page: 1, size: 20 })
    apiMocks.statistics.mockResolvedValue({ totalCount: 1, successCount: 1, failureCount: 0, todayCount: 1, averageCostMs: 25 })
    apiMocks.modules.mockResolvedValue([
      { module: 'teaching', count: 2644 },
      { module: 'auth', count: 86 },
      { module: 'system', count: 17 },
    ])
  })
  it('loads statistics and operation records', async () => {
    const wrapper = mount(AuditCenterView, { global: { plugins: [ElementPlus] } })
    await flushPromises()
    expect(wrapper.text()).toContain('操作审计中心')
    expect(wrapper.text()).toContain('分配用户角色')
    expect(wrapper.text()).toContain('AUD-1')
    expect(apiMocks.operations).toHaveBeenCalled()
    expect(apiMocks.operations).toHaveBeenCalledWith(expect.objectContaining({ page: 1, size: 10 }))
    expect(apiMocks.statistics).toHaveBeenCalled()
  })

  it('loads every real audit module instead of offering only auth and system', async () => {
    const wrapper = mount(AuditCenterView, { global: { plugins: [ElementPlus] } })
    await flushPromises()

    expect(apiMocks.modules).toHaveBeenCalledTimes(1)
    const optionLabels = wrapper.findAllComponents({ name: 'ElOption' }).map((option) => option.props('label'))
    expect(optionLabels).toContain('教学管理（2644）')
    expect(optionLabels).toContain('系统认证（86）')
    expect(optionLabels).toContain('系统治理（17）')
  })
})
