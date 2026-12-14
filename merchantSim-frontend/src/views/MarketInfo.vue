<template>
  <div class="intel-page">
    <div class="page-header">
      <div class="header-left">
        <h2 class="page-title font-display text-title">商路情报簿</h2>
        <p class="page-subtitle">此城现价、酒馆消息与外埠机会一并记于此簿</p>
      </div>
      <div class="header-badge">
        <Coins :size="14" :stroke-width="1.5" />
        <span>{{ (playerStore.money || 0).toFixed(0) }}</span>
      </div>
    </div>

    <!-- 活跃事件 -->
    <div v-if="activeEvents && activeEvents.length > 0" class="events-banner">
      <div v-for="ev in activeEvents" :key="ev.id" class="event-card">
        <div class="event-header">
          <span class="event-type-badge">
            <component :is="pickEventIcon(ev)" :size="13" :stroke-width="1.5" />
            {{ eventTypeLabel(ev.typeLabel || ev.eventType) }}
          </span>
          <span class="event-city font-display">{{ ev.cityName }}</span>
        </div>
        <p class="event-desc">{{ ev.effectDesc }}</p>
        <div class="event-meta">
          <span v-if="ev.priceMultiplier" class="event-multiplier">
            <TrendingUp :size="11" :stroke-width="1.5" />
            价格 ×{{ Number(ev.priceMultiplier).toFixed(2) }}
          </span>
          <span v-if="ev.cityWideImpact" class="event-wide">全城影响</span>
        </div>
      </div>
    </div>

    <!-- 当前城市市场 -->
    <div class="section ledger-sheet current-ledger">
      <div class="section-title">
        <MapPin :size="14" :stroke-width="1.5" />
        当前所在地：{{ currentCity?.cityName }}
      </div>
      <div v-if="currentCity" class="reputation-strip">
        <span class="rep-level font-display">{{ currentReputation.level }}</span>
        <span class="rep-value">声望 {{ currentReputation.reputation }}</span>
        <span v-if="repHasBonus" class="rep-bonus">
          买入 {{ formatRate(currentReputation.buyDiscount) }} · 卖出 {{ formatRate(currentReputation.sellBonus) }}
        </span>
        <span v-else class="rep-bonus muted">本城暂无交易优惠</span>
        <span v-if="currentReputation.nextLevelAt" class="rep-next">
          再 {{ currentReputation.nextLevelAt - currentReputation.reputation }} 点升级
        </span>
      </div>
      <div class="price-table" v-if="currentCity?.goods?.length">
        <div class="table-header">
          <span class="col-name">商品</span>
          <span class="col-price">买入</span>
          <span class="col-price">卖出</span>
          <span class="col-supply">库存</span>
          <span class="col-reason">价格说明</span>
        </div>
        <template v-for="g in currentCity.goods" :key="g.goodsId">
          <div class="table-row" :class="{ open: expandedGoodsId === g.goodsId }" @click="showBuyDialog(g)">
            <span class="col-name">{{ g.goodsName }}</span>
            <span class="col-price buy">{{ g.buy_price }}</span>
            <span class="col-price sell">{{ g.sell_price }}</span>
            <span class="col-supply">{{ g.supply }}</span>
            <span class="col-reason">
              <span v-for="rt in getPriceReasonTags(g)" :key="rt.type" class="rtag" :class="rt.type">{{ rt.label }}</span>
              <button
                class="why-btn"
                :class="{ active: expandedGoodsId === g.goodsId }"
                title="这个价格怎么来的？"
                @click.stop="toggleBreakdown(g)"
              >?</button>
            </span>
          </div>
          <div v-if="expandedGoodsId === g.goodsId" class="breakdown">
            <div class="bd-head">
              <span class="bd-title font-display">为什么是 {{ g.buy_price }} ？</span>
              <span class="bd-snapshot">快照 {{ formatSnapshotTime(g.priceExplanation?.snapshotTime) }} · 每 {{ g.priceExplanation?.bucketMinutes || 5 }} 分钟更新</span>
            </div>
            <div v-for="row in buildPriceBreakdown(g)" :key="row.key" class="bd-row">
              <span class="bd-label">{{ row.label }}</span>
              <span class="bd-value" :class="row.tone">{{ row.value }}</span>
              <span class="bd-hint">{{ row.hint }}</span>
            </div>
            <div class="bd-foot">展示价与成交价来自同一段计算（getShopPrices），所见即所付。</div>
          </div>
        </template>
        <button class="shop-cta font-display" @click="goToShop">
          <ShoppingCart :size="14" :stroke-width="1.5" />
          前往商店采购
        </button>
      </div>
      <div v-else class="empty-tip">暂无行情数据</div>
    </div>

    <!-- 酒馆情报 -->
    <div class="section">
      <div class="section-title">
        <TrendingUp :size="14" :stroke-width="1.5" />
        酒馆情报
      </div>
      <div v-if="tavernIntelList && tavernIntelList.length > 0" class="batch-list">
        <div v-for="batch in tavernIntelList" :key="batch.batchId" class="batch-card">
          <div class="batch-header">
            <div class="batch-meta">
              <span class="batch-source-tag" :class="batch.sourceType">
                {{ getSourceTypeLabel(batch.sourceType) }}
              </span>
              <span class="batch-reliability-tag" :class="batchReliability(batch)">
                {{ getReliabilityLabel(batchReliability(batch)) }}
              </span>
            </div>
            <span class="batch-expire" :class="{ urgent: batch.expiresInMinutes < 10 }">
              <Clock :size="11" :stroke-width="1.5" />
              {{ batch.expiresInMinutes > 0 ? batch.expiresInMinutes + '分钟后过期' : '已过期' }}
            </span>
          </div>
          <div v-for="city in batch.cities" :key="city.cityId" class="batch-city">
            <div class="batch-city-name">
              <MapPin :size="12" :stroke-width="1.5" />
              <span class="font-display">{{ city.cityName }}</span>
            </div>
            <div class="batch-city-goods">
              <div v-for="g in city.goods" :key="g.goodsId" class="ig-row">
                <span class="ig-name">{{ g.goodsName }}</span>
                <span class="ig-prices">
                  <template v-if="g.reliability === 'approximate'">
                    买~{{ g.buyPrice }} / 卖~{{ g.sellPrice }}
                  </template>
                  <template v-else>
                    买{{ g.buyPrice }} / 卖{{ g.sellPrice }}
                  </template>
                </span>
                <span v-if="g.reliability === 'approximate'" class="ig-tag approx">约</span>
                <span v-else class="ig-tag exact">精</span>
              </div>
            </div>
          </div>
        </div>
      </div>
      <div v-else class="empty-tip">
        暂无酒馆情报
        <button class="tavern-btn font-display" @click="$router.push({ path: '/home', query: { tab: 'tavern' } })">
          去酒馆打听价格
        </button>
      </div>
    </div>

    <!-- 购买弹窗 -->
    <van-dialog v-model:show="buyVisible" :show-cancel-button="true" @confirm="confirmBuy">
      <template #title><span class="dlg-title font-display">{{ selectedGoods?.goodsName }}</span></template>
      <div class="dlg-body">
        <div class="dlg-price-line">
          <span>单价</span>
          <strong>{{ selectedGoods?.buy_price }}</strong>
        </div>
        <div class="dlg-reasons" v-if="selectedGoods">
          <span v-for="rt in getPriceReasonTags(selectedGoods)" :key="rt.type" class="rtag dlg-rtag" :class="rt.type">{{ rt.label }}</span>
        </div>
        <van-stepper v-model="buyQty" :min="1" :max="maxBuyQty" class="buy-stepper" />
        <div class="dlg-summary">
          <div>应付 <span :class="canAfford ? 'green' : 'red'">{{ totalCost.toFixed(2) }}</span></div>
          <div>载重 <span :class="overWeight ? 'red' : ''">{{ totalWeight.toFixed(1) }}</span>
            / 余量 {{ remainingCapacity.toFixed(1) }}</div>
        </div>
        <p class="dlg-note">成交后即时计入背包，超重或资金不足则无法成交</p>
      </div>
    </van-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { playerStore, syncFromServer, checkNewAchievements } from '../store/playerStore'
