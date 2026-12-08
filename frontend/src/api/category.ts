import request from '../utils/request'
import type { ApiResult, CourseCategory, PageQuery } from './types'

// 分类列表（顶级 + 子级）
export function getCategoryList(params?: PageQuery): Promise<ApiResult<CourseCategory[]>> {
  return request.get<any, ApiResult<CourseCategory[]>>('/category/list', { params })
}

// 新增分类
export function addCategory(data: Partial<CourseCategory>): Promise<ApiResult<null>> {
  return request.post<any, ApiResult<null>>('/category/add', data)
}

// 更新分类
export function updateCategory(data: Partial<CourseCategory> & { id: number }): Promise<ApiResult<null>> {
  return request.put<any, ApiResult<null>>('/category/update', data)
}

// 删除分类
export function deleteCategory(id: number): Promise<ApiResult<null>> {
  return request.delete<any, ApiResult<null>>(`/category/${id}`)
}

// 一键自动分类（基于课程标题/简介关键词匹配）
export function autoCategorize(): Promise<ApiResult<{ updated?: number }>> {
  return request.post<any, ApiResult<{ updated?: number }>>('/category/auto-categorize')
}
