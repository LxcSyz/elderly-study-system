import request from '../utils/request'
import type { ApiResult, LoginParams, LoginResult, RegisterParams } from './types'

// 登录
export function loginApi(data: LoginParams): Promise<ApiResult<LoginResult>> {
  return request.post<any, ApiResult<LoginResult>>('/login', data)
}

// 注册
export function registerApi(data: RegisterParams): Promise<ApiResult<null>> {
  return request.post<any, ApiResult<null>>('/register', data)
}

// 退出登录
export function logoutApi(): Promise<ApiResult<null>> {
  return request.post<any, ApiResult<null>>('/logout')
}
