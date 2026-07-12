import { http, unwrapApiResponse } from './client'
import type { PermissionNode, RbacPage, RbacRole, RbacUser } from '../types/system-rbac'

const base = '/system/rbac'
export const systemRbacApi = {
  async users(params: Record<string, unknown> = {}): Promise<RbacPage<RbacUser>> { return unwrapApiResponse((await http.get(`${base}/users`, { params })).data) },
  async user(id:number): Promise<RbacUser> { return unwrapApiResponse((await http.get(`${base}/users/${id}`)).data) },
  async createUser(payload:Record<string,unknown>): Promise<RbacUser> { return unwrapApiResponse((await http.post(`${base}/users`,payload)).data) },
  async updateUser(id:number,payload:Record<string,unknown>): Promise<RbacUser> { return unwrapApiResponse((await http.put(`${base}/users/${id}`,payload)).data) },
  async updateUserStatus(id:number,status:string): Promise<void> { return unwrapApiResponse((await http.put(`${base}/users/${id}/status`,{status})).data) },
  async deleteUser(id:number): Promise<void> { return unwrapApiResponse((await http.delete(`${base}/users/${id}`)).data) },
  async resetPassword(id:number,password:string): Promise<void> { return unwrapApiResponse((await http.put(`${base}/users/${id}/password`,{password})).data) },
  async userRoles(id:number): Promise<RbacRole[]> { return unwrapApiResponse((await http.get(`${base}/users/${id}/roles`)).data) },
  async assignUserRoles(id:number,roleIds:number[]): Promise<void> { return unwrapApiResponse((await http.put(`${base}/users/${id}/roles`,{roleIds})).data) },
  async roles(params:Record<string,unknown> = {}): Promise<RbacPage<RbacRole>> { return unwrapApiResponse((await http.get(`${base}/roles`,{params})).data) },
  async createRole(payload:Record<string,unknown>): Promise<RbacRole> { return unwrapApiResponse((await http.post(`${base}/roles`,payload)).data) },
  async updateRole(id:number,payload:Record<string,unknown>): Promise<RbacRole> { return unwrapApiResponse((await http.put(`${base}/roles/${id}`,payload)).data) },
  async updateRoleStatus(id:number,status:string): Promise<void> { return unwrapApiResponse((await http.put(`${base}/roles/${id}/status`,{status})).data) },
  async deleteRole(id:number): Promise<void> { return unwrapApiResponse((await http.delete(`${base}/roles/${id}`)).data) },
  async permissionTree(): Promise<PermissionNode[]> { return unwrapApiResponse((await http.get(`${base}/permissions/tree`)).data) },
  async rolePermissionTree(id:number): Promise<PermissionNode[]> { return unwrapApiResponse((await http.get(`${base}/roles/${id}/permission-tree`)).data) },
  async assignRolePermissions(id:number,permissionIds:number[]): Promise<void> { return unwrapApiResponse((await http.put(`${base}/roles/${id}/permissions`,{permissionIds})).data) },
}
