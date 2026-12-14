/**
 * 价格构成与情报来源的展示映射。
 *
 * 注意：稀缺度与事件类型由后端以英文枚举返回（HIGH / famine ...），
 * 这里负责翻译成玩家看得懂的中文。早期版本比较的是中文「紧缺/充足」，
 * 导致标签永远不显示（见 ROADMAP F7）。
 */

const SCARCITY_TAGS = {
  HIGH: { type: 'scarce', label: '紧缺' },
  MEDIUM: { type: 'scarce', label: '偏紧' },
  LOW: { type: 'ample', label: '充足' },
  // 兼容旧版本可能返回的中文值
  紧缺: { type: 'scarce', label: '紧缺' },
  偏紧: { type: 'scarce', label: '偏紧' },
  充足: { type: 'ample', label: '充足' }
}

const EVENT_LABELS = {
  festival: '节日庆典',
  famine: '欠收',
  blockade: '商路封锁',
  boom: '经济繁荣',
  bandit_raid: '山贼袭扰',
  overflow: '商品过剩'
}

const EVENT_ICONS = {
  festival: 'sparkles',
  famine: 'sprout',
  blockade: 'alert-triangle',
  boom: 'zap',
  bandit_raid: 'sword',
  overflow: 'truck',
  // 兼容历史中文类型
  丰收: 'sprout',
  灾害: 'alert-triangle',
  节日: 'sparkles',
  战乱: 'sword',
  天气: 'cloud-rain',
  商队: 'truck',
  突发: 'zap'
}

/** 事件类型代码 → 中文名称；未知代码原样返回 */
export function eventTypeLabel(type) {
  if (!type) return ''
  return EVENT_LABELS[type] || type
}

/** 事件类型 → lucide 图标名（由调用方映射到具体组件） */
export function eventIconName(eventType) {
  return EVENT_ICONS[eventType] || 'alert-triangle'
}

function extractCityEventLabel(cityEvent) {
  if (!cityEvent) return null
  if (typeof cityEvent === 'string') return cityEvent
  return cityEvent.type || cityEvent.desc || cityEvent.eventType || null
}

export function getPriceReasonTags(goods) {
  const tags = []
  if (goods.isSpecialty) tags.push({ type: 'specialty', label: '特产' })

  const scarcity = SCARCITY_TAGS[goods.priceExplanation?.scarcityLevel]
  if (scarcity) tags.push({ ...scarcity })

  const eventLabel = eventTypeLabel(extractCityEventLabel(goods.cityEvent))
  if (eventLabel && !goods.isSpecialty) {
    tags.push({ type: 'event', label: eventLabel })
  }
  return tags
}

export function getSourceTypeLabel(sourceType) {
  const map = {
    free: '免费打听',
    deep: '深度探价',
    gossip: '流言',
    route: '商路消息'
  }
  return map[sourceType] || sourceType
}

export function getReliabilityLabel(reliability) {
  return reliability === 'exact' ? '精准' : '预估'
}
