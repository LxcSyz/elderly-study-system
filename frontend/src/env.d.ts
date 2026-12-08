/// <reference types="vite/client" />

// Vue 单文件组件模块声明，让 TS 能识别 import Xxx from './Xxx.vue'
declare module '*.vue' {
  import type { DefineComponent } from 'vue'
  const component: DefineComponent<Record<string, unknown>, Record<string, unknown>, any>
  export default component
}

interface ImportMetaEnv {
  /** 构建时覆盖后端地址，用于真机/模拟器打包 */
  readonly VITE_API_BASE?: string
}

// 扩展 axios 配置，允许传递 silent 标记（拦截器据此静默失败，不弹提示）
declare module 'axios' {
  export interface AxiosRequestConfig {
    silent?: boolean
  }
}
