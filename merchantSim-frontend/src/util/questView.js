/**
 * 委托任务的展示辅助函数。
 *
 * 后端 /quest/my 返回的是 JdbcTemplate 查出来的行（snake_case 列名 + 一个驼峰 toCityName），
 * /quest/available 返回的则是驼峰字段。这里统一归一成前端使用的形状，
 * 避免每个组件都去猜字段名。
 */

function pick(row, snake, camel) {
  if (row[snake] !== undefined && row[snake] !== null) return row[snake]
  return row[camel]
}

/** 把 /quest/my 的一行归一成展示模型；/quest/available 的同名字段也能吃 */
export function normalizeQuest(row) {
  if (!row) return null
  const goodsName = pick(row, 'goods_name', 'goodsName') || ''
  const requiredQty = Number(pick(row, 'required_qty', 'requiredQty') ?? 0)
  const toCityName = row.toCityName || pick(row, 'to_city_name', 'toCityName') || ''
  return {
    id: row.id ?? row.questTemplateId ?? null,
    templateId: row.questTemplateId ?? null,
    title: row.title || `${goodsName} 委托`,
    description: row.description || '',
    goodsName,
    requiredQty,
    reward: Number(pick(row, 'bonus_reward', 'bonusReward') ?? row.rewardMoney ?? 0),
    rewardReputation: Number(pick(row, 'reward_reputation', 'rewardReputation') ?? 0),
    difficulty: Number(row.difficulty ?? 1),
    timeLimitMin: pick(row, 'time_limit_min', 'timeLimitMin') ?? null,
    toCityName,
    expiresAt: pick(row, 'expires_at', 'expiresAt') || null,
    canAccept: row.canAccept !== undefined ? !!row.canAccept : true,
  }
}

/** 距离过期还有多少分钟（向上取整，最小 0）；无法解析返回 null */
export function remainingMinutes(expiresAt, nowMs = Date.now()) {
  if (!expiresAt) return null
  const t = new Date(expiresAt).getTime()
  if (Number.isNaN(t)) return null
  return Math.max(0, Math.ceil((t - nowMs) / 60000))
}

/** 把剩余分钟格式化成中文提示 */
export function formatRemaining(minutes) {
  if (minutes == null) return ''
  if (minutes <= 0) return '已过期'
  if (minutes < 60) return `${minutes} 分钟后过期`
  const h = Math.floor(minutes / 60)
  const m = minutes % 60
  return m ? `${h} 小时 ${m} 分钟后过期` : `${h} 小时后过期`
}

/** 难度星级：★ ☆ 最多 3 颗 */
export function difficultyStars(difficulty) {
  const n = Math.max(1, Math.min(3, Number(difficulty) || 1))
  return '★'.repeat(n) + '☆'.repeat(3 - n)
}

/** 商路页顶部的一行摘要：`大米 ×20 → 洛阳` */
export function questSummary(quest) {
  if (!quest) return ''
  return `${quest.goodsName} ×${quest.requiredQty} → ${quest.toCityName}`
}
