import { defineStore } from 'pinia'
import { authApi } from '../api/modules'
import type { CurrentUser, LoginRequest, MenuItem } from '../types/api'

const TOKEN_KEY = 'lab-platform-token'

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
      this.token = result.token
      this.user = result.user
      this.permissions = result.permissions
      this.roles = result.roles ?? result.user.roles ?? []
      this.menus = result.menus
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
    },
  },
})
