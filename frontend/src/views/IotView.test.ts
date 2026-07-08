import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import IotView from './IotView.vue'

describe('IotView', () => {
  it('renders realtime monitoring metrics', () => {
    const wrapper = mount(IotView, {
      global: {
        directives: {
          loading: {},
        },
        stubs: {
          TrendChart: true,
          ElButton: true,
          ElOption: true,
          ElSelect: true,
        },
      },
    })

    expect(wrapper.text()).toContain('实时环境看板')
    expect(wrapper.text()).toContain('PM2.5')
    expect(wrapper.text()).toContain('VOC')
  })
})
