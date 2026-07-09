export type UserType = 'admin' | 'manager' | 'teacher' | 'student' | 'safety' | 'leader' | 'researcher'

export interface ApiResponse<T> {
  code: number
  message: string
  data: T
  traceId?: string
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
  tokenType?: string
  expiresIn?: number
  roles?: string[]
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

export interface IotMetric {
  metric: string
  value: string | number
  unit: string
  alarmFlag?: boolean | number
  collectedAt?: string
}

export interface IotRealtime {
  roomId?: number
  roomCode?: string
  metrics: IotMetric[]
}

export interface ExperimentTask {
  id: number
  taskNo: string
  courseName: string
  title: string
  roomName?: string
  deadline: string
  status: string
}

export interface ExperimentSubmission {
  id: number
  taskTitle: string
  studentName?: string
  content?: string
  score?: number
  status: string
  submittedAt: string
  reviewComment?: string
}

export interface EfficiencyOverview {
  snapshotDate: string
  summary: Record<string, number>
  metrics: Array<{
    metricCode: string
    name: string
    period: string
    metricValue: number
    snapshotDate: string
  }>
}

export interface SensorReadingPayload {
  deviceId?: number
  deviceCode?: string
  metric: string
  value: number
  unit: string
  collectedAt?: string
}

export interface ExperimentSubmissionPayload {
  taskId: number
  studentId?: number
  content?: string
  fileId?: number
}

export interface SafetyEventPayload {
  roomId?: number
  eventType: string
  level: string
  source?: string
  description: string
}

export interface MaterialApplicationPayload {
  materialId: number
  applicantId?: number
  quantity: number
  purpose: string
}

export interface ReportExportPayload {
  reportType: string
  period: string
  date?: string
}
