export type UserType = 'admin' | 'manager' | 'teacher' | 'student' | 'safety' | 'leader' | 'researcher'

export interface ApiResponse<T> {
  code: number
  message: string
  data: T
  traceId: string
}

export interface PageResult<T> {
  records: T[]
  total: number
  page: number
  size: number
}

export interface LoginRequest {
  username: string
  password: string
}

export interface LoginResult {
  token: string
  user: CurrentUser
  permissions: string[]
  menus: MenuItem[]
}

export interface CurrentUser {
  id: number
  username: string
  realName: string
  userType: UserType
  dept: string
  status: 'enabled' | 'disabled'
}

export interface MenuItem {
  path: string
  title: string
  icon: string
  permission?: string
}

export interface BusinessRecord {
  id: number
  code: string
  name: string
  status: string
  owner: string
  updatedAt: string
  [key: string]: unknown
}

export interface ApprovalPayload {
  status: 'approved' | 'rejected'
  comment?: string
}

export interface BorrowPayload {
  equipmentId: number
  startTime: string
  endTime: string
  purpose: string
}

export interface MaintenancePayload {
  equipmentId: number
  faultDesc: string
  priority: string
}

export interface ReservationPayload {
  roomId: number
  purpose: string
  startTime: string
  endTime: string
  participantCount: number
}

export interface Metric {
  label: string
  value: string | number
  delta: string
  tone: 'good' | 'warn' | 'risk' | 'neutral'
}

export interface TrendPoint {
  label: string
  value: number
}
