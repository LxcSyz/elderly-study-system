<template>
  <div v-if="showSafeTopBar" class="app-safe-top-bar" aria-hidden="true"></div>
  <router-view />
  <!-- 全局定时提醒轮询：登录后生效，自动弹窗+语音播报 -->
  <ReminderPoller />
  <WeatherAlerts />
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Capacitor } from '@capacitor/core'
import { App as CapApp } from '@capacitor/app'
import { showToast } from 'vant'
import ReminderPoller from './components/ReminderPoller.vue'
import WeatherAlerts from './components/WeatherAlerts.vue'
import { getProfile } from './api/profile'
import { useUserStore } from './store/user'
import { applyDisplay, refreshDisplayScope } from './utils/display'

const store = useUserStore()
const route = useRoute()
const router = useRouter()
const showSafeTopBar = computed(() => !route.path.startsWith('/admin'))

// APP 物理返回键：子页面返回上一页；主页面/登录页双击退出（防误触直接退出）
const MAIN_TABS = ['/home', '/courses', '/ai', '/mine']
let lastBackAt = 0

if (Capacitor.isNativePlatform()) {
  CapApp.addListener('backButton', () => {
    const path = router.currentRoute.value.path
    if (MAIN_TABS.includes(path) || path === '/login') {
      const now = Date.now()
      if (now - lastBackAt < 2000) {
        CapApp.exitApp()
      } else {
        lastBackAt = now
        showToast('再按一次退出')
      }
      return
    }
    if (window.history.state?.back) {
      router.back()
    } else {
      router.replace('/home')
    }
  })
}

const syncUserProfile = async () => {
  if (!store.isLoggedIn) return
  try {
    const res = await getProfile({ silent: true })
    if (res.data && typeof res.data === 'object') {
      store.setUserInfo({ ...(store.userInfo || {}), ...res.data })
      applyDisplay(store.userInfo)
    }
  } catch {
    // 静默忽略网络/离线异常，沿用本地缓存
  }
}

const onVisibilityChange = () => {
  if (!document.hidden) syncUserProfile()
}

onMounted(() => {
  applyDisplay(store.userInfo)
  syncUserProfile()
  document.addEventListener('visibilitychange', onVisibilityChange)
})

onBeforeUnmount(() => {
  document.removeEventListener('visibilitychange', onVisibilityChange)
})

watch(
  () => [
    store.userInfo?.fontScale,
    store.userInfo?.highContrast,
    store.userInfo?.fontBold,
    store.userInfo?.lineHeight
  ],
  () => applyDisplay(store.userInfo)
)

watch(
  () => route.path,
  () => refreshDisplayScope(store.userInfo)
)
</script>
