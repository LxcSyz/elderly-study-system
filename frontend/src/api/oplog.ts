import request from '../utils/request'
import type { ApiResult, OpLogItem, PageQuery, PageResult } from './types'

// 操作日志分页
export function getOpLogPage(params: PageQuery): Promise<ApiResult<PageResult<OpLogItem>>> {
  return request.get<any, ApiResult<PageResult<OpLogItem>>>('/log/page', { params })
}
