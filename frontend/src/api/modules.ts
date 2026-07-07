import { dashboardMetrics, menuItems, permissionsByType, records, trend, users } from '../mock/data'
import type { BusinessRecord, LoginRequest, LoginResult, Metric, PageResult, TrendPoint } from '../types/api'
import { http, isMockMode, makeMockResponse, mockDelay, unwrapApiResponse } from './client'

function page<T>(items: T[], pageNumber = 1, size = 10): PageResult<T> {
  return { records: items.slice(0, size), total: items.length, page: pageNumber, size }
}

export const authApi = {
  async login(request: LoginRequest): Promise<LoginResult> {
    if (!isMockMode('auth')) {
      const response = await http.post('/auth/login', request)
      return unwrapApiResponse(response.data)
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
  async list(module: keyof typeof records): Promise<PageResult<BusinessRecord>> {
    if (!isMockMode(module)) {
      const endpoints: Record<keyof typeof records, string> = {
        equipment: '/equipment',
        rooms: '/rooms',
        safety: '/safety/events',
        materials: '/materials',
      }
      const response = await http.get(endpoints[module])
      return unwrapApiResponse(response.data)
    }

    return mockDelay(unwrapApiResponse(makeMockResponse(page(records[module] ?? []))))
  },
}
