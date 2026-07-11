import { Box, Monitor, Warning } from '@element-plus/icons-vue'
import { mount } from '@vue/test-utils'
import { afterEach, describe, expect, it, vi } from 'vitest'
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

afterEach(() => {
  vi.restoreAllMocks()
  vi.unstubAllGlobals()
})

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

  it('breathes, advances the orbit, and aligns a selected node to 12 o’clock', async () => {
    const frames: FrameRequestCallback[] = []
    vi.spyOn(window, 'requestAnimationFrame').mockImplementation((callback) => {
      frames.push(callback)
      return frames.length
    })
    vi.spyOn(window, 'cancelAnimationFrame').mockImplementation(() => undefined)
    const fiveItems = [
      ...items,
      { ...items[0], id: 4, title: '能源管理', relatedIds: [3, 5] },
      { ...items[0], id: 5, title: '设备生命', relatedIds: [4] },
    ]
    const wrapper = mount(RadialOrbitalTimeline, { props: { items: fiveItems } })
    const stage = wrapper.get('[data-testid="orbital-stage"]')

    expect(wrapper.get('[data-testid="orbital-center"]').attributes('data-breathing')).toBe('true')
    expect(stage.attributes('data-rotation-angle')).toBe('0')

    frames.shift()?.(100)
    frames.shift()?.(1100)
    await wrapper.vm.$nextTick()
    expect(Number(stage.attributes('data-rotation-angle'))).toBeGreaterThan(0)

    await wrapper.get('[data-node-id="2"] button').trigger('click')
    expect(stage.attributes('data-target-angle')).toBe('-72')
    expect(stage.attributes('data-aligning')).toBe('true')

    frames.shift()?.(1200)
    frames.shift()?.(1900)
    await wrapper.vm.$nextTick()
    expect(Number(stage.attributes('data-rotation-angle'))).toBeCloseTo(-72, 1)
    expect(stage.attributes('data-aligning')).toBe('false')
    expect(wrapper.get('[data-node-id="2"] button').attributes('aria-expanded')).toBe('true')

    await wrapper.get('[data-testid="orbital-background"]').trigger('click')
    expect(stage.attributes('data-auto-rotate')).toBe('true')
  })

  it('keeps dashboard motion enabled when the operating system requests reduced motion', async () => {
    vi.stubGlobal('matchMedia', vi.fn().mockReturnValue({
      matches: true,
      media: '(prefers-reduced-motion: reduce)',
      onchange: null,
      addListener: vi.fn(),
      removeListener: vi.fn(),
      addEventListener: vi.fn(),
      removeEventListener: vi.fn(),
      dispatchEvent: vi.fn(),
    }))
    const wrapper = mount(RadialOrbitalTimeline, { props: { items } })

    expect(wrapper.get('[data-testid="orbital-center"]').attributes('data-breathing')).toBe('true')
    expect(wrapper.get('[data-testid="orbital-stage"]').attributes('data-auto-rotate')).toBe('true')

    await wrapper.get('[data-node-id="2"] button').trigger('click')
    expect(wrapper.get('[data-testid="orbital-stage"]').attributes('data-aligning')).toBe('true')
  })
})
