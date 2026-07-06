import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import MetricCard from './MetricCard.vue'
import StatusTag from './StatusTag.vue'

const elementStubs = {
  ElTag: { template: '<span><slot /></span>' },
  ElCard: { template: '<section><slot /></section>' },
}

describe('StatusTag', () => {
  it('renders known status labels', () => {
    expect(mount(StatusTag, { props: { status: 'available' }, global: { stubs: elementStubs } }).text()).toContain(
      '可用',
    )
    expect(mount(StatusTag, { props: { status: 'warning' }, global: { stubs: elementStubs } }).text()).toContain(
      '预警',
    )
  })

  it('falls back to the raw status for unknown values', () => {
    expect(mount(StatusTag, { props: { status: 'archived' }, global: { stubs: elementStubs } }).text()).toContain(
      'archived',
    )
  })
})

describe('MetricCard', () => {
  it('renders metric label, value, and trend tone', () => {
    const wrapper = mount(MetricCard, {
      props: {
        metric: {
          label: '设备可用率',
          value: '86%',
          delta: '+4.2%',
          tone: 'good',
        },
      },
      global: { stubs: elementStubs },
    })

    expect(wrapper.text()).toContain('设备可用率')
    expect(wrapper.text()).toContain('86%')
    expect(wrapper.find('.tone-good').text()).toBe('+4.2%')
  })
})
