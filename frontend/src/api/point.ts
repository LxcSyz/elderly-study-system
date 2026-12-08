import request from '../utils/request'
import type { ApiResult, PageQuery, PageResult, PointRecordItem, PointRuleItem, PointSummary } from './types'

// 积分首页汇总
export function getPointSummary(): Promise<ApiResult<PointSummary>> {
  return request.get<any, ApiResult<PointSummary>>('/point/summary')
}

// 每日打卡
export function checkin(): Promise<ApiResult<{ points?: number; balance?: number }>> {
  return request.post<any, ApiResult<{ points?: number; balance?: number }>>('/point/checkin')
}

// 积分明细分页
export function getPointRecords(params: PageQuery): Promise<ApiResult<PageResult<PointRecordItem>>> {
  return request.get<any, ApiResult<PageResult<PointRecordItem>>>('/point/records', { params })
}

// 积分规则
export function getPointRules(): Promise<ApiResult<PointRuleItem[]>> {
  return request.get<any, ApiResult<PointRuleItem[]>>('/point/rules')
}
