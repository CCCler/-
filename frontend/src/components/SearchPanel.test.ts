import { mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import ApprovalDialog from './ApprovalDialog.vue'
import PermissionButton from './PermissionButton.vue'
import SearchPanel from './SearchPanel.vue'
import TrendChart from './TrendChart.vue'
import { useAuthStore } from '../stores/auth'

vi.mock('echarts', () => ({
  init: () => ({
    setOption: () => undefined,
    dispose: () => undefined,
  }),
}))

const elementStubs = {
  ElCard: { template: '<section><slot /></section>' },
  ElForm: { template: '<form><slot /></form>' },
  ElFormItem: { template: '<label><slot /></label>' },
  ElButton: { template: '<button><slot /></button>' },
}

describe('SearchPanel', () => {
  it('emits search and reset actions', async () => {
    const wrapper = mount(SearchPanel, {
      global: { stubs: elementStubs },
    })

    await wrapper.get('[data-test="search"]').trigger('click')
    await wrapper.get('[data-test="reset"]').trigger('click')

    expect(wrapper.emitted('search')).toBeTruthy()
    expect(wrapper.emitted('reset')).toBeTruthy()
  })

  it('renders slotted form controls', () => {
    const wrapper = mount(SearchPanel, {
      global: { stubs: elementStubs },
      slots: {
        default: '<span data-test="keyword">关键字</span>',
      },
    })

    expect(wrapper.text()).toContain('关键字')
  })
})

describe('ApprovalDialog', () => {
  it('emits approval payloads with comments', async () => {
    const wrapper = mount(ApprovalDialog, {
      props: {
        modelValue: true,
        title: '审批',
      },
      global: {
        stubs: {
          ElDialog: { template: '<section><slot /><slot name="footer" /></section>' },
          ElButton: elementStubs.ElButton,
          ElInput: {
            props: ['modelValue'],
            emits: ['update:modelValue'],
            template: '<textarea :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />',
          },
        },
      },
    })

    await wrapper.get('textarea').setValue('同意申请')
    await wrapper.get('[data-test="approve"]').trigger('click')

    expect(wrapper.emitted('submit')?.[0]).toEqual([{ approved: true, comment: '同意申请' }])
  })
})

describe('PermissionButton', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('renders only when permission is granted', () => {
    const auth = useAuthStore()
    auth.permissions = ['equipment:approve']

    expect(
      mount(PermissionButton, {
        props: { permission: 'equipment:approve' },
        slots: { default: '审批' },
        global: { stubs: elementStubs },
      }).text(),
    ).toContain('审批')

    expect(
      mount(PermissionButton, {
        props: { permission: 'system:view' },
        slots: { default: '系统' },
        global: { stubs: elementStubs },
      }).text(),
    ).toBe('')
  })
})

describe('TrendChart', () => {
  it('renders a chart host with a stable height', () => {
    const wrapper = mount(TrendChart, {
      props: {
        data: [{ label: '07-06', value: 26 }],
      },
    })

    expect(wrapper.get('[data-test="trend-chart"]').attributes('style')).toContain('height: 260px')
  })
})
