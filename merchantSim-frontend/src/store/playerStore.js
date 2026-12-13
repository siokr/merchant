import { reactive, watch } from 'vue'

const state = reactive({
  id: null,
  username: '',
  avatar: '',
  signature: '',

  money: 1000,
  stamina: 20,
  maxStamina: 20,
  luck: 5,
  charm: 5,
  perception: 5,
  carryingCapacity: 100,

  currentCityId: null,
  currentCityName: '',
  title: '行脚商人',

  partners: [],
  items: [],
  goods: [],

  effectiveCarryingCapacity: 100,
  effectiveCharm: 5,
  effectiveLuck: 5,
  usedCapacity: 0,

  // 属性来源明细
  cargoDetails: [],   // [{sourceName, sourceType, effectValue}]
  tradeDetails: [],
  guardDetails: [],

  // 年度报告与天数系统
  totalDays: 0,
  yearNumber: 1,
  daysUntilSettlement: 360,
  lastSettledYear: 0,      // 客户端记录上一次已弹窗的年份，避免重复弹窗
})

const SAVE_KEY = 'playerState'

// 页面刷新恢复
const saved = localStorage.getItem(SAVE_KEY)
if (saved) {
  try {
    Object.assign(state, JSON.parse(saved))
  } catch (e) {
    console.warn('playerState 解析失败，使用默认值')
  }
}

// 自动持久化
watch(() => ({ ...state }), (val) => {
  localStorage.setItem(SAVE_KEY, JSON.stringify(val))
}, { deep: true })

export const playerStore = state

// 便捷方法
export function syncFromServer(stats) {
  state.money = stats.money
  state.stamina = stats.stamina
  state.maxStamina = stats.maxStamina
  state.luck = stats.luck
  state.charm = stats.charm
  state.perception = stats.perception
  state.carryingCapacity = stats.carryingCapacity
  state.currentCityId = stats.currentCityId
  state.currentCityName = stats.currentCityName
  if (stats.title != null) state.title = stats.title
  state.effectiveCarryingCapacity = stats.effectiveCarryingCapacity
  state.effectiveCharm = stats.effectiveCharm
  state.effectiveLuck = stats.effectiveLuck
  state.usedCapacity = stats.usedCapacity
  // 属性来源明细
  if (stats.cargoDetails != null) state.cargoDetails = stats.cargoDetails
  if (stats.tradeDetails != null) state.tradeDetails = stats.tradeDetails
  if (stats.guardDetails != null) state.guardDetails = stats.guardDetails
  // 天数系统
  if (stats.totalDays != null) state.totalDays = stats.totalDays
  if (stats.yearNumber != null) state.yearNumber = stats.yearNumber
  if (stats.daysUntilSettlement != null) state.daysUntilSettlement = stats.daysUntilSettlement

  // 支持可选地同步数组型数据
  if (stats.goods != null) state.goods = stats.goods
  if (stats.partners != null) state.partners = stats.partners
  if (stats.items != null) state.items = stats.items
}

// 已完成的成就ID集合（用于检测新成就）
let completedAchieveIds = new Set()

/** 刷新并检测新成就，返回新达成的成就名称列表 */
export async function checkNewAchievements(api) {
  try {
    const res = await api.getAchievements()
    if (!res.success) return []
    const list = res.data.achievements || []
    const newOnes = []
    for (const a of list) {
      if (a.completed && !completedAchieveIds.has(a.achieveId)) {
        newOnes.push(a.name)
        completedAchieveIds.add(a.achieveId)
      } else if (a.completed) {
        completedAchieveIds.add(a.achieveId)
      }
    }
    // 更新称号
    if (res.data.title) state.title = res.data.title
    return newOnes
  } catch {
    return []
  }
}

export function clearState() {
  completedAchieveIds.clear()
  localStorage.removeItem(SAVE_KEY)
  Object.keys(state).forEach(k => delete state[k])
}
