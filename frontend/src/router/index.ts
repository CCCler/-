import { defineComponent, h } from 'vue'
import { createRouter, createWebHistory, type RouteComponent, type RouteRecordRaw } from 'vue-router'
import { extensionApi } from '../api/modules'
import { useAuthStore } from '../stores/auth'

const missingRouteComponent = defineComponent({
  name: 'MissingRouteComponent',
  setup: () => () => h('div'),
})

const viewModules = import.meta.glob('../views/**/*.vue')
const layoutModules = import.meta.glob('../layouts/*.vue')

function lazyView(path: string): () => Promise<RouteComponent> {
  const loader = viewModules[path]
  return loader ? () => loader() as Promise<RouteComponent> : () => Promise.resolve(missingRouteComponent)
}

function lazyLayout(path: string): () => Promise<RouteComponent> {
  const loader = layoutModules[path]
  return loader ? () => loader() as Promise<RouteComponent> : () => Promise.resolve(missingRouteComponent)
}

export const routes: RouteRecordRaw[] = [
  { path: '/', redirect: '/dashboard' },
  { path: '/monitor/dashboard', component: lazyView('../views/MonitorDashboardView.vue'), meta: { title: '监控大屏' } },
  { path: '/login', component: lazyView('../views/LoginView.vue'), meta: { public: true, title: '登录' } },
  { path: '/face-verify', component: lazyView('../views/auth/FaceVerifyView.vue'), meta: { public: true, title: '管理员人脸验证' } },
  { path: '/register', component: lazyView('../views/RegisterView.vue'), meta: { public: true, title: '用户注册' } },
  { path: '/device/scan/:token', component: lazyView('../views/EquipmentScanView.vue'), meta: { public: true, title: '设备扫码' } },
  { path: '/device/repair/:id', component: lazyView('../views/EquipmentRepairView.vue'), meta: { title: '设备报修' } },
      { path: '/scan/:sampleNo', component: lazyView('../views/SampleScanView.vue'), meta: { public: true, title: '样品详情' } },
  {
    path: '/',
    component: lazyLayout('../layouts/MainLayout.vue'),
    children: [
      { path: 'dashboard', component: lazyView('../views/DashboardView.vue'), meta: { title: '工作台', permission: 'dashboard:view' } },
      { path: 'notices', component: lazyView('../views/ImportantNoticesView.vue'), meta: { title: '重要通知', permission: 'dashboard:view' } },
      { path: 'equipment', component: lazyView('../views/BusinessListView.vue'), meta: { title: '设备管理', module: 'equipment', permission: 'equipment:view' } },
      { path: 'rooms', component: lazyView('../views/BusinessListView.vue'), meta: { title: '场地预约', module: 'rooms', permission: 'room:view' } },
      { path: 'iot', component: lazyView('../views/IotView.vue'), meta: { title: '环境监测', permission: 'iot:view' } },
      { path: 'monitor/overview', redirect: '/monitor/realtime' },
      { path: 'monitor/realtime', component: lazyView('../views/MonitorRealtimeView.vue'), meta: { title: '实验室运行总览' } },
      { path: 'monitor/environment', redirect: { path: '/monitor/realtime', query: { section: 'environment' } } },
      { path: 'monitor/devices', redirect: { path: '/monitor/realtime', query: { section: 'devices' } } },
      { path: 'monitor/efficiency', redirect: { path: '/monitor/realtime', query: { section: 'efficiency' } } },
      { path: 'monitor/efficiency/detail', component: lazyView('../views/MonitorView.vue'), meta: { title: '完整效能分析', monitorMode: 'efficiency' } },
      { path: 'monitor/alarms', component: lazyView('../views/MonitorView.vue'), meta: { title: '告警管理', monitorMode: 'alarms' } },
      { path: 'monitor/rules', component: lazyView('../views/MonitorView.vue'), meta: { title: '告警管理', monitorMode: 'rules' } },
      { path: 'monitor/energy', component: lazyView('../views/EnergyAnalysisView.vue'), meta: { title: '能耗分析' } },
      { path: 'monitor/reports', component: lazyView('../views/MonitorReportView.vue'), meta: { title: '运行报表' } },
      { path: 'monitor/map', redirect: '/monitor/dashboard' },
      { path: 'monitor/analysis', component: lazyView('../views/IntelligentAnalysisView.vue'), meta: { title: '智能分析' } },
      { path: 'safety', component: lazyView('../views/BusinessListView.vue'), meta: { title: '安全管理', module: 'safety', permission: 'safety:view' } },
      { path: 'teaching', redirect: '/teaching/dashboard', meta: { title: '教学管理', permission: 'teaching:view' } },
      { path: 'teaching/workflow', component: lazyView('../views/teaching/TeachingWorkflowView.vue'), meta: { title: '教师工作台', permissions: ['teaching:task:view', 'teaching:submission:view', 'teaching:statistics:view'], teacherOnly: true } },
      { path: 'teaching/dashboard', component: lazyView('../views/teaching/TeachingDashboardView.vue'), meta: { title: '教学总览', permission: 'teaching:statistics:view' } },
      { path: 'teaching/safety-access', component: lazyView('../views/SafetyAccessView.vue'), meta: { title: '安全准入资格', permission: 'teaching:safety-access:view', userTypes: ['admin', 'student'] } },
      { path: 'teaching/analytics', component: lazyView('../views/teaching/TeachingAnalyticsView.vue'), meta: { title: '教学数据分析', permission: 'teaching:statistics:view' } },
      { path: 'teaching/tasks', component: lazyView('../views/teaching/TeachingTaskManagementView.vue'), meta: { title: '实验任务管理', permissions: ['teaching:task:view', 'teaching:view', 'room:view'] } },
      { path: 'teaching/tasks/:id', component: lazyView('../views/teaching/TeachingTaskDetailView.vue'), meta: { title: '实验任务详情', permissions: ['teaching:task:view', 'teaching:view', 'room:view'] } },
      { path: 'teaching/submissions', component: lazyView('../views/teaching/TeachingSubmissionManagementView.vue'), meta: { title: '实验报告提交', permissions: ['teaching:submission:submit', 'teaching:submission:view'] } },
      { path: 'teaching/reviews/:id', component: lazyView('../views/teaching/TeachingReviewView.vue'), meta: { title: '教师批阅', permissions: ['teaching:review:view', 'teaching:review:manage'] } },
      { path: 'teaching/process/:id', component: lazyView('../views/teaching/TeachingProcessView.vue'), meta: { title: '实验过程记录', permissions: ['teaching:process:view', 'teaching:process:start', 'teaching:process:manage'] } },
      { path: 'materials', component: lazyView('../views/BusinessListView.vue'), meta: { title: '耗材药剂', module: 'materials', permission: 'material:view' } },
      { path: 'efficiency', component: lazyView('../views/EfficiencyView.vue'), meta: { title: '效能管理', permission: 'efficiency:view' } },
      { path: 'monitor', component: lazyView('../views/MonitorCenterView.vue'), meta: { title: '运维监控中心', permission: 'system:monitor:view' } },
      { path: 'extensions', component: lazyView('../views/ExtensionsView.vue'), meta: { title: '扩展模块' } },
      { path: 'extensions/panorama', component: lazyView('../views/PanoramaExplorer.vue'), meta: { title: '3D 全景展示' } },
      { path: 'sample', component: lazyView('../views/SampleInspectionView.vue'), meta: { title: '样品送检' } },
      { path: 'eln', component: lazyView('../views/ElnView.vue'), meta: { title: '电子实验记录本' } },
      { path: 'system', component: lazyView('../views/SystemView.vue'), meta: { title: '系统管理', permission: 'system:view' } },
      { path: 'audit', component: lazyView('../views/AuditCenterView.vue'), meta: { title: '操作审计中心', permission: 'system:audit:view' } },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach(async (to) => {
  const auth = useAuthStore()
  if (!to.meta.public && !auth.isAuthenticated) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  await auth.restoreSession()
  if (!to.meta.public && !auth.isAuthenticated) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  const permission = to.meta.permission as string | undefined
  if (permission && !auth.can(permission)) {
    return { path: '/dashboard' }
  }
  const permissions = to.meta.permissions as string[] | undefined
  if (permissions?.length && !permissions.some((item) => auth.can(item))) {
    return { path: '/dashboard' }
  }
  if (to.meta.teacherOnly && !(auth.user?.userType === 'teacher' || auth.hasRole('teacher'))) {
    return { path: '/dashboard' }
  }
  const userTypes = to.meta.userTypes as string[] | undefined
  if (userTypes?.length && !Boolean(auth.user?.userType && userTypes.includes(auth.user.userType))) {
    return { path: '/dashboard' }
  }
  const isStudent = auth.user?.userType === 'student' || auth.hasRole('student')
  const allowBeforeQualification = ['/dashboard', '/notices', '/teaching/safety-access']
  if (isStudent && !to.meta.public && !allowBeforeQualification.includes(to.path)) {
    try {
      const qualification = await extensionApi.safetyTrainingQualification()
      if (!qualification.qualified) {
        return { path: '/teaching/safety-access', query: { redirect: to.fullPath } }
      }
    } catch {
      return { path: '/teaching/safety-access', query: { redirect: to.fullPath } }
    }
  }
  return true
})

export default router
