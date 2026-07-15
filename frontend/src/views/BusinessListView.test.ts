import { enableAutoUnmount, flushPromises, mount } from '@vue/test-utils'
import ElementPlus, { ElMessage } from 'element-plus'
import { createPinia, setActivePinia } from 'pinia'
import { nextTick } from 'vue'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import BusinessListView from './BusinessListView.vue'

const routeState = vi.hoisted(() => ({
  current: null as null | { meta: { title: string; module: string } },
}))

const apiMocks = vi.hoisted(() => ({
  list: vi.fn(),
  createBorrow: vi.fn(),
  createMaintenanceOrder: vi.fn(),
  createReservation: vi.fn(),
  roomCalendar: vi.fn(),
  materialItems: vi.fn(),
  createMaterialApplication: vi.fn(),
  approveMaterialApplication: vi.fn(),
  generateQRCode: vi.fn(),
}))

const authState = vi.hoisted(() => ({
  userType: 'admin',
}))

vi.mock('vue-router', async () => {
  const { reactive } = await vi.importActual<typeof import('vue')>('vue')
  routeState.current = reactive({
    meta: {
      title: 'Business',
      module: 'equipment',
    },
  })

  return {
    useRoute: () => routeState.current,
  }
})

vi.mock('../api/modules', () => ({
  businessApi: {
    list: apiMocks.list,
    createBorrow: apiMocks.createBorrow,
    createMaintenanceOrder: apiMocks.createMaintenanceOrder,
    createReservation: apiMocks.createReservation,
    roomCalendar: apiMocks.roomCalendar,
  },
  equipmentApi: {
    generateQRCode: apiMocks.generateQRCode,
  },
  memberCApi: {
    materialItems: apiMocks.materialItems,
    createMaterialApplication: apiMocks.createMaterialApplication,
    approveMaterialApplication: apiMocks.approveMaterialApplication,
  },
}))

vi.mock('../stores/auth', () => ({
  useAuthStore: () => ({
    user: { userType: authState.userType },
  }),
}))

enableAutoUnmount(afterEach)

afterEach(() => {
  vi.useRealTimers()
})

function makePage(status: string) {
  return {
    records: [
      {
        id: 1,
        code: 'ROOM-A301',
        name: 'A301',
        status,
        owner: 'Manager',
        updatedAt: '2026-07-06 09:20',
      },
    ],
    total: 1,
    page: 1,
    size: 10,
  }
}

function makePageWithTotal(status: string, total: number, page = 1) {
  return {
    ...makePage(status),
    total,
    page,
    size: 10,
  }
}

function makeRoomPage() {
  return {
    records: [
      {
        id: 2,
        code: 'LAB-B402',
        name: '物联网安全实验室B402',
        status: 'open',
        owner: 'Manager',
        updatedAt: '2026-07-06 09:20',
      },
    ],
    total: 1,
    page: 1,
    size: 10,
  }
}

function makeMaterialPage() {
  return {
    records: [
      {
        id: 3,
        code: 'MAT-003',
        name: '硫酸铜',
        status: 'enabled',
        owner: '化学耗材',
        updatedAt: '2026-07-06 09:20',
      },
    ],
    total: 1,
    page: 1,
    size: 10,
  }
}

function deferredPage(status: string) {
  let resolve!: (value: ReturnType<typeof makePage>) => void
  const promise = new Promise<ReturnType<typeof makePage>>((resolver) => {
    resolve = resolver
  })
  return { promise, resolve: () => resolve(makePage(status)) }
}

