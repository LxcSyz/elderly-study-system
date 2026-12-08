import request from '../utils/request'
import type { ApiResult, DictItemItem, DictTypeItem } from './types'

// 字典类型列表
export function getDictTypes(): Promise<ApiResult<DictTypeItem[]>> {
  return request.get<any, ApiResult<DictTypeItem[]>>('/dict/types')
}

// 字典项（按编码）
export function getDictItems(code: string): Promise<ApiResult<DictItemItem[]>> {
  return request.get<any, ApiResult<DictItemItem[]>>('/dict/items', { params: { code } })
}

// 新增/修改字典类型
export function saveDictType(data: Partial<DictTypeItem> & { id?: number }): Promise<ApiResult<null>> {
  return request.post<any, ApiResult<null>>('/dict/type/save', data)
}

// 删除字典类型
export function deleteDictType(id: number): Promise<ApiResult<null>> {
  return request.delete<any, ApiResult<null>>(`/dict/type/${id}`)
}

// 新增/修改字典项
export function saveDictItem(data: Partial<DictItemItem> & { id?: number }): Promise<ApiResult<null>> {
  return request.post<any, ApiResult<null>>('/dict/item/save', data)
}

// 删除字典项
export function deleteDictItem(id: number): Promise<ApiResult<null>> {
  return request.delete<any, ApiResult<null>>(`/dict/item/${id}`)
}
