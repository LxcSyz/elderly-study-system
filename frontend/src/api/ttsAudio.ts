import request from '../utils/request'
import type { ApiResult, PageQuery, PageResult, TtsAudioItem } from './types'

// TTS 音频资源分页
export function getTtsAudioPage(params: PageQuery): Promise<ApiResult<PageResult<TtsAudioItem>>> {
  return request.get<any, ApiResult<PageResult<TtsAudioItem>>>('/tts/audio/page', { params })
}

// 删除 TTS 音频
export function deleteTtsAudio(filename: string): Promise<ApiResult<null>> {
  return request.delete<any, ApiResult<null>>(`/tts/audio/${filename}`)
}

// 上传音频素材（mp3/wav）
export function uploadTtsAudio(file: File): Promise<ApiResult<TtsAudioItem>> {
  const formData = new FormData()
  formData.append('file', file)
  return request.post<any, ApiResult<TtsAudioItem>>('/tts/audio/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}
