import request from '../utils/request'
import type { ApiResult, GovHome, GovPolicyItem, GovServiceItem, PageQuery, PageResult } from './types'

// 老人端：政务首页聚合（全国通用 + 本地专属）
export function getGovHome(): Promise<ApiResult<GovHome>> {
  return request.get<any, ApiResult<GovHome>>('/gov/home')
}

// 管理端：办事入口列表
export function getAdminGovServices(scope?: string): Promise<ApiResult<GovServiceItem[]>> {
  return request.get<any, ApiResult<GovServiceItem[]>>('/gov/admin/service/list', { params: scope ? { scope } : {} })
}

// 管理端：新增/修改办事入口
export function saveGovService(data: Partial<GovServiceItem> & { id?: number }): Promise<ApiResult<null>> {
  return request.post<any, ApiResult<null>>('/gov/admin/service/save', data)
}

// 管理端：删除办事入口
export function deleteGovService(id: number): Promise<ApiResult<null>> {
  return request.delete<any, ApiResult<null>>(`/gov/admin/service/${id}`)
}

// 管理端：政策列表
export function getAdminGovPolicies(params: PageQuery): Promise<ApiResult<PageResult<GovPolicyItem> | GovPolicyItem[]>> {
  return request.get<any, ApiResult<PageResult<GovPolicyItem> | GovPolicyItem[]>>('/gov/admin/policy/list', { params })
}

// 管理端：新增/修改政策
export function saveGovPolicy(data: Partial<GovPolicyItem> & { id?: number }): Promise<ApiResult<null>> {
  return request.post<any, ApiResult<null>>('/gov/admin/policy/save', data)
}

// 管理端：删除政策
export function deleteGovPolicy(id: number): Promise<ApiResult<null>> {
  return request.delete<any, ApiResult<null>>(`/gov/admin/policy/${id}`)
}
