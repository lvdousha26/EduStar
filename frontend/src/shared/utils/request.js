import axios from 'axios'
import { getAccessToken, getRefreshToken, setAccessToken, setRefreshToken, clearAuth, isAdminPath } from './auth'
import { ElMessage } from 'element-plus'

const request = axios.create({
  baseURL: '/api',
  timeout: 30000,
  headers: { 'Content-Type': 'application/json' },
})

let isRefreshing = false
let refreshQueue = []

function resolveRefreshQueue(token) {
  refreshQueue.forEach(({ resolve }) => resolve(token))
  refreshQueue = []
}

function rejectRefreshQueue(error) {
  refreshQueue.forEach(({ reject }) => reject(error))
  refreshQueue = []
}

request.interceptors.request.use(
  (config) => {
    const token = getAccessToken()
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    // FormData 上传时删除 Content-Type，让浏览器自动设置 boundary
    if (config.data instanceof FormData) {
      delete config.headers['Content-Type']
    }
    return config
  },
  (error) => Promise.reject(error),
)

request.interceptors.response.use(
  (response) => {
    const { data } = response
    if (data.code !== 200) {
      if (!response.config.silent) {
        ElMessage.error(data.message || '请求失败')
      }
      return Promise.reject(new Error(data.message || '请求失败'))
    }
    return data
  },
  async (error) => {
    const { config, response } = error
    const status = response?.status
    const silent = config?.silent

    if (status === 401 && !config.url?.includes('/auth/refresh')) {
      const refreshToken = getRefreshToken()
      if (refreshToken && !config._retry) {
        config._retry = true

        if (isRefreshing) {
          return new Promise((resolve, reject) => {
            refreshQueue.push({ resolve, reject })
          }).then((token) => {
            config.headers.Authorization = `Bearer ${token}`
            return request(config)
          })
        }

        isRefreshing = true
        try {
          const res = await request.post('/auth/refresh', { refreshToken })
          setAccessToken(res.data.accessToken)
          setRefreshToken(res.data.refreshToken)
          resolveRefreshQueue(res.data.accessToken)
          config.headers.Authorization = `Bearer ${res.data.accessToken}`
          return request(config)
        } catch {
          rejectRefreshQueue(new Error('刷新失败'))
          clearAuth()
          const isAdmin = isAdminPath(window.location.pathname)
          window.location.href = isAdmin ? '/admin/login' : '/student/login'
          return Promise.reject(error)
        } finally {
          isRefreshing = false
        }
      }

      clearAuth()
      const isAdmin = isAdminPath(window.location.pathname)
      window.location.href = isAdmin ? '/admin/login' : '/student/login'
    } else if (!silent) {
      if (status === 403) {
        ElMessage.error('无权限访问')
      } else if (status === 500) {
        ElMessage.error('服务器异常，请稍后重试')
      }
    }
    return Promise.reject(error)
  },
)

export default request
