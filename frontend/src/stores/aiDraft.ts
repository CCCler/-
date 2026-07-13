import { defineStore } from 'pinia'
import type { AiIntent } from '../types/api'

export interface AiDraftApplyRequest {
  id: number
  intent: AiIntent
  module?: string
  content: string
  fields?: Record<string, unknown>
}

export const useAiDraftStore = defineStore('aiDraft', {
  state: () => ({
    request: null as AiDraftApplyRequest | null,
  }),
  actions: {
    apply(request: Omit<AiDraftApplyRequest, 'id'>) {
      this.request = { ...request, id: Date.now() }
    },
    clear(id: number) {
      if (this.request?.id === id) this.request = null
    },
  },
})
