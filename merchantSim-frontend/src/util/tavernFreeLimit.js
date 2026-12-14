const SOURCE_LABEL = {
  free: '免费打听',
  paid: '付费打听',
  deep: '深度打听',
}

export function getSourceLabel(sourceType) {
  return SOURCE_LABEL[sourceType] || sourceType || '商队'
}

export function getFreeLimitText(remaining, limit) {
  if (remaining == null || remaining < 0 || limit == null) return ''
  if (remaining > 0) return `今日剩余免费 ${remaining}/${limit} 次`
  return `免费次数已用尽，接下来花费 10 金`
}

export function formatExpiresAt(expiresAt) {
  if (!expiresAt) return ''
  try {
    const d = new Date(expiresAt)
    if (isNaN(d.getTime())) return ''
    return d.toLocaleString('zh-CN', {
      year: 'numeric',
      month: '2-digit',
      day: '2-digit',
      hour: '2-digit',
      minute: '2-digit',
    })
  } catch {
    return ''
  }
}

export function formatExpiresIn(minutes) {
  if (minutes == null || minutes <= 0) return ''
  return `${minutes}分钟后过期`
}

/**
 * 情报来源徽标文案。
 *
 * 注意：不要展示后端内部的情报批次 UUID——那是实现细节，玩家看到只会困惑
 * （见 ROADMAP C11）。
 */
export function formatSourceMeta(sourceType, expiresAt, expiresInMinutes) {
  const source = getSourceLabel(sourceType)
  const parts = [source]
  const expiry = expiresInMinutes
    ? formatExpiresIn(expiresInMinutes)
    : formatExpiresAt(expiresAt)
  if (expiry) parts.push(`过期:${expiry}`)
  return parts.join('  |  ')
}
