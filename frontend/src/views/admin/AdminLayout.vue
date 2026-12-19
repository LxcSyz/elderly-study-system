<template>
  <div class="admin-layout">
    <!-- 顶部栏：品牌 + 当前页面标题 + 角色与账号操作 -->
    <header class="admin-topbar">
      <div class="topbar-left">
        <button type="button" class="admin-menu-toggle" aria-label="打开管理菜单" @click="showMenu = true">
          <van-icon name="wap-nav" size="22" />
        </button>
        <div class="brand-mark" @click="router.push(visibleMenus[0]?.path || '/admin/dashboard')">
          <span class="brand-dot" aria-hidden="true">
            <van-icon name="shield-o" size="18" />
          </span>
          <span class="brand-name">老年学堂 · 管理后台</span>
        </div>
        <span class="topbar-sep" aria-hidden="true">/</span>
        <span class="topbar-current">{{ currentMenuTitle }}</span>
      </div>

      <div class="topbar-right">
        <span class="role-pill">{{ roleLabel }}</span>
        <button type="button" class="user-chip" @click="router.push('/admin/profile')">
          <span class="user-avatar">{{ avatarChar }}</span>
          <span class="admin-nav-user">{{ store.nickname || '管理员' }}</span>
        </button>
        <button type="button" class="logout-btn" title="退出登录" @click="logout">
          <van-icon name="revoke" size="16" />
          <span>退出</span>
        </button>
      </div>
    </header>

    <!-- 移动端抽屉导航 -->
    <van-popup v-model:show="showMenu" position="left" class="admin-mobile-menu" teleport="body">
      <div class="admin-menu-heading">
        <span>管理工作台</span>
        <button type="button" class="drawer-close" aria-label="关闭菜单" @click="showMenu = false">
          <van-icon name="cross" size="18" />
        </button>
      </div>
      <nav aria-label="管理功能" class="drawer-nav">
        <div v-for="group in visibleGroups" :key="group.label" class="drawer-group">
          <div class="drawer-group-label">{{ group.label }}</div>
          <button
            v-for="item in group.items"
            :key="item.path"
            type="button"
            class="drawer-item"
            :class="{ selected: isMenuActive(item.path) }"
            :aria-current="isMenuActive(item.path) ? 'page' : undefined"
            @click="goMenu(item.path)"
          >
            <van-icon :name="item.icon" size="18" />
            <span>{{ item.title }}</span>
          </button>
        </div>
      </nav>
    </van-popup>

    <div class="admin-body">
      <!-- 桌面端分组侧边栏 -->
      <aside class="admin-sidebar" aria-label="侧边导航">
        <div v-for="group in visibleGroups" :key="group.label" class="side-group">
          <div class="side-group-label">{{ group.label }}</div>
          <button
            v-for="item in group.items"
            :key="item.path"
            type="button"
            class="side-item"
            :class="{ active: isMenuActive(item.path) }"
            :aria-current="isMenuActive(item.path) ? 'page' : undefined"
            @click="router.push(item.path)"
          >
            <van-icon :name="item.icon" size="17" class="side-icon" />
            <span class="side-text">{{ item.title }}</span>
          </button>
        </div>
      </aside>

      <!-- 主内容区 -->
      <main class="admin-content">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '../../store/user'
import { canAccessAdminPage } from '../../utils/adminAccess'
import { logoutApi } from '../../api/auth'
import { showConfirmDialog } from 'vant'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

interface MenuItem {
  title: string
  path: string
  icon: string
}

interface MenuGroup {
  label: string
  items: MenuItem[]
}

const MENU_GROUPS: MenuGroup[] = [
  {
    label: '数据分析',
    items: [
      { title: '数据看板', path: '/admin/dashboard', icon: 'bar-chart-o' },
      { title: 'Spark 任务', path: '/admin/spark-tasks', icon: 'cluster-o' },
      { title: '分类人工复核', path: '/admin/classification-review', icon: 'passed' }
    ]
  },
  {
    label: '教学与运营',
    items: [
      { title: '课程管理', path: '/admin/courses', icon: 'notes-o' },
      { title: '分类管理', path: '/admin/categories', icon: 'apps-o' },
      { title: '公告资讯', path: '/admin/announcements', icon: 'bullhorn-o' },
      { title: '审核问答库', path: '/admin/faq', icon: 'question-o' },
      { title: '积分福利', path: '/admin/prizes', icon: 'gift-o' },
      { title: '陪伴话术与提醒', path: '/admin/companion', icon: 'chat-o' },
      { title: 'TTS 音频', path: '/admin/tts-audio', icon: 'volume-o' }
    ]
  },
  {
    label: '系统管理',
    items: [
      { title: '用户管理', path: '/admin/users', icon: 'friends-o' },
      { title: '数据字典', path: '/admin/dict', icon: 'orders-o' },
      { title: '角色权限', path: '/admin/roles', icon: 'shield-o' },
      { title: '操作日志', path: '/admin/logs', icon: 'records-o' },
      { title: '系统设置', path: '/admin/settings', icon: 'setting-o' },
      { title: '个人中心', path: '/admin/profile', icon: 'user-o' }
    ]
  }
]

const visibleGroups = computed(() =>
  MENU_GROUPS.map((g) => ({
    label: g.label,
    items: g.items.filter((item) => canAccessAdminPage(store.roleKey, item.path))
  })).filter((g) => g.items.length > 0)
)

