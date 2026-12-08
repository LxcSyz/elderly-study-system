import request from '../utils/request'
import type { ApiResult, StudyBrief } from './types'

// 当前登录用户近七天的个人学习周报
export function getLatestBrief(): Promise<ApiResult<StudyBrief>> {
  return request.get<any, ApiResult<StudyBrief>>('/brief/latest')
}
