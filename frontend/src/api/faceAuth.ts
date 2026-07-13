import { http, unwrapApiResponse } from './client'
import type { LoginResult } from '../types/api'

export const faceAuthApi = {
  async verify(faceTicket: string, frames: Blob[]): Promise<LoginResult> {
    const form = new FormData()
    form.append('faceTicket', faceTicket)
    frames.forEach((frame, index) => form.append('frames', frame, `frame-${index}.jpg`))
    const response = await http.post('/auth/face/verify', form)
    return unwrapApiResponse<LoginResult>(response.data)
  },
}
