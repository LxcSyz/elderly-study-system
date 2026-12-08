import request from '../utils/request'
import type { ApiResult, SysConfigItem } from './types'

// 全部系统参数（仅管理员）
export function getConfigList(): Promise<ApiResult<SysConfigItem[]>> {
  return request.get<any, ApiResult<SysConfigItem[]>>('/config/list')
}

// 批量保存系统参数
export function saveConfigs(data: SysConfigItem[]): Promise<ApiResult<null>> {
  return request.post<any, ApiResult<null>>('/config/save', data)
}