import { getMarketIntel, buyGoods, getPlayerStatus, getAchievements, getReputation } from '../util/api'
import { getPriceReasonTags, getSourceTypeLabel, getReliabilityLabel, eventIconName, eventTypeLabel } from '../util/priceReasons'
import { buildPriceBreakdown, formatSnapshotTime, formatRate } from '../util/priceBreakdown'
import { showToast } from 'vant'
import {
  Coins,
  AlertTriangle,
  MapPin,
  TrendingUp,
  ShoppingCart,
  Clock,
  Sparkles,
  Sprout,
  Sword,
  CloudRain,
  Truck,
  Zap
} from 'lucide-vue-next'
import { useRouter } from 'vue-router'

const router = useRouter()
const currentCity = ref(null)
const tavernIntelList = ref([])
const activeEvents = ref([])

const buyVisible = ref(false)
const selectedGoods = ref(null)
const buyQty = ref(1)

// 「为什么是这个价」展开的商品 id
const expandedGoodsId = ref(null)

// 各城声望（/api/users/reputation），用于展示本城等级与买卖优惠
const reputations = ref([])
const currentReputation = computed(() => {
  const cityId = currentCity.value && currentCity.value.cityId
  const hit = reputations.value.find(r => Number(r.city_id) === Number(cityId))
  return hit || { level: '陌生人', reputation: 0, buyDiscount: 0, sellBonus: 0, nextLevelAt: 20 }
})
const repHasBonus = computed(() =>
  Number(currentReputation.value.buyDiscount) !== 0 || Number(currentReputation.value.sellBonus) !== 0)

