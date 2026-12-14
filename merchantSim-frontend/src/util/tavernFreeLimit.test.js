import test from 'node:test'
import assert from 'node:assert/strict'

import { getSourceLabel, getFreeLimitText, formatExpiresAt, formatExpiresIn, formatSourceMeta } from './tavernFreeLimit.js'

test('getSourceLabel: maps known codes', () => {
  assert.equal(getSourceLabel('free'), '免费打听')
  assert.equal(getSourceLabel('paid'), '付费打听')
  assert.equal(getSourceLabel('deep'), '深度打听')
})

test('getSourceLabel: falls back gracefully', () => {
  assert.equal(getSourceLabel(null), '商队')
  assert.equal(getSourceLabel(''), '商队')
  assert.equal(getSourceLabel('customSource'), 'customSource')
})

test('getFreeLimitText: shows remaining when >0', () => {
  assert.equal(getFreeLimitText(1, 2), '今日剩余免费 1/2 次')
  assert.equal(getFreeLimitText(2, 2), '今日剩余免费 2/2 次')
})

test('getFreeLimitText: shows exhausted when 0', () => {
  assert.equal(getFreeLimitText(0, 2), '免费次数已用尽，接下来花费 10 金')
})

test('getFreeLimitText: returns empty for invalid values', () => {
  assert.equal(getFreeLimitText(null, 2), '')
  assert.equal(getFreeLimitText(-1, 2), '')
  assert.equal(getFreeLimitText(0, null), '')
})

test('formatExpiresAt: formats valid ISO date', () => {
  const result = formatExpiresAt('2026-06-21T14:30:00')
  assert.ok(result.includes('2026'))
  assert.ok(result.includes('06'))
  assert.ok(result.includes('21'))
  assert.ok(result.includes('14:30'))
})

test('formatExpiresAt: returns empty for missing or invalid', () => {
  assert.equal(formatExpiresAt(null), '')
  assert.equal(formatExpiresAt(''), '')
  assert.equal(formatExpiresAt('not-a-date'), '')
})

test('formatExpiresIn: formats minutes', () => {
  assert.equal(formatExpiresIn(30), '30分钟后过期')
  assert.equal(formatExpiresIn(5), '5分钟后过期')
})

test('formatExpiresIn: returns empty for invalid', () => {
  assert.equal(formatExpiresIn(null), '')
  assert.equal(formatExpiresIn(0), '')
  assert.equal(formatExpiresIn(-1), '')
})

test('formatSourceMeta: uses expiresAt for regular inquiry', () => {
  const result = formatSourceMeta('free', '2026-06-21T14:30:00', undefined)
  assert.ok(result.startsWith('免费打听'))
  assert.ok(result.includes('过期:'))
  assert.ok(result.includes('2026'))
})

test('formatSourceMeta: uses expiresInMinutes for deep inquiry', () => {
  const result = formatSourceMeta('deep', null, 30)
  assert.ok(result.startsWith('深度打听'))
  assert.ok(result.includes('30分钟后过期'))
})

test('formatSourceMeta: never exposes the internal batch id', () => {
  // 整改前这里会把 "批次:d7a75ca8-68ac-44b6-a498-2163c8790bae" 直接显示给玩家
  const result = formatSourceMeta('paid', '2026-06-21T14:30:00', undefined)
  assert.ok(result.startsWith('付费打听'))
  assert.ok(!result.includes('批次'))
  assert.ok(!/[0-9a-f]{8}-[0-9a-f]{4}/i.test(result))
})

test('formatSourceMeta: default sourceType when falsy', () => {
  const result = formatSourceMeta(null, null, undefined)
  assert.equal(result, '商队')
})
