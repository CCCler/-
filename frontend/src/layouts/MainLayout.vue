<script setup lang="ts">
import * as Icons from '@element-plus/icons-vue'
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import { teachingApi } from '../api/teaching'
import AiAssistantPanel from '../components/AiAssistantPanel.vue'
import { noticeApi } from '../api/modules'
import { useAppStore } from '../stores/app'
import { useAuthStore } from '../stores/auth'
import type { MenuItem, NoticeItem } from '../types/api'
import type { SubmissionStatus } from '../types/teaching'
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
const notifications = ref<TopbarNotification[]>([])
const notificationsLoading = ref(false)
const notices = ref<NoticeItem[]>([])
const unreadNoticeCount = ref(0)

const title = computed(() => route.meta.title ?? '工作台')
const isSidebarExpanded = computed(() => !app.sidebarCollapsed || sidebarHovering.value)
const notificationCount = computed(() => notifications.value.length + unreadNoticeCount.value)
const isStudent = computed(() => auth.hasRole('student') || auth.hasRole('ROLE_STUDENT') || auth.user?.userType === 'student')
const isTeacher = computed(() => auth.hasRole('teacher') || auth.hasRole('ROLE_TEACHER') || auth.user?.userType === 'teacher')

interface TopbarNotification {
  key: string
  title: string
  description: string
  count: number
  path: string
  icon: keyof typeof Icons
  tone: 'primary' | 'warning' | 'success' | 'info'
}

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
let noticeTimer: ReturnType<typeof setInterval> | undefined

async function loadNotices() {
  if (!auth.token) return
  try {
    const [items, count] = await Promise.all([noticeApi.list(), noticeApi.unreadCount()])
    notices.value = items
    unreadNoticeCount.value = count
  } catch {
    notices.value = []
    unreadNoticeCount.value = 0
  }
}

async function markNoticeRead(notice: NoticeItem) {
  if (notice.readFlag) return
  await noticeApi.markRead(notice.id)
  notice.readFlag = 1
  unreadNoticeCount.value = Math.max(0, unreadNoticeCount.value - 1)
}

async function markAllNoticesRead() {
  if (!unreadNoticeCount.value) return
  await noticeApi.markAllRead()
  notices.value.forEach((notice) => { notice.readFlag = 1 })
  unreadNoticeCount.value = 0
}

function refreshAutoAiPageFacts() {
  if (contentRef.value) autoAiPageFacts.value = collectVisibleTableFacts(contentRef.value)
}

function scheduleAutoAiPageFacts() {
  if (pageFactsTimer) clearTimeout(pageFactsTimer)
  pageFactsTimer = setTimeout(refreshAutoAiPageFacts, 80)
}

