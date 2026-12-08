import request from '../utils/request'
import type { ApiResult, ReminderItem, ReminderTemplateItem } from './types'

export function listReminders(): Promise<ApiResult<ReminderItem[]>> {
  return request.get<any, ApiResult<ReminderItem[]>>('/reminder/list')
}

export function createReminder(data: Partial<ReminderItem>): Promise<ApiResult<ReminderItem>> {
  return request.post<any, ApiResult<ReminderItem>>('/reminder', data)
}

export function updateReminder(data: Partial<ReminderItem> & { id: number }): Promise<ApiResult<ReminderItem>> {
  return request.put<any, ApiResult<ReminderItem>>('/reminder', data)
}

export function deleteReminder(id: number): Promise<ApiResult<null>> {
  return request.delete<any, ApiResult<null>>(`/reminder/${id}`)
}

export function toggleReminder(id: number): Promise<ApiResult<ReminderItem>> {
  return request.post<any, ApiResult<ReminderItem>>(`/reminder/${id}/toggle`)
}

/** 获取到期提醒（前端 poll 用） */
export function getDueReminders(): Promise<ApiResult<ReminderItem[]>> {
  return request.get<any, ApiResult<ReminderItem[]>>('/reminder/due')
}

/** 标记已触发 */
export function markReminderTriggered(id: number): Promise<ApiResult<null>> {
  return request.post<any, ApiResult<null>>(`/reminder/${id}/mark-triggered`)
}

// ============ 提醒模板（管理员配置，老人端一键选用） ============

/** 老人端：启用中的提醒模板 */
export function listEnabledTemplates(): Promise<ApiResult<ReminderTemplateItem[]>> {
  return request.get<any, ApiResult<ReminderTemplateItem[]>>('/reminder-template/enabled')
}

/** 老人端：基于模板创建自己的提醒 */
export function useReminderTemplate(id: number): Promise<ApiResult<ReminderItem>> {
  return request.post<any, ApiResult<ReminderItem>>(`/reminder-template/use/${id}`)
}

/** 管理端：全部提醒模板（含停用） */
export function adminListTemplates(): Promise<ApiResult<ReminderTemplateItem[]>> {
  return request.get<any, ApiResult<ReminderTemplateItem[]>>('/reminder-template/admin/list')
}

/** 管理端：新增/修改提醒模板 */
export function adminSaveTemplate(data: Partial<ReminderTemplateItem> & { id?: number }): Promise<ApiResult<null>> {
  return request.post<any, ApiResult<null>>('/reminder-template/admin/save', data)
}

/** 管理端：删除提醒模板 */
export function adminDeleteTemplate(id: number): Promise<ApiResult<null>> {
  return request.delete<any, ApiResult<null>>(`/reminder-template/admin/${id}`)
}