function toggleBreakdown(g) {
  expandedGoodsId.value = expandedGoodsId.value === g.goodsId ? null : g.goodsId
}

const maxBuyQty = computed(() => (selectedGoods.value && selectedGoods.value.supply) ? selectedGoods.value.supply : 1)
const totalCost = computed(() => (selectedGoods.value?.buy_price || 0) * buyQty.value)
const totalWeight = computed(() => (selectedGoods.value?.weight || 0) * buyQty.value)
const remainingCapacity = computed(() => playerStore.effectiveCarryingCapacity - playerStore.usedCapacity)
const overWeight = computed(() => totalWeight.value > remainingCapacity.value)
const canAfford = computed(() => playerStore.money >= totalCost.value)

function pickEventIcon(ev) {
  const name = eventIconName(ev.eventType)
  const map = {
    sparkles: Sparkles,
    sprout: Sprout,
    'alert-triangle': AlertTriangle,
    sword: Sword,
    'cloud-rain': CloudRain,
    truck: Truck,
    zap: Zap
  }
  return map[name] || AlertTriangle
}

function batchReliability(batch) {
  if (batch.reliability) return batch.reliability
  return batch.cities?.[0]?.goods?.[0]?.reliability || 'approximate'
}

function showBuyDialog(g) {
  selectedGoods.value = g
  buyQty.value = 1
  buyVisible.value = true
}

async function confirmBuy() {
  if (!selectedGoods.value) return
  try {
    const res = await buyGoods(selectedGoods.value.goodsId, buyQty.value)
    if (res.success) {
      showToast('购买成功')
      const stats = await getPlayerStatus()
      if (stats.success) syncFromServer(stats.data)
      const newAch = await checkNewAchievements({ getAchievements })
      if (newAch.length > 0) showToast(newAch[0] + ' 成就解锁')
      const [intelRes, repRes] = await Promise.all([getMarketIntel(), getReputation()])
      if (intelRes.success) {
        currentCity.value = intelRes.data.currentCity
        tavernIntelList.value = intelRes.data.tavernIntel || []
        activeEvents.value = intelRes.data.activeEvents || []
      }
      if (repRes && repRes.success) reputations.value = repRes.data || []
    } else { showToast(res.msg) }
  } catch { showToast('购买失败') }
}

