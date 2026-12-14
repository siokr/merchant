import axios from 'axios'

/**
 * 业务接口封装。
 *
 * 认证由 util/http.js 的请求拦截器统一附加 Authorization 头，
 * 因此这里不再需要每个调用都拼 header（整改前是 32 处重复的 X-User-Id）。
 */

// ===== 商品/购物 =====
export const getShopGoods = () =>
  axios.get('/shop').then(r => r.data)

export const buyGoods = (goodsId, quantity) =>
  axios.post('/shop/buy', { goodsId, quantity }).then(r => r.data)

export const sellGoods = (playerGoodsId, quantity) =>
  axios.post('/shop/sell', { playerGoodsId, quantity }).then(r => r.data)

export const getMyGoods = () =>
  axios.get('/shop/goods/my').then(r => r.data)

// ===== 旅行 =====
export const getRoutes = () =>
  axios.get('/routes').then(r => r.data)

export const doTravel = (routeId) =>
  axios.post('/travel', { routeId }).then(r => r.data)

export const doTravelChoose = (logId, choice) =>
  axios.post('/travel/choose', { logId, choice }).then(r => r.data)

export const getTravelLogs = () =>
  axios.get('/travel/logs').then(r => r.data)

export const getPlayerStatus = () =>
  axios.get('/game/status').then(r => r.data)

export const doRest = (type) =>
  axios.post('/game/rest', type ? { type } : null).then(r => r.data)

// ===== 伙伴 =====
export const getPartners = () =>
  axios.get('/partner').then(r => r.data)

export const dismissPartner = (partnerId) =>
  axios.post('/partner/dismiss', { partnerId }).then(r => r.data)

// ===== 道具 =====
export const getItems = () =>
  axios.get('/item').then(r => r.data)

export const useItem = (itemId, quantity) =>
  axios.post('/item/use', { itemId, quantity }).then(r => r.data)

export const discardItem = (itemId, quantity) =>
  axios.post('/item/discard', { itemId, quantity }).then(r => r.data)

// ===== 认证与通用（实现在 request.js） =====
export { loginApi, registerApi, fetchMe, updateAvatarApi, getRankApi } from './request.js'

// ===== 市场情报 =====
export const getMarketIntel = () =>
  axios.get('/market/intel').then(r => r.data)

// ===== 成就系统 =====
export const getAchievements = () =>
  axios.get('/achieve').then(r => r.data)

// ===== 委托任务 =====
export const getAvailableQuests = () =>
  axios.get('/quest/available').then(r => r.data)

export const acceptQuest = (questTemplateId) =>
  axios.post('/quest/accept', { questTemplateId }).then(r => r.data)

export const getMyQuests = () =>
  axios.get('/quest/my').then(r => r.data)

export const abandonQuest = (questId) =>
  axios.post('/quest/abandon', { questId }).then(r => r.data)

// ===== 城市声望 =====
export const getReputation = () =>
  axios.get('/users/reputation').then(r => r.data)

// ===== 排行榜增强 =====
export const getRankByType = (type) =>
  axios.get('/users/rank/' + type).then(r => r.data)

// ===== 酒馆系统 =====
export const inquireTavernPrice = () =>
  axios.post('/tavern/inquire-price', {}).then(r => r.data)

export const inquireTavernPriceDeep = (targetCityId) =>
  axios.post('/tavern/inquire-price-deep', { targetCityId }).then(r => r.data)

export const inquireTavernRoute = () =>
  axios.post('/tavern/inquire-route', {}).then(r => r.data)

export const getTavernGossip = () =>
  axios.get('/tavern/gossip').then(r => r.data)

export const hireGuard = () =>
  axios.post('/tavern/hire-guard', {}).then(r => r.data)

export const buyTavernItem = () =>
  axios.post('/tavern/buy-item', {}).then(r => r.data)

// ===== 年度报告与排行榜 =====
export const getLatestReport = () =>
  axios.get('/report/latest').then(r => r.data)

export const getMyReports = () =>
  axios.get('/report/my').then(r => r.data)

export const getReportByYear = (yearNumber) =>
  axios.get('/report/my/' + yearNumber).then(r => r.data)

export const getRanking = (year) =>
  axios.get('/ranking', { params: year ? { year } : {} }).then(r => r.data)

export const getHallOfFame = () =>
  axios.get('/ranking/hall-of-fame').then(r => r.data)

export const getRankingYears = () =>
  axios.get('/ranking/years').then(r => r.data)
