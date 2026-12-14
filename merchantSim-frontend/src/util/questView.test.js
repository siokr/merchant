import test from 'node:test'
import assert from 'node:assert/strict'

import {
  normalizeQuest,
  remainingMinutes,
  formatRemaining,
  difficultyStars,
  questSummary,
} from './questView.js'

test('normalizeQuest: /quest/my 的 snake_case 行', () => {
  const row = {
    id: 7,
    goods_name: '铁器',
    required_qty: 12,
    bonus_reward: '260.00',
    toCityName: '金陵',
    expires_at: '2026-12-15T03:00:00',
    status: 'active',
  }
  const q = normalizeQuest(row)
  assert.equal(q.id, 7)
  assert.equal(q.title, '铁器 委托')
  assert.equal(q.goodsName, '铁器')
  assert.equal(q.requiredQty, 12)
  assert.equal(q.reward, 260)
  assert.equal(q.toCityName, '金陵')
  assert.equal(q.expiresAt, '2026-12-15T03:00:00')
})

test('normalizeQuest: /quest/available 的驼峰字段', () => {
  const row = {
    questTemplateId: 17,
    title: '长安军需急递',
    description: '朝廷征调铁器运往金陵',
    goodsName: '铁器',
    requiredQty: 12,
    rewardMoney: 260,
    rewardReputation: 10,
    difficulty: 1,
    toCityName: '金陵',
    timeLimitMin: 120,
    canAccept: true,
  }
  const q = normalizeQuest(row)
  assert.equal(q.templateId, 17)
  assert.equal(q.title, '长安军需急递')
  assert.equal(q.reward, 260)
  assert.equal(q.rewardReputation, 10)
  assert.equal(q.toCityName, '金陵')
  assert.equal(q.canAccept, true)
})

test('normalizeQuest: 空值不炸', () => {
  assert.equal(normalizeQuest(null), null)
  const q = normalizeQuest({ id: 1 })
  assert.equal(q.goodsName, '')
  assert.equal(q.requiredQty, 0)
  assert.equal(q.reward, 0)
})

test('remainingMinutes: 向上取整且不为负', () => {
  const now = new Date('2026-12-15T02:00:00').getTime()
  assert.equal(remainingMinutes('2026-12-15T02:00:30', now), 1)
  assert.equal(remainingMinutes('2026-12-15T03:00:00', now), 60)
  assert.equal(remainingMinutes('2026-12-15T01:00:00', now), 0)
  assert.equal(remainingMinutes(null, now), null)
  assert.equal(remainingMinutes('not-a-date', now), null)
})

test('formatRemaining', () => {
  assert.equal(formatRemaining(0), '已过期')
  assert.equal(formatRemaining(45), '45 分钟后过期')
  assert.equal(formatRemaining(60), '1 小时后过期')
  assert.equal(formatRemaining(125), '2 小时 5 分钟后过期')
  assert.equal(formatRemaining(null), '')
})

test('difficultyStars: 1~3 颗', () => {
  assert.equal(difficultyStars(1), '★☆☆')
  assert.equal(difficultyStars(2), '★★☆')
  assert.equal(difficultyStars(3), '★★★')
  assert.equal(difficultyStars(9), '★★★')
  assert.equal(difficultyStars(undefined), '★☆☆')
})

test('questSummary', () => {
  assert.equal(questSummary({ goodsName: '大米', requiredQty: 20, toCityName: '洛阳' }), '大米 ×20 → 洛阳')
  assert.equal(questSummary(null), '')
})
