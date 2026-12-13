import axios from 'axios'

// 基础配置（baseURL / 超时 / 错误提示）统一在 ./http.js 中设置，并在 main.js 中引入。

// 1. 登录
export const loginApi = async (user) => {
  const { data: res } = await axios.post('/users/login', user)
  return res
}

// 2. 注册
export const registerApi = async (formData) => {
  const { data: res } = await axios({
    url: '/users',
    method: 'post',
    data: formData,
    headers: { 'Content-Type': 'multipart/form-data' }
  })
  return res
}

// 3. 单独更新头像 (用于个人主页)
export const updateAvatarApi = async (userId, file) => {
  const formData = new FormData();
  formData.append('file', file);

  const { data: res } = await axios.post(`/users/${userId}/avatar`, formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  });
  return res;
}

// 添加获取排行榜的接口
export const getRankApi = async () => {
  const { data: res } = await axios.get('/users/rank');
  return res;
}

// 旧版游戏接口已废弃，新接口请使用 ./api.js
// travelApi, restApi, buyCargoApi, getLogsApi, getUserStatusApi 已删除