async function loadTopbarNotifications() {
  if (!auth.token) {
    notifications.value = []
    return
  }
  notificationsLoading.value = true
  try {
    const items: TopbarNotification[] = []
    if (isTeacher.value && auth.can('teaching:submission:view')) {
      const submissions = (await teachingApi.getSubmissions({ page: 1, size: 100 })).records
      const newStatuses: SubmissionStatus[] = ['submitted', 'resubmitted', 'late_submitted']
      const newSubmitted = submissions.filter((item) => newStatuses.includes(item.status))
      const pendingReview = submissions.filter((item) => [...newStatuses, 'reviewing'].includes(item.status))
      if (newSubmitted.length) {
        items.push({
          key: 'new-submissions',
          title: '新的实验报告提交',
          description: `${newSubmitted.length} 份报告刚提交或重新提交，建议及时查看。`,
          count: newSubmitted.length,
          path: '/teaching/submissions',
          icon: 'DocumentAdd',
          tone: 'primary',
        })
      }
      if (pendingReview.length) {
        items.push({
          key: 'pending-review',
          title: '待批阅报告',
          description: `${pendingReview.length} 份报告处于待批阅/批阅中状态。`,
          count: pendingReview.length,
          path: '/teaching/submissions',
          icon: 'EditPen',
          tone: 'warning',
        })
      }
    }

    if (isStudent.value) {
      const [taskResult, gradeResult] = await Promise.allSettled([
        teachingApi.getTasks({ page: 1, size: 100, status: 'published' }),
        teachingApi.getGrades({ page: 1, size: 5 }),
      ])
      if (taskResult.status === 'fulfilled') {
        const taskChecks = await Promise.allSettled(taskResult.value.records.map((task) => teachingApi.getMySubmission(task.id)))
        const pendingCount = taskResult.value.records.filter((task, index) => {
          const check = taskChecks[index]
          if (check?.status !== 'fulfilled') return false
          const submission = check.value
          return !submission?.id || submission.status === 'returned' || submission.status === 'not_submitted'
        }).length
        if (pendingCount) {
          items.push({
            key: 'student-pending-tasks',
            title: '待完成实验任务',
            description: `${pendingCount} 个任务还未提交或需要重新提交。`,
            count: pendingCount,
            path: '/teaching/submissions',
            icon: 'AlarmClock',
            tone: 'warning',
          })
        }
      }
      if (gradeResult.status === 'fulfilled' && gradeResult.value.records.length) {
        items.push({
          key: 'student-grades',
          title: '实验成绩已发布',
          description: `最近 ${gradeResult.value.records.length} 条成绩可在教学总览查看。`,
          count: gradeResult.value.records.length,
          path: '/teaching/dashboard',
          icon: 'Medal',
          tone: 'success',
        })
      }
      const attendanceNoticeResult = await Promise.allSettled([teachingApi.getAttendanceNotices()])
      if (attendanceNoticeResult[0].status === 'fulfilled') {
        const attendanceRequests = attendanceNoticeResult[0].value
        if (attendanceRequests.length) {
          const first = attendanceRequests[0]
          items.unshift({
            key: 'student-attendance-request',
            title: '老师发起了定位签到',
            description: `${first.taskTitle} 需要在签到时间内完成定位签到。`,
            count: attendanceRequests.length,
            path: first.actionUrl || `/teaching/process/${first.processId}`,
            icon: 'Location',
            tone: 'warning',
          })
        }
      }
    }
    notifications.value = items
  } catch {
    notifications.value = []
  } finally {
    notificationsLoading.value = false
  }
}

function openNotification(item: TopbarNotification) {
  router.push(item.path)
}

async function loadAllNotifications() {
  await Promise.allSettled([loadTopbarNotifications(), loadNotices()])
}

onMounted(() => {
  unsubscribeAiPageFacts = subscribeAiPageFacts(({ route: factRoute, facts }) => {
    if (factRoute === route.fullPath) aiPageFacts.value = facts
  })
  pageFactsObserver = new MutationObserver(scheduleAutoAiPageFacts)
  if (contentRef.value) pageFactsObserver.observe(contentRef.value, { childList: true, subtree: true, characterData: true })
  nextTick(refreshAutoAiPageFacts)
  void loadAllNotifications()
  noticeTimer = setInterval(() => void loadAllNotifications(), 30000)
})
onBeforeUnmount(() => {
  unsubscribeAiPageFacts?.()
  pageFactsObserver?.disconnect()
  if (pageFactsTimer) clearTimeout(pageFactsTimer)
  if (noticeTimer) clearInterval(noticeTimer)
})
watch(() => route.fullPath, () => {
  aiPageFacts.value = {}
  autoAiPageFacts.value = {}
  nextTick(refreshAutoAiPageFacts)
  void loadAllNotifications()
})
watch(() => auth.user?.id, () => void loadAllNotifications())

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
  { path: '/teaching/workflow', title: '教师工作台', icon: 'Guide', permission: 'teaching:task:view', userTypes: ['teacher'] },
  { path: '/teaching/dashboard', title: '教学总览', icon: 'DataAnalysis', permission: 'teaching:statistics:view', userTypes: ['admin', 'teacher', 'student'] },
  { path: '/teaching/tasks', title: '实验任务管理', icon: 'List', permission: 'teaching:task:view', userTypes: ['admin', 'teacher'] },
  { path: '/teaching/submissions', title: '实验报告提交', icon: 'Document', permission: 'teaching:submission:view', userTypes: ['admin', 'teacher'] },
  { path: '/teaching/analytics', title: '教学数据分析', icon: 'TrendCharts', permission: 'teaching:statistics:view', userTypes: ['admin', 'teacher'] },
  { path: '/monitor/realtime', title: '实验室运行总览', icon: 'Monitor' },
  { path: '/monitor/alarms', title: '告警管理', icon: 'Warning' },
  { path: '/monitor/energy', title: '能耗分析', icon: 'Lightning' },
  { path: '/monitor/reports', title: '运行报表', icon: 'Document' },
  { path: '/monitor/dashboard', title: '监控大屏', icon: 'FullScreen' },
  { path: '/monitor/analysis', title: '智能分析', icon: 'MagicStick' },
  { path: '/teaching/safety-access', title: '安全准入资格', icon: 'Finished', permission: 'teaching:safety-access:view', userTypes: ['admin', 'student'] },
  { path: '/extensions', title: '扩展模块', icon: 'Connection' },
  { path: '/extensions/panorama', title: '3D 全景展示', icon: 'View' },
  { path: '/sample', title: '样品送检', icon: 'Tickets' },
  { path: '/eln', title: '电子实验记录本', icon: 'Notebook' },
  { path: '/system', title: '系统管理', icon: 'Setting', permission: 'system:view' },
  { path: '/audit', title: '操作审计', icon: 'DocumentChecked', permission: 'system:audit:view' },
]

