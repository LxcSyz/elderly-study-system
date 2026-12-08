<template>
  <div class="admin-layout">
    <van-nav-bar fixed placeholder>
      <template #left>
        <button type="button" class="admin-menu-toggle" aria-label="打开管理菜单" @click="showMenu = true"><van-icon name="wap-nav" /></button>
      </template>
      <template #title>
        <span class="admin-nav-title">🎓 系统管理后台</span>
      </template>
      <template #right>
        <span class="admin-nav-user">{{ store.nickname || '管理员' }}</span>
        <span class="logout-btn" @click="logout" title="退出登录">
          <van-icon name="cross" size="16" />
          <span style="font-size:13px;margin-left:2px;">退出</span>
        </span>
      </template>
    </van-nav-bar>

    <van-popup v-model:show="showMenu" position="left" class="admin-mobile-menu" teleport="body">
      <div class="admin-menu-heading">管理工作台<van-button icon="cross" size="small" aria-label="关闭菜单" @click="showMenu = false" /></div>
      <nav aria-label="管理功能">
        <button v-for="item in visibleMenus" :key="item.path" type="button" :class="{ selected: route.path === item.path }" :aria-current="route.path === item.path ? 'page' : undefined" @click="router.push(item.path); showMenu = false">{{ item.title }}</button>
      </nav>
    </van-popup>

    <div class="admin-body">
      <!-- 侧边菜单 -->
      <van-sidebar v-model="active" class="admin-sidebar" @change="onSidebarChange">
        <van-sidebar-item
          v-for="item in visibleMenus"
          :key="item.path"
          :title="item.title"
        />
      </van-sidebar>

      <!-- 内容区 -->
      <div class="admin-content">
        <router-view />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '../../store/user'
import { canAccessAdminPage } from '../../utils/adminAccess'
import { logoutApi } from '../../api/auth'
import { showConfirmDialog } from 'vant'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const ALL_MENUS = [
  { title: '📊 数据看板', path: '/admin/dashboard' },
  { title: '⚡ Spark任务', path: '/admin/spark-tasks' },
  { title: '分类人工复核', path: '/admin/classification-review' },
  { title: '👥 用户管理', path: '/admin/users' },
  { title: '📚 课程管理', path: '/admin/courses' },
  { title: '🗂 分类管理', path: '/admin/categories' },
  { title: '📢 公告资讯', path: '/admin/announcements' },
  { title: '✅ 审核问答库', path: '/admin/faq' },
  { title: '🎁 积分福利', path: '/admin/prizes' },
  { title: '💬 陪伴话术与提醒', path: '/admin/companion' },
  { title: '🔊 TTS音频', path: '/admin/tts-audio' },
  { title: '📖 数据字典', path: '/admin/dict' },
  { title: '🛡 角色权限', path: '/admin/roles' },
  { title: '📝 操作日志', path: '/admin/logs' },
  { title: '⚙️ 系统设置', path: '/admin/settings' },
  { title: '👤 个人中心', path: '/admin/profile' }
]

const visibleMenus = computed(() => ALL_MENUS.filter(item => canAccessAdminPage(store.roleKey, item.path)))

const active = ref(0)
const showMenu = ref(false)

// 路由与侧边栏联动
watch(
  () => route.path,
  (p) => {
    // 支持子路由高亮，如 /admin/courses/new 或 /admin/courses/:id/edit 都高亮 /admin/courses
    const i = visibleMenus.value.findIndex((m) => p === m.path || p.startsWith(m.path + '/'))
    if (i >= 0) active.value = i
  },
  { immediate: true }
)

const onSidebarChange = (i) => {
  router.push(visibleMenus.value[i].path)
}

// 退出登录
const logout = async () => {
  try {
    await showConfirmDialog({ message: '确定退出登录吗？' })
  } catch {
    return // 取消
  }
  try {
    await logoutApi()
  } catch {
    // 后端退出失败不影响前端退出
  }
  store.clearUser()
  router.replace('/login')
}
</script>

<style scoped>
.logout-btn {
  display: inline-flex;
  align-items: center;
  margin-left: 10px;
  padding: 2px 8px;
  border-radius: 4px;
  cursor: pointer;
  color: #666;
  transition: all 0.2s;
}
.logout-btn:hover {
  color: #ee0a24;
  background: #fef0f0;
}
</style>
