import request from '../utils/request'
import type { ApiResult, MessageItem, MessageSummary, PageQuery, PageResult } from './types'

// 我的消息分页
export function getMessages(params: PageQuery): Promise<ApiResult<PageResult<MessageItem>>> {
  return request.get<any, ApiResult<PageResult<MessageItem>>>('/message/list', { params })
}

// 未读数等汇总
export function getMessageSummary(): Promise<ApiResult<MessageSummary>> {
  return request.get<any, ApiResult<MessageSummary>>('/message/summary')
}

// 标记单条已读
export function markMessageRead(id: number): Promise<ApiResult<null>> {
  return request.post<any, ApiResult<null>>(`/message/read/${id}`)
}

// 全部已读
export function markAllMessagesRead(): Promise<ApiResult<null>> {
  return request.post<any, ApiResult<null>>('/message/read-all')
}
