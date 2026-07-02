import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import request from '@/shared/utils/request'
import { getAccessToken, setAccessToken, setRefreshToken, clearAuth } from '@/shared/utils/auth'

export const useAuthStore = defineStore('auth', () => {
  const user = ref(null)
  const roles = ref([])
  const menus = ref([])
  const buttons = ref([])
  const dataScope = ref(null)

  const isLoggedIn = computed(() => !!getAccessToken())
  const isAdmin = computed(() => roles.value.some((r) => ['ADMIN', 'TEACHER'].includes(r.roleCode)))
  const isStudent = computed(() => roles.value.some((r) => r.roleCode === 'STUDENT'))

  async function login(credentials, loginType = 'student') {
    const url = loginType === 'admin' ? '/api/auth/admin/login' : '/api/auth/student/login'
    const res = await request.post(url, credentials)
    setAccessToken(res.data.accessToken)
    setRefreshToken(res.data.refreshToken)
    user.value = res.data.userInfo
    roles.value = res.data.userInfo?.roles || []
    return res
  }

  async function logout() {
    try {
      await request.post('/api/auth/logout')
    } finally {
      clearAuth()
      user.value = null
      roles.value = []
      menus.value = []
      buttons.value = []
      dataScope.value = null
    }
  }

  async function fetchUserInfo() {
    const res = await request.get('/api/auth/me')
    user.value = res.data
    roles.value = res.data?.roles || []
    return res
  }

  async function fetchPermissions() {
    const res = await request.get('/api/auth/permissions')
    menus.value = res.data?.menus || []
    buttons.value = res.data?.buttons || []
    dataScope.value = res.data?.dataScope || null
    return res
  }

  return {
    user,
    roles,
    menus,
    buttons,
    dataScope,
    isLoggedIn,
    isAdmin,
    isStudent,
    login,
    logout,
    fetchUserInfo,
    fetchPermissions,
  }
})
