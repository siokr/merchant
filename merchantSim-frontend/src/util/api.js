import axios from 'axios'

// 基础配置（baseURL / 超时 / 错误提示）统一在 ./http.js 中设置，并在 main.js 中引入。

function userId() {
  // 优先从 playerState 取
  const saved = localStorage.getItem('playerState')
  if (saved) {
    try { const id = JSON.parse(saved).id; if (id) return id } catch { }
  }
  // fallback 到 user
  const user = localStorage.getItem('user')
  if (user) {
    try { const id = JSON.parse(user).id; if (id) return id } catch { }
  }
  return ''
}

const headers = () => ({ 'X-User-Id': userId() })

// ===== 商品/购物 =====
export const getShopGoods = () =>
  axios.get('/shop', { headers: headers() }).then(r => r.data)

export const buyGoods = (goodsId, quantity) =>
  axios.post('/shop/buy', { goodsId, quantity }, { headers: headers() }).then(r => r.data)

export const sellGoods = (playerGoodsId, quantity) =>
  axios.post('/shop/sell', { playerGoodsId, quantity }, { headers: headers() }).then(r => r.data)

export const getMyGoods = () =>
  axios.get('/shop/goods/my', { headers: headers() }).then(r => r.data)

// ===== 旅行 =====
export const getRoutes = () =>
  axios.get('/routes', { headers: headers() }).then(r => r.data)

export const doTravel = (routeId) =>
  axios.post('/travel', { routeId }, { headers: headers() }).then(r => r.data)

export const doTravelChoose = (logId, choice) =>
  axios.post('/travel/choose', { logId, choice }, { headers: headers() }).then(r => r.data)

export const getTravelLogs = () =>
  axios.get('/travel/logs', { headers: headers() }).then(r => r.data)

export const getPlayerStatus = () =>
  axios.get('/game/status', { headers: headers() }).then(r => r.data)

export const doRest = (type) =>
  axios.post('/game/rest', type ? { type } : null, { headers: headers() }).then(r => r.data)

// ===== 伙伴 =====
export const getPartners = () =>
  axios.get('/partner', { headers: headers() }).then(r => r.data)

export const hirePartner = (partnerType, partnerName, effectType, effectValue) =>
  axios.post('/partner/hire', { partnerType, partnerName, effectType, effectValue },
    { headers: headers() }).then(r => r.data)

export const replacePartner = (slotIndex, partnerType, partnerName, effectType, effectValue) =>
  axios.post('/partner/replace', { slotIndex, partnerType, partnerName, effectType, effectValue },
    { headers: headers() }).then(r => r.data)

export const dismissPartner = (partnerId) =>
  axios.post('/partner/dismiss', { partnerId }, { headers: headers() }).then(r => r.data)

// ===== 道具 =====
export const getItems = () =>
  axios.get('/item', { headers: headers() }).then(r => r.data)

export const useItem = (itemId, quantity) =>
  axios.post('/item/use', { itemId, quantity }, { headers: headers() }).then(r => r.data)

export const discardItem = (itemId, quantity) =>
  axios.post('/item/discard', { itemId, quantity }, { headers: headers() }).then(r => r.data)

// ===== 通用(保留原接口兼容) =====
export { loginApi, registerApi, updateAvatarApi, getRankApi } from './request.js'

// ===== 市场情报 =====
export const getMarketIntel = () =>
  axios.get('/market/intel', { headers: headers() }).then(r => r.data)

// ===== 成就系统 =====
export const getAchievements = () =>
  axios.get('/achieve', { headers: headers() }).then(r => r.data)

// ===== 排行榜增强 =====
export const getRankByType = (type) =>
  axios.get('/users/rank/' + type, { headers: headers() }).then(r => r.data)

// ===== 酒馆系统 =====
export const inquireTavernPrice = () =>
  axios.post('/tavern/inquire-price', {}, { headers: headers() }).then(r => r.data)

export const inquireTavernPriceDeep = (targetCityId) =>
  axios.post('/tavern/inquire-price-deep', { targetCityId }, { headers: headers() }).then(r => r.data)

export const inquireTavernRoute = () =>
  axios.post('/tavern/inquire-route', {}, { headers: headers() }).then(r => r.data)

export const getTavernGossip = () =>
  axios.get('/tavern/gossip', { headers: headers() }).then(r => r.data)

export const hireGuard = () =>
  axios.post('/tavern/hire-guard', {}, { headers: headers() }).then(r => r.data)

export const buyTavernItem = () =>
  axios.post('/tavern/buy-item', {}, { headers: headers() }).then(r => r.data)

// ===== 年度报告与PVP排行榜 =====
export const getLatestReport = () =>
  axios.get('/report/latest', { headers: headers() }).then(r => r.data)

export const getMyReports = () =>
  axios.get('/report/my', { headers: headers() }).then(r => r.data)

export const getReportByYear = (yearNumber) =>
  axios.get('/report/my/' + yearNumber, { headers: headers() }).then(r => r.data)

export const getRanking = (year) =>
  axios.get('/ranking', { params: year ? { year } : {}, headers: headers() }).then(r => r.data)

export const getHallOfFame = () =>
  axios.get('/ranking/hall-of-fame', { headers: headers() }).then(r => r.data)

export const getRankingYears = () =>
  axios.get('/ranking/years', { headers: headers() }).then(r => r.data)
