function extractCityEventLabel(cityEvent) {
  if (!cityEvent) return null
  if (typeof cityEvent === 'string') return cityEvent
  return cityEvent.type || cityEvent.desc || cityEvent.eventType || null
}

export function getPriceReasonTags(goods) {
  const tags = []
  if (goods.isSpecialty) tags.push({ type: 'specialty', label: '特产' })
  const scarcityLevel = goods.priceExplanation?.scarcityLevel
  if (scarcityLevel === '紧缺') tags.push({ type: 'scarce', label: '紧缺' })
  else if (scarcityLevel === '充足') tags.push({ type: 'ample', label: '充足' })
  const eventLabel = extractCityEventLabel(goods.cityEvent)
  if (eventLabel && !goods.isSpecialty) tags.push({ type: 'event', label: eventLabel })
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

export function eventIconName(eventType) {
  const map = {
    丰收: 'sprout',
    灾害: 'alert-triangle',
    节日: 'sparkles',
    战乱: 'sword',
    天气: 'cloud-rain',
    商队: 'truck',
    突发: 'zap'
  }
  return map[eventType] || 'alert-triangle'
}
