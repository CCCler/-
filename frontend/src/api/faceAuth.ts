import { http, unwrapApiResponse } from './client'
import type { LoginResult } from '../types/api'
import { normalizeLoginResult } from './modules'

export const faceAuthApi = {
  async verify(faceTicket: string, frames: Blob[]): Promise<LoginResult> {
    const form = new FormData()
    form.append('faceTicket', faceTicket)
    frames.forEach((frame, index) => form.append('frames', frame, `frame-${index}.jpg`))
    const response = await http.post('/auth/face/verify', form)
    return normalizeLoginResult(unwrapApiResponse<LoginResult>(response.data))
  },
}
