import { beforeEach, describe, expect, it, vi } from 'vitest'
import { teachingApi } from './teaching'

const clientMocks = vi.hoisted(() => ({
  get: vi.fn(),
  post: vi.fn(),
  unwrap: vi.fn((response) => response.data),
}))

vi.mock('./client', () => ({
  http: { get: clientMocks.get, post: clientMocks.post },
  unwrapApiResponse: clientMocks.unwrap,
}))

describe('teaching panorama API', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    clientMocks.get.mockResolvedValue({ data: { data: { id: 123 } } })
    clientMocks.post.mockResolvedValue({ data: { data: { equipmentId: 25 } } })
  })

  it('loads a process detail', async () => {
    await teachingApi.getProcessDetail(123)
    expect(clientMocks.get).toHaveBeenCalledWith('/teaching/process/123')
  })

  it('loads equipment context without exposing a QR token', async () => {
    await teachingApi.getPanoramaEquipmentContext(123, 25, 9)
    expect(clientMocks.get).toHaveBeenCalledWith('/teaching/process/123/equipment/25/context', { params: { sceneId: 9 } })
  })

  it('starts panorama equipment with a server-fixed source', async () => {
    await teachingApi.startPanoramaEquipment(123, 25, 9)
    expect(clientMocks.post).toHaveBeenCalledWith('/teaching/process/123/equipment/25/panorama/start', undefined, { params: { sceneId: 9 } })
  })

  it('ends panorama equipment', async () => {
    await teachingApi.endPanoramaEquipment(123, 25, 9)
    expect(clientMocks.post).toHaveBeenCalledWith('/teaching/process/123/equipment/25/panorama/end', undefined, { params: { sceneId: 9 } })
  })
})

describe('teaching core workflow API', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    clientMocks.get.mockResolvedValue({ data: { data: { records: [], total: 0, page: 1, size: 10 } } })
    clientMocks.post.mockResolvedValue({ data: { data: { id: 1 } } })
  })

  it('loads and publishes teaching tasks through the new domain endpoints', async () => {
    await teachingApi.getTasks({ page: 2, size: 20, status: 'DRAFT' })
    await teachingApi.publishTask(7)

    expect(clientMocks.get).toHaveBeenCalledWith('/teaching/tasks', { params: { page: 2, size: 20, status: 'DRAFT' } })
    expect(clientMocks.post).toHaveBeenCalledWith('/teaching/tasks/7/publish')
  })

  it('submits, reviews, reserves and starts a process through their domain endpoints', async () => {
    await teachingApi.createSubmission(8, { content: '实验报告', fileIds: [11] })
    await teachingApi.completeReview(9, { score: 88, comment: '规范', items: [] })
    await teachingApi.getMyReservations({ page: 1, size: 10 })
    await teachingApi.startProcess({ taskId: 8, reservationId: 5 })

    expect(clientMocks.post).toHaveBeenCalledWith('/teaching/tasks/8/submissions', { content: '实验报告', fileIds: [11] })
    expect(clientMocks.post).toHaveBeenCalledWith('/teaching/reviews/9/complete', { score: 88, comment: '规范', items: [] })
    expect(clientMocks.get).toHaveBeenCalledWith('/teaching/reservations/my', { params: { page: 1, size: 10 } })
    expect(clientMocks.post).toHaveBeenCalledWith('/teaching/process/start', { taskId: 8, reservationId: 5 })
  })

  it('loads scoped statistics with backend filters', async () => {
    await teachingApi.getStatistics('overview', { courseId: 12, startTime: '2026-07-01T00:00:00' })
    expect(clientMocks.get).toHaveBeenCalledWith('/teaching/statistics/overview', { params: { courseId: 12, startTime: '2026-07-01T00:00:00' } })
  })

  it('downloads a submission attachment as a blob', async () => {
    const blob = new Blob(['report'])
    clientMocks.get.mockResolvedValueOnce({ data: blob })

    await expect(teachingApi.downloadSubmissionFile(17, 41)).resolves.toBe(blob)
    expect(clientMocks.get).toHaveBeenCalledWith('/teaching/submissions/17/files/41/download', { responseType: 'blob' })
  })
})