function goToShop() {
  router.push('/shop')
}

async function loadIntel() {
  try {
    const [res, rep] = await Promise.all([getMarketIntel(), getReputation()])
    if (res.success) {
      currentCity.value = res.data.currentCity
      tavernIntelList.value = res.data.tavernIntel || []
      activeEvents.value = res.data.activeEvents || []
    }
    if (rep && rep.success) reputations.value = rep.data || []
  } catch { showToast('加载失败') }
}

onMounted(loadIntel)
</script>

<style scoped>
.intel-page { padding-top: 4px; padding-bottom: 24px; }

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}

.page-title {
  color: var(--ink-900);
  letter-spacing: 2px;
  margin: 0;
}

.page-subtitle {
  font-size: 12px;
  color: var(--ink-500);
  margin: 4px 0 0;
  line-height: 1.6;
}

.header-left {
  flex: 1;
}

.header-badge {
  display: flex;
  align-items: center;
  gap: 4px;
  background: linear-gradient(135deg, var(--gold), var(--gold-dark));
  color: white;
  padding: 4px 10px;
  border-radius: var(--radius-badge);
  font-size: 13px;
  font-weight: 600;
}

/* === 事件横幅 === */
.events-banner {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin-bottom: 12px;
}

.event-card {
  background: linear-gradient(135deg, var(--amber-bg), #fdf3d6);
  border: 1px solid rgba(212, 146, 42, 0.22);
  border-radius: var(--radius-sm);
  padding: 10px 12px;
}

.event-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 6px;
}

.event-type-badge {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 11px;
  font-weight: 700;
  color: var(--amber);
  background: var(--amber-bg);
  padding: 2px 8px;
  border-radius: var(--radius-badge);
}

.event-city {
  font-size: 13px;
  font-weight: 700;
  color: var(--ink-800);
}

.event-desc {
  font-size: 12px;
  color: var(--ink-600);
  line-height: 1.5;
  margin: 0 0 6px;
}

.event-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 11px;
}

.event-multiplier {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  color: var(--cinnabar);
  font-weight: 600;
}

.event-wide {
  color: var(--ink-500);
  background: var(--border-ink-soft);
  padding: 1px 6px;
  border-radius: 3px;
  font-size: 10px;
}

/* === 板块 === */
.section {
  background: var(--bg-card);
  border-radius: var(--radius-md);
  padding: 14px;
  margin-bottom: 12px;
  box-shadow: var(--shadow-sm);
  border: 1px solid var(--border-light);
}

.section-title {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 14px;
  font-weight: 700;
  color: var(--ink-800);
  font-family: var(--font-display);
  margin-bottom: 10px;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--border-light);
}

/* === 当前城市价格表 === */
.price-table { font-size: 13px; }

.table-header {
  display: flex;
  padding: 6px 0;
  font-size: 11px;
  color: var(--ink-400);
  border-bottom: 1px solid var(--border-light);
}

.table-row {
  display: flex;
  padding: 8px 0;
  border-bottom: 1px solid var(--border-light);
  align-items: center;
  cursor: pointer;
  transition: background 0.12s ease;
}
.table-row:hover {
  background: rgba(201, 168, 76, 0.06);
}
.table-row:active {
  background: rgba(201, 168, 76, 0.12);
}

.col-name { flex: 2; font-weight: 600; }
.col-price { flex: 1; text-align: center; }
.col-price.buy { color: var(--cinnabar); }
.col-price.sell { color: var(--jade); }
.col-supply { flex: 1; text-align: center; color: var(--ink-500); font-size: 12px; }
.col-reason { flex: 1.2; text-align: center; }

