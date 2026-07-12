import { defineStore } from 'pinia'
import { monitorApi } from '../api/monitor'
import type { MonitorOverview } from '../types/monitor'

export const useMonitorStore = defineStore('monitor', {
  state: () => ({ overview: null as MonitorOverview | null, loading: false, lastError: '' }),
  actions: {
    async refreshOverview() {
      if (this.loading) return
      this.loading = true
      try { this.overview = await monitorApi.overview(); this.lastError = '' }
      catch (error: any) { this.lastError = error?.message ?? '监控数据加载失败' }
      finally { this.loading = false }
    },
  },
})
