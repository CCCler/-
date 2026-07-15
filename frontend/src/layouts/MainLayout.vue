<script setup lang="ts">
import * as Icons from '@element-plus/icons-vue'
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import AiAssistantPanel from '../components/AiAssistantPanel.vue'
import { useAppStore } from '../stores/app'
import { useAuthStore } from '../stores/auth'
import type { MenuItem } from '../types/api'
import { collectVisibleTableFacts, subscribeAiPageFacts } from '../utils/aiPageContext'

const app = useAppStore()
const auth = useAuthStore()
const route = useRoute()
const router = useRouter()

const sidebarHovering = ref(false)
const mobileDrawerOpen = ref(false)
const aiPageFacts = ref<Record<string, unknown>>({})
const autoAiPageFacts = ref<Record<string, unknown>>({})
const contentRef = ref<HTMLElement | null>(null)
const iconMap = Icons as Record<string, unknown>

const title = computed(() => route.meta.title ?? '工作台')
const isSidebarExpanded = computed(() => !app.sidebarCollapsed || sidebarHovering.value)

const aiPageContext = computed(() => ({
  route: route.fullPath,
  title: String(route.meta.title ?? '工作台'),
  module: typeof route.meta.module === 'string' ? route.meta.module : undefined,
  recordSummary: {
    userType: auth.user?.userType,
    permissions: auth.permissions.slice(0, 20),
    ...autoAiPageFacts.value,
    ...aiPageFacts.value,
  },
}))

let unsubscribeAiPageFacts: (() => void) | undefined
let pageFactsObserver: MutationObserver | undefined
let pageFactsTimer: ReturnType<typeof setTimeout> | undefined

function refreshAutoAiPageFacts() {
  if (contentRef.value) autoAiPageFacts.value = collectVisibleTableFacts(contentRef.value)
}

function scheduleAutoAiPageFacts() {
  if (pageFactsTimer) clearTimeout(pageFactsTimer)
  pageFactsTimer = setTimeout(refreshAutoAiPageFacts, 80)
}

onMounted(() => {
  unsubscribeAiPageFacts = subscribeAiPageFacts(({ route: factRoute, facts }) => {
    if (factRoute === route.fullPath) aiPageFacts.value = facts
  })
  pageFactsObserver = new MutationObserver(scheduleAutoAiPageFacts)
  if (contentRef.value) pageFactsObserver.observe(contentRef.value, { childList: true, subtree: true, characterData: true })
  nextTick(refreshAutoAiPageFacts)
})
onBeforeUnmount(() => {
  unsubscribeAiPageFacts?.()
  pageFactsObserver?.disconnect()
  if (pageFactsTimer) clearTimeout(pageFactsTimer)
})
watch(() => route.fullPath, () => {
  aiPageFacts.value = {}
  autoAiPageFacts.value = {}
  nextTick(refreshAutoAiPageFacts)
})

const menuCatalog: MenuItem[] = [
  { path: '/dashboard', title: '工作台概览', icon: 'DataBoard', permission: 'dashboard:view' },
  { path: '/notices', title: '重要通知', icon: 'Bell', permission: 'dashboard:view' },
  { path: '/equipment', title: '设备管理', icon: 'Cpu', permission: 'equipment:view' },
  { path: '/rooms', title: '场地预约', icon: 'OfficeBuilding', permission: 'room:view' },
  { path: '/safety', title: '安全管理', icon: 'Warning', permission: 'safety:view' },
  { path: '/materials', title: '耗材药剂', icon: 'Box', permission: 'material:view' },
  { path: '/iot', title: '环境监测', icon: 'Monitor', permission: 'iot:view' },
  { path: '/efficiency', title: '效能管理', icon: 'TrendCharts', permission: 'efficiency:view' },
  { path: '/monitor', title: '运维监控中心', icon: 'Odometer', permission: 'system:monitor:view' },
  { path: '/teaching/dashboard', title: '教学总览', icon: 'DataAnalysis', permission: 'teaching:statistics:view' },
  { path: '/teaching/tasks', title: '实验任务管理', icon: 'List', permission: 'teaching:task:view' },
  { path: '/teaching/submissions', title: '实验报告提交', icon: 'Document', permission: 'teaching:submission:view' },
  { path: '/teaching/analytics', title: '教学数据分析', icon: 'TrendCharts', permission: 'teaching:statistics:view' },
  { path: '/monitor/realtime', title: '实验室运行总览', icon: 'Monitor' },
  { path: '/monitor/alarms', title: '告警管理', icon: 'Warning' },
  { path: '/monitor/energy', title: '能耗分析', icon: 'Lightning' },
  { path: '/monitor/reports', title: '运行报表', icon: 'Document' },
  { path: '/monitor/dashboard', title: '监控大屏', icon: 'FullScreen' },
  { path: '/monitor/analysis', title: '智能分析', icon: 'MagicStick' },
  { path: '/teaching/safety-access', title: '安全准入资格', icon: 'Finished', permission: 'teaching:safety-access:view' },
  { path: '/extensions', title: '扩展模块', icon: 'Connection' },
  { path: '/extensions/panorama', title: '3D 全景展示', icon: 'View' },
  { path: '/sample', title: '样品送检', icon: 'Tickets' },
  { path: '/eln', title: '电子实验记录本', icon: 'Notebook' },
  { path: '/system', title: '系统管理', icon: 'Setting', permission: 'system:view' },
  { path: '/audit', title: '操作审计', icon: 'DocumentChecked', permission: 'system:audit:view' },
]

