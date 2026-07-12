export interface MonitorMetric { metricCode: string; metricValue?: number; metricText?: string; unit?: string; category: string; dimensionType: string; dimensionKey: string; healthy?: boolean }
export interface MonitorOverview { nodeKey: string; collectedAt: string; collectionDurationMs?: number; partial: boolean; errors: string[]; metrics: MonitorMetric[] }
export interface MonitorAlert { id: number; alertNo: string; ruleName: string; metricCode: string; dimensionKey: string; severity: string; status: string; latestValue?: number; thresholdValue?: number; firstTriggeredAt: string; recoveryReason?: string }
export interface MonitorRule { id: number; ruleCode: string; ruleName: string; metricCode: string; nodeKey: string; dimensionType: string; dimensionKey: string; operator: string; thresholdValue: number; severity: string; enabled: boolean; version: number }
export interface TrendPoint { collectedAt: string; value?: number; textValue?: string; healthy?: boolean }
