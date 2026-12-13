function toNumber(value) {
  if (value == null || value === '') return null
  const num = Number(value)
  return Number.isFinite(num) ? num : null
}

function roundMoney(value) {
  return Number(value.toFixed(2))
}

export function extractSupplementalTravelAmount(eventDesc) {
  if (!eventDesc) return 0

  const patterns = [
    { regex: /探索奖励:\s*\+(\d+(?:\.\d+)?)/g, sign: 1 },
    { regex: /奖励\+(\d+(?:\.\d+)?)💰/g, sign: 1 },
    { regex: /支付了(\d+(?:\.\d+)?)💰救助费/g, sign: -1 }
  ]

  let total = 0
  for (const { regex, sign } of patterns) {
    for (const match of eventDesc.matchAll(regex)) {
      total += Number(match[1]) * sign
    }
  }

  return total
}

export function getDisplayedTravelProfit(log) {
  const explicitDisplayProfit = toNumber(log?.displayProfit)
  if (explicitDisplayProfit != null) return roundMoney(explicitDisplayProfit)

  const baseProfit = toNumber(log?.profit)
  if (baseProfit == null) return null
  return roundMoney(baseProfit + extractSupplementalTravelAmount(log?.eventDesc || ''))
}
