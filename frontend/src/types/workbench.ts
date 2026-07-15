export type WorkbenchNoticeLevel = 'critical' | 'warning' | 'info'

export interface WorkbenchNotice {
  key: string
  category: string
  type: string
  level: WorkbenchNoticeLevel
  title: string
  content: string
  sourceType: string
  sourceId: number
  occurredAt: string
  dueAt: string | null
  route: string
  actionLabel: string
  requiredPermission: string
  overdue: boolean
  actionRequired: boolean
}

export interface WorkbenchNoticeResponse {
  generatedAt: string
  total: number
  summary: Record<WorkbenchNoticeLevel, number>
  items: WorkbenchNotice[]
}
