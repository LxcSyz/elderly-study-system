import request from '../utils/request'
import type { ApiResult, ChangePasswordParams, ProfileUpdateParams, UserInfo } from './types'

// 我的资料
export function getProfile(config?: { silent?: boolean }): Promise<ApiResult<UserInfo>> {
  return request.get<any, ApiResult<UserInfo>>('/profile', config)
}

// 更新资料（昵称/手机/头像/常住地区/字号/高对比度/加粗/行距/音色）
export function updateProfile(data: ProfileUpdateParams): Promise<ApiResult<UserInfo>> {
  return request.put<any, ApiResult<UserInfo>>('/profile', data)
}

// 修改密码（校验旧密码）
export function changePassword(data: ChangePasswordParams): Promise<ApiResult<null>> {
  return request.put<any, ApiResult<null>>('/profile/password', data)
}
