/**
 * axios 统一封装
 * 约定：所有接口返回 {code, msg, data}，code===200 成功，code===500 业务失败（msg 中文提示）
 * HTTP 401=未登录、403=无权限
 */
import axios from 'axios'
import { showToast } from 'vant'
import router from '../router'
import { useUserStore } from '../store/user'
import { getApiBase } from './api-base'

/**
 * 本项目请求实例的最小类型（axios 包同时提供 ESM/CJS 两套类型定义，
 * 不同 moduleResolution 下会解析到 export = 的 CJS 版本导致命名类型不可见，
 * 因此这里只声明实际用到的方法，避免依赖其内部类型）
 */
interface RequestInstance {
  get<T = any, R = any>(url: string, config?: Record<string, any>): Promise<R>
  post<T = any, R = any>(url: string, data?: any, config?: Record<string, any>): Promise<R>
  put<T = any, R = any>(url: string, data?: any, config?: Record<string, any>): Promise<R>
  delete<T = any, R = any>(url: string, config?: Record<string, any>): Promise<R>
  interceptors: {
    request: { use(fn: (config: any) => any): void }
    response: { use(ok: (res: any) => any, err: (e: any) => any): void }
  }
}

const request = (axios as any).create({
  baseURL: getApiBase(),
  timeout: 20000
}) as RequestInstance

// 请求拦截器：动态同步最新服务器地址并附加 token
request.interceptors.request.use((config) => {
  config.baseURL = getApiBase()
  const store = useUserStore()
  if (store.token) {
    config.headers.Authorization = `Bearer ${store.token}`
  }
  return config
})

let redirectingToLogin = false

// 响应拦截器
request.interceptors.response.use(
  (response) => {
    const body = response.data
    // 成功
    if (body && body.code === 200) {
      return body
    }
    // 业务失败：任意非 200 业务码均拒收并提示（排除二进制/文件流响应）
    if (body && typeof body.code === 'number' && body.code !== 200) {
      if (!response.config?.silent) showToast(body.msg || '操作失败，请稍后再试')
      return Promise.reject(body)
    }
    // 其他情况（如文件流等）原样返回
    return body
  },
  (error) => {
    if ((axios as any).isCancel?.(error) || error?.code === 'ERR_CANCELED') {
      return Promise.reject(error)
    }
    if (error.response) {
      const status = error.response.status
      if (status === 401) {
        // 防并发 401 重复弹窗与跳转
        const store = useUserStore()
        store.clearUser()
        const onLoginPage = router.currentRoute.value?.path === '/login'
        if (!redirectingToLogin && !onLoginPage) {
          redirectingToLogin = true
          if (!error.config?.silent) showToast('登录已过期，请重新登录')
          router.push('/login').finally(() => {
            setTimeout(() => { redirectingToLogin = false }, 1500)
          })
        }
      } else if (status === 403) {
        if (!error.config?.silent) showToast('没有权限操作')
      } else if (!error.config?.silent) {
        showToast('服务开小差了，请稍后再试')
      }
    } else if (!error.config?.silent) {
      if (error.code === 'ECONNABORTED') {
        showToast('请求超时，请检查网络后重试')
      } else if (typeof navigator !== 'undefined' && !navigator.onLine) {
        showToast('当前已断网，请检查网络连接')
      } else {
        showToast('网络异常，请检查网络连接')
      }
    }
    return Promise.reject(error)
  }
)

export default request
