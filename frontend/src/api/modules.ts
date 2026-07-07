import { dashboardMetrics, menuItems, permissionsByType, records, trend, users } from '../mock/data'
import type {
  ApprovalPayload,
  BorrowPayload,
  BusinessRecord,
  LoginRequest,
  LoginResult,
  MaintenancePayload,
  Metric,
  PageResult,
  ReservationPayload,
  TrendPoint,
} from '../types/api'
import { http, isMockMode, makeMockResponse, mockDelay, unwrapApiResponse } from './client'

function page<T>(items: T[], pageNumber = 1, size = 10): PageResult<T> {
  return { records: items.slice(0, size), total: items.length, page: pageNumber, size }
}

export const authApi = {
  async login(request: LoginRequest): Promise<LoginResult> {
    if (!isMockMode('auth')) {
      const response = await http.post('/auth/login', request)
      const result = unwrapApiResponse<LoginResult & { roles?: string[] }>(response.data)
      return {
        ...result,
        user: {
          ...result.user,
          dept: result.user.dept ?? '',
          status: result.user.status ?? 'enabled',
        },
        menus: menuItems.filter((item) => !item.permission || result.permissions.includes(item.permission)),
      }
    }

    const user = users[request.username] ?? users.admin
    const permissions = permissionsByType[user.userType]

    return mockDelay(
      unwrapApiResponse(
        makeMockResponse({
          token: `mock-token-${user.username}`,
          user,
          permissions,
          menus: menuItems.filter((item) => !item.permission || permissions.includes(item.permission)),
        }),
      ),
    )
  },
  async me(): Promise<Pick<LoginResult, 'user' | 'permissions' | 'menus'>> {
    const response = await http.get('/auth/me')
    const result = unwrapApiResponse<{ user: LoginResult['user']; permissions: string[] }>(response.data)
    return {
      user: {
        ...result.user,
        dept: result.user.dept ?? '',
        status: result.user.status ?? 'enabled',
      },
      permissions: result.permissions,
      menus: menuItems.filter((item) => !item.permission || result.permissions.includes(item.permission)),
    }
  },
}

export const dashboardApi = {
  async metrics(): Promise<Metric[]> {
    if (!isMockMode('dashboard')) {
      const response = await http.get('/dashboard/summary')
      return unwrapApiResponse(response.data)
    }

    return mockDelay(unwrapApiResponse(makeMockResponse(dashboardMetrics)))
  },
  async trend(): Promise<TrendPoint[]> {
    if (!isMockMode('dashboard')) {
      const response = await http.get('/dashboard/trends')
      return unwrapApiResponse(response.data)
    }

    return mockDelay(unwrapApiResponse(makeMockResponse(trend)))
  },
}

export const businessApi = {
  async list(module: keyof typeof records, params?: Record<string, string | number>): Promise<PageResult<BusinessRecord>> {
    if (!isMockMode(module)) {
      const endpoints: Record<keyof typeof records, string> = {
        equipment: '/equipment',
        rooms: '/rooms',
        safety: '/safety/events',
        materials: '/materials',
      }
      const response = await http.get(endpoints[module], { params })
      return unwrapApiResponse(response.data)
    }

    return mockDelay(unwrapApiResponse(makeMockResponse(page(records[module] ?? []))))
  },
  async detail(module: 'equipment' | 'rooms', id: number): Promise<Record<string, unknown>> {
    const response = await http.get(`/${module}/${id}`)
    return unwrapApiResponse(response.data)
  },
  async pendingApprovals(module: 'equipment' | 'rooms', id: number): Promise<BusinessRecord[]> {
    const endpoint = module === 'equipment' ? '/equipment/borrow/pending' : '/reservations/pending'
    const params = module === 'equipment' ? { equipmentId: id } : { roomId: id }
    const response = await http.get(endpoint, { params })
    return unwrapApiResponse(response.data)
  },
  async approve(module: 'equipment' | 'rooms', id: number, payload: ApprovalPayload): Promise<Record<string, unknown>> {
    const endpoint = module === 'equipment' ? `/equipment/borrow/${id}/approve` : `/reservations/${id}/approve`
    const response = await http.put(endpoint, payload)
    return unwrapApiResponse(response.data)
  },
  async createBorrow(payload: BorrowPayload): Promise<Record<string, unknown>> {
    const response = await http.post('/equipment/borrow', payload)
    return unwrapApiResponse(response.data)
  },
  async createMaintenanceOrder(payload: MaintenancePayload): Promise<Record<string, unknown>> {
    const response = await http.post('/maintenance-orders', payload)
    return unwrapApiResponse(response.data)
  },
  async createReservation(payload: ReservationPayload): Promise<Record<string, unknown>> {
    const response = await http.post('/reservations', payload)
    return unwrapApiResponse(response.data)
  },
  async updateEquipmentStatus(id: number, status: string): Promise<Record<string, unknown>> {
    const response = await http.put(`/equipment/${id}/status`, { status })
    return unwrapApiResponse(response.data)
  },
}
