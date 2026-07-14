import { flushPromises, shallowMount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import TeachingSubmissionManagementView from './TeachingSubmissionManagementView.vue'

const mocks = vi.hoisted(() => ({
  getTasks: vi.fn(),
  getMySubmission: vi.fn(),
  getTaskSubmissions: vi.fn(),
  push: vi.fn(),
}))

vi.mock('../../api/teaching', () => ({ teachingApi: mocks }))
vi.mock('../../stores/auth', () => ({
  useAuthStore: () => ({
    user: { id: 4, realName: '测试学生', userType: 'student' },
    hasRole: (role: string) => role === 'student',
    can: (permission: string) => ['teaching:submission:view', 'teaching:submission:submit'].includes(permission),
  }),
}))
vi.mock('vue-router', () => ({ useRouter: () => ({ push: mocks.push }) }))

describe('TeachingSubmissionManagementView student data scope', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    mocks.getTasks.mockResolvedValue({
      records: [{ id: 11, title: '显微观察实验', status: 'published' }],
      total: 1,
      page: 1,
      size: 100,
    })
    mocks.getMySubmission.mockResolvedValue({
      id: 21,
      taskId: 11,
      taskTitle: '显微观察实验',
      studentId: 4,
      studentName: '测试学生',
      status: 'submitted',
      currentVersion: 1,
      late: false,
      submittedAt: '2026-07-14T10:00:00',
      createdAt: '2026-07-14T10:00:00',
      updatedAt: '2026-07-14T10:00:00',
      files: [],
      history: [],
    })
    mocks.getTaskSubmissions.mockRejectedValue(new Error('无权查看任务提交内容'))
  })

  it('loads only the current student submission even when the student has submission view permission', async () => {
    const wrapper = shallowMount(TeachingSubmissionManagementView, {
      global: {
        stubs: {
          'el-table': { template: '<div />' },
          'el-table-column': true,
          'el-select': true,
          'el-option': true,
          'el-form-item': true,
          'el-button': true,
          'el-empty': true,
          'el-divider': true,
          'el-timeline': true,
          'el-timeline-item': true,
          'el-drawer': true,
          'el-dialog': true,
          'el-form': true,
          'el-input': true,
        },
        directives: { loading: () => undefined },
      },
    })
    await flushPromises()

    expect(mocks.getMySubmission).toHaveBeenCalledWith(11)
    expect(mocks.getTaskSubmissions).not.toHaveBeenCalled()
    expect(wrapper.text()).not.toContain('无权查看任务提交内容')
  })
})
