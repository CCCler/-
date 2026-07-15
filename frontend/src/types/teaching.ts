export interface ProcessEquipmentUsage {
  id: number
  equipmentId: number
  status: string
  usageSource?: string
  startTime?: string
  endTime?: string
}

export type TaskStatus = 'draft' | 'published' | 'in_progress' | 'closed' | 'archived' | 'cancelled'
export type SubmissionStatus = 'not_submitted' | 'draft' | 'submitted' | 'returned' | 'resubmitted' | 'reviewing' | 'reviewed' | 'late_submitted' | 'withdrawn'
export type ReservationStatus = 'pending' | 'approved' | 'in_use' | 'completed' | 'rejected' | 'cancelled'
export type ProcessStatus = 'not_started' | 'running' | 'interrupted' | 'planned' | 'ready' | 'in_progress' | 'suspended' | 'completed' | 'cancelled' | 'terminated'

export interface PageQuery {
  page?: number
  size?: number
  keyword?: string
  status?: string
}

export interface TeachingCourse {
  id: number
  courseCode: string
  name: string
  teacherName: string
  semester: string
  status: string
}

export interface TeachingClass {
  id: number
  classCode: string
  className: string
  grade?: string
  major?: string
  status: string
}

export interface TeachingOption {
  id: number
  label: string
}

export interface TaskEquipmentRequirement {
  equipmentId: number
  requiredQuantity: number
  remark?: string
}

export interface TeachingTaskPayload {
  courseId: number
  title: string
  content?: string
  deadline: string
  roomId?: number
  attachmentIds?: number[]
  equipmentRequirements?: TaskEquipmentRequirement[]
}

export interface TeachingTask {
  id: number
  taskNo: string
  courseId: number
  courseCode: string
  courseName: string
  title: string
  roomId?: number
  roomName?: string
  deadline: string
  status: TaskStatus
  createdAt: string
  updatedAt: string
}

export interface TaskAttachment {
  id: number
  fileId: number
  fileName: string
  fileType: string
  fileSize: number
}

export interface TaskEquipment extends TaskEquipmentRequirement {
  id: number
  equipmentName: string
  equipmentType: string
}

export interface TeachingTaskDetail extends TeachingTask {
  teacherId: number
  content?: string
  publishedAt?: string
  closedAt?: string
  archivedAt?: string
  version: number
  attachments: TaskAttachment[]
  equipmentRequirements: TaskEquipment[]
}

export interface SubmissionPayload {
  content?: string
  fileIds?: number[]
}

export interface ResubmissionPayload extends SubmissionPayload {
  expectedVersion: number
}

export interface TeachingSubmission {
  id: number
  taskId: number
  taskTitle: string
  studentId: number
  studentName: string
  status: SubmissionStatus
  currentVersion: number
  late: boolean
  submittedAt?: string
  updatedAt: string
}

export interface SubmissionFile {
  id: number
  fileId: number
  fileName: string
  fileType: string
  fileSize: number
  versionNo: number
}

export interface UploadedSubmissionFile {
  fileId: number
  fileName: string
  fileType: string
  fileSize: number
}

export interface SubmissionHistory {
  id: number
  versionNo: number
  content?: string
  status: SubmissionStatus
  late: boolean
  submittedAt: string
}

export interface TeachingSubmissionDetail extends TeachingSubmission {
  content?: string
  returnedAt?: string
  returnedBy?: number
  returnComment?: string
  createdAt: string
  files: SubmissionFile[]
  history: SubmissionHistory[]
}

export interface ReviewItemPayload {
  itemName: string
  maxScore: number
  score: number
  comment?: string
}

export interface ReviewCompletePayload {
  score: number
  comment?: string
  reason?: string
  items?: ReviewItemPayload[]
}

export interface ReviewListItem {
  submissionId: number
  taskId: number
  studentId: number
  studentName: string
  submissionVersion: number
  submissionStatus: SubmissionStatus
  reviewId?: number
  reviewStatus?: string
  score?: number
  submittedAt?: string
  reviewTime?: string
}

export interface ReviewDetail {
  reviewId?: number
  submissionId: number
  taskId: number
  taskTitle: string
  studentId: number
  studentName: string
  reviewerId?: number
  reviewerName?: string
  reviewedSubmissionVersion?: number
  submissionStatus: SubmissionStatus
  reviewStatus?: string
  totalScore: number
  score?: number
  comment?: string
  reviewTime?: string
  items: Array<ReviewItemPayload & { id: number; sortOrder: number }>
}

