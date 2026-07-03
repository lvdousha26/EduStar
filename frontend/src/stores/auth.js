import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import request from '@/shared/utils/request'
import { getAccessToken, getRefreshToken, setAccessToken, setRefreshToken, clearAuth, ROLES, TEACHER_ROLES } from '@/shared/utils/auth'

export const useAuthStore = defineStore('auth', () => {
  const user = ref(null)
  const roles = ref([])
  const menus = ref([])
  const buttons = ref([])
  const dataScope = ref(null)

  const isLoggedIn = computed(() => !!getAccessToken())
  const isTeacher = computed(() => roles.value.some((r) => TEACHER_ROLES.includes(r.roleCode)))
  const isStudent = computed(() => roles.value.some((r) => r.roleCode === ROLES.STUDENT))

  function parseJwt(token) {
    try {
      const base64Url = token.split('.')[1]
      const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/')
      return JSON.parse(atob(base64))
    } catch {
      return {}
    }
  }

  async function login(credentials) {
    const res = await request.post('/auth/login', credentials)
    setAccessToken(res.data.accessToken)
    setRefreshToken(res.data.refreshToken)
    // 从JWT中解析用户信息
    const payload = parseJwt(res.data.accessToken)
    user.value = {
      userId: payload.userId,
      userName: payload.sub,
      realName: payload.realName,
    }
    roles.value = payload.roleName ? [{ roleCode: payload.roleName }] : []
    return res
  }

  async function logout() {
    try {
      await request.post('/auth/logout')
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
    if (import.meta.env.DEV && getAccessToken() === 'dev-mock-token') {
      user.value = { id: 1, username: 'devadmin', realName: '开发管理员', email: 'dev@test.com' }
      roles.value = [{ roleCode: 'ADMIN' }, { roleCode: 'TEACHER' }, { roleCode: 'STUDENT' }]
      return { data: user.value }
    }
    const res = await request.get('/auth/me')
    const info = res.data
    user.value = {
      userId: info.userId,
      userName: info.userName,
      realName: info.realName,
    }
    roles.value = info.roleName ? [{ roleCode: info.roleName }] : []
    return res
  }

  async function fetchPermissions() {
    if (import.meta.env.DEV && getAccessToken() === 'dev-mock-token') {
      menus.value = []
      buttons.value = ['*']
      dataScope.value = null
      return { data: { menus: [], buttons: ['*'] } }
    }
    const res = await request.get('/auth/permissions')
    menus.value = res.data?.menus || []
    buttons.value = res.data?.buttons || []
    dataScope.value = res.data?.dataScope || null
    return res
  }

  async function sendVerifyCode(email, purpose = 'REGISTER') {
    return await request.post('/auth/send-verify-code', { email, purpose })
  }

  async function register(data) {
    return await request.post('/auth/register', data)
  }

  async function refreshAccessToken() {
    const refreshToken = getRefreshToken()
    if (!refreshToken) throw new Error('无刷新令牌')
    const res = await request.post('/auth/refresh', { refreshToken })
    setAccessToken(res.data.accessToken)
    setRefreshToken(res.data.refreshToken)
    return res
  }

  return {
    user,
    roles,
    menus,
    buttons,
    dataScope,
    isLoggedIn,
    isTeacher,
    isStudent,
    login,
    logout,
    fetchUserInfo,
    fetchPermissions,
    sendVerifyCode,
    register,
    refreshAccessToken,
  }
})
