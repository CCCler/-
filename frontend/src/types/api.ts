export type UserType = 'admin' | 'manager' | 'teacher' | 'student' | 'safety' | 'leader' | 'researcher'

export interface ApiResponse<T> {
  code: number
  message: string
  data: T
  traceId?: string
}

export interface AiChatMessage {
  role: 'user' | 'assistant'
  content: string
}

export type AiIntent =
  | 'explain_page'
  | 'draft_repair'
  | 'draft_reservation'
  | 'draft_approval'
  | 'draft_safety'
  | 'draft_material'
  | 'draft_minutes'
  | 'draft_eln'
  | 'draft_inspection'
  | 'analyze_operations'

export interface AiCapabilityAction {
  intent: AiIntent
  label: string
  module?: string
  prompt: string
  draft: boolean
}

export interface AiCapabilityResponse {
  actions: AiCapabilityAction[]
}

export interface AiDraft {
  type: string
  content: string
  fields?: Record<string, unknown>
}

export interface AiAnalysisMetric {
  name: string
  value: string | number
  range: string
}

export interface AiAnalysis {
  conclusion: string
  timeRange: string
  evidence: AiAnalysisMetric[]
  risks: string[]
  suggestions: string[]
  scopes: string[]
}

export type AiActionType = 'room_reservation' | 'equipment_borrow' | 'equipment_repair' | 'material_application' | 'safety_event'

export interface AiActionPreviewRequest {
  actionType: AiActionType
  fields: Record<string, unknown>
  workflowId?: number
  stepKey?: string
}

export interface AiActionPreview {
  id: number
  actionNo: string
  actionType: AiActionType
  fields: Record<string, unknown>
  summary: string
  status: 'pending_confirmation' | 'completed' | 'cancelled' | 'failed' | 'expired'
  warnings: string[]
  result?: Record<string, unknown>
  businessRef?: string
}

export interface AiWorkflowStep {
  id: number
  stepKey: 'room_reservation' | 'equipment_borrow' | 'material_application' | 'safety_check'
  stepOrder: number
  status: string
  draft: Record<string, unknown>
  actionAuditId?: number
  businessRef?: string
  result?: Record<string, unknown>
  errorMessage?: string
}

export interface AiWorkflow {
  id: number
  workflowNo: string
  title: string
  status: string
  currentStep: string
  input: Record<string, unknown>
  steps: AiWorkflowStep[]
}

export interface AiPageContext {
  route: string
  title: string
  module?: string
  recordSummary?: Record<string, unknown>
}

export interface AiChatRequest {
  message: string
  intent?: AiIntent
  history?: AiChatMessage[]
  pageContext?: AiPageContext
}

export interface AiChatResponse {
  content: string
  model: string
  traceId?: string
  usage?: {
    promptTokens?: number
    completionTokens?: number
    totalTokens?: number
  }
  intent?: AiIntent
  draft?: AiDraft
  warnings?: string[]
  analysis?: AiAnalysis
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
  requiresFaceVerification?: boolean
  faceTicket?: string
  livenessAction?: 'BLINK' | 'TURN_LEFT' | 'TURN_RIGHT' | 'OPEN_MOUTH'
  faceVerified?: boolean
}

export interface RegisterPayload {
  username: string
  password: string
  confirmPassword: string
  realName: string
  phone?: string
  email?: string
}

export interface RegisterResult {
  id: number
  username: string
  realName: string
  role?: string
  status: string
}

export interface CurrentUser {
  id: number
  username: string
  realName: string
  userType: UserType
  dept: string
  status: 'enabled' | 'disabled'
  roles?: string[]
}

export interface MenuItem {
  path: string
  title: string
  icon: string
  permission?: string
  userTypes?: UserType[]
}

