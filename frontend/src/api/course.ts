import request from '../utils/request'
import type { ApiResult, Course, PageQuery, PageResult } from './types'

type CoursePage = PageResult<Course> | Course[]

// 课程列表（分页/分类筛选）
export function getCourseList(params: PageQuery): Promise<ApiResult<CoursePage>> {
  return request.get<any, ApiResult<CoursePage>>('/course/list', { params })
}

// 混合推荐课程，附 recommendationSources 与 recommendationReason
export function getRecommendCourses(params?: PageQuery): Promise<ApiResult<CoursePage>> {
  return request.get<any, ApiResult<CoursePage>>('/course/recommend', { params })
}

// 课程详情
export function getCourseDetail(id: number): Promise<ApiResult<Course>> {
  return request.get<any, ApiResult<Course>>(`/course/${id}`)
}

// 新增课程
export function addCourse(data: Partial<Course>): Promise<ApiResult<null>> {
  return request.post<any, ApiResult<null>>('/course/add', data)
}

// 更新课程（含上下架）
export function updateCourse(data: Partial<Course> & { id: number }): Promise<ApiResult<null>> {
  return request.put<any, ApiResult<null>>('/course/update', data)
}

// 删除课程（与 /user/delete/{id} 同风格；若后端未提供该接口请改用 updateCourse 的删除标记）
export function deleteCourse(id: number): Promise<ApiResult<null>> {
  return request.delete<any, ApiResult<null>>(`/course/delete/${id}`)
}
