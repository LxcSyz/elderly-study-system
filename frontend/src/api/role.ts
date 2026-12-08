import request from '../utils/request'
import type { ApiResult, MenuItem, PageQuery, RoleItem } from './types'

// 角色列表
export function getRoleList(params?: PageQuery): Promise<ApiResult<RoleItem[]>> {
  return request.get<any, ApiResult<RoleItem[]>>('/role/list', { params })
}

// 菜单列表（权限树）
export function getMenuList(params?: PageQuery): Promise<ApiResult<MenuItem[]>> {
  return request.get<any, ApiResult<MenuItem[]>>('/menu/list', { params })
}

/** 角色分配菜单参数 */
export interface AssignMenuParams {
  roleId: number
  menuIds: number[]
}

// 给角色分配菜单
export function assignMenu(data: AssignMenuParams): Promise<ApiResult<null>> {
  return request.put<any, ApiResult<null>>('/role/assignMenu', data)
}
