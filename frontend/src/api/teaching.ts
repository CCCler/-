import { http, unwrapApiResponse } from './client'
import type { ApiResponse } from '../types/api'
import type { PageResult } from '../types/api'
import type {
  AttendanceNotice, AttendanceRequestPayload, AttendanceStatus, Grade, PageQuery, PanoramaEquipmentContext, ProcessAttendancePayload, ProcessDetail, ProcessEquipmentPayload, ProcessStartPayload,
  ReservationDetail, ReservationPayload, ResubmissionPayload, ReviewCompletePayload, ReviewDetail, ReviewListItem,
  SubmissionPayload, TeachingClass, TeachingCourse, TeachingOption, TeachingProcess, TeachingProcessBrief, TeachingReservation, TeachingSubmission,
  TeachingSubmissionDetail, TeachingTask, TeachingTaskDetail, TeachingTaskPayload,
  TeachingStatisticsEndpoint, TeachingStatisticsFilter, TeachingStatisticsResult,
  UploadedSubmissionFile,
} from '../types/teaching'

function sceneParams(sceneId?: number) {
  return sceneId === undefined ? undefined : { params: { sceneId } }
}

export const teachingApi = {
  async getStatistics(endpoint: TeachingStatisticsEndpoint, params: TeachingStatisticsFilter = {}): Promise<TeachingStatisticsResult> {
    const response = await http.get<ApiResponse<TeachingStatisticsResult>>(`/teaching/statistics/${endpoint}`, { params })
    return unwrapApiResponse(response.data)
  },
  async getCourses(params: PageQuery & { semester?: string }): Promise<PageResult<TeachingCourse>> {
    const response = await http.get<ApiResponse<PageResult<TeachingCourse>>>('/teaching/courses', { params })
    return unwrapApiResponse(response.data)
  },

  async getCourseClasses(courseId: number): Promise<TeachingClass[]> {
    const response = await http.get<ApiResponse<TeachingClass[]>>(`/teaching/courses/${courseId}/classes`)
    return unwrapApiResponse(response.data)
  },

  async getClasses(): Promise<TeachingClass[]> {
    const response = await http.get<ApiResponse<TeachingClass[]>>('/teaching/classes')
    return unwrapApiResponse(response.data)
  },

  async getTeachers(): Promise<TeachingOption[]> {
    const response = await http.get<ApiResponse<TeachingOption[]>>('/teaching/teachers')
    return unwrapApiResponse(response.data)
  },

  async getTeachingRooms(): Promise<TeachingOption[]> {
    const response = await http.get<ApiResponse<TeachingOption[]>>('/teaching/rooms')
    return unwrapApiResponse(response.data)
  },

  async getTeachingEquipment(): Promise<TeachingOption[]> {
    const response = await http.get<ApiResponse<TeachingOption[]>>('/teaching/equipment')
    return unwrapApiResponse(response.data)
  },

  async updateCourseClasses(courseId: number, classIds: number[]): Promise<TeachingClass[]> {
    const response = await http.put<ApiResponse<TeachingClass[]>>(`/teaching/courses/${courseId}/classes`, classIds)
    return unwrapApiResponse(response.data)
  },

  async getTasks(params: PageQuery & { courseId?: number }): Promise<PageResult<TeachingTask>> {
    const response = await http.get<ApiResponse<PageResult<TeachingTask>>>('/teaching/tasks', { params })
    return unwrapApiResponse(response.data)
  },

  async getTask(id: number): Promise<TeachingTaskDetail> {
    const response = await http.get<ApiResponse<TeachingTaskDetail>>(`/teaching/tasks/${id}`)
    return unwrapApiResponse(response.data)
  },

  async createTask(payload: TeachingTaskPayload): Promise<TeachingTaskDetail> {
    const response = await http.post<ApiResponse<TeachingTaskDetail>>('/teaching/tasks', payload)
    return unwrapApiResponse(response.data)
  },

  async updateTask(id: number, payload: Omit<TeachingTaskPayload, 'courseId'>): Promise<TeachingTaskDetail> {
    const response = await http.put<ApiResponse<TeachingTaskDetail>>(`/teaching/tasks/${id}`, payload)
    return unwrapApiResponse(response.data)
  },

  async publishTask(id: number): Promise<TeachingTaskDetail> {
    const response = await http.post<ApiResponse<TeachingTaskDetail>>(`/teaching/tasks/${id}/publish`)
    return unwrapApiResponse(response.data)
  },

  async closeTask(id: number): Promise<TeachingTaskDetail> {
    const response = await http.post<ApiResponse<TeachingTaskDetail>>(`/teaching/tasks/${id}/close`)
    return unwrapApiResponse(response.data)
  },

  async archiveTask(id: number): Promise<TeachingTaskDetail> {
    const response = await http.post<ApiResponse<TeachingTaskDetail>>(`/teaching/tasks/${id}/archive`)
    return unwrapApiResponse(response.data)
  },

  async createSubmission(taskId: number, payload: SubmissionPayload): Promise<TeachingSubmissionDetail> {
    const response = await http.post<ApiResponse<TeachingSubmissionDetail>>(`/teaching/tasks/${taskId}/submissions`, payload)
    return unwrapApiResponse(response.data)
  },

  async uploadSubmissionFile(file: File): Promise<UploadedSubmissionFile> {
    const form = new FormData()
    form.append('file', file)
    const response = await http.post<ApiResponse<UploadedSubmissionFile>>('/teaching/submission-files', form)
    return unwrapApiResponse(response.data)
  },

  async downloadSubmissionFile(submissionId: number, fileId: number): Promise<Blob> {
    const response = await http.get(`/teaching/submissions/${submissionId}/files/${fileId}/download`, { responseType: 'blob' })
    return response.data
  },

  async getMySubmission(taskId: number): Promise<TeachingSubmissionDetail | null> {
    const response = await http.get<ApiResponse<TeachingSubmissionDetail | null>>(`/teaching/tasks/${taskId}/my-submission`)
    return unwrapApiResponse(response.data)
  },

  async getTaskSubmissions(taskId: number, params: PageQuery & { studentId?: number }): Promise<PageResult<TeachingSubmission>> {
    const response = await http.get<ApiResponse<PageResult<TeachingSubmission>>>(`/teaching/tasks/${taskId}/submissions`, { params })
    return unwrapApiResponse(response.data)
  },

  async getSubmissions(params: PageQuery): Promise<PageResult<TeachingSubmission>> {
    const response = await http.get<ApiResponse<PageResult<TeachingSubmission>>>('/teaching/submissions', { params })
    return unwrapApiResponse(response.data)
  },

  async getSubmission(id: number): Promise<TeachingSubmissionDetail> {
    const response = await http.get<ApiResponse<TeachingSubmissionDetail>>(`/teaching/submissions/${id}`)
    return unwrapApiResponse(response.data)
  },

  async resubmit(id: number, payload: ResubmissionPayload): Promise<TeachingSubmissionDetail> {
    const response = await http.post<ApiResponse<TeachingSubmissionDetail>>(`/teaching/submissions/${id}/resubmit`, payload)
    return unwrapApiResponse(response.data)
  },

  async returnSubmission(id: number, comment: string): Promise<TeachingSubmissionDetail> {
    const response = await http.post<ApiResponse<TeachingSubmissionDetail>>(`/teaching/submissions/${id}/return`, { comment })
    return unwrapApiResponse(response.data)
  },

  async getTaskReviews(taskId: number, params: PageQuery): Promise<PageResult<ReviewListItem>> {
    const response = await http.get<ApiResponse<PageResult<ReviewListItem>>>(`/teaching/reviews/tasks/${taskId}`, { params })
    return unwrapApiResponse(response.data)
  },

  async getReview(submissionId: number): Promise<ReviewDetail> {
    const response = await http.get<ApiResponse<ReviewDetail>>(`/teaching/reviews/${submissionId}`)
    return unwrapApiResponse(response.data)
  },

  async startReview(submissionId: number, expectedSubmissionVersion: number): Promise<ReviewDetail> {
    const response = await http.post<ApiResponse<ReviewDetail>>(`/teaching/reviews/${submissionId}/start`, { expectedSubmissionVersion })
    return unwrapApiResponse(response.data)
  },

  async completeReview(submissionId: number, payload: ReviewCompletePayload): Promise<ReviewDetail> {
    const response = await http.post<ApiResponse<ReviewDetail>>(`/teaching/reviews/${submissionId}/complete`, payload)
    return unwrapApiResponse(response.data)
  },

  async getGrades(params: PageQuery & { courseId?: number; taskId?: number; studentId?: number }): Promise<PageResult<Grade>> {
    const response = await http.get<ApiResponse<PageResult<Grade>>>('/teaching/grades', { params })
    return unwrapApiResponse(response.data)
  },

  async createReservation(payload: ReservationPayload): Promise<ReservationDetail> {
    const response = await http.post<ApiResponse<ReservationDetail>>('/teaching/reservations', payload)
    return unwrapApiResponse(response.data)
  },

  async getMyReservations(params: PageQuery & { startFrom?: string; startTo?: string }): Promise<PageResult<TeachingReservation>> {
    const response = await http.get<ApiResponse<PageResult<TeachingReservation>>>('/teaching/reservations/my', { params })
    return unwrapApiResponse(response.data)
  },

  async getReservation(id: number): Promise<ReservationDetail> {
    const response = await http.get<ApiResponse<ReservationDetail>>(`/teaching/reservations/${id}`)
    return unwrapApiResponse(response.data)
  },

  async getPendingReservations(params: PageQuery): Promise<PageResult<TeachingReservation>> {
    const response = await http.get<ApiResponse<PageResult<TeachingReservation>>>('/teaching/reservations/pending', { params })
    return unwrapApiResponse(response.data)
  },

  async approveReservation(id: number, comment?: string): Promise<ReservationDetail> {
    const response = await http.post<ApiResponse<ReservationDetail>>(`/teaching/reservations/${id}/approve`, { comment })
    return unwrapApiResponse(response.data)
  },

  async rejectReservation(id: number, comment?: string): Promise<ReservationDetail> {
    const response = await http.post<ApiResponse<ReservationDetail>>(`/teaching/reservations/${id}/reject`, { comment })
    return unwrapApiResponse(response.data)
  },

  async cancelReservation(id: number): Promise<ReservationDetail> {
    const response = await http.post<ApiResponse<ReservationDetail>>(`/teaching/reservations/${id}/cancel`)
    return unwrapApiResponse(response.data)
  },

  async startProcess(payload: ProcessStartPayload): Promise<ProcessDetail> {
    const response = await http.post<ApiResponse<ProcessDetail>>('/teaching/process/start', payload)
    return unwrapApiResponse(response.data)
  },

  async getMyProcesses(params: PageQuery): Promise<PageResult<TeachingProcess>> {
    const response = await http.get<ApiResponse<PageResult<TeachingProcess>>>('/teaching/process/my', { params })
    return unwrapApiResponse(response.data)
  },

  async getTaskProcesses(taskId: number, params: PageQuery): Promise<PageResult<TeachingProcess>> {
    const response = await http.get<ApiResponse<PageResult<TeachingProcess>>>(`/teaching/process/tasks/${taskId}`, { params })
    return unwrapApiResponse(response.data)
  },

  async recordAttendance(id: number, payload?: ProcessAttendancePayload): Promise<ProcessDetail> {
    const response = await http.post<ApiResponse<ProcessDetail>>(`/teaching/process/${id}/attendance`, payload ?? {})
    return unwrapApiResponse(response.data)
  },

  async requestAttendance(id: number): Promise<ProcessDetail> {
    const response = await http.post<ApiResponse<ProcessDetail>>(`/teaching/process/${id}/attendance-request`)
    return unwrapApiResponse(response.data)
  },

  async requestAttendanceBatch(payload: AttendanceRequestPayload): Promise<{ sent: number; skipped: number }> {
    const response = await http.post<ApiResponse<{ sent: number; skipped: number }>>('/teaching/process/attendance-requests', payload)
    return unwrapApiResponse(response.data)
  },

  async getAttendanceNotices(): Promise<AttendanceNotice[]> {
    const response = await http.get<ApiResponse<AttendanceNotice[]>>('/teaching/process/attendance-notices')
    return unwrapApiResponse(response.data)
  },

  async getAttendanceStatus(taskId: number): Promise<AttendanceStatus[]> {
    const response = await http.get<ApiResponse<AttendanceStatus[]>>(`/teaching/process/tasks/${taskId}/attendance`)
    return unwrapApiResponse(response.data)
  },

  async finishProcess(id: number): Promise<ProcessDetail> {
    const response = await http.post<ApiResponse<ProcessDetail>>(`/teaching/process/${id}/finish`)
    return unwrapApiResponse(response.data)
  },

  async startProcessEquipment(id: number, payload: ProcessEquipmentPayload): Promise<ProcessDetail> {
    const response = await http.post<ApiResponse<ProcessDetail>>(`/teaching/process/${id}/equipment/start`, payload)
    return unwrapApiResponse(response.data)
  },

  async endProcessEquipment(id: number, payload: ProcessEquipmentPayload): Promise<ProcessDetail> {
    const response = await http.post<ApiResponse<ProcessDetail>>(`/teaching/process/${id}/equipment/end`, payload)
    return unwrapApiResponse(response.data)
  },

  async getProcessDetail(processId: number): Promise<ProcessDetail> {
    const response = await http.get<ApiResponse<ProcessDetail>>(`/teaching/process/${processId}`)
    return unwrapApiResponse(response.data)
  },

  async getPanoramaEquipmentContext(processId: number, equipmentId: number, sceneId?: number): Promise<PanoramaEquipmentContext> {
    const response = await http.get<ApiResponse<PanoramaEquipmentContext>>(
      `/teaching/process/${processId}/equipment/${equipmentId}/context`, sceneParams(sceneId),
    )
    return unwrapApiResponse(response.data)
  },

  async startPanoramaEquipment(processId: number, equipmentId: number, sceneId?: number): Promise<PanoramaEquipmentContext> {
    const response = await http.post<ApiResponse<PanoramaEquipmentContext>>(
      `/teaching/process/${processId}/equipment/${equipmentId}/panorama/start`, undefined, sceneParams(sceneId),
    )
    return unwrapApiResponse(response.data)
  },

  async endPanoramaEquipment(processId: number, equipmentId: number, sceneId?: number): Promise<PanoramaEquipmentContext> {
    const response = await http.post<ApiResponse<PanoramaEquipmentContext>>(
      `/teaching/process/${processId}/equipment/${equipmentId}/panorama/end`, undefined, sceneParams(sceneId),
    )
    return unwrapApiResponse(response.data)
  },
}
