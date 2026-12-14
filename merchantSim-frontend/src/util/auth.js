/**
 * 登录会话的本地存储。
 *
 * 只存「令牌 + 精简后的用户信息」，不再像整改前那样把登录接口返回的整个实体
 * （含 BCrypt 密码哈希）塞进 localStorage。
 */

const TOKEN_KEY = 'auth_token'
const USER_KEY = 'auth_user'

export function getToken() {
  return localStorage.getItem(TOKEN_KEY) || ''
}

export function getUser() {
  try {
    return JSON.parse(localStorage.getItem(USER_KEY) || 'null')
  } catch {
    return null
  }
}

/** 保存登录响应（后端返回 { token, tokenType, expiresInSeconds, user }） */
export function setSession(payload) {
  if (!payload || !payload.token) return false
  localStorage.setItem(TOKEN_KEY, payload.token)
  localStorage.setItem(USER_KEY, JSON.stringify(payload.user || {}))
  // 清理整改前遗留的会话键（当时存的是含密码哈希的整个实体）
  localStorage.removeItem('user')
  return true
}

/** 清理会话，同时清掉旧版本遗留的 localStorage 键 */
export function clearSession() {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
  localStorage.removeItem('user')
}

export function isLoggedIn() {
  return !!getToken()
}
