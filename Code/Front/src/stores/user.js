import { defineStore } from 'pinia'
import { computed, ref } from 'vue'

// 登录用户信息：token 与用户资料，按“记住我”决定持久化到 localStorage 或 sessionStorage
export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('sto_token') || sessionStorage.getItem('sto_token') || '')
  const userInfo = ref(JSON.parse(
    localStorage.getItem('sto_user') || sessionStorage.getItem('sto_user') || 'null'
  ))

  const role = computed(() => userInfo.value?.role || '')
  const isLoggedIn = computed(() => Boolean(token.value))
  const isAdmin = computed(() => role.value === 'ADMIN')
  const isStudent = computed(() => role.value === 'STUDENT')
  const displayName = computed(() => userInfo.value?.name || '同学')

  function setLogin(payload, remember = true) {
    // 兼容两种返回：本地 mock 的 { token, userInfo } 与后端的 { token, userId, username, role, realName }
    const info = payload.userInfo || {
      id: payload.userId,
      username: payload.username,
      name: payload.realName || payload.username,
      role: payload.role,
      phone: payload.phone || ''
    }
    const storage = remember ? localStorage : sessionStorage
    clearStorage()

    token.value = payload.token
    userInfo.value = info
    storage.setItem('sto_token', payload.token)
    storage.setItem('sto_user', JSON.stringify(info))
  }

  function logout() {
    token.value = ''
    userInfo.value = null
    clearStorage()
  }

  // 合并账号资料更新，并同步写回登录时使用的存储位置
  function applyProfile(patch) {
    const info = { ...(userInfo.value || {}), ...patch }
    userInfo.value = info
    const storage = localStorage.getItem('sto_token') ? localStorage : sessionStorage
    storage.setItem('sto_user', JSON.stringify(info))
  }

  function clearStorage() {
    localStorage.removeItem('sto_token')
    localStorage.removeItem('sto_user')
    sessionStorage.removeItem('sto_token')
    sessionStorage.removeItem('sto_user')
  }

  return {
    token,
    userInfo,
    role,
    isLoggedIn,
    isAdmin,
    isStudent,
    displayName,
    setLogin,
    applyProfile,
    logout
  }
})
