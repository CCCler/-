import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import IotView from './IotView.vue'

describe('IotView', () => {
  it('renders realtime monitoring metrics', () => {
    const wrapper = mount(IotView, {
      global: {
        stubs: {
          TrendChart: true,
          ElOption: true,
          ElSelect: true,
        },
      },
    })

    expect(wrapper.text()).toContain('瀹炴椂鐜鐪嬫澘')
    expect(wrapper.text()).toContain('PM2.5')
    expect(wrapper.text()).toContain('VOC')
  })
})