export interface Grade {
  submissionId: number
  taskId: number
  taskTitle: string
  courseId: number
  courseName: string
  studentId: number
  studentName: string
  score: number
  totalScore: number
  comment?: string
  reviewerId: number
  reviewerName: string
  reviewTime: string
}

export interface ReservationEquipmentPayload {
  equipmentId: number
  quantity: number
}

export interface ReservationPayload {
  taskId: number
  classId?: number
  roomId: number
  startTime: string
  endTime: string
  studentCount: number
  applyReason: string
  equipments?: ReservationEquipmentPayload[]
}

export interface TeachingReservation {
  id: number
  reservationNo: string
  taskId: number
  taskTitle: string
  teacherId: number
  teacherName: string
  classId?: number
  className?: string
  roomId: number
  roomName: string
  roomReservationId?: number
  startTime: string
  endTime: string
  studentCount: number
  status: ReservationStatus
  applyReason: string
  createdAt: string
}

export interface ReservationDetail extends TeachingReservation {
  roomLocation?: string
  roomReservationStatus?: string
  approveUserId?: number
  approveUserName?: string
  approveTime?: string
  approveComment?: string
  version: number
  updatedAt: string
  equipments: Array<{ id: number; equipmentId: number; assetNo: string; equipmentName: string; equipmentStatus: string; quantity: number }>
}

export interface ProcessStartPayload {
  taskId: number
  reservationId?: number
  remark?: string
}

export interface ProcessAttendancePayload {
  latitude?: number
  longitude?: number
  accuracy?: number
  address?: string
}

export interface AttendanceRequestPayload {
  taskIds: number[]
  startTime: string
  endTime: string
  remark?: string
}

export interface AttendanceNotice {
  id: number
  processId: number
  taskTitle: string
  content: string
  actionUrl: string
  startTime: string
  endTime: string
  read: boolean
  createdAt: string
}

export interface AttendanceStatus {
  taskId: number
  processId?: number
  studentId: number
  studentName: string
  classId?: number
  className?: string
  status: 'signed' | 'requested' | 'pending' | 'not_started' | string
  checkInAt?: string
  source?: string
  noticeStartTime?: string
  noticeEndTime?: string
  noticeRead?: boolean
}

export interface ProcessEquipmentPayload {
  equipmentId: number
  quantity: number
  remark?: string
}

export interface TeachingProcess {
  id: number
  processNo: string
  taskId: number
  taskTitle: string
  studentId: number
  studentName: string
  classId?: number
  className?: string
  roomId: number
  roomName: string
  reservationId?: number
  status: ProcessStatus
  actualStartTime?: string
  actualEndTime?: string
}

export interface ProcessLog {
  id: number
  processId: number
  operatorId: number
  operatorName: string
  actionType: string
  content: string
  createdAt: string
}

export interface ProcessDetail extends TeachingProcess {
  roomManagerId?: number
  startTime?: string
  endTime?: string
  remark?: string
  version: number
  attendance?: { id: number; studentId: number; studentName: string; status: string; checkInAt?: string; checkOutAt?: string; source: string }
  equipments: Array<ProcessEquipmentUsage & { assetNo: string; equipmentName: string; userId: number; userName: string; quantity: number; remark?: string }>
  logs: ProcessLog[]
}

export type TeachingStatisticsEndpoint = 'overview' | 'tasks' | 'submissions' | 'scores' | 'processes' | 'resources'

export interface TeachingStatisticsFilter {
  courseId?: number
  classId?: number
  taskId?: number
  teacherId?: number
  roomId?: number
  equipmentId?: number
  startTime?: string
  endTime?: string
}

export interface TeachingStatisticsPoint {
  dimension: 'taskStatus' | 'submissionStatus' | 'scoreDistribution' | 'processStatus' | 'resourceUsage' | string
  label: string
  value: number
}

export interface TeachingStatisticsResult {
  scope: 'all' | 'teacher' | 'student' | 'manager'
  metrics: Record<string, number>
  series: TeachingStatisticsPoint[]
  appliedFilters: Record<string, string | number>
}

export interface TeachingProcessBrief {
  id: number
  processNo: string
  taskId: number
  taskTitle: string
  studentId: number
  studentName: string
  roomId: number
  roomName: string
  status: string
  equipments?: ProcessEquipmentUsage[]
}

export interface PanoramaEquipmentContext {
  processId: number
  equipmentId: number
  assetNo: string
  equipmentName: string
  equipmentType: string
  equipmentStatus: string
  equipmentRoomId: number
  processRoomId: number
  allowed: boolean
  deniedReason?: string
  activeUsageId?: number
  usageStatus?: string
  usageSource?: string
  canStart: boolean
  canEnd: boolean
}
