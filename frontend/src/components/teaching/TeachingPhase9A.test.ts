import { mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { beforeEach, describe, expect, it } from 'vitest'
import PermissionButton from '../PermissionButton.vue'
import ProcessTimeline from './ProcessTimeline.vue'
import SubmissionStatusTag from './SubmissionStatusTag.vue'
import TeachingStatusTag from './TeachingStatusTag.vue'
import { useAuthStore } from '../../stores/auth'

describe('Phase 9A teaching presentation and permissions', () => {
  beforeEach(() => setActivePinia(createPinia()))

  it('renders task, submission and process states in Chinese', () => {
    expect(mount(TeachingStatusTag, { props: { status: 'published' } }).text()).toContain('已发布')
    expect(mount(SubmissionStatusTag, { props: { status: 'returned', late: true } }).text()).toContain('已退回')
    expect(mount(ProcessTimeline, { props: { logs: [{ id: 1, processId: 2, operatorId: 3, operatorName: '学生甲', actionType: 'START', content: '开始实验', createdAt: '2026-07-13 09:00' }] } }).text()).toContain('开始实验')
  })

  it('hides protected actions until the JWT session grants the permission', async () => {
    const auth = useAuthStore()
    const wrapper = mount(PermissionButton, { props: { permission: 'teaching:task:manage' }, slots: { default: '新建任务' } })
    expect(wrapper.find('button').exists()).toBe(false)
    auth.permissions = ['teaching:task:manage']
    await wrapper.vm.$nextTick()
    expect(wrapper.text()).toContain('新建任务')
  })
})
