import test from 'node:test'
import assert from 'node:assert/strict'

import {
  bpToPercent,
  signedBp,
  formatRate,
  formatSnapshotTime,
  buildPriceBreakdown,
} from './priceBreakdown.js'

test('bpToPercent: 基点换算', () => {
  assert.equal(bpToPercent(1871), '18.71%')
  assert.equal(bpToPercent(200), '2%')
  assert.equal(bpToPercent(2500), '25%')
  assert.equal(bpToPercent(0), '0%')
  assert.equal(bpToPercent(-300), '-3%')
  assert.equal(bpToPercent('abc'), '')
})

test('signedBp: 带符号', () => {
  assert.equal(signedBp(200), '+2%')
  assert.equal(signedBp(-300), '-3%')
  assert.equal(signedBp(0), '0%')
  assert.equal(signedBp(undefined), '0%')
})

test('formatRate: 折扣与加成', () => {
  assert.equal(formatRate(-0.05), '-5%')
  assert.equal(formatRate(0.08), '+8%')
  assert.equal(formatRate(0), '0%')
  assert.equal(formatRate(-0.035), '-3.5%')
  assert.equal(formatRate('0.03'), '+3%')
})

test('formatSnapshotTime: 输出 HH:mm，非法输入返回空串', () => {
  const iso = new Date(2026, 11, 15, 9, 5).toISOString()
  assert.equal(formatSnapshotTime(iso), '09:05')
  assert.equal(formatSnapshotTime(''), '')
  assert.equal(formatSnapshotTime(null), '')
  assert.equal(formatSnapshotTime('not-a-date'), '')
})

test('buildPriceBreakdown: 没有 priceExplanation 时返回空数组', () => {
  assert.deepEqual(buildPriceBreakdown({}), [])
  assert.deepEqual(buildPriceBreakdown(null), [])
})

test('buildPriceBreakdown: 完整字段展开为明细行', () => {
  const goods = {
    original_buy_price: '100.00',
    priceExplanation: {
      scarcityBasisPoints: 1800,
      supply: 10,
      maxSupply: 100,
      bucketOffsetBasisPoints: -230,
      bucketMinutes: 5,
      specialtyDiscountBasisPoints: 2500,
      buyDecayBasisPoints: 200,
      sellDecayBasisPoints: -300,
      eventMultiplier: 1.21,
      snapshotTime: '2026-12-15T01:00:00Z',
    },
  }
  const rows = buildPriceBreakdown(goods)
  const byKey = Object.fromEntries(rows.map(r => [r.key, r]))

  assert.equal(byKey.base.value, '100.00')
  assert.equal(byKey.scarcity.value, '+18%')
  assert.equal(byKey.scarcity.hint, '库存 10 / 上限 100')
  assert.equal(byKey.scarcity.tone, 'up')
  assert.equal(byKey.bucket.value, '-2.3%')
  assert.equal(byKey.bucket.tone, 'down')
  assert.equal(byKey.specialty.value, '-25%')
  assert.equal(byKey.specialty.tone, 'down')
  assert.equal(byKey.buyDecay.value, '+2%')
  assert.equal(byKey.sellDecay.value, '-3%')
  assert.equal(byKey.event.value, '×1.21')
  assert.equal(byKey.event.tone, 'up')
})

test('buildPriceBreakdown: 零值项被省略（不刷屏）', () => {
  const goods = {
    original_buy_price: '50.00',
    priceExplanation: {
      scarcityBasisPoints: 0,
      supply: 100,
      maxSupply: 100,
      bucketOffsetBasisPoints: 0,
      bucketMinutes: 5,
      specialtyDiscountBasisPoints: 0,
      buyDecayBasisPoints: 0,
      sellDecayBasisPoints: 0,
      eventMultiplier: 1,
    },
  }
  const keys = buildPriceBreakdown(goods).map(r => r.key)
  assert.deepEqual(keys, ['base', 'scarcity', 'bucket'])
})
