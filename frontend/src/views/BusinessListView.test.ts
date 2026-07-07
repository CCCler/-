import { flushPromises, mount } from '@vue/test-utils'
import ElementPlus from 'element-plus'
import { describe, expect, it, vi } from 'vitest'
import BusinessListView from './BusinessListView.vue'

vi.mock('vue-router', () => ({
  useRoute: () => ({ meta: { title: '设备管理', module: 'equipment' } }),
}))

vi.mock('../api/modules', () => ({
  businessApi: {
    list: vi.fn().mockResolvedValue({
      records: [
        {
          id: 1,
          code: 'EQ-A301-001',
          name: '边缘计算实验箱',
          status: 'available',
          owner: '实验室管理员',
          updatedAt: '2026-07-06 09:20',
        },
      ],
      total: 1,
      page: 1,
      size: 10,
    }),
  },
}))

describe('BusinessListView', () => {
  it('renders prominent single-line action buttons for each business row', async () => {
    const wrapper = mount(BusinessListView, {
      global: {
        plugins: [ElementPlus],
        stubs: {
          PermissionButton: { template: '<button><slot /></button>' },
          SearchPanel: { template: '<form><slot /></form>' },
          StatusTag: { template: '<span />' },
        },
      },
    })

    await flushPromises()

    const actionGroups = wrapper.findAll('.business-actions')
    expect(actionGroups.length).toBeGreaterThan(0)
    expect(actionGroups[0].text()).toContain('查看')
    expect(actionGroups[0].text()).toContain('编辑')
    expect(actionGroups[0].text()).toContain('审批')
    expect(actionGroups[0].findAll('button').map((button) => button.classes())).toContainEqual(
      expect.arrayContaining(['el-button--warning']),
    )
  })
})
