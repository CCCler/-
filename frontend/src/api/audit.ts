import { http, unwrapApiResponse } from './client'
import type { AuditModuleOption, AuditOperation, AuditPage, AuditQuery, AuditStatistics } from '../types/audit'
export const auditApi = {
  async operations(params:AuditQuery = {}):Promise<AuditPage<AuditOperation>> { return unwrapApiResponse((await http.get('/audit/operations',{params})).data) },
  async detail(id:number):Promise<AuditOperation> { return unwrapApiResponse((await http.get(`/audit/operations/${id}`)).data) },
  async modules():Promise<AuditModuleOption[]> { return unwrapApiResponse((await http.get('/audit/modules')).data) },
  async statistics(params:Pick<AuditQuery,'startTime'|'endTime'|'module'> = {}):Promise<AuditStatistics> { return unwrapApiResponse((await http.get('/audit/statistics',{params})).data) },
  async exportOperations(params:AuditQuery = {}):Promise<Record<string,unknown>[]> { return unwrapApiResponse((await http.get('/audit/operations/export',{params})).data) },
}
