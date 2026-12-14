import axios from 'axios'

/**
 * 认证相关接口。
 *
 * 后端在 /api/auth 下提供登录/注册，成功时返回 { token, tokenType, expiresInSeconds, user }。
 * baseURL 与 Authorization 头统一由 util/http.js 配置。
 */

export const loginApi = async (credentials) => {
  const { data } = await axios.post('/auth/login', credentials)
  return data
}

export const registerApi = async (formData) => {
  const { data } = await axios.post('/auth/register', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
  return data
}

/** 校验当前令牌是否仍然有效，并取回最新资料 */
export const fetchMe = async () => {
  const { data } = await axios.get('/auth/me')
  return data
}

/** 上传头像（只能改自己的，后端会校验路径 id 与令牌一致） */
export const updateAvatarApi = async (userId, file) => {
  const formData = new FormData()
  formData.append('file', file)
  const { data } = await axios.post(`/users/${userId}/avatar`, formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
  return data
}

export const getRankApi = async () => {
  const { data } = await axios.get('/users/rank')
  return data
}
