import axios from 'axios'
import { clearAuthStorage, getToken } from './auth'

const service = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '',
  timeout: 15000,
})

service.interceptors.request.use((config) => {
  const token = getToken()
  if (token) {
    config.headers = config.headers || {}
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

function isLoginRequest(config) {
  return typeof config?.url === 'string' && config.url.includes('/api/auth/login')
}

function isUnauthorized(status, payload) {
  return status === 401 || Number(payload?.code) === 1002
}

function expireSession(config) {
  // 登录接口的 401 表示学号或密码错误，由登录页展示，不触发“登录过期”退出。
  if (isLoginRequest(config)) {
    return
  }
  clearAuthStorage()
  window.dispatchEvent(new CustomEvent('auth:unauthorized'))
}

function toApiError(payload, fallbackMessage, code, status) {
  const error = new Error(payload?.message || fallbackMessage)
  error.code = payload?.code ?? code
  error.status = status
  return error
}

service.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && typeof body === 'object' && Number(body.code) === 1002) {
      expireSession(response.config)
      return Promise.reject(toApiError(body, '登录已过期，请重新登录', 1002, response.status))
    }
    if (body && typeof body === 'object' && typeof body.code === 'number' && body.code !== 0) {
      return Promise.reject(toApiError(body, '请求失败', body.code, response.status))
    }
    return body
  },
  (error) => {
    const status = error.response?.status
    const body = error.response?.data
    if (isUnauthorized(status, body)) {
      const loginRequest = isLoginRequest(error.config)
      if (!loginRequest) {
        expireSession(error.config)
      }
      return Promise.reject(
        toApiError(
          body,
          loginRequest ? '学号或密码错误' : '登录已过期，请重新登录',
          loginRequest ? 40101 : 1002,
          status,
        ),
      )
    }
    const fallback = status ? `请求失败（HTTP ${status}）` : '网络异常，请稍后重试'
    return Promise.reject(toApiError(body, fallback, status, status))
  },
)

export default service
