<template>
  <div class="tavern-page">
    <div class="page-header">
      <h2 class="page-title font-display text-title">酒馆告示板</h2>
      <StampChar char="馆" variant="amber" :size="40" />
    </div>

    <div class="menu-list merchant-panel tavern-board">
      <div class="menu-group-label font-display">情报</div>
      <div class="menu-item" @click="doInquirePrice">
        <div class="menu-icon-wrap">
          <TrendingUp :size="22" :stroke-width="1.5" />
        </div>
        <div class="menu-info">
          <span class="menu-title">打探物价</span>
          <span class="menu-sub">花费 10 金 / 揭露其他城市商品价格</span>
        </div>
        <ChevronRight :size="16" :stroke-width="1.5" class="menu-arrow" />
      </div>
      <div v-if="freeLimitText" class="free-limit-hint" :class="{ exhausted: freeRemaining === 0 }">
        <Clock :size="12" :stroke-width="1.5" />
        <span>{{ freeLimitText }}</span>
      </div>

      <div class="menu-item" @click="showDeepDialog">
        <div class="menu-icon-wrap">
          <SearchCheck :size="22" :stroke-width="1.5" />
        </div>
        <div class="menu-info">
          <span class="menu-title">深度打听</span>
          <span class="menu-sub">花费 20 金 + 3 天 / 指定城市全部价格</span>
        </div>
        <ChevronRight :size="16" :stroke-width="1.5" class="menu-arrow" />
      </div>

      <div class="menu-item" @click="doInquireRoute">
        <div class="menu-icon-wrap">
          <MapPin :size="22" :stroke-width="1.5" />
        </div>
        <div class="menu-info">
          <span class="menu-title">打听路线</span>
          <span class="menu-sub">花费 5 金 / 了解路线安全情况</span>
        </div>
        <ChevronRight :size="16" :stroke-width="1.5" class="menu-arrow" />
      </div>

      <div class="menu-item" @click="doGossip">
        <div class="menu-icon-wrap">
          <MessageCircle :size="22" :stroke-width="1.5" />
        </div>
        <div class="menu-info">
          <span class="menu-title">听商人闲聊</span>
          <span class="menu-sub">免费 / 随机获取一条情报</span>
        </div>
        <ChevronRight :size="16" :stroke-width="1.5" class="menu-arrow" />
      </div>

      <div class="menu-divider"></div>

      <div class="menu-group-label font-display">服务</div>

      <div class="menu-item" @click="doHireGuard">
        <div class="menu-icon-wrap guard">
          <Shield :size="22" :stroke-width="1.5" />
        </div>
        <div class="menu-info">
          <span class="menu-title">雇佣护卫</span>
          <span class="menu-sub">30-80 金 / 随机获得一名护卫伙伴</span>
        </div>
        <ChevronRight :size="16" :stroke-width="1.5" class="menu-arrow" />
      </div>

      <div class="menu-item" @click="doBuyItem">
        <div class="menu-icon-wrap item-shop">
          <Gem :size="22" :stroke-width="1.5" />
        </div>
        <div class="menu-info">
          <span class="menu-title">杂货铺</span>
          <span class="menu-sub">20-60 金 / 随机购买一件道具装备</span>
        </div>
        <ChevronRight :size="16" :stroke-width="1.5" class="menu-arrow" />
      </div>
    </div>

    <!-- Price results -->
    <van-dialog v-model:show="priceVisible" :show-cancel-button="false">
      <template #title><span class="dlg-title font-display">物价情报</span></template>
      <div class="dlg-body">
        <div v-if="sourceMeta" class="source-meta-badge">
          <Info :size="13" :stroke-width="1.5" />
          <span>{{ sourceMeta }}</span>
        </div>
        <p class="dlg-note">掌柜把打听来的消息记在纸条上递给了你。</p>
        <div v-for="rpt in priceReports" :key="rpt.cityId" class="rpt-section">
          <h4>{{ rpt.cityName }}
            <span :class="rpt.reliability === '精确' ? 'green' : 'amber'">{{ rpt.reliability }}</span>
          </h4>
          <div v-for="g in rpt.goods" :key="g.goodsId" class="rpt-row">
            <span>{{ g.goodsName }}</span>
            <span>买{{ g.buy_price }} / 卖{{ g.sell_price }}</span>
          </div>
          <!-- Arbitrage cards -->
          <div v-if="rpt.arbitrages && rpt.arbitrages.length > 0" class="arb-section">
            <div class="arb-title">套利机会</div>
            <div v-for="a in rpt.arbitrages" :key="a.goodsId" class="arb-card">
              <span class="arb-goods">{{ a.goodsName }}</span>
              <span class="arb-path">{{ a.buyCityName }} {{ a.buyPrice }} → {{ a.sellCityName }} {{ a.sellPrice }}</span>
              <span class="arb-profit">+{{ a.profit }}💰</span>
            </div>
          </div>
          <div v-if="rpt.reliability !== '精确' && rpt.arbitrages && rpt.arbitrages.length > 0" class="arb-warn">
            情报精度有限，实际可能有偏差
          </div>
        </div>
      </div>
    </van-dialog>

    <!-- Route results -->
    <van-dialog v-model:show="routeVisible" :show-cancel-button="false">
      <template #title><span class="dlg-title font-display">路线情报</span></template>
      <div class="dlg-body">
        <p class="dlg-note">这是一份关于商路安危的口头回执。</p>
        <p>前往 <strong>{{ routeInfo.toCityName }}</strong></p>
        <p>危险度: <strong>{{ routeInfo.dangerLevel }}</strong></p>
        <p :class="routeInfo.safetyDesc?.includes('安全') ? 'green' : 'red'">{{ routeInfo.safetyDesc }}</p>
      </div>
    </van-dialog>

    <!-- Gossip -->
    <van-dialog v-model:show="gossipVisible" :show-cancel-button="false">
      <template #title><span class="dlg-title font-display">商人闲聊</span></template>
      <div class="dlg-body">
        <p class="dlg-note">邻桌商旅低声交谈，留下了这条消息。</p>
        <p class="gossip-text">{{ gossipText }}</p>
      </div>
    </van-dialog>

    <!-- Deep inquiry city picker -->
    <van-dialog v-model:show="deepVisible" title="选择目标城市" :show-cancel-button="false">
      <div class="dlg-body">
        <div
          v-for="city in availableCities"
          :key="city.id"
          class="deep-city-item"
          @click="doDeepInquiry(city.id)"
        >
          {{ city.name }}
        </div>
      </div>
    </van-dialog>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { showToast } from 'vant'
