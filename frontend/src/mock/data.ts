import type { BusinessRecord, CurrentUser, MenuItem, Metric, TrendPoint, UserType } from '../types/api'

export const users: Record<string, CurrentUser> = {
  admin: { id: 1, username: 'admin', realName: '系统管理员', userType: 'admin', dept: '计算机学院', status: 'enabled' },
  lab_manager: {
    id: 2,
    username: 'lab_manager',
    realName: '实验室管理员',
    userType: 'manager',
    dept: '实验中心',
    status: 'enabled',
  },
  teacher01: { id: 3, username: 'teacher01', realName: '任课教师', userType: 'teacher', dept: '软件工程系', status: 'enabled' },
  student01: { id: 4, username: 'student01', realName: '学生张三', userType: 'student', dept: '软件工程2401', status: 'enabled' },
  safety01: { id: 5, username: 'safety01', realName: '安全员', userType: 'safety', dept: '实验中心', status: 'enabled' },
  leader01: { id: 6, username: 'leader01', realName: '学院领导', userType: 'leader', dept: '计算机学院', status: 'enabled' },
  researcher01: {
    id: 7,
    username: 'researcher01',
    realName: '科研人员',
    userType: 'researcher',
    dept: '人工智能研究所',
    status: 'enabled',
  },
}

export const menuItems: MenuItem[] = [
  { path: '/dashboard', title: '工作台', icon: 'DataBoard', permission: 'dashboard:view' },
  { path: '/equipment', title: '设备管理', icon: 'Cpu', permission: 'equipment:view' },
  { path: '/rooms', title: '场地预约', icon: 'OfficeBuilding', permission: 'room:view' },
  { path: '/iot', title: '环境监测', icon: 'Monitor', permission: 'iot:view' },
  { path: '/safety', title: '安全管理', icon: 'Warning', permission: 'safety:view' },
  { path: '/teaching', title: '教学管理', icon: 'Reading', permission: 'teaching:view' },
  { path: '/materials', title: '耗材药剂', icon: 'Box', permission: 'material:view' },
  { path: '/efficiency', title: '效能管理', icon: 'TrendCharts', permission: 'efficiency:view' },
  { path: '/extensions', title: '扩展模块', icon: 'Connection' },
  { path: '/system', title: '系统管理', icon: 'Setting', permission: 'system:view' },
]

export const permissionsByType: Record<UserType, string[]> = {
  admin: [
    'dashboard:view',
    'equipment:view',
    'equipment:approve',
    'room:view',
    'room:approve',
    'iot:view',
    'safety:view',
    'teaching:view',
    'material:view',
    'efficiency:view',
    'system:view',
  ],
  manager: [
    'dashboard:view',
    'equipment:view',
    'equipment:approve',
    'room:view',
    'room:approve',
    'iot:view',
    'safety:view',
    'material:view',
    'efficiency:view',
  ],
  teacher: ['dashboard:view', 'equipment:view', 'room:view', 'teaching:view', 'material:view'],
  student: ['dashboard:view', 'equipment:view', 'room:view', 'teaching:view', 'material:view'],
  safety: ['dashboard:view', 'iot:view', 'safety:view'],
  leader: ['dashboard:view', 'iot:view', 'safety:view', 'efficiency:view'],
  researcher: ['dashboard:view', 'equipment:view', 'room:view'],
}

export const dashboardMetrics: Metric[] = [
  { label: '设备可用率', value: '86%', delta: '+4.2%', tone: 'good' },
  { label: '今日预约', value: 18, delta: '6 待审批', tone: 'neutral' },
  { label: '环境告警', value: 3, delta: '2 高风险', tone: 'risk' },
  { label: '低库存', value: 5, delta: '1 危化品', tone: 'warn' },
]

export const trend: TrendPoint[] = [
  { label: '07-01', value: 12 },
  { label: '07-02', value: 18 },
  { label: '07-03', value: 15 },
  { label: '07-04', value: 22 },
  { label: '07-05', value: 19 },
  { label: '07-06', value: 26 },
]

export const records: Record<string, BusinessRecord[]> = {
  equipment: [
    { id: 1, code: 'EQ-A301-001', name: '边缘计算实验箱', status: 'available', owner: '实验室管理员', updatedAt: '2026-07-06 09:20' },
    { id: 2, code: 'EQ-B402-002', name: '物联网安全网关', status: 'borrowed', owner: '任课教师', updatedAt: '2026-07-06 10:12' },
  ],
  rooms: [
    { id: 1, code: 'LAB-A301', name: '软件工程实验室A301', status: 'open', owner: '实验室管理员', updatedAt: '2026-07-06 08:30' },
    { id: 2, code: 'LAB-B402', name: '物联网安全实验室B402', status: 'open', owner: '实验室管理员', updatedAt: '2026-07-06 08:45' },
  ],
  safety: [{ id: 1, code: 'SAFE-20260706-01', name: 'B402 VOC 超阈值', status: 'assigned', owner: '安全员', updatedAt: '2026-07-06 11:05' }],
  materials: [{ id: 1, code: 'MAT-001', name: '无水乙醇', status: 'warning', owner: '实验中心', updatedAt: '2026-07-06 09:00' }],
}