const studentHiddenMenuPaths = new Set(['/dashboard', '/iot', '/efficiency', '/teaching/workflow', '/teaching/tasks', '/sample'])
const teacherHiddenMenuGroups = new Set(['工作台', '运行监控', '数据分析'])
const teacherHiddenMenuPaths = new Set(['/teaching/safety-access'])
const managerHiddenMenuPaths = new Set(['/teaching/workflow', '/teaching/dashboard', '/teaching/safety-access', '/teaching/tasks', '/teaching/submissions', '/teaching/analytics'])
const SIDEBAR_EXPANDED_GROUPS_KEY = 'lab-sidebar-expanded-groups'

const menuGroupDefinitions = [
  { name: '工作台', paths: ['/dashboard', '/notices'] },
  { name: '实验室运营', paths: ['/equipment', '/rooms', '/materials', '/safety'] },
  { name: '运行监控', paths: ['/iot', '/monitor', '/monitor/realtime', '/monitor/alarms', '/monitor/dashboard'] },
  { name: '数据分析', paths: ['/monitor/energy', '/efficiency', '/monitor/analysis', '/monitor/reports'] },
  {
    name: '教学科研',
    paths: [
      '/teaching/workflow',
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
  const remotePaths = new Set(auth.menus.map((menu) => menu.path))
  const menus = auth.menus.length
    ? [
        ...auth.menus.filter((menu) => !workbenchPaths.has(menu.path)),
        ...menuCatalog.filter((menu) => workbenchPaths.has(menu.path) || !remotePaths.has(menu.path)),
      ]
    : menuCatalog
  return menus.filter((menu) => {
    if (isStudent.value && (studentHiddenMenuPaths.has(menu.path) || menu.path.startsWith('/monitor'))) return false
    if (isTeacher.value && teacherHiddenMenuPaths.has(menu.path)) return false
    if (auth.user?.userType === 'manager' && managerHiddenMenuPaths.has(menu.path)) return false
    const isStudentSubmission = isStudent.value && menu.path === '/teaching/submissions'
    const hasPermission = isStudentSubmission
      ? auth.can('teaching:submission:submit')
      : (!menu.permission || auth.can(menu.permission))
    const hasUserType = isStudentSubmission
      || !menu.userTypes?.length
      || Boolean(auth.user?.userType && menu.userTypes.includes(auth.user.userType))
    return hasPermission && hasUserType
  })
})

const navGroups = computed(() => {
  return menuGroupDefinitions
    .filter((group) => !isTeacher.value || !teacherHiddenMenuGroups.has(group.name))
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
          <el-popover placement="bottom-end" :width="380" trigger="click" popper-class="lab-notification-popover" @show="loadAllNotifications">
            <template #reference>
              <el-badge :value="notificationCount" :max="99" :hidden="notificationCount === 0">
                <el-button circle :icon="Icons.Bell" aria-label="通知" data-test="notification-bell" />
              </el-badge>
            </template>
            <div class="lab-notification">
              <div class="lab-notification__head">
                <div>
                  <p>消息提醒</p>
                  <strong>重要通知</strong>
                </div>
                <el-button link type="primary" :loading="notificationsLoading" @click="loadAllNotifications">刷新</el-button>
              </div>
              <div v-if="notifications.length" class="lab-notification__list">
                <button
                  v-for="item in notifications"
                  :key="item.key"
                  class="lab-notification__item"
                  :class="`is-${item.tone}`"
                  type="button"
                  @click="openNotification(item)"
                >
                  <span class="lab-notification__icon">
                    <el-icon><component :is="Icons[item.icon]" /></el-icon>
                  </span>
                  <span class="lab-notification__copy">
                    <strong>{{ item.title }}</strong>
                    <small>{{ item.description }}</small>
                  </span>
                  <em>{{ item.count }}</em>
                </button>
              </div>
              <section v-if="notices.length" class="notice-panel" aria-label="通知列表">
                <header class="notice-panel__header">
                  <strong>审核通知</strong>
                  <el-button text type="primary" :disabled="unreadNoticeCount === 0" @click="markAllNoticesRead">全部已读</el-button>
                </header>
                <div class="notice-panel__list">
                  <button
                    v-for="notice in notices"
                    :key="notice.id"
                    class="notice-panel__item"
                    :class="{ 'is-unread': !notice.readFlag }"
                    type="button"
                    @click="markNoticeRead(notice)"
                  >
                    <span class="notice-panel__dot" aria-hidden="true" />
                    <span class="notice-panel__body">
                      <strong>{{ notice.title }}</strong>
                      <span>{{ notice.content }}</span>
                      <time>{{ notice.createdAt }}</time>
                    </span>
                  </button>
                </div>
              </section>
              <el-empty v-if="!notifications.length && !notices.length" :image-size="72" description="暂无重要通知" />
            </div>
          </el-popover>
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

.notice-panel__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 6px;
}

.notice-panel__list {
  max-height: 340px;
  overflow-y: auto;
}

.notice-panel__item {
  display: flex;
  width: 100%;
  gap: 9px;
  border: 0;
  border-radius: 8px;
  padding: 10px 8px;
  background: transparent;
  color: inherit;
  text-align: left;
  cursor: pointer;
}

.notice-panel__item:hover,
.notice-panel__item.is-unread {
  background: #f1f8f5;
}

.notice-panel__dot {
  width: 7px;
  height: 7px;
  flex: 0 0 auto;
  margin-top: 6px;
  border-radius: 50%;
  background: transparent;
}

.notice-panel__item.is-unread .notice-panel__dot {
  background: #1d8b65;
}

.notice-panel__body {
  display: grid;
  min-width: 0;
  gap: 3px;
}

.notice-panel__body strong,
.notice-panel__body span,
.notice-panel__body time {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.notice-panel__body span {
  color: #62756d;
  font-size: 12px;
}

.notice-panel__body time {
  color: #91a29b;
  font-size: 11px;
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

.lab-notification__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.lab-notification__head p {
  margin: 0 0 2px;
  color: #7a8b85;
  font-size: 12px;
}

.lab-notification__head strong {
  color: #1f3b34;
  font-size: 16px;
}

.lab-notification__list {
  display: grid;
  gap: 10px;
}

.lab-notification__item {
  width: 100%;
  border: 1px solid rgba(43, 118, 98, 0.12);
  border-radius: 14px;
  background: #fff;
  padding: 12px;
  display: grid;
  grid-template-columns: 34px minmax(0, 1fr) auto;
  gap: 10px;
  align-items: center;
  text-align: left;
  cursor: pointer;
  transition: transform 0.16s ease, box-shadow 0.16s ease, border-color 0.16s ease;
}

.lab-notification__item:hover {
  transform: translateY(-1px);
  border-color: rgba(43, 118, 98, 0.28);
  box-shadow: 0 10px 24px rgba(31, 59, 52, 0.1);
}

.lab-notification__icon {
  width: 34px;
  height: 34px;
  border-radius: 12px;
  display: grid;
  place-items: center;
  color: #2b7662;
  background: rgba(43, 118, 98, 0.1);
}

.lab-notification__item.is-warning .lab-notification__icon {
  color: #b7791f;
  background: rgba(245, 158, 11, 0.12);
}

.lab-notification__item.is-success .lab-notification__icon {
  color: #2f855a;
  background: rgba(72, 187, 120, 0.12);
}

.lab-notification__copy {
  min-width: 0;
}

.lab-notification__copy strong,
.lab-notification__copy small {
  display: block;
}

.lab-notification__copy strong {
  color: #1f3b34;
  font-size: 14px;
}

.lab-notification__copy small {
  margin-top: 4px;
  color: #71817b;
  line-height: 1.4;
}

.lab-notification__item em {
  min-width: 24px;
  height: 24px;
  border-radius: 999px;
  background: #2b7662;
  color: #fff;
  font-style: normal;
  font-size: 12px;
  display: grid;
  place-items: center;
  padding: 0 7px;
}
</style>