import { TrendingUp, MapPin, MessageCircle, ChevronRight, Shield, Gem, SearchCheck, Clock, Info } from 'lucide-vue-next'
import { inquireTavernPrice, inquireTavernPriceDeep, inquireTavernRoute, getTavernGossip, hireGuard, buyTavernItem } from '../util/api.js'
import { playerStore, syncFromServer } from '../store/playerStore'
import { getPlayerStatus, getPartners, getItems } from '../util/api.js'
import { getFreeLimitText, formatSourceMeta } from '../util/tavernFreeLimit.js'
import StampChar from '../components/StampChar.vue'

const priceVisible = ref(false), priceReports = ref([])
const routeVisible = ref(false), routeInfo = ref({})
const gossipVisible = ref(false), gossipText = ref('')

const freeRemaining = ref(null)
const freeLimitVal = ref(null)
const sourceMeta = ref('')
const freeLimitText = computed(() => getFreeLimitText(freeRemaining.value, freeLimitVal.value))

// 深度打听
const deepVisible = ref(false)
const deepReports = ref([])
const cities = [
  { id: 1, name: '洛阳' }, { id: 2, name: '金陵' }, { id: 3, name: '长安' },
  { id: 4, name: '敦煌' }, { id: 5, name: '楼兰' }
]
const availableCities = computed(() =>
  cities.filter(c => c.id !== playerStore.currentCityId)
)

