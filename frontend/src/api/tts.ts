import request from '../utils/request'
import type {
  ApiResult,
  TtsGenerateParams,
  TtsGenerateResult,
  TtsPrewarmProgress,
  TtsSegmentResult,
  TtsVoiceResult
} from './types'

/** TTS 请求的额外配置（silent 用于静默预生成） */
export interface TtsRequestConfig {
  silent?: boolean
  timeout?: number
  signal?: AbortSignal
}

// 文字转语音（返回音频 URL）
// 语音生成较慢（本地 ChatTTS 冷启动约 40 秒），单独放宽超时
// config 可传 { silent: true } 静默调用（不弹错误提示，用于页面加载时预生成）
export function ttsGenerate(data: TtsGenerateParams, config?: TtsRequestConfig): Promise<ApiResult<TtsGenerateResult>> {
  return request.post<any, ApiResult<TtsGenerateResult>>('/tts/generate', data, { timeout: 300000, ...config })
}

// 只规划分句，不启动推理；播放端按需生成并提前准备下一段。
export function ttsSegments(text: string, config?: TtsRequestConfig): Promise<ApiResult<TtsSegmentResult>> {
  return request.post<any, ApiResult<TtsSegmentResult>>('/tts/segments', { text }, config)
}

// 获取语音包列表（普通话 + 方言）
export function getTtsVoices(): Promise<ApiResult<TtsVoiceResult>> {
  return request.get<any, ApiResult<TtsVoiceResult>>('/tts/voices')
}

// 设置当前用户的朗读音色（个人中心语音包切换，任何登录用户可用）
export function updateTtsVoice(data: { voice: string }): Promise<ApiResult<null>> {
  return request.put<any, ApiResult<null>>('/tts/voice', data)
}

// 【管理端】一键预热老人端全部朗读语音（课程/政策/消息/话术/奖品）
// mode: default=系统默认音色 local=全部本地音色 dialects=全部方言(标准语速3路并发) all=全部音色 或 逗号分隔的具体音色key
export function startTtsPrewarm(mode: string = 'default'): Promise<ApiResult<null>> {
  return request.post<any, ApiResult<null>>('/tts/prewarm', { mode }, { timeout: 15000 })
}

// 【管理端】查询预热进度
export function getTtsPrewarmProgress(): Promise<ApiResult<TtsPrewarmProgress>> {
  return request.get<any, ApiResult<TtsPrewarmProgress>>('/tts/prewarm/progress')
}

// 【管理端】中断正在进行的预热；已生成缓存保留，重新开始会自动跳过已完成项
export function stopTtsPrewarm(): Promise<ApiResult<null>> {
  return request.post<any, ApiResult<null>>('/tts/prewarm/stop', {}, { timeout: 15000 })
}
