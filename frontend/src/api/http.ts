import axios from 'axios'
import { ElMessage } from 'element-plus'

const TOKEN_KEY = 'lifeos_token'

export const http = axios.create({
  baseURL: '/api/v1',
  timeout: 15000
})

http.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => {
    if (response.config.responseType === 'blob') {
      return response.data
    }
    const payload = response.data
    if (payload && typeof payload.code === 'number' && payload.code !== 200) {
      ElMessage.error(payload.message || '请求失败')
      return Promise.reject(new Error(payload.message || '请求失败'))
    }
    return payload.data
  },
  (error) => {
    const status = error.response?.status
    const reqUrl = String(error.config?.url || '')
    const isAuthSubmit = reqUrl.includes('/auth/login') || reqUrl.includes('/auth/register')
    const msg = error.response?.data?.message || (error.response ? '请求失败，请稍后重试' : '网络连接失败，请检查后端服务是否已启动')
    if (status === 401 && !isAuthSubmit) {
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem('lifeos_user')
      if (!window.location.pathname.startsWith('/login') && !window.location.pathname.startsWith('/register')) {
        ElMessage.warning('登录状态已失效，请重新登录')
        window.location.href = '/login'
      } else {
        ElMessage.error(msg)
      }
    } else {
      ElMessage.error(msg)
    }
    return Promise.reject(error)
  }
)

export function getErrorMessage(error: unknown, fallback = '操作失败，请稍后重试'): string {
  const err = error as { response?: { data?: { message?: string } }; message?: string }
  return err?.response?.data?.message || err?.message || fallback
}

export { TOKEN_KEY }