/* 价格原因标签 */
.rtag {
  display: inline-block;
  font-size: 10px;
  font-weight: 600;
  padding: 1px 5px;
  border-radius: 3px;
  margin: 0 1px;
  white-space: nowrap;
}

.rtag.specialty { color: var(--gold-dark); background: rgba(201, 168, 76, 0.15); }
.rtag.scarce { color: var(--cinnabar); background: var(--cinnabar-bg); }
.rtag.ample { color: var(--jade); background: var(--jade-bg); }
.rtag.event { color: var(--sky); background: var(--sky-bg); }

.dlg-reasons { display: flex; gap: 4px; margin-bottom: 10px; }
.dlg-rtag { font-size: 11px; padding: 3px 8px; border-radius: 4px; }

.current-ledger {
  background: var(--surface-ledger);
}

.current-ledger .section-title {
  border-bottom-color: var(--border-ink-soft);
}

.col-buy-btn {
  width: 36px;
  padding: 3px 6px;
  border: 1px solid var(--gold-dark);
  border-radius: var(--radius-sm);
  background: var(--gold-dark);
  color: #fff;
  font-size: 10px;
  cursor: pointer;
  font-family: var(--font-display);
}

.shop-cta {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  width: 100%;
  margin-top: 10px;
  padding: 10px;
  background: var(--gold-dark);
  color: #fff;
  border: none;
  border-radius: var(--radius-btn-sm);
  font-size: 14px;
  letter-spacing: 1px;
  cursor: pointer;
}

/* === 酒馆情报 批次卡片 === */
.batch-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.batch-card {
  background: linear-gradient(145deg, #fff9eb, #f0dfb9);
  border-radius: var(--radius-sm);
  border: 1px solid var(--border-gold-etched);
  box-shadow: var(--shadow-card);
  overflow: hidden;
}

.batch-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 12px 8px;
  background: rgba(122, 90, 16, 0.06);
  border-bottom: 1px dashed var(--border-ink-soft);
}

.batch-meta {
  display: flex;
  align-items: center;
  gap: 6px;
}

.batch-source-tag {
  font-size: 11px;
  font-weight: 700;
  padding: 2px 8px;
  border-radius: var(--radius-badge);
  color: var(--gold-dark);
  background: rgba(201, 168, 76, 0.14);
}

.batch-source-tag.deep {
  color: var(--sky);
  background: var(--sky-bg);
}

.batch-source-tag.gossip {
  color: var(--amber);
  background: var(--amber-bg);
}

.batch-source-tag.route {
  color: var(--jade);
  background: var(--jade-bg);
}

.batch-reliability-tag {
  font-size: 10px;
  font-weight: 600;
  padding: 1px 6px;
  border-radius: 3px;
}

.batch-reliability-tag.exact {
  color: var(--jade);
  background: var(--jade-bg);
}

.batch-reliability-tag.approximate {
  color: var(--amber);
  background: var(--amber-bg);
}

.batch-expire {
  display: flex;
  align-items: center;
  gap: 3px;
  font-size: 10px;
  color: var(--ink-400);
}

.batch-expire.urgent {
  color: var(--cinnabar);
}

.batch-city {
  padding: 8px 12px;
  border-bottom: 1px dashed rgba(92, 82, 72, 0.1);
}

.batch-city:last-child {
  border-bottom: none;
}

.batch-city-name {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 13px;
  font-weight: 700;
  color: var(--ink-800);
  margin-bottom: 6px;
}

.batch-city-goods {
  padding-left: 16px;
}

.ig-row {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 3px 0;
  font-size: 12px;
}

.ig-name { font-weight: 600; color: var(--ink-800); flex: 1; }
.ig-prices { color: var(--ink-600); }

.ig-tag {
  font-size: 10px;
  padding: 1px 5px;
  border-radius: 4px;
  font-weight: 600;
}

.ig-tag.exact { color: var(--jade); background: var(--jade-bg); }
.ig-tag.approx { color: var(--amber); background: var(--amber-bg); }

