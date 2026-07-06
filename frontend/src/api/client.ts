import axios from 'axios'
import type { ApiResponse } from '../types/api'

export class ApiBusinessError extends Error {
  constructor(
    message: string,
    public readonly code: number,
    public readonly traceId: string,
  ) {
    super(message)
    this.name = 'ApiBusinessError'
  }
}

export const http = axios.create({
  baseURL: '/api',
  timeout: 10000,
})

export function makeMockResponse<T>(data: T): ApiResponse<T> {
  return {
    code: 0,
    message: 'ok',
    data,
    traceId: `mock-${Date.now()}`,
  }
}

export function unwrapApiResponse<T>(response: ApiResponse<T>): T {
  if (response.code !== 0) {
    throw new ApiBusinessError(response.message, response.code, response.traceId)
  }

  return response.data
}

export async function mockDelay<T>(data: T, delay = 80): Promise<T> {
  return new Promise((resolve) => {
    window.setTimeout(() => resolve(data), delay)
  })
}
