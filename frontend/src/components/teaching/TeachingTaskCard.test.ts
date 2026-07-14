import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import TeachingTaskCard from './TeachingTaskCard.vue'
import type { TeachingTask } from '../../types/teaching'

const task: TeachingTask = {
  id: 17,
  taskNo: 'TASK-2026-017',
  courseId: 3,
  courseCode: 'CHEM-204',
  courseName: '分析化学实验',
  title: '酸碱滴定与终点判断',
  roomId: 6,
  roomName: '化学实验室 A-206',
  deadline: '2026-07-18T18:00:00',
  status: 'published',
  createdAt: '2026-07-10T09:00:00',
  updatedAt: '2026-07-12T10:00:00',
}

describe('TeachingTaskCard', () => {
  it('renders a layered task summary with the important experiment context', () => {
    const wrapper = mount(TeachingTaskCard, {
      props: { task },
      global: {
        stubs: {
          TeachingStatusTag: { template: '<span>已发布</span>' },
          ElIcon: { template: '<i><slot /></i>' },
        },
      },
    })

    expect(wrapper.findAll('[data-test="task-card-layer"]')).toHaveLength(2)
    expect(wrapper.text()).toContain('TASK-2026-017')
    expect(wrapper.text()).toContain('酸碱滴定与终点判断')
    expect(wrapper.text()).toContain('分析化学实验')
    expect(wrapper.text()).toContain('化学实验室 A-206')
    expect(wrapper.find('[data-test="task-card-deadline"]').text()).toContain('2026-07-18 18:00')
  })

  it('opens the task from pointer and keyboard input', async () => {
    const wrapper = mount(TeachingTaskCard, {
      props: { task },
      global: {
        stubs: {
          TeachingStatusTag: true,
          ElIcon: { template: '<i><slot /></i>' },
        },
      },
    })
    const card = wrapper.get('[data-test="teaching-task-card"]')

    expect(card.attributes('role')).toBe('button')
    expect(card.attributes('tabindex')).toBe('0')
    expect(card.attributes('aria-label')).toContain('酸碱滴定与终点判断')

    await card.trigger('click')
    await card.trigger('keydown.enter')
    await card.trigger('keydown.space')

    expect(wrapper.emitted('detail')).toEqual([[17], [17], [17]])
  })
})
