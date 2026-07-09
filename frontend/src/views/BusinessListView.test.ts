import { enableAutoUnmount, flushPromises, mount } from '@vue/test-utils'
import ElementPlus from 'element-plus'
import { nextTick } from 'vue'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import BusinessListView from './BusinessListView.vue'

const routeState = vi.hoisted(() => ({
  current: null as null | { meta: { title: string; module: string } },
}))

const apiMocks = vi.hoisted(() => ({
  list: vi.fn(),
  materialItems: vi.fn(),
  approveMaterialApplication: vi.fn(),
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
  },
  memberCApi: {
    materialItems: apiMocks.materialItems,
    approveMaterialApplication: apiMocks.approveMaterialApplication,
  },
}))

enableAutoUnmount(afterEach)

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
    if (routeState.current) {
      routeState.current.meta.title = 'Business'
      routeState.current.meta.module = 'equipment'
    }
    apiMocks.list.mockReset()
    apiMocks.materialItems.mockReset()
    apiMocks.approveMaterialApplication.mockReset()
    apiMocks.list.mockResolvedValue(makePage('available'))
    apiMocks.materialItems.mockResolvedValue(makeMaterialPage())
    apiMocks.approveMaterialApplication.mockResolvedValue({ id: 1, status: 'approved' })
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
    expect(actionGroups[0].findAll('button')).toHaveLength(4)
    expect(actionGroups[0].findAll('button').map((button) => button.classes())).toContainEqual(
      expect.arrayContaining(['el-button--warning']),
    )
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
    expect(wrapper.text()).toContain('MAT-003 / 硫酸铜')
  })

  it('ignores stale list responses after switching business modules', async () => {
    if (!routeState.current) throw new Error('route mock is not initialized')
    routeState.current.meta.title = 'Safety'
    routeState.current.meta.module = 'safety'

    const safetyRequest = deferredPage('assigned')
    const roomsRequest = deferredPage('open')
    apiMocks.list.mockReturnValueOnce(safetyRequest.promise).mockReturnValueOnce(roomsRequest.promise)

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
})
