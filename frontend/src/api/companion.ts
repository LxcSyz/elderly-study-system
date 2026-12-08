import request from '../utils/request'
import type { ApiResult, CompanionScriptItem, DailyTip } from './types'

// 老人端：今日贴心推荐（基于个人学习数据动态生成）
export function getDailyTip(): Promise<ApiResult<DailyTip>> {
  return request.get<any, ApiResult<DailyTip>>('/companion/daily-tip')
}

// 老人端：全部启用陪伴话术
export function getCompanionList(): Promise<ApiResult<CompanionScriptItem[]>> {
  return request.get<any, ApiResult<CompanionScriptItem[]>>('/companion/list')
}

// 老人端：按场景取话术
export function getCompanionByScene(scene: string): Promise<ApiResult<CompanionScriptItem[]>> {
  return request.get<any, ApiResult<CompanionScriptItem[]>>('/companion/scene', { params: { scene } })
}

// 管理端：全部话术
export function getAdminCompanionList(scene?: string): Promise<ApiResult<CompanionScriptItem[]>> {
  return request.get<any, ApiResult<CompanionScriptItem[]>>('/companion/admin/list', { params: scene ? { scene } : {} })
}

// 管理端：新增/修改话术
export function saveCompanion(data: Partial<CompanionScriptItem> & { id?: number }): Promise<ApiResult<null>> {
  return request.post<any, ApiResult<null>>('/companion/admin/save', data)
}

// 管理端：删除话术
export function deleteCompanion(id: number): Promise<ApiResult<null>> {
  return request.delete<any, ApiResult<null>>(`/companion/admin/${id}`)
}

/** 陪伴聊天历史消息 */
export interface CompanionChatHistory {
  role: 'user' | 'ai'
  content: string
}

// 老人端：AI 陪伴聊天（DeepSeek 温柔人设，多轮对话）
export function chatCompanion(data: { message: string; history?: CompanionChatHistory[] }): Promise<ApiResult<{ answer: string; source?: string }>> {
  return request.post<any, ApiResult<{ answer: string; source?: string }>>('/companion/chat', data)
}

// 管理端：读取陪伴人设提示词
export function getCompanionPrompt(): Promise<ApiResult<{ prompt: string; defaultPrompt: string }>> {
  return request.get<any, ApiResult<{ prompt: string; defaultPrompt: string }>>('/companion/admin/prompt')
}

// 管理端：保存陪伴人设提示词
export function saveCompanionPrompt(prompt: string): Promise<ApiResult<null>> {
  return request.post<any, ApiResult<null>>('/companion/admin/prompt', { prompt })
}
