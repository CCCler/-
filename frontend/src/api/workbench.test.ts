import { beforeEach, describe, expect, it, vi } from 'vitest'
import { http, makeApiResponse } from './client'
import { workbenchApi } from './workbench'

vi.mock('./client', async () => {
  const actual = await vi.importActual<typeof import('./client')>('./client')
  return { ...actual, http: { get: vi.fn() } }
})

describe('workbenchApi', () => {
  beforeEach(() => vi.clearAllMocks())

  it('loads notices from the authenticated workbench endpoint without a user id', async () => {
    vi.mocked(http.get).mockResolvedValue({
      data: makeApiResponse({
        generatedAt: '2026-07-15T10:00:00',
        total: 0,
        summary: { critical: 0, warning: 0, info: 0 },
        items: [],
      }),
    })

    await workbenchApi.notices(8)

    expect(http.get).toHaveBeenCalledWith('/workbench/notices', { params: { limit: 8 } })
  })
})
