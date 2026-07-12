import { http, unwrapApiResponse } from './client'
import type { MonitorAlert, MonitorOverview, MonitorRule, TrendPoint } from '../types/monitor'

export const monitorApi = {
  async overview(): Promise<MonitorOverview> { return unwrapApiResponse((await http.get('/system/monitor/overview')).data) },
  async trends(metricCode: string, dimensionKey: string, startTime: string, endTime: string): Promise<TrendPoint[]> {
    return unwrapApiResponse((await http.get('/system/monitor/trends', { params: { metricCode, dimensionKey, startTime, endTime } })).data)
  },
  async alerts(status?: string): Promise<MonitorAlert[]> { return unwrapApiResponse((await http.get('/system/monitor/alerts', { params: { status } })).data) },
  async acknowledgeAlert(id: number, remark: string): Promise<void> { unwrapApiResponse((await http.put(`/system/monitor/alerts/${id}/acknowledge`, { remark })).data) },
  async rules(): Promise<MonitorRule[]> { return unwrapApiResponse((await http.get('/system/monitor/rules')).data) },
  async createRule(payload: Record<string, unknown>): Promise<{ ruleCode: string }> { return unwrapApiResponse((await http.post('/system/monitor/rules', payload)).data) },
  async updateRuleStatus(id: number, enabled: boolean, version: number): Promise<void> { unwrapApiResponse((await http.put(`/system/monitor/rules/${id}/status`, { enabled, version })).data) },
  async operationPerformance(startTime: string, endTime: string) { return unwrapApiResponse((await http.get('/system/monitor/performance/operations', { params: { startTime, endTime } })).data) },
  async openApiPerformance(startTime: string, endTime: string) { return unwrapApiResponse((await http.get('/system/monitor/performance/open-api', { params: { startTime, endTime } })).data) },
}
