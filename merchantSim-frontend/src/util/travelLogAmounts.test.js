import test from 'node:test'
import assert from 'node:assert/strict'

import { getDisplayedTravelProfit } from './travelLogAmounts.js'

test('adds first-visit exploration reward to displayed profit', () => {
  const log = {
    profit: '228.75',
    eventDesc: '🔍 首次抵达敦煌！\n敦煌，丝路明珠。\n🎁 探索奖励: +52💰\n在路边发现了一个被遗落的宝箱，获得0金币！（过路费 -56💰）'
  }

  assert.equal(getDisplayedTravelProfit(log), 280.75)
})

test('keeps travel profit when the description has no extra balance adjustment', () => {
  const log = {
    profit: -74,
    eventDesc: '关口守兵拦下商队细细盘查，幸好村中护卫挺身而出，被没收了3件大米。（过路费 -24💰） 你选择了【贿赂官兵 (-50)】'
  }

  assert.equal(getDisplayedTravelProfit(log), -74)
})

test('prefers backend displayProfit when it is available', () => {
  const log = {
    profit: '280.75',
    displayProfit: '280.75',
    eventDesc: '🔍 首次抵达敦煌！\n敦煌，丝路明珠。\n🎁 探索奖励: +52💰\n在路边发现了一个被遗落的宝箱，获得0金币！（过路费 -56💰）'
  }

  assert.equal(getDisplayedTravelProfit(log), 280.75)
})
