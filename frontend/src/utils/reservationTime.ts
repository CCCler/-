export interface ReservationTimeSlot {
  label: string
  start: string
  end: string
}

export interface ReservationOption {
  label: string
  value: number
}

export const reservationTimeSlots: ReservationTimeSlot[] = [
  { label: '08:00-09:40', start: '08:00', end: '09:40' },
  { label: '10:00-11:40', start: '10:00', end: '11:40' },
  { label: '14:00-15:40', start: '14:00', end: '15:40' },
  { label: '16:00-17:40', start: '16:00', end: '17:40' },
  { label: '19:00-20:40', start: '19:00', end: '20:40' },
]

function pad(value: number): string {
  return String(value).padStart(2, '0')
}

function toDateTime(year: number, month: number, day: number, time: string): string {
  return `${year}-${pad(month)}-${pad(day)}T${time}:00`
}

export function buildReservationRange(year: number, month: number, day: number, slot: ReservationTimeSlot) {
  return {
    startTime: toDateTime(year, month, day, slot.start),
    endTime: toDateTime(year, month, day, slot.end),
  }
}

export function getReservationMonthOptions(now = new Date()): ReservationOption[] {
  const currentMonth = now.getMonth() + 1
  return Array.from({ length: 3 }, (_, index) => {
    const month = currentMonth + index
    return { label: `${month}月`, value: month }
  }).filter((option) => option.value <= 12)
}

export function getReservationDayOptions(year: number, month: number, now = new Date()): ReservationOption[] {
  const daysInMonth = new Date(year, month, 0).getDate()
  const isCurrentMonth = year === now.getFullYear() && month === now.getMonth() + 1
  const firstDay = isCurrentMonth ? now.getDate() : 1

  return Array.from({ length: daysInMonth - firstDay + 1 }, (_, index) => {
    const day = firstDay + index
    return { label: `${day}日`, value: day }
  })
}
