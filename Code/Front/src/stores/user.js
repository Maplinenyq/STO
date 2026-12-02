import { defineStore } from 'pinia'
import { computed, ref } from 'vue'

// 登录用户信息：token 与用户资料，落 localStorage 持久化（开题报告：登录用户状态由 Pinia 统一管理）
export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('sto_token') || '')
  const userInfo = ref(JSON.parse(localStorage.getItem('sto_user') || 'null'))

  const role = computed(() => userInfo.value?.role || '')
  const isLoggedIn = computed(() => Boolean(token.value))
  const isAdmin = computed(() => role.value === 'ADMIN')
  const isStudent = computed(() => role.value === 'STUDENT')
  const displayName = computed(() => userInfo.value?.name || '同学')

  function setLogin(data) {
    token.value = data.token
    userInfo.value = data.userInfo
    localStorage.setItem('sto_token', data.token)
    localStorage.setItem('sto_user', JSON.stringify(data.userInfo))
  }

  function logout() {
    token.value = ''
    userInfo.value = null
    localStorage.removeItem('sto_token')
    localStorage.removeItem('sto_user')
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
    logout
  }
})
