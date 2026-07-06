import { dashboardMetrics, menuItems, permissionsByType, records, trend, users } from '../mock/data'
import type { BusinessRecord, LoginRequest, LoginResult, Metric, PageResult, TrendPoint } from '../types/api'
import { makeMockResponse, mockDelay, unwrapApiResponse } from './client'

function page<T>(items: T[], pageNumber = 1, size = 10): PageResult<T> {
  return { records: items.slice(0, size), total: items.length, page: pageNumber, size }
}

export const authApi = {
  async login(request: LoginRequest): Promise<LoginResult> {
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
    return mockDelay(unwrapApiResponse(makeMockResponse(dashboardMetrics)))
  },
  async trend(): Promise<TrendPoint[]> {
    return mockDelay(unwrapApiResponse(makeMockResponse(trend)))
  },
}

export const businessApi = {
  async list(module: keyof typeof records): Promise<PageResult<BusinessRecord>> {
    return mockDelay(unwrapApiResponse(makeMockResponse(page(records[module] ?? []))))
  },
}
