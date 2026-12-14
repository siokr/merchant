import axios from 'axios'
import { showToast } from 'vant'
import { getToken, clearSession } from './auth'

/**
 * 全局 HTTP 约定（唯一的 axios 默认配置来源）
 *
 * 1) baseURL：后端 Controller 自带 `/api` 前缀，Vite 的 proxy 已转发到 8081。
 * 2) 认证：请求自动带上 `Authorization: Bearer <token>`，不再发送 X-User-Id。
 * 3) 错误：401 统一清理会话并回登录页；其它失败把后端 msg 弹出来
 *    （避免调用方各自 catch 后只能提示「网络错误」）。
 */
axios.defaults.baseURL = '/api'
axios.defaults.timeout = 15000

axios.interceptors.request.use((config) => {
  const token = getToken()
  if (token) {
    config.headers = config.headers || {}
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

let handlingUnauthorized = false

axios.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error?.response?.status
    const msg = error?.response?.data?.msg

    if (status === 401) {
      clearSession()
      if (!handlingUnauthorized) {
        handlingUnauthorized = true
        showToast(msg || '登录已过期，请重新登录')
        // 整页跳转：拦截器里不依赖 router 实例，避免初始化顺序问题
        if (!window.location.pathname.startsWith('/login')) {
          window.location.replace('/login')
        }
      }
    } else if (msg) {
      showToast(msg)
    }

    return Promise.reject(error)
  }
)
