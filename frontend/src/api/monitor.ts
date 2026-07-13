import { http, unwrapApiResponse } from './client'
import type { MonitorAlert, MonitorOverview, MonitorRule, TrendPoint } from '../types/monitor'
import type { ApiResponse } from '../types/api'

export interface Page<T>{records:T[];total:number;pageNum:number;pageSize:number}
export interface RealtimeMetric{point_code:string;point_name:string;laboratory_id:number;metric_code:string;metric_name:string;metric_unit:string;metric_value:number|null;data_status:string|null;normal_min:number|null;normal_max:number|null;last_report_time:string|null;offline:boolean|number}
export interface Alarm{id:number;alarm_no:string;alarm_title:string;alarm_level:number;alarm_type:string;laboratory_name?:string;device_name?:string;current_value?:number;threshold_value?:number;status:string;first_alarm_time:string;last_alarm_time:string;handler_id?:number}
export interface AlarmRule{id:number;rule_name:string;target_type:string;target_id?:number;metric_code:string;operator:string;threshold_value:number;duration_seconds:number;alarm_level:number;enabled:boolean;update_time:string}
export interface EnergyRealtimeRecord{laboratory_id?:number|null;device_id?:number|null;energy_type?:string|null;current_value?:number|string|null;consume_value?:number|string|null;today_total?:number|string|null;today_peak?:number|string|null;unit?:string|null;collect_time?:string|null}
export interface EnergyRankingRecord{target_id?:number|string|null;target_name?:string|null;name?:string|null;device_name?:string|null;laboratory_name?:string|null;total_consume?:number|string|null;unit?:string|null;collect_time?:string|null}
export interface EnergyAbnormalRecord{laboratory_id?:number|null;device_id?:number|null;energy_type?:string|null;today_total?:number|string|null;avg30?:number|string|null;night_total?:number|string|null;abnormal_type?:string|null}
async function get<T>(url:string,params?:object){return unwrapApiResponse((await http.get<ApiResponse<T>>(url,{params})).data)}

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
  operationOverview:()=>get<Record<string,number>>('/monitor/overview'), realtime:(params?:object)=>get<RealtimeMetric[]>('/monitor/environment/realtime',params),
  realtimeOverview:(params?:object)=>get<Record<string,any>>('/monitor/realtime/overview',params),
  history:(params?:object)=>get<Page<Record<string,unknown>>>('/monitor/environment/history',params), alarms:(params?:object)=>get<Page<Alarm>>('/monitor/alarms',params),
  operate:async(id:number,operation:string,content='')=>unwrapApiResponse((await http.post<ApiResponse<null>>(`/monitor/alarms/${id}/${operation}`,{content})).data),
  alarmRules:(params?:object)=>get<Page<AlarmRule>>('/monitor/alarm-rules',params),
  createAlarmRule:async(body:object)=>unwrapApiResponse((await http.post<ApiResponse<number>>('/monitor/alarm-rules',body)).data),
  updateAlarmRule:async(id:number,body:object)=>unwrapApiResponse((await http.put<ApiResponse<number>>(`/monitor/alarm-rules/${id}`,body)).data),
  deleteAlarmRule:async(id:number)=>unwrapApiResponse((await http.delete<ApiResponse<null>>(`/monitor/alarm-rules/${id}`)).data),
  energyRealtime:(params?:object)=>get<EnergyRealtimeRecord[]>('/monitor/energy/realtime',params),
  energyHistory:(params?:object)=>get<Record<string,unknown>[]>('/monitor/energy/history',params),
  energyRanking:(params?:object)=>get<EnergyRankingRecord[]>('/monitor/energy/ranking',params),
  energyAbnormal:()=>get<EnergyAbnormalRecord[]>('/monitor/energy/abnormal'),
  reportAnalysis:(params:object)=>get<Record<string,Record<string,unknown>[]>>('/monitor/reports/analysis',params),
  export:async(type:string,params:object)=>{const response=await http.get(`/monitor/export/${type}`,{params,responseType:'blob'});return response.data as Blob},
  dashboard:()=>get<Record<string,unknown>>('/monitor/dashboard'), map:(params?:object)=>get<Record<string,unknown>>('/monitor/map',params), mapDetail:(id:number)=>get<Record<string,unknown>>(`/monitor/map/${id}`),
  emptyEnergyAbnormal:()=>get<Record<string,unknown>[]>('/monitor/energy/empty-abnormal'), laboratoryCompare:()=>get<Record<string,unknown>[]>('/monitor/laboratory/compare'), healthDecline:()=>get<Record<string,unknown>[]>('/monitor/device-health/decline-ranking'),
  deviceRisks:()=>get<Record<string,unknown>[]>('/monitor/risk/device'), environmentPrediction:(params?:object)=>get<Record<string,unknown>[]>('/monitor/environment/prediction',params), energyPrediction:(params?:object)=>get<Record<string,unknown>[]>('/monitor/energy/prediction',params), recommendations:()=>get<Record<string,unknown>[]>('/monitor/recommendations'),
}
