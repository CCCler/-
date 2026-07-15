import { beforeEach, describe, expect, it, vi } from 'vitest'
import { auditApi } from './audit'

const clientMocks = vi.hoisted(() => ({
  get: vi.fn(),
  unwrap: vi.fn((response) => response.data),
}))

vi.mock('./client', () => ({
  http: { get: clientMocks.get },
  unwrapApiResponse: clientMocks.unwrap,
}))

describe('audit API', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    clientMocks.get.mockResolvedValue({ data: { data: [] } })
  })

  it('loads the real audit module catalog', async () => {
    const modules = (auditApi as typeof auditApi & { modules?: () => Promise<unknown> }).modules
    expect(modules).toBeTypeOf('function')

    await modules!()
    expect(clientMocks.get).toHaveBeenCalledWith('/audit/modules')
  })
})
