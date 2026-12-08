import request from '../utils/request'
import type { ApiResult, PageQuery, PageResult, StudyRecordItem, StudyRecordParams } from './types'

// 保存学习进度记录
export function saveStudyRecord(data: StudyRecordParams): Promise<ApiResult<null>> {
  return request.post<any, ApiResult<null>>('/study/record/save', data)
}

// 学习记录列表
export function getStudyRecords(params: PageQuery): Promise<ApiResult<PageResult<StudyRecordItem> | StudyRecordItem[]>> {
  return request.get<any, ApiResult<PageResult<StudyRecordItem> | StudyRecordItem[]>>('/study/record/list', { params })
}

// 管理员查看指定用户学过哪些课程（课程汇总）
export function getUserStudyRecords(userId: number): Promise<ApiResult<StudyRecordItem[]>> {
  return request.get<any, ApiResult<StudyRecordItem[]>>(`/study/record/admin/user/${userId}`)
}

// 管理员查看指定用户的学习行为明细（每次学习会话）
export function getUserStudyLogs(userId: number): Promise<ApiResult<StudyRecordItem[]>> {
  return request.get<any, ApiResult<StudyRecordItem[]>>(`/study/record/admin/logs/${userId}`)
}

// 管理员查看指定课程被哪些用户学过（按用户聚合）
export function getCourseLearners(courseId: number): Promise<ApiResult<StudyRecordItem[]>> {
  return request.get<any, ApiResult<StudyRecordItem[]>>(`/study/record/admin/course/${courseId}`)
}