const visibleMenus = computed(() => visibleGroups.value.flatMap((g) => g.items))

const showMenu = ref(false)

const isMenuActive = (path: string) => route.path === path || route.path.startsWith(path + '/')

const currentMenuTitle = computed(() => {
  const hit = visibleMenus.value.find((m) => isMenuActive(m.path))
  return hit ? hit.title : '管理工作台'
})

const roleLabel = computed(() => (store.roleKey === 'course_manager' ? '课程管理员' : '系统管理员'))

const avatarChar = computed(() => (store.nickname || '管').slice(0, 1).toUpperCase())

const goMenu = (path: string) => {
  router.push(path)
  showMenu.value = false
}

const logout = async () => {
  try {
    await showConfirmDialog({ message: '确定退出登录吗？' })
  } catch {
    return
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
.admin-topbar {
  position: sticky;
  top: 0;
  z-index: 100;
  height: 58px;
  padding: 0 20px;
  background: #ffffff;
  border-bottom: 1px solid #e2e8f0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
.topbar-left {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}
.brand-mark {
  display: inline-flex;
  align-items: center;
  gap: 9px;
  cursor: pointer;
  flex-shrink: 0;
}
.brand-dot {
  width: 30px;
  height: 30px;
  border-radius: 9px;
  background: linear-gradient(135deg, #15803d, #0f766e);
  color: #ffffff;
  display: grid;
  place-items: center;
}
.brand-name {
  font-size: 16px;
  font-weight: 800;
  color: #0f172a;
  letter-spacing: 0.01em;
}
.topbar-sep {
  color: #cbd5e1;
  font-size: 16px;
}
.topbar-current {
  font-size: 14px;
  font-weight: 600;
  color: #475569;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.topbar-right {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}
.role-pill {
  padding: 3px 10px;
  border-radius: 999px;
  background: #ecfdf5;
  color: #15803d;
  border: 1px solid #bbf7d0;
  font-size: 12px;
  font-weight: 700;
}
.user-chip {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 4px 10px 4px 5px;
  border-radius: 999px;
  border: 1px solid #e2e8f0;
  background: #f8fafc;
  color: #1e293b;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: background-color 0.16s ease, border-color 0.16s ease;
}
.user-chip:hover {
  background: #f1f5f9;
  border-color: #cbd5e1;
}
.user-avatar {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  background: #15803d;
  color: #ffffff;
  font-size: 12px;
  font-weight: 700;
  display: grid;
  place-items: center;
}
.logout-btn {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 6px 12px;
  border-radius: 10px;
  border: 1px solid #e2e8f0;
  background: #ffffff;
  cursor: pointer;
  color: #475569;
  font-size: 13px;
  font-weight: 600;
  transition: color 0.16s ease, background-color 0.16s ease, border-color 0.16s ease;
}
.logout-btn:hover {
  color: #dc2626;
  background: #fef2f2;
  border-color: #fecaca;
}

/* 桌面端分组侧边栏 */
.side-group {
  padding: 14px 12px 6px;
}
.side-group-label {
  padding: 0 10px 8px;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.08em;
  color: #64748b;
  text-transform: uppercase;
}
.side-item {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  padding: 10px 12px;
  margin-bottom: 3px;
  border: 0;
  border-radius: 10px;
  background: transparent;
  color: #cbd5e1;
  font-size: 14px;
  font-weight: 500;
  text-align: left;
  cursor: pointer;
  transition: background-color 0.16s ease, color 0.16s ease;
}
.side-item:hover {
  background: rgba(255, 255, 255, 0.07);
  color: #f8fafc;
}
.side-item.active {
  background: linear-gradient(90deg, rgba(22, 163, 74, 0.24), rgba(15, 118, 110, 0.16));
  color: #ffffff;
  font-weight: 700;
  box-shadow: inset 3px 0 0 #22c55e;
}
.side-icon {
  flex-shrink: 0;
  opacity: 0.9;
}
.side-text {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* 移动端抽屉 */
.drawer-close {
  border: 1px solid #e2e8f0;
  background: #ffffff;
  border-radius: 10px;
  width: 34px;
  height: 34px;
  display: grid;
  place-items: center;
  color: #475569;
  cursor: pointer;
}
.drawer-nav {
  display: flex;
  flex-direction: column;
  gap: 12px;
  overflow-y: auto;
  max-height: calc(100dvh - 90px);
}
.drawer-group-label {
  font-size: 12px;
  font-weight: 700;
  color: #64748b;
  padding: 4px 10px;
}
.drawer-item {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  min-height: 46px;
  padding: 10px 12px;
  border: 0;
  border-radius: 12px;
  background: transparent;
  color: #334155;
  font-size: 15px;
  font-weight: 500;
  text-align: left;
  cursor: pointer;
}
.drawer-item.selected {
  background: #ecfdf5;
  color: #15803d;
  font-weight: 700;
}

@media (max-width: 768px) {
  .admin-topbar {
    padding: 0 12px;
  }
  .brand-name,
  .topbar-sep,
  .role-pill {
    display: none;
  }
  .topbar-current {
    font-size: 16px;
    font-weight: 700;
    color: #0f172a;
  }
}
</style>
