<template>
  <div class="shop-page">
    <div class="top-bar">
      <span class="back-btn font-display" @click="$router.push({ path: '/home', query: { tab: 'market' } })">
        &larr; 返回行情簿
      </span>
      <span class="page-title font-display">本城商栈</span>
      <span class="money-badge">&#x25C9; {{ (playerStore.money || 0).toFixed(0) }}</span>
    </div>

    <div class="goods-list">
      <div v-for="g in goods" :key="g.goodsId" class="goods-card"
        :class="priceBorder(g)" @click="showBuyDialog(g)">
        <div class="card-top">
          <span class="goods-name">{{ g.goodsName }}</span>
          <span class="category-tag">{{ g.category }}</span>
        </div>
        <div class="card-mid">
          <div class="price-block">
            <span class="price-label">买入</span>
            <span class="price-value">{{ g.buy_price }}</span>
            <span v-if="g.priceTrend === 'up'" class="trend up">&uarr;</span>
            <span v-else-if="g.priceTrend === 'down'" class="trend down">&darr;</span>
          </div>
          <div class="meta-row">
            <span>重{{ g.weight }}</span>
            <span>存{{ g.supply }}</span>
          </div>
        </div>
        <div v-if="g.cityEvent" class="event-banner">
          {{ g.cityEvent.desc }}
        </div>
      </div>
      <div v-if="goods.length === 0" class="empty-state">
        <span class="empty-icon">&#x2616;</span>
      <p>该城市暂无可采购货物</p>
      </div>
    </div>

    <!-- 购买弹窗 -->
    <van-dialog v-model:show="buyVisible" :show-cancel-button="true"
      @confirm="confirmBuy" class="buy-dialog">
      <template #title>
        <span class="dialog-title">{{ selectedGoods?.goodsName }}</span>
      </template>
      <div class="dialog-body">
        <div class="dialog-price">
          <span>单价</span>
          <strong>{{ selectedGoods?.buy_price }} &#x25C9;</strong>
        </div>
        <van-stepper v-model="buyQty" :min="1" :max="maxBuyQty" class="stepper" />
        <div class="dialog-summary">
          <div>应付 <span :class="canAfford ? 'green' : 'red'">{{ totalCost.toFixed(0) }}💰</span></div>
          <div>载重 <span :class="overWeight ? 'red' : ''">{{ totalWeight.toFixed(1) }}</span>
            / 余量 {{ remainingCapacity.toFixed(1) }}</div>
        </div>
        <p class="dialog-note">成交后将立即计入背包，若超重或资金不足则无法成交</p>
      </div>
    </van-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { playerStore, syncFromServer, checkNewAchievements } from '../store/playerStore'
import { getShopGoods, buyGoods, getPlayerStatus, getAchievements } from '../util/api'
import { showToast } from 'vant'

const goods = ref([])
const buyVisible = ref(false)
const selectedGoods = ref(null)
const buyQty = ref(1)

const maxBuyQty = computed(() => selectedGoods.value?.supply || 1)
const totalCost = computed(() => (selectedGoods.value?.buy_price || 0) * buyQty.value)
const totalWeight = computed(() => (selectedGoods.value?.weight || 0) * buyQty.value)
const remainingCapacity = computed(() => playerStore.effectiveCarryingCapacity - playerStore.usedCapacity)
const overWeight = computed(() => totalWeight.value > remainingCapacity.value)
const canAfford = computed(() => playerStore.money >= totalCost.value)

function priceBorder(g) {
  if (g.priceLevel === 'cheap') return 'border-cheap'
  if (g.priceLevel === 'expensive') return 'border-expensive'
  return ''
}

function showBuyDialog(g) { selectedGoods.value = g; buyQty.value = 1; buyVisible.value = true }

async function confirmBuy() {
  try {
    const res = await buyGoods(selectedGoods.value.goodsId, buyQty.value)
    if (res.success) {
      showToast('购买成功')
      const stats = await getPlayerStatus()
      if (stats.success) syncFromServer(stats.data)
      const newAch = await checkNewAchievements({ getAchievements })
      if (newAch.length > 0) showToast(newAch[0] + ' 成就解锁')
      const shopRes = await getShopGoods()
      if (shopRes.success) goods.value = shopRes.data
    } else { showToast(res.msg) }
  } catch (e) { showToast('购买失败') }
}

onMounted(async () => {
  const res = await getShopGoods()
  if (res.success) goods.value = res.data
})
</script>

<style scoped>
.shop-page { min-height: 100vh; padding: 12px 12px 32px; }

.top-bar {
  display: flex; align-items: center; justify-content: space-between;
  margin-bottom: 14px;
}
.back-btn { color: var(--ink-600); font-size: 14px; cursor: pointer; font-family: var(--font-display); }
.page-title { font-family: var(--font-display); font-size: 20px; font-weight: 700; color: var(--ink-900); }
.money-badge {
  background: linear-gradient(135deg, var(--gold), var(--gold-dark));
  color: white; padding: 4px 10px; border-radius: 20px; font-size: 13px; font-weight: 600;
}

.goods-card {
  background: var(--bg-card); border-radius: var(--radius-md);
  padding: 12px 14px; margin-bottom: 8px; cursor: pointer;
  box-shadow: var(--shadow-sm); border: 1px solid var(--border-light);
  border-left: 4px solid var(--border-light);
  transition: transform 0.15s, box-shadow 0.15s;
}
.goods-card:active { transform: scale(0.98); }
.goods-card.border-cheap { border-left-color: var(--jade); }
.goods-card.border-expensive { border-left-color: var(--cinnabar); }

.card-top { display: flex; justify-content: space-between; align-items: center; margin-bottom: 6px; }
.goods-name { font-family: var(--font-display); font-size: 16px; font-weight: 700; color: var(--ink-900); }
.category-tag {
  font-size: 10px; background: rgba(201,168,76,0.12); color: var(--gold-dark);
  padding: 2px 6px; border-radius: 8px;
}

.card-mid { display: flex; align-items: center; gap: 16px; margin-bottom: 4px; }
.price-block { display: flex; align-items: center; gap: 4px; }
.price-label { font-size: 11px; color: var(--ink-400); }
.price-value { font-size: 18px; font-weight: 700; color: var(--ink-800); }
.trend { font-size: 12px; font-weight: 700; }
.trend.up { color: var(--cinnabar); }
.trend.down { color: var(--jade); }
.meta-row { display: flex; gap: 12px; font-size: 12px; color: var(--ink-600); }

.event-banner {
  margin-top: 6px; font-size: 11px; color: var(--cinnabar);
  background: var(--cinnabar-bg); padding: 4px 8px; border-radius: 6px;
}

.empty-state { text-align: center; padding: 60px 20px; color: var(--ink-400); }
.empty-icon { font-size: 48px; display: block; margin-bottom: 8px; }
.dialog-note { font-size: 11px; color: var(--ink-500); margin-top: 8px; line-height: 1.5; }

/* Dialog */
.dialog-title { font-family: var(--font-display); font-size: 18px; font-weight: 700; }
.dialog-body { padding: 12px 16px 20px; }
.dialog-price { display: flex; justify-content: space-between; font-size: 14px; margin-bottom: 10px; }
.stepper { margin-bottom: 12px; }
.dialog-summary { display: flex; justify-content: space-between; font-size: 13px; color: var(--ink-600); }
.green { color: var(--jade); font-weight: 700; }
.red { color: var(--cinnabar); font-weight: 700; }
</style>
