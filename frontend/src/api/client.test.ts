import { describe, expect, it, vi } from 'vitest'
import { ApiBusinessError, makeMockResponse, unwrapApiResponse } from './client'

describe('api client helpers', () => {
  it('unwraps successful standard responses', () => {
    const result = unwrapApiResponse(makeMockResponse({ value: 7 }))

    expect(result).toEqual({ value: 7 })
  })

  it('throws business errors with message and traceId', () => {
    expect(() =>
      unwrapApiResponse({
        code: 403,
        message: 'No permission',
        data: null,
        traceId: 'trace-403',
      }),
    ).toThrow(ApiBusinessError)
  })

  it('mock requests resolve asynchronously', async () => {
    vi.useFakeTimers()
    try {
      const { authApi } = await import('./modules')
      let settled = false
      const promise = authApi.login({ username: 'admin', password: 'demo' }).then((response) => {
        settled = true
        return response
      })

      await Promise.resolve()
      expect(settled).toBe(false)

      await vi.advanceTimersByTimeAsync(80)
      const response = await promise
      expect(response.user.username).toBe('admin')
    } finally {
      vi.useRealTimers()
    }
  })
})
