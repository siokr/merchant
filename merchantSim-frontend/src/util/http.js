import axios from 'axios'
import { showToast } from 'vant'

/**
 * 全局 HTTP 约定（唯一的 axios 默认配置来源）
 *
 * 1) baseURL：后端 Controller 自带 `/api` 前缀，Vite 的 proxy 已转发到 8081。
 * 2) 错误提示：参数校验失败等服务端主动拒绝的请求会返回
 *    HTTP 4xx + `{ success:false, msg:"具体原因" }`，
 *    这里统一弹出 msg，避免调用方各自 try/catch 后只能提示「网络错误」。
 */
axios.defaults.baseURL = '/api'
axios.defaults.timeout = 15000

axios.interceptors.response.use(
  (response) => response,
  (error) => {
    const msg = error?.response?.data?.msg
    if (msg) {
      showToast(msg)
    }
    return Promise.reject(error)
  }
)
