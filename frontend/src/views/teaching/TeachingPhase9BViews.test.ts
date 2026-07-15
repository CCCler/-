import { flushPromises, shallowMount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import TeachingAnalyticsView from './TeachingAnalyticsView.vue'
import TeachingDashboardView from './TeachingDashboardView.vue'

const mocks = vi.hoisted(() => ({
  getStatistics: vi.fn(),
  getCourses: vi.fn(),
  getClasses: vi.fn(),
  getTasks: vi.fn(),
  getTeachers: vi.fn(),
  getTeachingRooms: vi.fn(),
  getTeachingEquipment: vi.fn(),
  push: vi.fn(),
}))
vi.mock('../../api/teaching', () => ({ teachingApi: mocks }))
vi.mock('vue-router', () => ({ useRouter: () => ({ push: mocks.push }) }))
vi.mock('../../stores/auth', () => ({
  useAuthStore: () => ({
    user: { userType: 'teacher' },
    hasRole: () => false,
  }),
}))

const empty = { scope: 'teacher', metrics: { taskCount: 0 }, series: [], appliedFilters: {} }

describe('Phase 9B teaching views', () => {
  beforeEach(() => vi.clearAllMocks())
  it('loads the role-scoped Dashboard and keeps empty statistics stable', async () => {
    mocks.getStatistics.mockResolvedValue(empty)
    mocks.getCourses.mockResolvedValue({ records: [], total: 0, page: 1, size: 100 })
    mocks.getTasks.mockResolvedValue({ records: [], total: 0, page: 1, size: 100 })
    const wrapper = shallowMount(TeachingDashboardView)
    await flushPromises()
    expect(mocks.getStatistics).toHaveBeenCalledWith('overview', expect.objectContaining({ courseId: undefined, taskId: undefined }))
    expect(wrapper.text()).toContain('教学总览')
  })

  it('loads all analysis dimensions from backend-filtered endpoints', async () => {
    mocks.getStatistics.mockResolvedValue(empty)
    mocks.getCourses.mockResolvedValue({ records: [], total: 0, page: 1, size: 100 })
    mocks.getClasses.mockResolvedValue([])
    mocks.getTasks.mockResolvedValue({ records: [], total: 0, page: 1, size: 100 })
    mocks.getTeachers.mockResolvedValue([])
    mocks.getTeachingRooms.mockResolvedValue([])
    mocks.getTeachingEquipment.mockResolvedValue([])
    const wrapper = shallowMount(TeachingAnalyticsView)
    await flushPromises()
    expect(mocks.getStatistics).toHaveBeenCalledTimes(6)
    expect(mocks.getStatistics).toHaveBeenCalledWith('overview', expect.objectContaining({ courseId: undefined, equipmentId: undefined }))
    expect(mocks.getStatistics).toHaveBeenCalledWith('resources', expect.objectContaining({ courseId: undefined, equipmentId: undefined }))
    expect(wrapper.text()).toContain('教学数据分析')
  })
})
