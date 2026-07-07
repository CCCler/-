import { describe, expect, it } from 'vitest'
import { buildReservationRange, getReservationDayOptions, reservationTimeSlots } from './reservationTime'

describe('reservationTime', () => {
  it('builds backend start and end times from a selected date and slot', () => {
    expect(buildReservationRange(2026, 7, 12, reservationTimeSlots[0])).toEqual({
      startTime: '2026-07-12T08:00:00',
      endTime: '2026-07-12T09:40:00',
    })
  })

  it('only returns today and later days for the current month', () => {
    const days = getReservationDayOptions(2026, 7, new Date(2026, 6, 12, 9, 0, 0))

    expect(days[0]).toEqual({ label: '12日', value: 12 })
    expect(days.some((day) => day.value === 11)).toBe(false)
  })
})
