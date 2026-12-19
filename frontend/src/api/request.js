import axios from 'axios'
import router from '../router'
import { toast } from '../utils/toast'

const TOKEN_KEY = 'adap_token'

export function getToken() {
  return localStorage.getItem(TOKEN_KEY) || ''
}

export function setToken(token) {
  localStorage.setItem(TOKEN_KEY, token)
}

export function clearToken() {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem('adap_user')
}

export function getUser() {
  try {
    return JSON.parse(localStorage.getItem('adap_user') || 'null')
  } catch (e) {
    return null
  }
}

export function setUser(user) {
  localStorage.setItem('adap_user', JSON.stringify(user))
}

const service = axios.create({
  baseURL: '/api',
  timeout: 60000
})

service.interceptors.request.use((config) => {
  const token = getToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

service.interceptors.response.use(
  (response) => {
    const body = response.data
    // 后端统一结构：{ code, msg, data }
    if (body && typeof body.code === 'number' && body.code !== 0) {
      if (body.code === 401) {
        clearToken()
        if (router.currentRoute.value.name !== 'login') {
          router.push({ name: 'login', query: { redirect: router.currentRoute.value.fullPath } })
        }
      }
      // 静默标记：上传等场景由页面自行展示错误
      if (!response.config.silent) {
        toast(body.msg || '请求失败')
      }
      return Promise.reject(new Error(body.msg || '请求失败'))
    }
    return body.data
  },
  (error) => {
    const message = error.code === 'ECONNABORTED'
      ? '请求超时，请检查检测服务是否正常'
      : (error.response ? `服务异常（${error.response.status}）` : '网络异常，请确认后端已启动')
    if (!error.config || !error.config.silent) {
      toast(message)
    }
    return Promise.reject(new Error(message))
  }
)

export default service
