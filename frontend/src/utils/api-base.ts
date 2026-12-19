/**
 * API 与媒体资源基址配置
 * - Web 开发：API_ORIGIN 为空字符串，请求走相对路径 /api、/uploads（Vite 代理）
 * - APP（Capacitor 原生容器）：默认使用构建时 VITE_API_BASE，并支持在 App 内动态修改（存于 localStorage）
 */
import { Capacitor } from '@capacitor/core'
import {
  SERVER_ORIGIN_STORAGE_KEY,
  normalizeServerOriginInput,
  resolveApiOrigin,
  resolveMediaUrl,
  resolveRuntimeApiOrigin
} from './api-origin.ts'

/** 是否运行在 APP 原生容器中 */
export const isNativePlatform = Capacitor.isNativePlatform?.() ?? false

/** 构建时可用环境变量 VITE_API_BASE 覆盖（如 http://192.168.1.10:8081） */
const ENV_BASE = (import.meta.env.VITE_API_BASE || '').replace(/\/$/, '')

/** 构建期默认后端源地址 */
export const DEFAULT_API_ORIGIN = resolveApiOrigin(ENV_BASE, isNativePlatform)

function readStoredOrigin(): string {
  if (!isNativePlatform || typeof localStorage === 'undefined') return ''
  try {
    return localStorage.getItem(SERVER_ORIGIN_STORAGE_KEY) || ''
  } catch {
    return ''
  }
}

let currentOrigin = resolveRuntimeApiOrigin({
  envBase: ENV_BASE,
  storedBase: readStoredOrigin(),
  native: isNativePlatform
})

/** 后端源地址（兼容已有静态导入；运行时动态读取请优先调用 getApiOrigin） */
export let API_ORIGIN = currentOrigin

/** axios baseURL（兼容已有静态导入；运行时动态读取请优先调用 getApiBase） */
export let API_BASE = `${currentOrigin}/api`

/** 获取当前生效的后端源地址 */
export function getApiOrigin(): string {
  return currentOrigin
}

/** 获取当前生效的 axios baseURL */
export function getApiBase(): string {
  return `${currentOrigin}/api`
}

/** 获取用户手动保存的自定义服务器地址（未设置时返回空字符串） */
export function getCustomApiOrigin(): string {
  return readStoredOrigin()
}

/**
 * 设置或清除 App 内自定义服务器地址（传空字符串表示恢复构建默认地址）。
 * 返回最终生效的源地址。
 */
export function setCustomApiOrigin(raw: string): string {
  const trimmed = (raw || '').trim()
  if (!trimmed) {
    if (typeof localStorage !== 'undefined') {
      try {
        localStorage.removeItem(SERVER_ORIGIN_STORAGE_KEY)
      } catch {
        // ignore storage errors
      }
    }
    currentOrigin = DEFAULT_API_ORIGIN
    API_ORIGIN = currentOrigin
    API_BASE = `${currentOrigin}/api`
    return currentOrigin
  }
  const normalized = normalizeServerOriginInput(trimmed)
  if (typeof localStorage !== 'undefined') {
    localStorage.setItem(SERVER_ORIGIN_STORAGE_KEY, normalized)
  }
  currentOrigin = normalized
  API_ORIGIN = currentOrigin
  API_BASE = `${currentOrigin}/api`
  return currentOrigin
}

/**
 * 把后端返回的相对媒体路径（如 /uploads/videos/a.mp4）转成可访问地址。
 * 已是 http/data/blob/capacitor 等绝对地址的原样返回；
 * 前端自带的静态试听/教程资源走本地相对路径。
 */
export function mediaUrl(url?: string | null): string {
  return resolveMediaUrl(url, getApiOrigin())
}