function showDeepDialog() { deepVisible.value = true }

async function doDeepInquiry(cityId) {
  try {
    const r = await inquireTavernPriceDeep(cityId)
    if (r.success) {
      deepVisible.value = false
      sourceMeta.value = formatSourceMeta('deep', null, r.data.batchId, r.data.expiresInMinutes)
      priceReports.value = [{
        cityId: r.data.cityId,
        cityName: r.data.cityName,
        goods: r.data.goods,
        reliability: '精确',
        arbitrages: []
      }]
      priceVisible.value = true
    } else showToast(r.msg)
  } catch { showToast('深度打听失败') }
}

async function doInquirePrice() {
  try {
    const r = await inquireTavernPrice()
    if (r.success) {
      if (r.data.remainingFree != null) {
        freeRemaining.value = r.data.remainingFree
      } else if (r.data.freeUsed != null && r.data.freeLimit != null) {
        freeRemaining.value = Math.max(0, r.data.freeLimit - r.data.freeUsed)
      }
      if (r.data.freeLimit != null) freeLimitVal.value = r.data.freeLimit
      sourceMeta.value = formatSourceMeta(r.data.sourceType, r.data.expiresAt, r.data.batchId)
      priceReports.value = r.data.reports || []
      priceVisible.value = true
    } else showToast(r.msg)
  } catch { showToast('打探失败') }
}
async function doInquireRoute() {
  try { const r = await inquireTavernRoute(); if (r.success) { routeInfo.value = r.data; routeVisible.value = true } else showToast(r.msg) } catch { showToast('打听失败') }
}
async function doGossip() {
  try { const r = await getTavernGossip(); if (r.success) { gossipText.value = r.data.tip; gossipVisible.value = true } else showToast(r.msg) } catch { showToast('闲聊失败') }
}

async function doHireGuard() {
  try {
    const r = await hireGuard()
    if (r.success) {
      showToast(`雇佣成功！获得了${r.data.partner.partnerName}`)
      // 刷新状态和伙伴列表
      const [statusRes, partnerRes] = await Promise.all([getPlayerStatus(), getPartners()])
      if (statusRes.success) syncFromServer(statusRes.data)
      if (partnerRes.success) playerStore.partners = partnerRes.data
    } else {
      showToast(r.msg)
    }
  } catch { showToast('雇佣失败') }
}

async function doBuyItem() {
  try {
    const r = await buyTavernItem()
    if (r.success) {
      showToast(`购买成功！获得了${r.data.item.itemName}`)
      // 刷新状态和道具列表
      const [statusRes, itemRes] = await Promise.all([getPlayerStatus(), getItems()])
      if (statusRes.success) syncFromServer(statusRes.data)
      if (itemRes.success) playerStore.items = itemRes.data
    } else {
      showToast(r.msg)
    }
  } catch { showToast('购买失败') }
}
</script>

<style scoped>
.tavern-page { padding-top: 4px; }

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
}

.page-title {
  color: var(--ink-900);
  letter-spacing: 2px;
  margin: 0;
}

.menu-list {
  background: var(--bg-card);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-card);
  border: 1px solid var(--border-light);
  overflow: hidden;
}

.menu-item {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 16px 14px;
  border-bottom: 1px solid var(--border-light);
  cursor: pointer;
  transition: background 0.15s ease;
}

.menu-item:last-child { border-bottom: none; }
.menu-item:active { background: var(--bg-card-hover); }

.menu-icon-wrap {
  width: 40px; height: 40px;
  display: flex; align-items: center; justify-content: center;
  background: rgba(201,168,76,0.08);
  border-radius: var(--radius-sm);
  color: var(--gold-dark);
  flex-shrink: 0;
}

