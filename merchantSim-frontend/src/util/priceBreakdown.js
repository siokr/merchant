/**
 * 价格构成的可视化辅助（对应后端 PriceService.buildPriceExplanation 的字段）。
 *
 * 后端所有比例都以「基点」（万分之一）返回，例如 1871 表示 +18.71%；
 * 这里负责换算成百分比、带符号展示，并整理成「为什么是这个价」的明细行。
 */

/** 基点 → 百分比字符串：1871 → '18.71%'，200 → '2%'，-300 → '-3%' */
export function bpToPercent(bp) {
  const n = Number(bp)
  if (!Number.isFinite(n)) return ''
  const pct = (n / 100).toFixed(2).replace(/\.?0+$/, '')
  return `${pct}%`
}

/** 带符号的基点：正数加 +，0 返回 '0%' */
export function signedBp(bp) {
  const n = Number(bp) || 0
  if (n === 0) return '0%'
  return `${n > 0 ? '+' : '-'}${bpToPercent(Math.abs(n))}`
}

/** 倍率/折扣（0.05 这种小数）→ 百分比：-0.05 → '-5%'，0.08 → '+8%' */
export function formatRate(rate) {
  const n = Number(rate) || 0
  if (n === 0) return '0%'
  const pct = Math.abs(n * 100)
  const text = Number.isInteger(pct) ? String(pct) : pct.toFixed(1)
  return `${n > 0 ? '+' : '-'}${text}%`
}

/** ISO 快照时间 → 本地 HH:mm；无法解析返回空串 */
export function formatSnapshotTime(snapshotTime) {
  if (!snapshotTime) return ''
  const d = new Date(snapshotTime)
  if (Number.isNaN(d.getTime())) return ''
  return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`
}

/**
 * 生成明细行。
 * @returns {{key:string,label:string,value:string,hint:string,tone:'up'|'down'|'neutral'}[]}
 */
export function buildPriceBreakdown(goods) {
  const e = goods && goods.priceExplanation
  const rows = []
  if (!e) return rows

  rows.push({
    key: 'base',
    label: '基准买价',
    value: goods.original_buy_price != null ? String(goods.original_buy_price) : '—',
    hint: 'city_goods_price.buy_price，未叠加任何修正',
    tone: 'neutral'
  })

  const scarcity = Number(e.scarcityBasisPoints) || 0
  rows.push({
    key: 'scarcity',
    label: '供给稀缺',
    value: signedBp(scarcity),
    hint: `库存 ${e.supply} / 上限 ${e.maxSupply}`,
    tone: scarcity > 0 ? 'up' : 'neutral'
  })

  const bucket = Number(e.bucketOffsetBasisPoints) || 0
  rows.push({
    key: 'bucket',
    label: '时间桶波动',
    value: signedBp(bucket),
    hint: `每 ${e.bucketMinutes} 分钟一个快照，桶内价格恒定`,
    tone: bucket > 0 ? 'up' : bucket < 0 ? 'down' : 'neutral'
  })

  const specialty = Number(e.specialtyDiscountBasisPoints) || 0
  if (specialty > 0) {
    rows.push({
      key: 'specialty',
      label: '本地特产',
      value: `-${bpToPercent(specialty)}`,
      hint: '本地出产，买入价更低',
      tone: 'down'
    })
  }

  const buyDecay = Number(e.buyDecayBasisPoints) || 0
  if (buyDecay !== 0) {
    rows.push({
      key: 'buyDecay',
      label: '连续买入衰减',
      value: signedBp(buyDecay),
      hint: '同城反复买入同一商品会推高价格',
      tone: buyDecay > 0 ? 'up' : 'down'
    })
  }

  const sellDecay = Number(e.sellDecayBasisPoints) || 0
  if (sellDecay !== 0) {
    rows.push({
      key: 'sellDecay',
      label: '连续卖出衰减',
      value: signedBp(sellDecay),
      hint: '同城反复卖出同一商品会压低回收价',
      tone: sellDecay < 0 ? 'down' : 'up'
    })
  }

  const eventMult = Number(e.eventMultiplier)
  if (Number.isFinite(eventMult) && Math.abs(eventMult - 1) > 1e-9) {
    rows.push({
      key: 'event',
      label: '城市事件',
      value: `×${eventMult.toFixed(2)}`,
      hint: '事件临时改变了该商品的价格',
      tone: eventMult > 1 ? 'up' : 'down'
    })
  }

  return rows
}
