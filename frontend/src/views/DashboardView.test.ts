import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import DashboardView from './DashboardView.vue'

describe('DashboardView', () => {
  it('provides the five smart laboratory operations nodes', () => {
    const wrapper = mount(DashboardView, {
      global: {
        stubs: {
          RadialOrbitalTimeline: {
            props: ['items'],
            template: `
              <section data-testid="radial-dashboard">
                <article v-for="item in items" :key="item.id">
                  <h2>{{ item.title }}</h2>
                  <span>{{ item.category }}</span>
                  <p>{{ item.content }}</p>
                  <b>{{ item.status }} {{ item.energy }}</b>
                </article>
              </section>
            `,
          },
        },
      },
    })

    expect(wrapper.text()).toContain('智慧实验室运行中心')
    expect(wrapper.findAll('[data-testid="radial-dashboard"] article')).toHaveLength(5)
    expect(wrapper.text()).toContain('环境感知')
    expect(wrapper.text()).toContain('安全态势')
    expect(wrapper.text()).toContain('设备生命')
    expect(wrapper.text()).toContain('资源中心')
    expect(wrapper.text()).toContain('能源管理')
    expect(wrapper.text()).toContain('温度:23.5℃')
    expect(wrapper.text()).toContain('湿度:46%')
    expect(wrapper.text()).toContain('VOC:0.02ppm')
    expect(wrapper.text()).toContain('CO2:420ppm')
    expect(wrapper.text()).toContain('高风险事件:2')
    expect(wrapper.text()).toContain('巡检完成率:91%')
    expect(wrapper.text()).toContain('在线设备:12/14')
    expect(wrapper.text()).toContain('离心机01')
    expect(wrapper.text()).toContain('乙醇 12%')
    expect(wrapper.text()).toContain('今日用电:')
    expect(wrapper.text()).toContain('284kWh')
    expect(wrapper.text()).toContain('节能评级:')
  })

  it('removes the legacy metric, trend, and pending timeline composition', () => {
    const wrapper = mount(DashboardView, {
      global: {
        stubs: {
          RadialOrbitalTimeline: true,
        },
      },
    })

    expect(wrapper.findComponent({ name: 'MetricCard' }).exists()).toBe(false)
    expect(wrapper.findComponent({ name: 'TrendChart' }).exists()).toBe(false)
    expect(wrapper.text()).not.toContain('待办流转')
  })
})
