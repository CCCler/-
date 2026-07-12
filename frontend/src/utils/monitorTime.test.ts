import { describe, expect, it } from 'vitest'
import { formatLocalDateTime, monitorRange } from './monitorTime'

describe('monitor time windows', () => {
  it('formats local wall clock time without converting to UTC', () => {
    const value = new Date(2026, 6, 12, 16, 30, 45)
    expect(formatLocalDateTime(value)).toBe('2026-07-12T16:30:45')
  })

  it('uses a 24 hour performance window', () => {
    const end = new Date(2026, 6, 12, 16, 0, 0)
    expect(monitorRange(end, 24).start).toBe('2026-07-11T16:00:00')
  })
})