const isStudent = computed(() => auth.user?.userType === 'student')
const studentHiddenMenuPaths = new Set(['/dashboard', '/iot', '/efficiency', '/teaching/tasks', '/sample'])
const SIDEBAR_EXPANDED_GROUPS_KEY = 'lab-sidebar-expanded-groups'

const menuGroupDefinitions = [
  { name: '工作台', paths: ['/dashboard', '/notices'] },
  { name: '实验室运营', paths: ['/equipment', '/rooms', '/materials', '/safety'] },
  { name: '运行监控', paths: ['/iot', '/monitor', '/monitor/realtime', '/monitor/alarms', '/monitor/dashboard'] },
  { name: '数据分析', paths: ['/monitor/energy', '/efficiency', '/monitor/analysis', '/monitor/reports'] },
  {
    name: '教学科研',
    paths: [
      '/teaching/dashboard',
      '/teaching/safety-access',
      '/teaching/tasks',
      '/teaching/submissions',
      '/teaching/analytics',
      '/sample',
      '/eln',
    ],
  },
  { name: '数字孪生与扩展', paths: ['/extensions/panorama', '/extensions'] },
  { name: '系统管理', paths: ['/system', '/audit'] },
]

const availableMenus = computed(() => {
  const workbenchPaths = new Set(['/dashboard', '/notices'])
  const menus = auth.menus.length
    ? [...auth.menus.filter((menu) => !workbenchPaths.has(menu.path)), ...menuCatalog.filter((menu) => workbenchPaths.has(menu.path))]
    : menuCatalog
  return menus.filter((menu) => {
    if (isStudent.value && (studentHiddenMenuPaths.has(menu.path) || menu.path.startsWith('/monitor'))) return false
    return !menu.permission || auth.can(menu.permission)
  })
})

const navGroups = computed(() => {
  return menuGroupDefinitions
    .map((group) => ({
      ...group,
      menus: group.paths
        .map((path) => availableMenus.value.find((menu) => menu.path === path))
        .filter((menu): menu is NonNullable<typeof menu> => Boolean(menu)),
    }))
    .filter((group) => group.menus.length > 0)
})

