import request from '../utils/request'
import type { ApiResult, UploadResult } from './types'

// 文件上传（封面/视频）
export function uploadFile(file: File): Promise<ApiResult<UploadResult>> {
  const formData = new FormData()
  formData.append('file', file)
  return request.post<any, ApiResult<UploadResult>>('/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}
