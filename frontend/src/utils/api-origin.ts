export const SERVER_ORIGIN_STORAGE_KEY = 'elderly_study_api_origin'

export function resolveApiOrigin(value: string | undefined | null, native: boolean): string {
  const origin = (value || '').trim().replace(/\/+$/, '')
  if (!origin) {
    if (native) throw new Error('原生应用构建需要配置 VITE_API_BASE 为服务器地址')
    return ''
  }
  const url = new URL(origin)
  if (!['http:', 'https:'].includes(url.protocol) || url.username || url.password || url.pathname !== '/' || url.search || url.hash) {
    throw new Error('VITE_API_BASE 必须是 http(s) 源地址，不含 /api、账号或查询参数')
  }
  return url.origin
}

/**
 * 规范化用户在 App 内输入的服务器地址：
 * - 允许省略 http://（例如直接输入 192.168.1.10:8081）
 * - 自动去除末尾斜杠
 * - 严格校验为合法 http(s) 源地址，不含 /api、账号或查询参数
 */
export function normalizeServerOriginInput(raw: string | undefined | null): string {
  const trimmed = (raw || '').trim().replace(/\/+$/, '')
  if (!trimmed) {
    throw new Error('请输入服务器地址，例如 http://192.168.1.10:8081')
  }
  const hasScheme = /^[a-zA-Z][a-zA-Z\d+\-.]*:/.test(trimmed)
  const candidate = hasScheme ? trimmed : `http://${trimmed}`
  try {
    return resolveApiOrigin(candidate, true)
  } catch {
    throw new Error('服务器地址格式不正确，请输入如 http://192.168.1.10:8081（不含 /api）')
  }
}

/**
 * 计算运行时最终生效的 API 源地址：
 * - Web 端始终遵循构建配置（默认同源代理）
 * - 原生 App 优先使用用户在本地保存的自定义地址，无效或未设置时回退到构建默认地址
 */
export function resolveRuntimeApiOrigin(options: {
  envBase?: string | null
  storedBase?: string | null
  native: boolean
}): string {
  const { envBase, storedBase, native } = options
  if (native && storedBase && storedBase.trim()) {
    try {
      return resolveApiOrigin(storedBase, true)
    } catch {
      // 本地缓存损坏时安全回退到构建默认地址
    }
  }
  return resolveApiOrigin(envBase, native)
}

/**
 * 解析媒体资源地址：
 * - http/https/data/blob/capacitor 绝对地址原样返回
 * - 前端打包自带的本地静态资源（/voice-previews/、/tutorials/）走本地相对路径，避免在原生 App 里错误拼接后端地址导致 404
 * - 其余后端相对路径（如 /uploads/...）拼接当前 API 源地址
 */
export function resolveMediaUrl(url: string | undefined | null, origin: string): string {
  if (!url) return ''
  if (/^(https?:|data:|blob:|capacitor:)/.test(url)) return url
  if (/^\/?(voice-previews|tutorials)\//.test(url)) {
    return url.startsWith('/') ? `.${url}` : `./${url}`
  }
  return origin + (url.startsWith('/') ? url : `/${url}`)
}
