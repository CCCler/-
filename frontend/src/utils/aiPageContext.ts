export type AiPageFacts = Record<string, unknown>

const eventName = 'ai-page-facts-updated'

export function publishAiPageFacts(route: string, facts: AiPageFacts) {
  window.dispatchEvent(new CustomEvent(eventName, { detail: { route, facts } }))
}

export function publishCurrentAiPageFacts(facts: AiPageFacts) {
  publishAiPageFacts(`${window.location.pathname}${window.location.search}`, facts)
}

export function subscribeAiPageFacts(listener: (detail: { route: string; facts: AiPageFacts }) => void) {
  const handler = (event: Event) => listener((event as CustomEvent<{ route: string; facts: AiPageFacts }>).detail)
  window.addEventListener(eventName, handler)
  return () => window.removeEventListener(eventName, handler)
}

const sensitiveColumn = /密码|密钥|token|手机号|电话|邮箱|身份证|password|secret|email|phone/i

function textOf(element: Element) {
  return (element.textContent ?? '').replace(/\s+/g, ' ').trim()
}

export function collectVisibleTableFacts(root: HTMLElement): AiPageFacts {
  const visibleTables = Array.from(root.querySelectorAll('table')).slice(0, 3).map((table) => {
    const headers = Array.from(table.querySelectorAll('thead th')).map(textOf)
    const allowedIndexes = headers.map((header, index) => ({ header, index })).filter(({ header }) => header && !sensitiveColumn.test(header)).slice(0, 8)
    const records = Array.from(table.querySelectorAll('tbody tr')).slice(0, 10).map((row) => {
      const cells = Array.from(row.querySelectorAll('td')).map(textOf)
      return Object.fromEntries(allowedIndexes.map(({ header, index }) => [header, cells[index] ?? '']))
    }).filter((record) => Object.values(record).some(Boolean))
    return { columns: allowedIndexes.map(({ header }) => header), records }
  }).filter((table) => table.records.length)
  return visibleTables.length ? { visibleTables } : {}
}
