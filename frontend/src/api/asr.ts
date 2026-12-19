import request from '../utils/request'
import type { ApiResult } from './types'

/** 上传录音做语音识别（后端本地 FunASR） */
export function transcribeAudio(file: Blob, config?: { signal?: AbortSignal }): Promise<ApiResult<{ text: string }>> {
  const form = new FormData()
  form.append('file', file, 'voice.wav')
  return request.post<any, ApiResult<{ text: string }>>('/asr/transcribe', form, { timeout: 60000, ...config })
}