function groupForRoute(fullPath: string) {
  const path = fullPath.split(/[?#]/, 1)[0]
  const matches = menuGroupDefinitions.flatMap((group) =>
    group.paths
      .filter((menuPath) => path === menuPath || path.startsWith(`${menuPath}/`))
      .map((menuPath) => ({ name: group.name, length: menuPath.length })),
  )
  matches.sort((left, right) => right.length - left.length)
  if (matches[0]) return matches[0].name
  if (path.startsWith('/teaching/')) return '教学科研'
  return undefined
}

function readExpandedGroups() {
  try {
    const saved = localStorage.getItem(SIDEBAR_EXPANDED_GROUPS_KEY)
    if (saved === null) return null
    const values = JSON.parse(saved)
    if (!Array.isArray(values)) return null
    const validNames = new Set(menuGroupDefinitions.map((group) => group.name))
    return values.filter((value): value is string => typeof value === 'string' && validNames.has(value))
  } catch {
    return null
  }
}

const savedExpandedGroups = readExpandedGroups()
const expandedGroups = ref<string[]>(savedExpandedGroups ?? [groupForRoute(route.fullPath)].filter((name): name is string => Boolean(name)))

function isGroupExpanded(name: string) {
  return expandedGroups.value.includes(name)
}

function persistExpandedGroups() {
  localStorage.setItem(SIDEBAR_EXPANDED_GROUPS_KEY, JSON.stringify(expandedGroups.value))
}

function toggleGroup(name: string) {
  expandedGroups.value = isGroupExpanded(name)
    ? expandedGroups.value.filter((groupName) => groupName !== name)
    : [...expandedGroups.value, name]
  persistExpandedGroups()
}

watch(() => route.fullPath, (fullPath) => {
  const currentGroup = groupForRoute(fullPath)
  if (currentGroup && !isGroupExpanded(currentGroup)) {
    expandedGroups.value = [...expandedGroups.value, currentGroup]
    persistExpandedGroups()
  }
})

function logout() {
  auth.logout()
  closeMobileDrawer()
  router.push('/login')
}

function closeMobileDrawer() {
  mobileDrawerOpen.value = false
}
</script>

<template>
  <div class="lab-shell" :class="{ 'is-collapsed': !isSidebarExpanded, 'is-mobile-open': mobileDrawerOpen }">
    <aside
      class="lab-sidebar"
      data-test="desktop-sidebar"
      @mouseenter="sidebarHovering = true"
      @mouseleave="sidebarHovering = false"
    >
      <div class="lab-sidebar__brand">
        <span class="lab-sidebar__mark">L</span>
        <div class="lab-sidebar__brand-copy">
          <p>LabOps Console</p>
          <h2>智慧实验室运行及管理平台</h2>
        </div>
      </div>

      <div class="lab-sidebar__nav">
        <el-menu
          :collapse="false"
          router
          background-color="transparent"
          text-color="#24413b"
          active-text-color="#ffffff"
        >
          <section
            v-for="group in navGroups"
            :key="group.name"
            class="lab-sidebar__group-section"
            :class="{ 'is-expanded': isGroupExpanded(group.name) }"
            data-test="sidebar-group"
            :data-group="group.name"
          >
            <button
              class="lab-sidebar__group-toggle"
              type="button"
              data-test="sidebar-group-toggle"
              :aria-expanded="isGroupExpanded(group.name)"
              @click="toggleGroup(group.name)"
            >
              <span class="lab-sidebar__group-label">{{ group.name }}</span>
              <el-icon class="lab-sidebar__group-chevron"><Icons.ArrowDown /></el-icon>
            </button>
            <Transition name="lab-sidebar-group">
              <div v-show="isGroupExpanded(group.name)" class="lab-sidebar__group-body">
                <el-menu-item v-for="menu in group.menus" :key="menu.path" :index="menu.path">
                  <el-icon>
                    <component :is="iconMap[menu.icon] ?? Icons.Menu" />
                  </el-icon>
                  <template #title>
                    <span class="lab-sidebar__label">{{ menu.title }}</span>
                  </template>
                </el-menu-item>
              </div>
            </Transition>
          </section>
        </el-menu>
      </div>

      <div class="lab-sidebar__footer">
        <span class="lab-sidebar__avatar">{{ auth.user?.realName?.slice(0, 1) ?? 'U' }}</span>
        <div class="lab-sidebar__user">
          <strong>{{ auth.user?.realName ?? '未登录用户' }}</strong>
          <p>在线值守</p>
        </div>
        <el-button
          class="lab-sidebar__logout"
          text
          :icon="Icons.SwitchButton"
          aria-label="退出登录"
          data-test="sidebar-logout"
          @click="logout"
        />
      </div>
    </aside>

    <main class="lab-main">
      <header class="lab-topbar">
        <div class="lab-topbar__left">
          <el-button
            text
            class="lab-topbar__mobile-trigger"
            :icon="Icons.Menu"
            aria-label="打开导航"
            data-test="mobile-menu-button"
            @click="mobileDrawerOpen = true"
          />
          <el-button text :icon="Icons.Fold" aria-label="切换侧边栏" @click="app.toggleSidebar" />
          <div>
            <p class="lab-topbar__eyebrow">计算机学院实验中心</p>
            <strong class="lab-topbar__title">{{ title }}</strong>
          </div>
        </div>
        <div class="lab-topbar__right">
          <el-input class="lab-topbar__search" placeholder="搜索设备 / 场地 / 工单" :prefix-icon="Icons.Search" />
          <el-button circle :icon="Icons.Bell" aria-label="通知" />
        </div>
      </header>

      <Transition name="lab-mobile-sidebar">
        <div
          v-show="mobileDrawerOpen"
          class="lab-mobile-sidebar"
          data-test="mobile-sidebar-drawer"
          @click.self="closeMobileDrawer"
        >
          <nav class="lab-mobile-sidebar__panel" aria-label="移动端导航">
            <button class="lab-mobile-sidebar__close" type="button" aria-label="关闭导航" @click="closeMobileDrawer">
              <el-icon><Icons.Close /></el-icon>
            </button>
            <div class="lab-sidebar__brand">
              <span class="lab-sidebar__mark">L</span>
              <div class="lab-sidebar__brand-copy">
                <p>LabOps Console</p>
                <h2>智慧实验室运行及管理平台</h2>
              </div>
            </div>
            <div class="lab-mobile-sidebar__groups">
              <section
                v-for="group in navGroups"
                :key="group.name"
                class="lab-sidebar__group-section"
                :class="{ 'is-expanded': isGroupExpanded(group.name) }"
                data-test="mobile-sidebar-group"
                :data-group="group.name"
              >
                <button
                  class="lab-sidebar__group-toggle"
                  type="button"
                  data-test="mobile-sidebar-group-toggle"
                  :aria-expanded="isGroupExpanded(group.name)"
                  @click="toggleGroup(group.name)"
                >
                  <span class="lab-sidebar__group-label">{{ group.name }}</span>
                  <el-icon class="lab-sidebar__group-chevron"><Icons.ArrowDown /></el-icon>
                </button>
                <Transition name="lab-sidebar-group">
                  <div v-show="isGroupExpanded(group.name)" class="lab-sidebar__group-body">
                    <RouterLink
                      v-for="menu in group.menus"
                      :key="menu.path"
                      class="lab-mobile-sidebar__link"
                      :to="menu.path"
                      @click="closeMobileDrawer"
                    >
                      <el-icon>
                        <component :is="iconMap[menu.icon] ?? Icons.Menu" />
                      </el-icon>
                      <span>{{ menu.title }}</span>
                    </RouterLink>
                  </div>
                </Transition>
              </section>
            </div>
            <div class="lab-sidebar__footer">
              <span class="lab-sidebar__avatar">{{ auth.user?.realName?.slice(0, 1) ?? 'U' }}</span>
              <div class="lab-sidebar__user">
                <strong>{{ auth.user?.realName ?? '未登录用户' }}</strong>
                <p>在线值守</p>
              </div>
              <el-button
                class="lab-sidebar__logout"
                text
                :icon="Icons.SwitchButton"
                aria-label="退出登录"
                data-test="mobile-sidebar-logout"
                @click="logout"
              />
            </div>
          </nav>
        </div>
      </Transition>

      <section ref="contentRef" class="lab-content">
        <RouterView :key="route.fullPath" />
      </section>
      <AiAssistantPanel :page-context="aiPageContext" />
    </main>
  </div>
</template>

<style scoped>
.lab-sidebar__group-toggle {
  color: #4f625c;
  font-size: 13px;
}

.lab-sidebar-group-enter-active,
.lab-sidebar-group-leave-active {
  transition:
    max-height 300ms cubic-bezier(0.2, 0.8, 0.2, 1),
    opacity 300ms ease,
    transform 300ms cubic-bezier(0.2, 0.8, 0.2, 1);
}

.lab-sidebar-group-enter-from,
.lab-sidebar-group-leave-to {
  max-height: 0;
  opacity: 0;
  transform: translateY(-5px);
}

.lab-sidebar-group-enter-to,
.lab-sidebar-group-leave-from {
  max-height: 520px;
  opacity: 1;
  transform: translateY(0);
}
</style>
