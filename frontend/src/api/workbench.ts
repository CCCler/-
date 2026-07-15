import type { ApiResponse } from '../types/api'
import type { WorkbenchNoticeResponse } from '../types/workbench'
import { http, unwrapApiResponse } from './client'

export const workbenchApi = {
  async notices(limit = 8): Promise<WorkbenchNoticeResponse> {
    const response = await http.get<ApiResponse<WorkbenchNoticeResponse>>('/workbench/notices', { params: { limit } })
    return unwrapApiResponse(response.data)
  },
}
