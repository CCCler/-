function pad(value: number) { return String(value).padStart(2, '0') }

export function formatLocalDateTime(value: Date) {
  return `${value.getFullYear()}-${pad(value.getMonth() + 1)}-${pad(value.getDate())}T${pad(value.getHours())}:${pad(value.getMinutes())}:${pad(value.getSeconds())}`
}

export function monitorRange(end = new Date(), hours = 24) {
  return { start: formatLocalDateTime(new Date(end.getTime() - hours * 60 * 60 * 1000)), end: formatLocalDateTime(end) }
}
