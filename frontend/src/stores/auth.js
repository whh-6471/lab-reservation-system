import { defineStore } from 'pinia'
import { login as loginRequest } from '@/api/auth'
import { clearAuthStorage, getStoredUser, getToken, setAuthStorage } from '@/utils/auth'
import { normalizeRole, roleLabel } from '@/utils/roles'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: getToken(),
    user: getStoredUser(),
  }),

  getters: {
    isAuthenticated: (state) => Boolean(state.token),
    role: (state) => normalizeRole(state.user?.role),
    roleText: (state) => roleLabel(state.user?.role),
    permissions: (state) => (Array.isArray(state.user?.permissions) ? state.user.permissions : []),
    displayName: (state) =>
      state.user?.nickname || state.user?.realName || state.user?.username || state.user?.studentNo || '用户',
  },

  actions: {
    async login(credentials) {
      const response = await loginRequest(credentials)
      const data = response?.data || {}
      if (!data.token) {
        throw new Error('登录响应缺少 Token')
      }

      const rawUser = data.user || {}
      const permissions = Array.isArray(rawUser.permissions)
        ? rawUser.permissions
        : Array.isArray(data.permissions)
          ? data.permissions
          : []
      const user = {
        ...rawUser,
        role: normalizeRole(rawUser.role || data.role),
        permissions,
      }

      this.token = data.token
      this.user = user
      setAuthStorage(data.token, user)
      return data
    },

    logout() {
      this.token = ''
      this.user = null
      clearAuthStorage()
    },
  },
})
