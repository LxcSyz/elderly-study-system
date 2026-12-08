import request from '../utils/request'
import type { AiChatParams, AiChatResult, ApiResult } from './types'

// AI 智能问答
export function aiChat(data: AiChatParams): Promise<ApiResult<AiChatResult>> {
  return request.post<any, ApiResult<AiChatResult>>('/ai/chat', data)
}
