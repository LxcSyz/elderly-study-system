import request from '../utils/request'
import type { ApiResult, PageQuery, PageResult, UserInfo } from './types'

/** 用户列表返回可能是分页对象或数组 */
type UserPage = PageResult<UserInfo> | UserInfo[]

/** 重置密码参数 */
export interface ResetPasswordParams {
  id: number
  password: string
}

// 用户列表（分页/搜索）
export function getUserList(params: PageQuery): Promise<ApiResult<UserPage>> {
  return request.get<any, ApiResult<UserPage>>('/user/list', { params })
}

// 新增用户
export function addUser(data: Partial<UserInfo> & { password?: string }): Promise<ApiResult<null>> {
  return request.post<any, ApiResult<null>>('/user/add', data)
}

// 更新用户（状态、资料、角色等）
export function updateUser(data: Partial<UserInfo> & { id: number }): Promise<ApiResult<null>> {
  return request.put<any, ApiResult<null>>('/user/update', data)
}

// 删除用户
export function deleteUser(id: number): Promise<ApiResult<null>> {
  return request.delete<any, ApiResult<null>>(`/user/delete/${id}`)
}

// 重置密码
export function resetUserPwd(data: ResetPasswordParams): Promise<ApiResult<null>> {
  return request.put<any, ApiResult<null>>('/user/resetPwd', data)
}
