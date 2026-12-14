import test from 'node:test'
import assert from 'node:assert/strict'

import { getPriceReasonTags, getSourceTypeLabel, getReliabilityLabel, eventIconName, eventTypeLabel } from './priceReasons.js'

test('getPriceReasonTags - specialty only', () => {
  const goods = { isSpecialty: true, priceExplanation: {}, cityEvent: null }
  const tags = getPriceReasonTags(goods)
  assert.deepEqual(tags, [{ type: 'specialty', label: '特产' }])
})

test('getPriceReasonTags - scarce only', () => {
  const goods = { isSpecialty: false, priceExplanation: { scarcityLevel: '紧缺' }, cityEvent: null }
  const tags = getPriceReasonTags(goods)
  assert.deepEqual(tags, [{ type: 'scarce', label: '紧缺' }])
})

test('getPriceReasonTags - ample only', () => {
  const goods = { isSpecialty: false, priceExplanation: { scarcityLevel: '充足' }, cityEvent: null }
  const tags = getPriceReasonTags(goods)
  assert.deepEqual(tags, [{ type: 'ample', label: '充足' }])
})

test('getPriceReasonTags - event only when not specialty (object cityEvent with type)', () => {
  const goods = { isSpecialty: false, priceExplanation: {}, cityEvent: { type: '节日', desc: '全城欢庆', priceMultiplier: 1.10 } }
  const tags = getPriceReasonTags(goods)
  assert.deepEqual(tags, [{ type: 'event', label: '节日' }])
})

test('getPriceReasonTags - event only from cityEvent.desc when type absent', () => {
  const goods = { isSpecialty: false, priceExplanation: {}, cityEvent: { desc: '节日', priceMultiplier: 1.10 } }
  const tags = getPriceReasonTags(goods)
  assert.deepEqual(tags, [{ type: 'event', label: '节日' }])
})

test('getPriceReasonTags - event only when cityEvent is plain string (legacy)', () => {
  const goods = { isSpecialty: false, priceExplanation: {}, cityEvent: '节日' }
  const tags = getPriceReasonTags(goods)
  assert.deepEqual(tags, [{ type: 'event', label: '节日' }])
})

test('getPriceReasonTags - specialty + scarce', () => {
  const goods = { isSpecialty: true, priceExplanation: { scarcityLevel: '紧缺' }, cityEvent: null }
  const tags = getPriceReasonTags(goods)
  assert.deepEqual(tags, [
    { type: 'specialty', label: '特产' },
    { type: 'scarce', label: '紧缺' }
  ])
})

test('getPriceReasonTags - specialty + scarce + event (event suppressed when specialty)', () => {
  const goods = { isSpecialty: true, priceExplanation: { scarcityLevel: '紧缺' }, cityEvent: { type: '节日' } }
  const tags = getPriceReasonTags(goods)
  assert.deepEqual(tags, [
    { type: 'specialty', label: '特产' },
    { type: 'scarce', label: '紧缺' }
  ])
})

test('getPriceReasonTags - no tags when no reasons', () => {
  const goods = { isSpecialty: false, priceExplanation: {}, cityEvent: null }
  const tags = getPriceReasonTags(goods)
  assert.deepEqual(tags, [])
})

test('getPriceReasonTags - handles missing priceExplanation gracefully', () => {
  const goods = { isSpecialty: false, cityEvent: null }
  const tags = getPriceReasonTags(goods)
  assert.deepEqual(tags, [])
})

test('getSourceTypeLabel - known types', () => {
  assert.equal(getSourceTypeLabel('free'), '免费打听')
  assert.equal(getSourceTypeLabel('deep'), '深度探价')
  assert.equal(getSourceTypeLabel('gossip'), '流言')
  assert.equal(getSourceTypeLabel('route'), '商路消息')
})

test('getSourceTypeLabel - unknown falls through', () => {
  assert.equal(getSourceTypeLabel('unknown'), 'unknown')
})

test('getReliabilityLabel', () => {
  assert.equal(getReliabilityLabel('exact'), '精准')
  assert.equal(getReliabilityLabel('approximate'), '预估')
})

test('eventIconName - known types matching backend CityEvent.eventType', () => {
  assert.equal(eventIconName('丰收'), 'sprout')
  assert.equal(eventIconName('灾害'), 'alert-triangle')
  assert.equal(eventIconName('节日'), 'sparkles')
  assert.equal(eventIconName('战乱'), 'sword')
  assert.equal(eventIconName('天气'), 'cloud-rain')
  assert.equal(eventIconName('商队'), 'truck')
  assert.equal(eventIconName('突发'), 'zap')
})

test('eventIconName - unknown defaults to alert-triangle', () => {
  assert.equal(eventIconName('未知类型'), 'alert-triangle')
})

// ===== 后端实际返回英文枚举后的映射（ROADMAP F7 / C12） =====

test('getPriceReasonTags - maps backend scarcityLevel HIGH to 紧缺', () => {
  const goods = { isSpecialty: false, priceExplanation: { scarcityLevel: 'HIGH' }, cityEvent: null }
  assert.deepEqual(getPriceReasonTags(goods), [{ type: 'scarce', label: '紧缺' }])
})

test('getPriceReasonTags - maps backend scarcityLevel MEDIUM / LOW', () => {
  assert.deepEqual(
    getPriceReasonTags({ isSpecialty: false, priceExplanation: { scarcityLevel: 'MEDIUM' }, cityEvent: null }),
    [{ type: 'scarce', label: '偏紧' }]
  )
  assert.deepEqual(
    getPriceReasonTags({ isSpecialty: false, priceExplanation: { scarcityLevel: 'LOW' }, cityEvent: null }),
    [{ type: 'ample', label: '充足' }]
  )
})

test('getPriceReasonTags - maps event code famine to 欠收', () => {
  const goods = { isSpecialty: false, priceExplanation: {}, cityEvent: { type: 'famine' } }
  assert.deepEqual(getPriceReasonTags(goods), [{ type: 'event', label: '欠收' }])
})

test('eventTypeLabel - backend codes', () => {
  assert.equal(eventTypeLabel('festival'), '节日庆典')
  assert.equal(eventTypeLabel('famine'), '欠收')
  assert.equal(eventTypeLabel('blockade'), '商路封锁')
  assert.equal(eventTypeLabel('boom'), '经济繁荣')
  assert.equal(eventTypeLabel('bandit_raid'), '山贼袭扰')
  assert.equal(eventTypeLabel('overflow'), '商品过剩')
})

test('eventTypeLabel - unknown code falls through unchanged', () => {
  assert.equal(eventTypeLabel('some_new_type'), 'some_new_type')
  assert.equal(eventTypeLabel(''), '')
  assert.equal(eventTypeLabel(null), '')
})

test('eventIconName - backend codes', () => {
  assert.equal(eventIconName('festival'), 'sparkles')
  assert.equal(eventIconName('famine'), 'sprout')
  assert.equal(eventIconName('bandit_raid'), 'sword')
})