export interface NoticeItem {
  id: number
  title: string
  content: string
  noticeType: string
  readFlag: number
  createdAt: string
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

export interface EquipmentScanInfo {
  id: number
  name: string
  assetNo: string
  type: string
  equipmentType?: string
  roomName: string
  status: string
  manager: string
  owner?: string
  model?: string
  image?: string
  description?: string
  qrUrl?: string
  qrImage?: string
}

export interface EquipmentMaintenanceHistory {
  id?: number
  orderNo?: string
  time: string
  faultDesc: string
  priority?: string
  status: string
  handler?: string
  result?: string
}

export interface EquipmentRepairPayload {
  faultDesc: string
  priority: 'normal' | 'urgent' | 'high'
  images?: string[]
}

export interface EquipmentRepairResult {
  orderNo: string
  status: string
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

export type ExtensionModuleKey = 'sample' | 'eln' | 'research' | 'panorama' | 'integration' | 'deployment' | 'duty'


export type ExtensionStatus = string


export interface ExtensionFeature {
  title: string
  description: string
}

export interface ExtensionEndpoint {
  feature: string
  method: 'GET' | 'POST' | 'PUT'
  path: string
  request: string
  response: string
  permission: string
  status: ExtensionStatus
}

export interface ExtensionModuleOverview {
  key: ExtensionModuleKey
  name: string
  subsystem: string
  description: string
  roles: string[]
  statuses: ExtensionStatus[]
  features: ExtensionFeature[]
  flow: string[]
  tables: string[]
  endpoints: ExtensionEndpoint[]
}

export interface SampleRecord {
  id: number
  sampleNo: string
  sampleName: string
  inspectionItem: string
  owner: string
  roomName: string
  status: '待审核' | '检测中' | '报告已归档'
  submittedAt: string
}

export interface InspectionApplication {
  id: number
  applicationNo: string
  sampleNo: string
  applicant: string
  inspectionItem: string
  status: string
  createdAt: string
}

export interface InspectionTask {
  id: number
  taskNo: string
  sampleNo: string
  assignee: string
  scheduleDate: string
  status: string
}

export interface InspectionReport {
  id: number
  reportNo: string
  sampleNo: string
  conclusion: string
  archivedAt: string
  status: string
}

export interface ElnNotebook {
  id: number
  notebookNo: string
  title: string
  owner: string
  templateName: string
  status: string
}

export interface ElnEntry {
  id: number
  entryNo: string
  notebookNo: string
  title: string
  author: string
  version: string
  status: '草稿' | '已提交' | '已批注'
  updatedAt: string
}

export interface ElnAttachment {
  id: number
  entryNo: string
  fileName: string
  fileType: string
  uploadedAt: string
}

export interface ElnReview {
  id: number
  entryNo: string
  reviewer: string
  comment: string
  status: string
  reviewedAt: string
}

export interface ElnVersion {
  id: number
  entryNo: string
  version: string
  editor: string
  changedAt: string
  summary: string
}

export interface ResearchProject {
  id: number
  projectNo: string
  projectName: string
  leader: string
  period: string
  status: string
}

export interface ResearchProjectOption {
  id: number
  projectNo: string
  projectName: string
}

export interface ResearchProjectCreatePayload {
  projectName: string
  leaderId?: number
  startDate?: string
  endDate?: string
  status?: string
}

export interface ResearchActivity {
  id: number
  activityNo: string
  projectNo: string
  activityName: string
  resources: string[]
  status: string
  scheduledAt: string
  endedAt?: string
  createdAt?: string
  approver?: string
  approvedAt?: string
  approveComment?: string
}

export interface ResearchActivityCreatePayload {
  projectId: number
  activityName: string
  startTime: string
  endTime: string
  resources: string[]
}

export interface ActivityResource {
  id: number
  activityNo: string
  resourceName: string
  resourceType: string
  occupiedAt: string
}

export interface ResearchOutput {
  id: number
  outputNo: string
  projectNo: string
  title: string
  outputType: string
  status: string
  fileId?: number
  archivedAt?: string
}

export interface ResearchOutputCreatePayload {
  projectId: number
  title: string
  outputType: string
  fileId?: number
  status?: string
}

export interface ResearchMinutes {
  id: number
  activityNo: string
  activityName: string
  title: string
  content: string
  fileId?: number
  recorder: string
  createdAt: string
}

export interface ResearchMinutesCreatePayload {
  activityId: number
  title: string
  content: string
  fileId?: number
}

export interface PanoramaScene {
  id: number
  sceneNo: string
  sceneName: string
  resourceType: string
  visibility: '公开' | '内部'
  coverUrl?: string
  roomId?: number
  roomName?: string
  location?: string
  status: string
}

export interface PanoramaHotspot {
  id: number
  sceneNo: string
  name: string
  x?: number
  y?: number
  z?: number
  targetType: string
  targetId?: number
  description: string
  modelType?: string
  objectName?: string
  positionJson?: string
  equipmentAssetNo?: string
  equipmentName?: string
  equipmentType?: string
  equipmentModel?: string
  equipmentStatus?: string
  equipmentQrcodeUrl?: string
}

export interface VisitLog {
  id: number
  sceneNo: string
  visitorType: string
  visitedAt: string
  source: string
}

export interface ApiClient {
  id: number
  clientId: string
  systemName: string
  recentEndpoint: string
  status: '启用' | '停用'
}

export interface ApiToken {
  accessToken: string
  tokenType: string
  expiresIn: number
  scope: string
}

export interface ApiLog {
  id: number
  clientId: string
  endpoint: string
  method: string
  statusCode: number
  durationMs: number
  calledAt: string
}

export interface DataDictionary {
  id: number
  dictCode: string
  dictName: string
  itemCount: number
  enabledCount?: number
  updatedAt: string
}

export interface ServerNode {
  id: number
  nodeNo: string
  nodeName: string
  ip: string
  serviceStatus: 'UP' | 'DOWN' | 'DEGRADED'
  role: string
  lastCheckAt?: string
}

export interface DeployConfig {
  id: number
  configKey: string
  configValue: string
  environment: string
  updatedAt: string
}

export interface SystemLog {
  id: number
  level: 'INFO' | 'WARN' | 'ERROR'
  serviceName: string
  message: string
  loggedAt: string
}

export interface BackupRecord {
  id: number
  backupNo: string
  backupType?: string
  target: string
  backupStatus: '已登记' | '成功' | '失败' | string
  createdAt: string
  executionPerformed?: boolean
}
