import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { authApi, userApi } from '@/api'
import { TOKEN_KEY } from '@/api/http'
import type { AuthResponse, UserInfo } from '@/types/api'

const USER_KEY = 'lifeos_user'

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string>(localStorage.getItem(TOKEN_KEY) || '')
  const user = ref<UserInfo | null>(readSavedUser())

  const isAuthenticated = computed(() => Boolean(token.value))
  const isGuest = computed(() => Boolean(user.value?.isGuest))

  function readSavedUser(): UserInfo | null {
    try {
      const raw = localStorage.getItem(USER_KEY)
      return raw ? JSON.parse(raw) : null
    } catch {
      return null
    }
  }

  function applyAuth(resp: AuthResponse) {
    token.value = resp.token
    user.value = resp.user
    localStorage.setItem(TOKEN_KEY, resp.token)
    localStorage.setItem(USER_KEY, JSON.stringify(resp.user))
  }

  function setUser(next: UserInfo) {
    user.value = next
    localStorage.setItem(USER_KEY, JSON.stringify(next))
  }

  async function refreshMe() {
    if (!token.value) return
    const info = await userApi.getMe()
    setUser(info)
  }

  async function logout() {
    try {
      if (token.value) await authApi.logout()
    } finally {
      clear()
    }
  }

  function clear() {
    token.value = ''
    user.value = null
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_KEY)
  }

  return { token, user, isAuthenticated, isGuest, applyAuth, setUser, refreshMe, logout, clear }
})
