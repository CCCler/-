import { defineStore } from 'pinia'
import { authApi } from '../api/modules'
import type { CurrentUser, LoginRequest, MenuItem } from '../types/api'

const TOKEN_KEY = 'lab-platform-token'
export const FACE_TICKET_KEY = 'lab-platform-face-ticket'
export const FACE_TICKET_EXPIRES_KEY = 'lab-platform-face-ticket-expires'
export const FACE_LIVENESS_ACTION_KEY = 'lab-platform-face-liveness-action'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem(TOKEN_KEY) ?? '',
    user: null as CurrentUser | null,
    permissions: [] as string[],
    roles: [] as string[],
    menus: [] as MenuItem[],
  }),
  getters: {
    isAuthenticated: (state) => Boolean(state.token),
    can: (state) => (permission: string) => state.permissions.includes(permission),
    hasRole: (state) => (...roles: string[]) => roles.some((role) => state.roles.includes(role.startsWith('ROLE_') ? role : `ROLE_${role.toUpperCase()}`)),
  },
  actions: {
    async login(request: LoginRequest) {
      const result = await authApi.login(request)
      if (result.requiresFaceVerification && result.faceTicket) {
        this.logout()
        sessionStorage.setItem(FACE_TICKET_KEY, result.faceTicket)
        sessionStorage.setItem(FACE_TICKET_EXPIRES_KEY, String(Date.now() + (result.expiresIn ?? 120) * 1000))
        if (result.livenessAction) sessionStorage.setItem(FACE_LIVENESS_ACTION_KEY, result.livenessAction)
        return result
      }
      this.applyAuthenticatedResult(result)
      return result
    },
    applyAuthenticatedResult(result: Awaited<ReturnType<typeof authApi.login>>) {
      this.token = result.token
      this.user = result.user
      this.permissions = result.permissions ?? []
      this.roles = result.roles ?? result.user?.roles ?? []
      this.menus = result.menus ?? []
      localStorage.setItem(TOKEN_KEY, result.token)
    },
    async restoreSession() {
      if (!this.token || this.user) return

      try {
        const result = await authApi.me()
        this.user = result.user
        this.permissions = result.permissions
        this.roles = result.roles ?? result.user.roles ?? []
        this.menus = result.menus
      } catch {
        this.logout()
      }
    },
    logout() {
      this.token = ''
      this.user = null
      this.permissions = []
      this.roles = []
      this.menus = []
      localStorage.removeItem(TOKEN_KEY)
      sessionStorage.removeItem(FACE_TICKET_KEY)
      sessionStorage.removeItem(FACE_TICKET_EXPIRES_KEY)
      sessionStorage.removeItem(FACE_LIVENESS_ACTION_KEY)
    },
  },
})
