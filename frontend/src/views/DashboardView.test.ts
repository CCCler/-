import { mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { describe, expect, it } from 'vitest'
import { useAuthStore } from '../stores/auth'
import DashboardView from './DashboardView.vue'

describe('DashboardView', () => {
  it('provides the five smart laboratory operations nodes', () => {
    const pinia = createPinia()
    setActivePinia(pinia)
    const auth = useAuthStore()
    auth.user = { id: 1, username: 'admin', realName: '管理员', userType: 'admin', dept: '实验中心', status: 'enabled' }
    auth.roles = ['ROLE_ADMIN']
    const wrapper = mount(DashboardView, {
      global: {
        plugins: [pinia],
        stubs: {
          ImportantNoticePanel: true,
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
        plugins: [createPinia()],
        stubs: {
          ImportantNoticePanel: true,
          RadialOrbitalTimeline: true,
        },
      },
    })

    expect(wrapper.findComponent({ name: 'MetricCard' }).exists()).toBe(false)
    expect(wrapper.findComponent({ name: 'TrendChart' }).exists()).toBe(false)
    expect(wrapper.text()).not.toContain('待办流转')
  })

  it('greets the current user without embedding the independent important notices page', () => {
    const pinia = createPinia()
    setActivePinia(pinia)
    const auth = useAuthStore()
    auth.user = { id: 23, username: 'student23', realName: '林同学', userType: 'student', dept: '计算机学院', status: 'enabled' }
    const wrapper = mount(DashboardView, {
      global: {
        plugins: [pinia],
        stubs: {
          RadialOrbitalTimeline: true,
        },
      },
    })

    expect(wrapper.text()).toContain('林同学')
    expect(wrapper.text()).toContain('欢迎回来')
    expect(wrapper.find('[data-testid="important-notices"]').exists()).toBe(false)
    expect(wrapper.text()).not.toContain('重要业务变化已经按你的角色与权限完成聚合')
  })

  it.each([
    ['teacher', 'ROLE_TEACHER'],
    ['student', 'ROLE_STUDENT'],
  ])('hides the five-ring operations view from %s users', (userType, role) => {
    const pinia = createPinia()
    setActivePinia(pinia)
    const auth = useAuthStore()
    auth.user = { id: 7, username: userType, realName: '普通用户', userType: userType as 'teacher' | 'student', dept: '实验中心', status: 'enabled' }
    auth.roles = [role]

    const wrapper = mount(DashboardView, {
      global: {
        plugins: [pinia],
        stubs: { RadialOrbitalTimeline: { template: '<section data-testid="radial-dashboard" />' } },
      },
    })

    expect(wrapper.find('[data-testid="radial-dashboard"]').exists()).toBe(false)
    expect(wrapper.text()).not.toContain('智慧实验室运行中心')
  })
})
