import request from '../utils/request'
import type { ApiResult, FaqItem, PageQuery, PageResult } from './types'

// 管理端：审核问答库分页
export function getFaqPage(params: PageQuery): Promise<ApiResult<PageResult<FaqItem>>> {
  return request.get<any, ApiResult<PageResult<FaqItem>>>('/faq/admin/page', { params })
}

// 管理端：新增/修改审核问答
export function saveFaq(data: Partial<FaqItem> & { id?: number }): Promise<ApiResult<null>> {
  return request.post<any, ApiResult<null>>('/faq/admin/save', data)
}

// 管理端：删除审核问答
export function deleteFaq(id: number): Promise<ApiResult<null>> {
  return request.delete<any, ApiResult<null>>(`/faq/admin/delete/${id}`)
}
