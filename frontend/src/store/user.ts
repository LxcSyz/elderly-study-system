import { defineStore } from 'pinia'

const TOKEN_KEY = 'elderly_token'
const USER_KEY = 'elderly_user'
const ROLE_KEY = 'elderly_role'

function readJSON(key) {
  try {
    return JSON.parse(localStorage.getItem(key) || 'null')
  } catch (e) {
    return null
  }
}

/**
 * 用户登录状态（localStorage 持久化）
 * 字段：token / userInfo / roleKey（admin | course_manager | user）
 */
export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem(TOKEN_KEY) || '',
    userInfo: readJSON(USER_KEY),
    roleKey: localStorage.getItem(ROLE_KEY) || ''
  }),
  getters: {
    isLoggedIn: (state) => Boolean(state.token),
    nickname: (state) => state.userInfo?.nickname || state.userInfo?.username || ''
  },
  actions: {
    setToken(token) {
      this.token = token || ''
      localStorage.setItem(TOKEN_KEY, this.token)
    },
    setUserInfo(info) {
      this.userInfo = info || null
      localStorage.setItem(USER_KEY, JSON.stringify(this.userInfo))
    },
    setRoleKey(roleKey) {
      this.roleKey = roleKey || ''
      localStorage.setItem(ROLE_KEY, this.roleKey)
    },
    clearUser() {
      this.token = ''
      this.userInfo = null
      this.roleKey = ''
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(USER_KEY)
      localStorage.removeItem(ROLE_KEY)
    }
  }
})