.menu-icon-wrap.guard {
  background: rgba(92,82,72,0.08);
  color: var(--ink-700);
}

.menu-icon-wrap.item-shop {
  background: rgba(139,92,246,0.08);
  color: var(--color-rare);
}

.menu-divider {
  height: 1px;
  background: var(--border-light);
  margin: 0 14px;
}

.menu-info { flex: 1; }

.menu-title {
  font-family: var(--font-display);
  font-size: 15px;
  font-weight: 700;
  color: var(--ink-900);
  display: block;
}

.menu-sub { font-size: 11px; color: var(--ink-400); }

.menu-arrow { color: var(--ink-400); flex-shrink: 0; }

.dlg-title { font-size: 17px; font-weight: 700; }
.dlg-body { padding: 12px 16px 20px; max-height: 60vh; overflow-y: auto; -webkit-overflow-scrolling: touch; }
.dlg-body p { margin: 6px 0; }

.rpt-section { margin-bottom: 12px; }
.rpt-section h4 { margin: 0 0 6px; display: flex; align-items: center; gap: 6px; font-family: var(--font-display); }
.rpt-row { display: flex; justify-content: space-between; font-size: 13px; padding: 3px 0; border-bottom: 1px solid var(--border-light); }

/* Arbitrage cards inside price dialog */
.arb-section {
  margin-top: 10px;
  border-top: 1px dashed var(--border-light);
  padding-top: 8px;
}

.arb-title {
  font-size: 12px;
  color: var(--jade);
  font-weight: 700;
  margin-bottom: 6px;
  font-family: var(--font-display);
}

.arb-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: rgba(91,140,90,0.05);
  border-radius: var(--radius-sm);
  padding: 6px 10px;
  margin-bottom: 4px;
  font-size: 12px;
  gap: 6px;
}

.arb-goods { font-weight: 700; color: var(--ink-800); flex-shrink: 0; }
.arb-path { color: var(--ink-500); flex: 1; text-align: center; }
.arb-profit { font-weight: 700; color: var(--jade); flex-shrink: 0; }
.arb-warn { font-size: 10px; color: var(--amber); margin-top: 4px; font-style: italic; }

.green { color: var(--jade); font-weight: 600; }
.amber { color: var(--amber); font-weight: 600; }
.red { color: var(--cinnabar); font-weight: 600; }

.gossip-text { font-size: 15px; color: var(--ink-800); line-height: 1.6; font-style: italic; }

.deep-city-item {
  padding: 12px 0;
  text-align: center;
  font-family: var(--font-display);
  font-size: 16px;
  color: var(--ink-800);
  border-bottom: 1px solid var(--border-light);
  cursor: pointer;
}

.deep-city-item:active { color: var(--gold-dark); }

.menu-group-label {
  padding: 12px 14px 6px;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 2px;
  color: var(--gold-dark);
}

.tavern-board {
  overflow: hidden;
}

.tavern-board::before {
  opacity: 0.45;
}

.dlg-note {
  margin: 0 0 10px;
  font-size: 12px;
  color: var(--ink-500);
  font-style: italic;
  line-height: 1.6;
}

.free-limit-hint {
  display: flex;
  align-items: center;
  gap: 5px;
  padding: 6px 14px;
  font-size: 11px;
  color: var(--jade);
  background: rgba(91, 140, 90, 0.04);
  border-top: 1px solid var(--border-light);
}

.free-limit-hint.exhausted {
  color: var(--amber);
  background: rgba(212, 146, 42, 0.04);
}

.source-meta-badge {
  display: flex;
  align-items: center;
  gap: 5px;
  padding: 6px 10px;
  margin-bottom: 10px;
  font-size: 11px;
  color: var(--sky);
  background: var(--sky-bg);
  border-radius: var(--radius-sm);
  font-family: var(--font-display);
}
</style>
