import { Box, Monitor, Warning } from '@element-plus/icons-vue'
import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import RadialOrbitalTimeline, { type OrbitalItem } from './RadialOrbitalTimeline.vue'

const items: OrbitalItem[] = [
  {
    id: 1,
    title: '环境感知',
    category: 'Environment',
    content: '温度:23.5℃\n湿度:46%',
    icon: Monitor,
    relatedIds: [2, 999],
    status: 'completed',
    energy: 95,
  },
  {
    id: 2,
    title: '安全态势',
    category: 'Safety',
    content: '高风险事件:2',
    icon: Warning,
    relatedIds: [1, 3],
    status: 'in-progress',
    energy: 80,
  },
  {
    id: 3,
    title: '资源中心',
    category: 'Resource',
    content: '待采购:5项',
    icon: Box,
    relatedIds: [2],
    status: 'pending',
    energy: 60,
  },
]

describe('RadialOrbitalTimeline', () => {
  it('renders operational nodes with status and clamped energy', () => {
    const wrapper = mount(RadialOrbitalTimeline, {
      props: {
        items: [...items, { ...items[0], id: 4, title: '越界能量', energy: 140, relatedIds: [] }],
      },
    })

    expect(wrapper.text()).toContain('环境感知')
    expect(wrapper.text()).toContain('Environment')
    expect(wrapper.get('[data-node-id="1"]').attributes('data-status')).toBe('completed')
    expect(wrapper.get('[data-node-id="2"]').attributes('data-status')).toBe('in-progress')
    expect(wrapper.get('[data-node-id="3"]').attributes('data-status')).toBe('pending')
    expect(wrapper.get('[data-node-id="1"] [data-energy]').text()).toContain('95%')
    expect(wrapper.get('[data-node-id="4"] [data-energy]').text()).toContain('100%')
  })

  it('expands and collapses multiline node details', async () => {
    const wrapper = mount(RadialOrbitalTimeline, { props: { items } })
    const trigger = wrapper.get('[data-node-id="1"] button')

    expect(trigger.attributes('aria-expanded')).toBe('false')
    await trigger.trigger('click')
    expect(trigger.attributes('aria-expanded')).toBe('true')
    expect(wrapper.get('[data-node-id="1"] [data-node-detail]').text()).toContain('温度:23.5℃')
    expect(wrapper.get('[data-node-id="1"] [data-node-detail]').text()).toContain('湿度:46%')

    await trigger.trigger('click')
    expect(trigger.attributes('aria-expanded')).toBe('false')
    expect(wrapper.find('[data-node-id="1"] [data-node-detail]').exists()).toBe(false)
  })

  it('renders orbital geometry and ignores unresolved or duplicate relations', async () => {
    const wrapper = mount(RadialOrbitalTimeline, { props: { items } })

    expect(wrapper.find('[data-testid="orbital-stage"]').exists()).toBe(true)
    expect(wrapper.findAll('[data-orbit-node]')).toHaveLength(items.length)
    expect(wrapper.findAll('[data-relation-line]')).toHaveLength(2)
    expect(wrapper.get('[data-testid="orbital-stage"]').attributes('data-auto-rotate')).toBe('true')

    await wrapper.get('[data-node-id="1"] button').trigger('click')
    expect(wrapper.get('[data-testid="orbital-stage"]').attributes('data-auto-rotate')).toBe('false')

    await wrapper.get('[data-testid="orbital-background"]').trigger('click')
    expect(wrapper.get('[data-node-id="1"] button').attributes('aria-expanded')).toBe('false')
  })

  it('renders an empty state without throwing', () => {
    const wrapper = mount(RadialOrbitalTimeline, { props: { items: [] } })

    expect(wrapper.text()).toContain('暂无运行节点')
    expect(wrapper.findAll('[data-orbit-node]')).toHaveLength(0)
  })
})
