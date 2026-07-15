import { mount } from '@vue/test-utils'
import { createPinia } from 'pinia'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import MainLayout from './MainLayout.vue'
import mainLayoutSource from './MainLayout.vue?raw'

const appState = vi.hoisted(() => ({
  sidebarCollapsed: false,
  toggleSidebar: vi.fn(),
}))

const authState = vi.hoisted(() => ({
  logout: vi.fn(),
  userType: 'admin',
  permissions: [
    'dashboard:view',
    'teaching:statistics:view',
    'teaching:task:view',
    'teaching:submission:view',
  ],
  menus: [] as Array<{ path: string; title: string; icon: string; permission?: string }>,
}))

vi.mock('../stores/app', () => ({
  useAppStore: () => appState,
}))

vi.mock('../stores/auth', () => ({
  useAuthStore: () => ({
    user: { realName: '测试管理员', userType: authState.userType },
    token: '',
    get permissions() { return authState.permissions },
    get menus() { return authState.menus },
    can: (permission: string) => authState.permissions.includes(permission),
    hasRole: (...roles: string[]) => roles.some((role) => role.replace(/^ROLE_/, '').toLowerCase() === authState.userType),
    logout: authState.logout,
  }),
}))

const routerPush = vi.hoisted(() => vi.fn())
const routeState = vi.hoisted(() => ({ fullPath: '/dashboard', meta: { title: '工作台' } }))

vi.mock('vue-router', () => ({
  RouterLink: { props: ['to'], template: '<a class="router-link"><slot /></a>' },
  RouterView: { template: '<section data-test="router-view" />' },
  useRoute: () => routeState,
  useRouter: () => ({ push: routerPush }),
}))

const allMenuPermissions = [
  'dashboard:view', 'equipment:view', 'room:view', 'material:view', 'safety:view', 'iot:view',
  'system:monitor:view', 'teaching:statistics:view', 'teaching:safety-access:view', 'teaching:task:view',
  'teaching:submission:view', 'system:view', 'system:audit:view', 'efficiency:view',
]

function mountLayout() {
  return mount(MainLayout, {
    global: {
      plugins: [createPinia()],
      stubs: {
        ElButton: { template: '<button><slot /></button>' },
        ElIcon: { template: '<i><slot /></i>' },
        ElInput: { template: '<input />' },
        ElMenu: { template: '<nav><slot /></nav>' },
        ElMenuItem: { props: ['index'], template: '<a :data-index="index"><slot /><slot name="title" /></a>' },
      },
    },
  })
}

