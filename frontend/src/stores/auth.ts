import { defineStore } from 'pinia'
import { authApi } from '../api/modules'
import { isMockMode } from '../api/client'
import type { CurrentUser, LoginRequest, MenuItem } from '../types/api'

const TOKEN_KEY = 'lab-platform-token'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem(TOKEN_KEY) ?? '',
    user: null as CurrentUser | null,
    permissions: [] as string[],
    menus: [] as MenuItem[],
  }),
  getters: {
    isAuthenticated: (state) => Boolean(state.token),
    can: (state) => (permission: string) => state.permissions.includes(permission),
  },
  actions: {
    async login(request: LoginRequest) {
      const result = await authApi.login(request)
      this.token = result.token
      this.user = result.user
      this.permissions = result.permissions
      this.menus = result.menus
      localStorage.setItem(TOKEN_KEY, result.token)
    },
    async restoreSession() {
      if (!this.token || this.user) return

      if (!isMockMode('auth')) {
        if (this.token.startsWith('mock-token-')) {
          this.logout()
          return
        }

        try {
          const result = await authApi.me()
          this.user = result.user
          this.permissions = result.permissions
          this.menus = result.menus
        } catch {
          this.logout()
        }
        return
      }

      const username = this.token.startsWith('mock-token-') ? this.token.replace('mock-token-', '') : 'admin'
      const result = await authApi.login({ username, password: '' })
      this.token = result.token
      this.user = result.user
      this.permissions = result.permissions
      this.menus = result.menus
      localStorage.setItem(TOKEN_KEY, result.token)
    },
    logout() {
      this.token = ''
      this.user = null
      this.permissions = []
      this.menus = []
      localStorage.removeItem(TOKEN_KEY)
    },
  },
})
