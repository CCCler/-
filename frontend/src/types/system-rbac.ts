export interface RbacPage<T> { records: T[]; total: number; page: number; size: number }
export interface RbacRole { id:number; roleCode:string; roleName:string; description?:string; status:string; sortOrder:number; isSystem:boolean|number; userCount:number; permissionCount:number }
export interface RbacUser { id:number; username:string; realName:string; phone?:string; email?:string; dept?:string; userType:string; status:string; roleNames?:string; roles?:RbacRole[]; lastLoginAt?:string }
export interface PermissionNode { id:number; permissionCode:string; permissionName:string; permissionType:string; resource?:string; action?:string; checked:boolean; halfChecked:boolean; children:PermissionNode[] }