.empty-tip {
  text-align: center;
  color: var(--ink-400);
  font-size: 12px;
  font-style: italic;
  padding: 16px 0;
}

.tavern-btn {
  display: block;
  width: 100%;
  margin-top: 10px;
  padding: 10px;
  background: var(--gold-dark);
  color: #fff;
  border: none;
  border-radius: var(--radius-btn-sm);
  font-size: 14px;
  letter-spacing: 1px;
  cursor: pointer;
}

/* 购买弹窗 */
.dlg-title { font-family: var(--font-display); font-size: 18px; font-weight: 700; }
.dlg-body { padding: 12px 16px 20px; }
.dlg-price-line { display: flex; justify-content: space-between; font-size: 14px; margin-bottom: 10px; }
.buy-stepper { margin-bottom: 12px; }
.dlg-summary { display: flex; justify-content: space-between; font-size: 13px; color: var(--ink-600); margin-bottom: 4px; }
.dlg-note { font-size: 11px; color: var(--ink-500); line-height: 1.5; margin: 6px 0 0; }
.green { color: var(--jade); font-weight: 700; }
.red { color: var(--cinnabar); font-weight: 700; }

/* ===== 价格解释层：为什么是这个价 ===== */
.why-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 16px;
  height: 16px;
  margin-left: 2px;
  padding: 0;
  border: 1px solid var(--border-gold-etched);
  border-radius: 50%;
  background: transparent;
  color: var(--gold-dark);
  font-size: 10px;
  font-weight: 700;
  line-height: 1;
  cursor: pointer;
  vertical-align: middle;
}
.why-btn.active {
  background: var(--gold-dark);
  color: #fffaf0;
}

.table-row.open {
  background: rgba(201, 168, 76, 0.08);
}

.breakdown {
  margin: 2px 0 8px;
  padding: 10px 12px 8px;
  background: var(--amber-bg);
  border: 1px solid var(--border-gold-etched);
  border-radius: var(--radius-md);
  font-size: 11px;
}
.bd-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 6px;
}
.bd-title { font-size: 13px; font-weight: 700; color: var(--gold-dark); letter-spacing: 0.5px; }
.bd-snapshot { font-size: 10px; color: var(--ink-500); white-space: nowrap; }

.bd-row {
  display: flex;
  align-items: baseline;
  gap: 8px;
  padding: 3px 0;
  border-top: 1px dashed rgba(122, 90, 16, 0.18);
}
.bd-label { flex: 0 0 76px; color: var(--ink-700); font-weight: 600; }
.bd-value { flex: 0 0 52px; text-align: right; font-weight: 700; font-variant-numeric: tabular-nums; }
.bd-value.up { color: var(--cinnabar); }
.bd-value.down { color: var(--jade); }
.bd-value.neutral { color: var(--ink-600); }
.bd-hint { flex: 1; color: var(--ink-500); line-height: 1.4; }

.bd-foot {
  margin-top: 6px;
  padding-top: 6px;
  border-top: 1px dashed rgba(122, 90, 16, 0.18);
  font-size: 10px;
  color: var(--ink-500);
}

/* ===== 城市声望条 ===== */
.reputation-strip {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px 10px;
  margin: 2px 0 10px;
  padding: 7px 10px;
  font-size: 11px;
  color: var(--ink-600);
  background: var(--bg-card);
  border: 1px solid var(--border-light);
  border-radius: var(--radius-sm);
}
.rep-level {
  padding: 1px 8px;
  border-radius: var(--radius-badge);
  background: var(--gold-dark);
  color: #fffaf0;
  font-size: 11px;
  letter-spacing: 1px;
}
.rep-value { font-variant-numeric: tabular-nums; color: var(--ink-800); }
.rep-bonus { color: var(--jade); font-weight: 600; }
.rep-bonus.muted { color: var(--ink-500); font-weight: 400; }
.rep-next { margin-left: auto; color: var(--ink-500); }
</style>