describe('MainLayout sidebar', () => {
  beforeEach(() => {
    appState.sidebarCollapsed = false
    appState.toggleSidebar.mockClear()
    authState.logout.mockClear()
    authState.userType = 'admin'
    authState.permissions = [
      'dashboard:view',
      'teaching:statistics:view',
      'teaching:task:view',
      'teaching:submission:view',
    ]
    authState.menus = []
    routerPush.mockClear()
    routeState.fullPath = '/dashboard'
    routeState.meta = { title: '工作台' }
    localStorage.clear()
  })

  it('renders every existing route in the requested seven sidebar categories', () => {
    authState.permissions = allMenuPermissions
    const wrapper = mountLayout()
    const groups = wrapper.findAll('[data-test="sidebar-group"]')

    expect(groups.map((group) => group.attributes('data-group'))).toEqual([
      '工作台', '实验室运营', '运行监控', '数据分析', '教学科研', '数字孪生与扩展', '系统管理',
    ])
    expect(groups.map((group) => group.findAll('[data-index]').map((menu) => menu.attributes('data-index')))).toEqual([
      ['/dashboard', '/notices'],
      ['/equipment', '/rooms', '/materials', '/safety'],
      ['/iot', '/monitor', '/monitor/realtime', '/monitor/alarms', '/monitor/dashboard'],
      ['/monitor/energy', '/efficiency', '/monitor/analysis', '/monitor/reports'],
      ['/teaching/dashboard', '/teaching/safety-access', '/teaching/tasks', '/teaching/submissions', '/teaching/analytics', '/sample', '/eln'],
      ['/extensions/panorama', '/extensions'],
      ['/system', '/audit'],
    ])
  })

  it('opens the current route category by default and persists manual expansion across remounts', async () => {
    authState.permissions = allMenuPermissions
    routeState.fullPath = '/monitor/energy'
    routeState.meta = { title: '能耗分析' }
    const wrapper = mountLayout()
    const toggles = wrapper.findAll('[data-test="sidebar-group-toggle"]')
    const byName = (name: string) => toggles.find((toggle) => toggle.text() === name)!

    expect(byName('数据分析').attributes('aria-expanded')).toBe('true')
    expect(byName('实验室运营').attributes('aria-expanded')).toBe('false')

    await byName('实验室运营').trigger('click')
    expect(JSON.parse(localStorage.getItem('lab-sidebar-expanded-groups') || '[]')).toEqual(['数据分析', '实验室运营'])

    wrapper.unmount()
    const restored = mountLayout()
    const restoredByName = (name: string) => restored.findAll('[data-test="sidebar-group-toggle"]').find((toggle) => toggle.text() === name)!
    expect(restoredByName('数据分析').attributes('aria-expanded')).toBe('true')
    expect(restoredByName('实验室运营').attributes('aria-expanded')).toBe('true')
  })

  it('uses a 300ms expansion animation', () => {
    expect(mainLayoutSource).toMatch(/\.lab-sidebar-group-enter-active[\s\S]*transition:[^;]*300ms/)
    expect(mainLayoutSource).toMatch(/\.lab-sidebar-group-leave-active[\s\S]*transition:[^;]*300ms/)
  })

  it('uses a larger and darker first-level category title', () => {
    expect(mainLayoutSource).toMatch(/\.lab-sidebar__group-toggle\s*\{[\s\S]*font-size:\s*13px/)
    expect(mainLayoutSource).toMatch(/\.lab-sidebar__group-toggle\s*\{[\s\S]*color:\s*#4f625c/)
  })

  it('shows only student-facing teaching entries when the backend returns broader menus', () => {
    authState.userType = 'student'
    authState.permissions = [
      'dashboard:view',
      'iot:view',
      'efficiency:view',
      'system:monitor:view',
      'teaching:task:view',
      'teaching:submission:view',
      'teaching:submission:submit',
    ]
    authState.menus = [
      { path: '/dashboard', title: '工作台', icon: 'DataBoard', permission: 'dashboard:view' },
      { path: '/iot', title: '环境监测', icon: 'Monitor', permission: 'iot:view' },
      { path: '/efficiency', title: '效能管理', icon: 'TrendCharts', permission: 'efficiency:view' },
      { path: '/monitor', title: '运维监控中心', icon: 'Odometer', permission: 'system:monitor:view' },
      { path: '/monitor/realtime', title: '实验室运行总览', icon: 'Monitor' },
      { path: '/teaching/dashboard', title: '教学总览', icon: 'DataAnalysis', permission: 'teaching:statistics:view' },
      { path: '/teaching/tasks', title: '实验任务管理', icon: 'List', permission: 'teaching:task:view' },
      { path: '/teaching/submissions', title: '实验报告提交', icon: 'Document', permission: 'teaching:submission:view' },
      { path: '/teaching/analytics', title: '教学数据分析', icon: 'TrendCharts', permission: 'teaching:statistics:view' },
      { path: '/sample', title: '样品送检', icon: 'Tickets' },
    ]

    const wrapper = mount(MainLayout, {
      global: {
        plugins: [createPinia()],
        stubs: {
          ElButton: { template: '<button><slot /></button>' },
          ElIcon: { template: '<i><slot /></i>' },
          ElInput: { template: '<input />' },
          ElMenu: { template: '<nav><slot /></nav>' },
          ElMenuItem: { props: ['index'], template: '<a><slot /><slot name="title" /></a>' },
        },
      },
    })

    const sidebarText = wrapper.find('[data-test="desktop-sidebar"]').text()
    expect(sidebarText).not.toContain('工作台概览')
    expect(sidebarText).toContain('重要通知')
    expect(sidebarText).not.toContain('运行监控')
    expect(sidebarText).not.toContain('环境监测')
    expect(sidebarText).not.toContain('效能管理')
    expect(sidebarText).not.toContain('运维监控中心')
    expect(sidebarText).not.toContain('实验室运行总览')
    expect(sidebarText).not.toContain('教学总览')
    expect(sidebarText).not.toContain('教学数据分析')
    expect(sidebarText).not.toContain('实验任务管理')
    expect(sidebarText).not.toContain('实验报告提交')
    expect(sidebarText).not.toContain('样品送检')
  })

  it('applies the same student menu restrictions to the local fallback catalog', () => {
    authState.userType = 'student'
    authState.permissions = [
      'dashboard:view',
      'iot:view',
      'efficiency:view',
      'system:monitor:view',
      'teaching:task:view',
      'teaching:submission:view',
      'teaching:submission:submit',
    ]

    const wrapper = mount(MainLayout, {
      global: {
        plugins: [createPinia()],
        stubs: {
          ElButton: { template: '<button><slot /></button>' },
          ElIcon: { template: '<i><slot /></i>' },
          ElInput: { template: '<input />' },
          ElMenu: { template: '<nav><slot /></nav>' },
          ElMenuItem: { props: ['index'], template: '<a><slot /><slot name="title" /></a>' },
        },
      },
    })

    const sidebarText = wrapper.find('[data-test="desktop-sidebar"]').text()
    expect(sidebarText).not.toContain('工作台概览')
    expect(sidebarText).toContain('重要通知')
    expect(sidebarText).not.toContain('运行监控')
    expect(sidebarText).not.toContain('实验任务管理')
    expect(sidebarText).not.toContain('实验报告提交')
    expect(sidebarText).not.toContain('样品送检')
  })

  it('hides workbench, monitoring, and data analysis groups from teachers', () => {
    authState.userType = 'teacher'
    authState.permissions = allMenuPermissions

    const wrapper = mountLayout()
    const groupNames = wrapper.findAll('[data-test="sidebar-group"]')
      .map((group) => group.attributes('data-group'))

    expect(groupNames).not.toContain('工作台')
    expect(groupNames).not.toContain('运行监控')
    expect(groupNames).not.toContain('数据分析')
    expect(groupNames).toContain('教学科研')
    expect(wrapper.text()).toContain('教师工作台')
    expect(wrapper.text()).toContain('教学数据分析')
    expect(wrapper.text()).not.toContain('安全准入资格')
  })

  it('keeps account actions in the sidebar instead of the topbar', async () => {
    const wrapper = mount(MainLayout, {
      global: {
        plugins: [createPinia()],
        stubs: {
          ElButton: { template: '<button class="el-button"><slot /></button>' },
          ElIcon: { template: '<i class="el-icon"><slot /></i>' },
          ElInput: { template: '<input class="el-input" />' },
          ElMenu: { template: '<nav class="el-menu"><slot /></nav>' },
          ElMenuItem: { props: ['index'], template: '<a class="el-menu-item"><slot /><slot name="title" /></a>' },
          ElSubMenu: { props: ['index'], template: '<section class="el-sub-menu"><slot name="title" /><slot /></section>' },
          AnimatedGlowingSearchBar: { template: '<input class="animated-search-bar" />' },
        },
      },
    })

    expect(wrapper.find('[data-test="desktop-sidebar"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="mobile-menu-button"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="mobile-sidebar-drawer"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="ai-trigger"]').exists()).toBe(true)
    expect(wrapper.find('.lab-sidebar__footer').text()).toContain('测试管理员')
    expect(wrapper.find('[data-test="sidebar-logout"]').exists()).toBe(true)
    expect(wrapper.find('.lab-topbar__user').exists()).toBe(false)
    expect(wrapper.text()).toContain('教学总览')
    expect(wrapper.text()).toContain('实验任务管理')
    expect(wrapper.text()).toContain('实验报告提交')
    expect(wrapper.text()).not.toContain('实验预约排课')
    expect(wrapper.text()).toContain('教学数据分析')
    expect(wrapper.text()).not.toContain('教学管理')

    await wrapper.find('[data-test="sidebar-logout"]').trigger('click')

    expect(authState.logout).toHaveBeenCalledTimes(1)
    expect(routerPush).toHaveBeenCalledWith('/login')
  })

  it('shows the original flat monitoring menu without AI entries', () => {
    const wrapper = mount(MainLayout, {
      global: {
        stubs: {
          ElButton: { template: '<button><slot /></button>' },
          ElIcon: { template: '<i><slot /></i>' },
          ElInput: { template: '<input />' },
          ElMenu: { template: '<nav><slot /></nav>' },
          ElMenuItem: { props: ['index'], template: '<a><slot /><slot name="title" /></a>' },
          ElSubMenu: { props: ['index'], template: '<section><slot name="title" /><slot /></section>' },
          AnimatedGlowingSearchBar: { template: '<input class="animated-search-bar" />' },
        },
      },
    })

    const sidebarText = wrapper.find('[data-test="desktop-sidebar"]').text()
    expect(sidebarText).toContain('运行监控')
    expect(sidebarText).toContain('实验室运行总览')
    expect(sidebarText).toContain('告警管理')
    expect(sidebarText).not.toContain('告警规则')
    expect(sidebarText).toContain('运行报表')
    expect(sidebarText).toContain('智能分析')
    expect(sidebarText).not.toContain('AI助手')
    expect(sidebarText).not.toContain('AI异常中心')
    expect(sidebarText).not.toContain('故障预测')
  })
})
