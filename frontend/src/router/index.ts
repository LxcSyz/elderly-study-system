import { createRouter, createWebHashHistory } from 'vue-router'
import type { RouteRecordRaw } from 'vue-router'
import { useUserStore } from '../store/user'
import { isManagementRole, managementHome, canAccessAdminPage } from '../utils/adminAccess'

const routes: RouteRecordRaw[] = [
  { path: '/', redirect: '/home' },
  { path: '/login', name: 'login', component: () => import('../views/Login.vue') },
  { path: '/register', name: 'register', component: () => import('../views/Register.vue') },
  { path: '/home', name: 'home', component: () => import('../views/Home.vue') },
  { path: '/courses', name: 'courses', component: () => import('../views/CourseList.vue') },
  { path: '/course/:id', name: 'courseDetail', component: () => import('../views/CourseDetail.vue') },
  { path: '/study/:id', name: 'study', component: () => import('../views/Study.vue') },
  { path: '/ai', name: 'aiChat', component: () => import('../views/AiChat.vue') },
  { path: '/mine', name: 'mine', component: () => import('../views/Mine.vue') },
  { path: '/reminder', name: 'reminder', component: () => import('../views/ReminderPage.vue') },
  { path: '/display', name: 'displaySettings', component: () => import('../views/DisplaySettings.vue') },
  { path: '/favorites', name: 'favorites', component: () => import('../views/Favorites.vue') },
  { path: '/points', name: 'points', component: () => import('../views/Points.vue') },
  { path: '/prizes', name: 'prizes', component: () => import('../views/Prizes.vue') },
  { path: '/gov', name: 'govCenter', component: () => import('../views/GovCenter.vue') },
  { path: '/messages', name: 'messages', component: () => import('../views/Messages.vue') },
  { path: '/brief', name: 'brief', component: () => import('../views/Brief.vue') },
  { path: '/companion', name: 'companion', component: () => import('../views/Companion.vue') },
  { path: '/companion/chat', name: 'companionChat', component: () => import('../views/CompanionChat.vue') },
  {
    path: '/admin',
    component: () => import('../views/admin/AdminLayout.vue'),
    redirect: '/admin/dashboard',
    children: [
      { path: 'dashboard', name: 'adminDashboard', component: () => import('../views/admin/Dashboard.vue') },
      { path: 'spark-tasks', name: 'adminSparkTasks', component: () => import('../views/admin/SparkTasks.vue') },
      { path: 'classification-review', name: 'adminClassificationReview', component: () => import('../views/admin/ClassificationReview.vue') },
      { path: 'users', name: 'adminUsers', component: () => import('../views/admin/Users.vue') },
      { path: 'courses', name: 'adminCourses', component: () => import('../views/admin/Courses.vue') },
      { path: 'courses/new', name: 'adminCourseNew', component: () => import('../views/admin/CourseEdit.vue') },
      { path: 'courses/:id/edit', name: 'adminCourseEdit', component: () => import('../views/admin/CourseEdit.vue') },
      { path: 'categories', name: 'adminCategories', component: () => import('../views/admin/Categories.vue') },
      { path: 'announcements', name: 'adminAnnouncements', component: () => import('../views/admin/Announcements.vue') },
      { path: 'faq', name: 'adminFaq', component: () => import('../views/admin/Faq.vue') },
      { path: 'prizes', name: 'adminPrizes', component: () => import('../views/admin/Prizes.vue') },
      { path: 'gov', name: 'adminGov', component: () => import('../views/admin/GovAdmin.vue') },
      { path: 'companion', name: 'adminCompanion', component: () => import('../views/admin/Companion.vue') },
      { path: 'tts-audio', name: 'adminTtsAudio', component: () => import('../views/admin/TtsAudio.vue') },
      { path: 'dict', name: 'adminDict', component: () => import('../views/admin/Dict.vue') },
      { path: 'logs', name: 'adminLogs', component: () => import('../views/admin/OpLogs.vue') },
      { path: 'roles', name: 'adminRoles', component: () => import('../views/admin/Roles.vue') },
      { path: 'settings', name: 'adminSettings', component: () => import('../views/admin/Settings.vue') },
      { path: 'profile', name: 'adminProfile', component: () => import('../views/admin/Profile.vue') }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/home' }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})



// 路由守卫：登录校验 + 角色权限
router.beforeEach((to) => {
  const store = useUserStore()

  // 登录/注册页放行
  if (to.path === '/login' || to.path === '/register') return true

  // 未登录 → 登录页
  if (!store.token) return { path: '/login' }

  // 非管理员访问 /admin → 首页
  if (to.path.startsWith('/admin') && !isManagementRole(store.roleKey)) {
    return { path: '/home' }
  }

  // 管理员的主界面是后台（登录后按角色进入 /admin）
  if (to.path.startsWith('/admin') && !canAccessAdminPage(store.roleKey, to.path)) {
    return { path: managementHome(store.roleKey) }
  }
  if (isManagementRole(store.roleKey) && to.path === '/home') {
    return { path: managementHome(store.roleKey) }
  }

  return true
})

export default router