describe('BusinessListView', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    if (routeState.current) {
      routeState.current.meta.title = 'Business'
      routeState.current.meta.module = 'equipment'
    }
    apiMocks.list.mockReset()
    apiMocks.createBorrow.mockReset()
    apiMocks.createMaintenanceOrder.mockReset()
    apiMocks.createReservation.mockReset()
    apiMocks.roomCalendar.mockReset()
    apiMocks.materialItems.mockReset()
    apiMocks.createMaterialApplication.mockReset()
    apiMocks.approveMaterialApplication.mockReset()
    apiMocks.generateQRCode.mockReset()
    apiMocks.list.mockResolvedValue(makePage('available'))
    apiMocks.createBorrow.mockResolvedValue({ borrowNo: 'BR-001', status: 'pending' })
    apiMocks.createMaintenanceOrder.mockResolvedValue({ orderNo: 'MO-001', status: 'pending' })
    apiMocks.createReservation.mockResolvedValue({ id: 1, status: 'pending' })
    apiMocks.roomCalendar.mockResolvedValue([])
    apiMocks.materialItems.mockResolvedValue(makeMaterialPage())
    apiMocks.createMaterialApplication.mockResolvedValue({ id: 14, applyNo: 'MA-014' })
    apiMocks.approveMaterialApplication.mockResolvedValue({ id: 1, status: 'approved' })
    apiMocks.generateQRCode.mockResolvedValue('blob:qrcode')
    authState.userType = 'admin'
  })

  it('renders prominent single-line action buttons for each business row', async () => {
    const wrapper = mount(BusinessListView, {
      global: {
        plugins: [ElementPlus],
        stubs: {
          PermissionButton: { template: '<button><slot /></button>' },
          SearchPanel: { template: '<form><slot /></form>' },
          StatusTag: { template: '<span />' },
        },
      },
    })

    await flushPromises()

    const actionGroups = wrapper.findAll('.business-actions')
    expect(actionGroups.length).toBeGreaterThan(0)
    expect(actionGroups[0].findAll('button')).toHaveLength(5)
    expect(actionGroups[0].findAll('button').map((button) => button.classes())).toContainEqual(
      expect.arrayContaining(['el-button--warning']),
    )
  })

  it('uses one shared bottom slider for administrator equipment actions', async () => {
    const wrapper = mount(BusinessListView, {
      global: {
        plugins: [ElementPlus],
        stubs: {
          PermissionButton: { template: '<button><slot /></button>' },
          SearchPanel: { template: '<form><slot /></form>' },
          StatusTag: { template: '<span />' },
        },
      },
    })

    await flushPromises()

    const sliders = wrapper.findAll('.business-action-global-slider input[type="range"]')
    expect(sliders.length).toBeLessThanOrEqual(1)
    expect(wrapper.findAll('.business-actions input[type="range"]')).toHaveLength(0)
  })

  it('uses a stable table row key so status cells do not get reused across refreshed records', async () => {
    const wrapper = mount(BusinessListView, {
      global: {
        plugins: [ElementPlus],
        stubs: {
          PermissionButton: { template: '<button><slot /></button>' },
          SearchPanel: { template: '<form><slot /></form>' },
          StatusTag: { template: '<span />' },
        },
      },
    })

    await flushPromises()

    const table = wrapper.findComponent({ name: 'ElTable' })
    expect(table.props('rowKey')).toBeTypeOf('function')
    expect((table.props('rowKey') as (row: { id: number; code: string }) => string)({ id: 1, code: 'ROOM-A301' })).toBe(
      'equipment:1:ROOM-A301',
    )
  })

  it('renders database-backed pagination and loads the selected page with a fixed size', async () => {
    apiMocks.list.mockResolvedValueOnce(makePageWithTotal('available', 25, 1)).mockResolvedValueOnce(makePageWithTotal('available', 25, 2))

    const wrapper = mount(BusinessListView, {
      global: {
        plugins: [ElementPlus],
        stubs: {
          PermissionButton: { template: '<button><slot /></button>' },
          SearchPanel: { template: '<form><slot /></form>' },
          StatusTag: { template: '<span />' },
          ElPagination: {
            props: ['currentPage', 'pageSize', 'total'],
            emits: ['current-change'],
            template: '<button class="pagination-next" @click="$emit(\'current-change\', 2)">共 {{ total }} 条</button>',
          },
        },
      },
    })

    await flushPromises()

    expect(wrapper.find('.business-pagination').text()).toContain('共 25 条')
    expect(apiMocks.list).toHaveBeenCalledWith(
      'equipment',
      expect.objectContaining({
        page: 1,
        size: 10,
      }),
    )

    await wrapper.find('.pagination-next').trigger('click')
    await flushPromises()

    expect(apiMocks.list).toHaveBeenLastCalledWith(
      'equipment',
      expect.objectContaining({
        page: 2,
        size: 10,
      }),
    )
  })

  it('uses selectors and slot buttons for room reservation time', async () => {
    if (routeState.current) {
      routeState.current.meta.title = 'Rooms'
      routeState.current.meta.module = 'rooms'
    }

    const wrapper = mount(BusinessListView, {
      global: {
        plugins: [ElementPlus],
        stubs: {
          PermissionButton: { template: '<button><slot /></button>' },	
          SearchPanel: { template: '<form><slot /></form>' },
          StatusTag: { template: '<span />' },
        },
      },
    })

    await flushPromises()
    await wrapper.find('.business-actions .el-button--success').trigger('click')
    await flushPromises()

    expect(wrapper.find('.reservation-date-grid').exists()).toBe(true)
    expect(wrapper.findAll('.reservation-slot-button')).toHaveLength(5)
    expect(wrapper.text()).not.toContain('2026-07-12T09:00:00')
  })

  it('submits equipment borrow requests with the selected date slot and purpose', async () => {
    vi.useFakeTimers()
    vi.setSystemTime(new Date(2026, 6, 10, 7, 0, 0))

    const wrapper = mount(BusinessListView, {
      global: {
        plugins: [ElementPlus],
        stubs: {
          PermissionButton: { template: '<button><slot /></button>' },
          SearchPanel: { template: '<form><slot /></form>' },
          StatusTag: { template: '<span />' },
        },
      },
    })

    await flushPromises()
    await wrapper.find('.business-actions .el-button--success').trigger('click')
    await flushPromises()

    expect(wrapper.find('.reservation-date-grid').exists()).toBe(true)
    expect(wrapper.findAll('.reservation-slot-button')).toHaveLength(5)

    await wrapper.find('textarea').setValue('Course experiment')
    await wrapper.find('.create-submit-button').trigger('click')
    await flushPromises()

    expect(apiMocks.createBorrow).toHaveBeenCalledWith({
      equipmentId: 1,
      startTime: '2026-07-10T08:00:00',
      endTime: '2026-07-10T09:40:00',
      purpose: 'Course experiment',
    })
  })

  it('generates equipment QR codes from the row action', async () => {
    const wrapper = mount(BusinessListView, {
      global: {
        plugins: [ElementPlus],
        stubs: {
          PermissionButton: { template: '<button><slot /></button>' },
          SearchPanel: { template: '<form><slot /></form>' },
          StatusTag: { template: '<span />' },
        },
      },
    })

    await flushPromises()
    const qrcodeButton = wrapper.findAll('.business-actions button').find((button) => button.text().includes('二维码'))
    expect(qrcodeButton).toBeTruthy()
    await qrcodeButton!.trigger('click')
    await flushPromises()

    expect(apiMocks.generateQRCode).toHaveBeenCalledWith(1)
  })

  it('allows student users to submit equipment repair requests without status controls', async () => {
    authState.userType = 'student'

    const wrapper = mount(BusinessListView, {
      global: {
        plugins: [ElementPlus],
        stubs: {
          PermissionButton: { template: '<button><slot /></button>' },
          SearchPanel: { template: '<form><slot /></form>' },
          StatusTag: { template: '<span />' },
        },
      },
    })

    await flushPromises()

    const repairButton = wrapper.findAll('.business-actions button').find((button) => button.text().includes('报修'))
    expect(repairButton).toBeTruthy()
    expect(wrapper.find('.business-actions .el-button--warning').exists()).toBe(false)

    await repairButton!.trigger('click')
    await flushPromises()

    expect(wrapper.text()).toContain('设备报修')
    expect(wrapper.text()).not.toContain('可用')

    await wrapper.find('textarea').setValue('Screen does not power on')
    await wrapper.find('.equipment-action-submit-button').trigger('click')
    await flushPromises()

    expect(apiMocks.createMaintenanceOrder).toHaveBeenCalledWith({
      equipmentId: 1,
      faultDesc: 'Screen does not power on',
      priority: 'normal',
    })
  })

  it('submits room reservations from the header action with the selected room', async () => {
    if (routeState.current) {
      routeState.current.meta.title = 'Rooms'
      routeState.current.meta.module = 'rooms'
    }
    apiMocks.list.mockImplementation((module: string) => {
      if (module === 'rooms') return Promise.resolve(makeRoomPage())
      return Promise.resolve(makePage('open'))
    })

    const wrapper = mount(BusinessListView, {
      global: {
        plugins: [ElementPlus],
        stubs: {
          PermissionButton: { template: '<button class="create-button" @click="$emit(\'click\')"><slot /></button>' },
          SearchPanel: { template: '<form><slot /></form>' },
          StatusTag: { template: '<span />' },
        },
      },
    })

    await flushPromises()
    await wrapper.find('.create-button').trigger('click')
    await flushPromises()

    expect(apiMocks.list).toHaveBeenCalledWith('rooms', expect.objectContaining({ page: 1, size: 100 }))
    expect(wrapper.find('.reservation-room-select').exists()).toBe(true)
    expect(wrapper.find('.reservation-room-select').classes()).toContain('lab-glass-select')

    await wrapper.find('.create-submit-button').trigger('click')
    await flushPromises()

    expect(apiMocks.createReservation).toHaveBeenCalledWith(
      expect.objectContaining({
        roomId: 2,
        participantCount: 1,
      }),
    )
    expect(apiMocks.list).toHaveBeenCalledWith(
      'rooms',
      expect.objectContaining({ page: 1, size: 10, _: expect.any(Number) }),
    )
  })

  it('disables occupied room reservation slots', async () => {
    vi.useFakeTimers()

    vi.setSystemTime(new Date(2026, 6, 10, 6, 0, 0))

    if (routeState.current) {
      routeState.current.meta.title = 'Rooms'
      routeState.current.meta.module = 'rooms'
    }
    const selectedDate = new Date()
    const year = selectedDate.getFullYear()
    const month = String(selectedDate.getMonth() + 1).padStart(2, '0')
    const day = String(selectedDate.getDate()).padStart(2, '0')
    apiMocks.list.mockImplementation((module: string) => {
      if (module === 'rooms') return Promise.resolve(makeRoomPage())
      return Promise.resolve(makePage('open'))
    })
    apiMocks.roomCalendar.mockResolvedValue([
      {
        id: 9,
        status: 'pending',
        startTime: `${year}-${month}-${day}T08:00:00`,
        endTime: `${year}-${month}-${day}T09:40:00`,
      },
    ])

    const wrapper = mount(BusinessListView, {
      global: {
        plugins: [ElementPlus],
        stubs: {
          PermissionButton: { template: '<button class="create-button" @click="$emit(\'click\')"><slot /></button>' },
          SearchPanel: { template: '<form><slot /></form>' },
          StatusTag: { template: '<span />' },
        },
      },
    })

    await flushPromises()
    await wrapper.find('.create-button').trigger('click')
    await flushPromises()

    const firstSlot = wrapper.find('.room-reservation-slot-group').findAll('.reservation-slot-button')[0]
    expect(firstSlot.attributes('disabled')).toBeDefined()
    expect(firstSlot.text()).toContain('已约满')
  })

  it('loads room options and uses a room selector when creating safety events', async () => {
    if (routeState.current) {
      routeState.current.meta.title = 'Safety'
      routeState.current.meta.module = 'safety'
    }
    apiMocks.list.mockImplementation((module: string) => {
      if (module === 'rooms') return Promise.resolve(makeRoomPage())
      return Promise.resolve(makePage('pending'))
    })

    const wrapper = mount(BusinessListView, {
      global: {
        plugins: [ElementPlus],
        stubs: {
          PermissionButton: { template: '<button class="create-button" @click="$emit(\'click\')"><slot /></button>' },
          SearchPanel: { template: '<form><slot /></form>' },
          StatusTag: { template: '<span />' },
        },
      },
    })

    await flushPromises()
    await wrapper.find('.create-button').trigger('click')
    await flushPromises()

    expect(apiMocks.list).toHaveBeenCalledWith('rooms', expect.objectContaining({ page: 1, size: 100 }))
    expect(wrapper.find('.safety-room-select').exists()).toBe(true)
    expect(wrapper.text()).toContain('LAB-B402 / 物联网安全实验室B402')
    expect(wrapper.findComponent({ name: 'ElInputNumber' }).exists()).toBe(false)
  })

  it('loads material options and uses a material selector when creating material applications', async () => {
    if (routeState.current) {
      routeState.current.meta.title = 'Materials'
      routeState.current.meta.module = 'materials'
    }
    apiMocks.list.mockResolvedValue(makePage('pending'))

    const wrapper = mount(BusinessListView, {
      global: {
        plugins: [ElementPlus],
        stubs: {
          PermissionButton: { template: '<button class="create-button" @click="$emit(\'click\')"><slot /></button>' },
          SearchPanel: { template: '<form><slot /></form>' },
          StatusTag: { template: '<span />' },
        },
      },
    })

    await flushPromises()
    await wrapper.find('.create-button').trigger('click')
    await flushPromises()

    expect(apiMocks.materialItems).toHaveBeenCalledWith({ page: 1, size: 100 })
    expect(wrapper.find('.material-item-select').exists()).toBe(true)
    expect(wrapper.find('.material-item-select').classes()).toContain('lab-glass-select')
    expect(wrapper.text()).toContain('MAT-003 / 硫酸铜')
  })

  it('reports a submitted material application accurately when the follow-up list refresh fails', async () => {
    if (routeState.current) {
      routeState.current.meta.title = 'Materials'
      routeState.current.meta.module = 'materials'
    }
    apiMocks.list
      .mockResolvedValueOnce(makePage('pending'))
      .mockRejectedValueOnce(new Error('服务器内部错误'))
    const success = vi.spyOn(ElMessage, 'success')
    const warning = vi.spyOn(ElMessage, 'warning')
    const error = vi.spyOn(ElMessage, 'error')

    const wrapper = mount(BusinessListView, {
      global: {
        plugins: [ElementPlus],
        stubs: {
          PermissionButton: { template: '<button class="create-button" @click="$emit(\'click\')"><slot /></button>' },
          SearchPanel: { template: '<form><slot /></form>' },
          StatusTag: { template: '<span />' },
        },
      },
    })

    await flushPromises()
    await wrapper.find('.create-button').trigger('click')
    await flushPromises()
    await wrapper.find('.create-submit-button').trigger('click')
    await flushPromises()

    expect(apiMocks.createMaterialApplication).toHaveBeenCalledWith({
      materialId: 3,
      quantity: 1,
      purpose: '教学实验领用',
    })
    expect(success).not.toHaveBeenCalledWith('耗材申请已提交')
    expect(error).not.toHaveBeenCalled()
    expect(warning).toHaveBeenCalledWith('耗材申请已提交，但列表刷新失败，请手动刷新')
  })

  it('ignores stale list responses after switching business modules', async () => {
    if (!routeState.current) throw new Error('route mock is not initialized')
    routeState.current.meta.title = 'Safety'
    routeState.current.meta.module = 'safety'

    const safetyRequest = deferredPage('assigned')
    const roomsRequest = deferredPage('open')
    apiMocks.list.mockImplementation((module: string) => (
      module === 'safety' ? safetyRequest.promise : roomsRequest.promise
    ))

    const wrapper = mount(BusinessListView, {
      global: {
        plugins: [ElementPlus],
        stubs: {
          PermissionButton: { template: '<button><slot /></button>' },
          SearchPanel: { template: '<form><slot /></form>' },
          StatusTag: { props: ['status'], template: '<span class="status-tag">{{ status }}</span>' },
        },
      },
    })

    routeState.current.meta.title = 'Rooms'
    routeState.current.meta.module = 'rooms'
    await nextTick()

    roomsRequest.resolve()
    await flushPromises()
    expect(wrapper.find('.status-tag').text()).toBe('open')

    safetyRequest.resolve()
    await flushPromises()
    expect(wrapper.find('.status-tag').text()).toBe('open')
  })

  it('approves material applications from the material business list', async () => {
    if (routeState.current) {
      routeState.current.meta.title = 'Materials'
      routeState.current.meta.module = 'materials'
    }
    apiMocks.list.mockResolvedValue(makePage('pending'))

    const wrapper = mount(BusinessListView, {
      global: {
        plugins: [ElementPlus],
        stubs: {
          PermissionButton: { template: '<button><slot /></button>' },
          SearchPanel: { template: '<form><slot /></form>' },
          StatusTag: { template: '<span />' },
        },
      },
    })

    await flushPromises()

    const approveButton = wrapper.find('.business-actions .el-button--warning')
    expect(approveButton.exists()).toBe(true)
    await approveButton.trigger('click')
    await flushPromises()
    await wrapper.find('.approval-pass-button').trigger('click')
    await flushPromises()

    expect(apiMocks.approveMaterialApplication).toHaveBeenCalledWith(1, {
      status: 'approved',
      comment: '',
    })
  })

  it('requests an AI approval draft from within the approval dialog', async () => {
    if (routeState.current) {
      routeState.current.meta.title = 'Materials'
      routeState.current.meta.module = 'materials'
    }
    apiMocks.list.mockResolvedValue(makeMaterialPage())
    const requestListener = vi.fn((event: Event) => {
      ;(event as CustomEvent<{ onComplete: () => void }>).detail.onComplete()
    })
    window.addEventListener('ai-approval-draft-request', requestListener)
    const wrapper = mount(BusinessListView, {
      global: {
        plugins: [ElementPlus],
        stubs: {
          PermissionButton: { template: '<button><slot /></button>' },
          SearchPanel: { template: '<form><slot /></form>' },
          StatusTag: { template: '<span />' },
        },
      },
    })

    await flushPromises()
    await wrapper.find('.business-actions .el-button--warning').trigger('click')
    await flushPromises()
    await wrapper.find('.approval-ai-draft-button').trigger('click')

    expect(requestListener).toHaveBeenCalledOnce()
    expect((requestListener.mock.calls[0][0] as CustomEvent<{ prompt: string }>).detail.prompt).toContain('MAT-003')
    window.removeEventListener('ai-approval-draft-request', requestListener)
  })

  it('shows student request actions without admin approval buttons', async () => {
    authState.userType = 'student'
    if (routeState.current) {
      routeState.current.meta.title = 'Materials'
      routeState.current.meta.module = 'materials'
    }
    apiMocks.list.mockResolvedValue(makePage('pending'))

    const wrapper = mount(BusinessListView, {
      global: {
        plugins: [ElementPlus],
        stubs: {
          PermissionButton: { template: '<button><slot /></button>' },
          SearchPanel: { template: '<form><slot /></form>' },
          StatusTag: { template: '<span />' },
        },
      },
    })

    await flushPromises()

    expect(wrapper.text()).toContain('学生端可查看资源并提交业务申请')
    expect(wrapper.find('.business-actions .el-button--success').exists()).toBe(true)
    expect(wrapper.find('.business-actions .el-button--warning').exists()).toBe(false)
  })

  it('shows the latest backend-backed request summary for rooms and equipment', async () => {
    apiMocks.list.mockResolvedValue({
      ...makePage('available'),
      records: [{
        ...makePage('available').records[0],
        latestBorrowSummary: 'BR-001 / 化学实验 / 2026-07-20 08:00-10:00',
        latestBorrowStatus: 'pending',
      }],
    })
    const wrapper = mount(BusinessListView, {
      global: {
        plugins: [ElementPlus],
        stubs: {
          PermissionButton: { template: '<button><slot /></button>' },
          SearchPanel: { template: '<form><slot /></form>' },
          StatusTag: { template: '<span><slot /></span>' },
        },
      },
    })
    await flushPromises()
    expect(wrapper.text()).toContain('BR-001 / 化学实验')

    routeState.current!.meta.module = 'rooms'
    apiMocks.list.mockResolvedValue({
      ...makeRoomPage(),
      records: [{
        ...makeRoomPage().records[0],
        latestReservationSummary: 'RR-001 / 课程实验 / 2026-07-20 08:00-10:00',
        latestReservationStatus: 'pending',
      }],
    })
    await nextTick()
    await flushPromises()
    expect(wrapper.text()).toContain('RR-001 / 课程实验')
  })

  it('fills a generated material draft without submitting the application', async () => {
    if (routeState.current) {
      routeState.current.meta.title = 'Materials'
      routeState.current.meta.module = 'materials'
    }
    const wrapper = mount(BusinessListView, {
      global: {
        plugins: [ElementPlus],
        stubs: {
          PermissionButton: { template: '<button><slot /></button>' },
          SearchPanel: { template: '<form><slot /></form>' },
          StatusTag: { template: '<span />' },
        },
      },
    })

    await flushPromises()
    const { useAiDraftStore } = await import('../stores/aiDraft')
    useAiDraftStore().apply({
      intent: 'draft_material',
      module: 'materials',
      content: '草稿：用于本周有机化学教学实验。',
      fields: { purpose: '草稿：用于本周有机化学教学实验。' },
    })
    await flushPromises()

    expect(wrapper.find('.ai-draft-target-select').exists()).toBe(true)
    const targetedDraftRequest = vi.fn(() => {
      useAiDraftStore().apply({
        intent: 'draft_material',
        module: 'materials',
        content: '用于本周有机化学教学实验。',
        fields: { purpose: '用于本周有机化学教学实验。' },
      })
    })
    window.addEventListener('ai-targeted-draft-request', targetedDraftRequest)
    await (wrapper.findComponent('.ai-draft-target-select') as any).vm.$emit('update:modelValue', 3)
    await wrapper.findAll('button').find((button) => button.text() === '确认并填入')!.trigger('click')
    await flushPromises()
    window.removeEventListener('ai-targeted-draft-request', targetedDraftRequest)

    expect(wrapper.find('.material-item-select').exists()).toBe(true)
    expect(targetedDraftRequest).toHaveBeenCalledOnce()
    expect(wrapper.find('textarea').element.value).toBe('用于本周有机化学教学实验。')
    expect(apiMocks.createBorrow).not.toHaveBeenCalled()
    expect(apiMocks.createMaintenanceOrder).not.toHaveBeenCalled()
  })
})
