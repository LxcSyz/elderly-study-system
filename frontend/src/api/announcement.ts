import request from '../utils/request'
import type { AnnouncementItem, ApiResult, PageQuery, PageResult } from './types'

// 老人端：已发布公告
export function getPublishedAnnouncements(type?: string): Promise<ApiResult<AnnouncementItem[]>> {
  return request.get<any, ApiResult<AnnouncementItem[]>>('/announcement/list', { params: type ? { type } : {} })
}

// 管理端：公告分页
export function getAnnouncementPage(params: PageQuery): Promise<ApiResult<PageResult<AnnouncementItem>>> {
  return request.get<any, ApiResult<PageResult<AnnouncementItem>>>('/announcement/admin/page', { params })
}

// 管理端：新增/修改公告
export function saveAnnouncement(data: Partial<AnnouncementItem> & { id?: number }): Promise<ApiResult<null>> {
  return request.post<any, ApiResult<null>>('/announcement/admin/save', data)
}

// 管理端：删除公告
export function deleteAnnouncement(id: number): Promise<ApiResult<null>> {
  return request.delete<any, ApiResult<null>>(`/announcement/admin/delete/${id}`)
}
