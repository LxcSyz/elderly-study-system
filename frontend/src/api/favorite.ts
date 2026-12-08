import request from '../utils/request'
import type { ApiResult, Course, CountResult } from './types'

// 我的收藏课程
export function getFavorites(): Promise<ApiResult<Course[]>> {
  return request.get<any, ApiResult<Course[]>>('/favorite/list')
}

// 收藏课程
export function addFavorite(courseId: number): Promise<ApiResult<null>> {
  return request.post<any, ApiResult<null>>(`/favorite/add/${courseId}`)
}

// 取消收藏
export function removeFavorite(courseId: number): Promise<ApiResult<null>> {
  return request.delete<any, ApiResult<null>>(`/favorite/${courseId}`)
}

// 是否已收藏
export function checkFavorite(courseId: number): Promise<ApiResult<CountResult>> {
  return request.get<any, ApiResult<CountResult>>(`/favorite/check/${courseId}`)
}
