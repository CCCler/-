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

const TOKEN_KEY = 'lab-platform-token'

http.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

export function makeApiResponse<T>(data: T): ApiResponse<T> {
  return makeMockResponse(data)
}

export function makeMockResponse<T>(data: T): ApiResponse<T> {
  return {
    code: 0,
    message: 'ok',
    data,
    traceId: `mock-${Date.now()}`,
  }
}

export function isMockMode(moduleName?: string): boolean {
  if (import.meta.env.VITE_USE_MOCK === 'false') {
    return false
  }

  if (!moduleName) {
    return true
  }

  const realModules = String(import.meta.env.VITE_REAL_API_MODULES ?? '')
    .split(',')
    .map((item) => item.trim())
    .filter(Boolean)

  return !realModules.includes(moduleName)
}

export function mockDelay<T>(data: T, delay = 80): Promise<T> {
  return new Promise((resolve) => {
    globalThis.setTimeout(() => resolve(data), delay)
  })
}

export function unwrapApiResponse<T>(response: ApiResponse<T>): T {
  if (response.code !== 0) {
    throw new ApiBusinessError(response.message, response.code, response.traceId ?? '')
  }

  return response.data
}
