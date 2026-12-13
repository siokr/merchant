<template>
  <div class="inv-page">
    <!-- Page header -->
    <div class="page-header">
      <h2 class="page-title font-display text-title">货栈账册</h2>
      <div class="weight-badge" :class="{ over: weightPercent > 90 }">
        <Weight :size="13" :stroke-width="1.5" />
        <span>{{ (playerStore.usedCapacity || 0).toFixed(0) }}/{{ playerStore.effectiveCarryingCapacity }}</span>
      </div>
    </div>

    <van-tabs
      v-model:active="activeTab"
      title-active-color="var(--gold-dark)"
      title-inactive-color="var(--ink-400)"
      class="inv-tabs"
    >
      <!-- TAB: 商品 -->
      <van-tab title="商品">
        <div class="tab-body">
          <div v-if="myGoods.length > 0" class="summary-row">
            <Package :size="14" :stroke-width="1" />
            {{ myGoods.length }}种货物 / {{ totalQty }}件
          </div>
          <div v-for="g in myGoods" :key="g.id" class="goods-row cargo-row">
            <div class="gr-left">
              <div class="gr-name">{{ g.goods_name }}
                <span class="gr-qty">x{{ g.quantity }}</span>
              </div>
              <div class="gr-meta">购入 {{ g.bought_price }}</div>
            </div>
            <div class="gr-right">
              <div v-if="g.current_sell_price" class="profit-col">
                <span :class="g.current_sell_price >= g.bought_price ? 'green' : 'red'">
                  {{ g.current_sell_price >= g.bought_price ? '+' : '' }}{{ safeMoney(g.current_sell_price - g.bought_price) }}
                </span>
                <button class="sell-btn" @click="showSellDialog(g)">
                  <DollarSign :size="10" :stroke-width="1.5" />
                  卖出
                </button>
              </div>
              <span v-else class="no-sell">此城不收</span>
            </div>
          </div>
          <div v-if="myGoods.length === 0" class="empty">
            <Package :size="40" :stroke-width="1" class="empty-icon" />
            <p>货栈暂无货物</p>
            <p class="empty-hint">先去市场看行情，再前往商店采购</p>
          </div>
        </div>
      </van-tab>

      <!-- TAB: 道具 -->
      <van-tab title="道具">
        <div class="tab-body">
          <div v-if="items.length > 0" class="summary-row">
            <Gem :size="14" :stroke-width="1" />
            {{ items.length }}/10 格
          </div>
          <ItemSlot
            v-for="item in items" :key="item.id" :item="item"
            @use="handleUseItem" @discard="handleDiscardItem"
          />
          <div v-if="items.length === 0" class="empty">
            <Gem :size="40" :stroke-width="1" class="empty-icon" />
            <p>暂无道具</p>
            <p class="empty-hint">旅行中的事件有机会获得道具</p>
          </div>
        </div>
      </van-tab>

      <!-- TAB: 伙伴 -->
      <van-tab title="伙伴">
        <div class="tab-body">
          <div v-if="partners.length > 0" class="summary-row">
            <Users :size="14" :stroke-width="1" />
            {{ partners.length }}/3 人
          </div>
          <PartnerCard
            v-for="p in partners" :key="p.id" :partner="p"
            @dismiss="handleDismiss"
          />
          <div v-if="partners.length === 0" class="empty">
            <Users :size="40" :stroke-width="1" class="empty-icon" />
            <p>暂无伙伴</p>
            <p class="empty-hint">高运气值更容易在旅途中遇到伙伴</p>
          </div>
        </div>
      </van-tab>
    </van-tabs>

    <!-- Sell dialog -->
    <van-dialog v-model:show="sellVisible" :show-cancel-button="true" @confirm="confirmSell">
      <template #title><span class="dlg-title font-display">{{ selectedGoods?.goods_name }}</span></template>
      <div class="dlg-body">
        <p>当地卖出价: <strong>{{ selectedGoods?.current_sell_price }}</strong></p>
        <p :class="sellProfit >= 0 ? 'green' : 'red'">
          {{ sellProfit >= 0 ? '盈利' : '亏损' }} {{ safeMoney(sellProfit) }}
        </p>
        <van-stepper v-model="sellQty" :min="1" :max="selectedGoods?.quantity || 1" />
      </div>
    </van-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { playerStore, syncFromServer, checkNewAchievements } from '../store/playerStore'
import {
  getMyGoods, sellGoods, getPartners, getItems,
  useItem, discardItem, dismissPartner, getPlayerStatus, getAchievements
} from '../util/api'
import { showToast } from 'vant'
import { Package, Weight, Gem, Users, DollarSign } from 'lucide-vue-next'
import ItemSlot from '../components/ItemSlot.vue'
import PartnerCard from '../components/PartnerCard.vue'

const activeTab = ref(0)
const myGoods = ref([])
const partners = ref([])
const items = ref([])
const sellVisible = ref(false)
const selectedGoods = ref(null)
const sellQty = ref(1)

const totalQty = computed(() => myGoods.value.reduce((s, g) => s + (g.quantity || 0), 0))
const sellProfit = computed(() => {
  if (!selectedGoods.value?.current_sell_price) return 0
  return (selectedGoods.value.current_sell_price - selectedGoods.value.bought_price) * sellQty.value
})

const weightPercent = computed(() => {
  if (playerStore.effectiveCarryingCapacity <= 0) return 0
  return Math.min(100, (playerStore.usedCapacity / playerStore.effectiveCarryingCapacity) * 100)
})

function safeMoney(val) {
  const n = Number(val)
  return Number.isFinite(n) ? n.toFixed(0) : '0'
}
function showSellDialog(g) { selectedGoods.value = g; sellQty.value = 1; sellVisible.value = true }

async function confirmSell() {
  try {
    const res = await sellGoods(selectedGoods.value.id, sellQty.value)
    if (res.success) {
      showToast('卖出成功'); await refreshAll()
      const na = await checkNewAchievements({ getAchievements })
      if (na.length > 0) showToast(na[0] + ' 成就解锁')
    } else showToast(res.msg)
  } catch { showToast('卖出失败') }
}

async function handleUseItem({ itemId, quantity }) { const r = await useItem(itemId, quantity); if (r.success) { showToast('使用成功'); await refreshAll() } else showToast(r.msg) }
async function handleDiscardItem({ itemId, quantity }) { const r = await discardItem(itemId, quantity); if (r.success) { showToast('已丢弃'); await refreshAll() } else showToast(r.msg) }
async function handleDismiss(id) { const r = await dismissPartner(id); if (r.success) { showToast('已解雇'); await refreshAll() } else showToast(r.msg) }

async function refreshAll() {
  try { const r = await getMyGoods(); if (r.success) myGoods.value = r.data } catch { }
  try { const r = await getPartners(); if (r.success) partners.value = r.data } catch { }
  try { const r = await getItems(); if (r.success) items.value = r.data } catch { }
  try { const r = await getPlayerStatus(); if (r.success) syncFromServer(r.data) } catch { }
}
onMounted(refreshAll)
</script>

<style scoped>
.inv-page { padding-top: 4px; }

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

/* Weight badge */
.weight-badge {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  font-weight: 600;
  color: var(--amber);
  background: var(--amber-bg);
  padding: 5px 10px;
  border-radius: var(--radius-badge);
  white-space: nowrap;
}

.weight-badge.over {
  color: var(--cinnabar);
  background: var(--cinnabar-bg);
}

.inv-tabs { margin: 0 -12px; }

.tab-body { padding: 10px 0; }

.summary-row {
  font-size: 12px; color: var(--ink-400); margin-bottom: 8px;
  padding: 0 4px; display: flex; align-items: center; gap: 4px;
}

.goods-row {
  display: flex; align-items: center; justify-content: space-between;
  background: var(--surface-ledger); border-radius: var(--radius-sm);
  padding: 10px 12px; margin-bottom: 6px;
  box-shadow: var(--shadow-card); border: 1px solid var(--border-ink-soft);
}

.gr-left { flex: 1; }
.gr-name { font-weight: 600; font-size: 14px; color: var(--ink-900); }
.gr-qty { font-size: 11px; background: var(--ink-200); color: var(--ink-700); padding: 1px 6px; border-radius: 8px; margin-left: 6px; }
.gr-meta { font-size: 12px; color: var(--ink-600); margin-top: 2px; }

.gr-right { flex-shrink: 0; margin-left: 10px; text-align: right; }
.profit-col { display: flex; flex-direction: column; align-items: flex-end; gap: 4px; }

.sell-btn {
  display: flex; align-items: center; gap: 2px;
  border: 1px solid var(--gold); background: transparent; color: var(--gold-dark);
  font-size: 11px; padding: 3px 10px; border-radius: 12px; cursor: pointer;
  font-family: var(--font-display);
  transition: background 0.15s ease;
}

.sell-btn:active { background: rgba(201,168,76,0.1); }

.no-sell { font-size: 11px; color: var(--ink-400); }

.green { color: var(--jade); font-weight: 700; }
.red { color: var(--cinnabar); font-weight: 700; }

.empty { text-align: center; padding: 50px 20px; color: var(--ink-400); }
.empty-icon { display: block; margin: 0 auto 8px; opacity: 0.4; }
.empty-hint { font-size: 12px; color: var(--ink-400); margin-top: 4px; }

.dlg-title { font-size: 17px; font-weight: 700; }
.dlg-body { padding: 12px 16px 20px; }
.dlg-body p { margin: 8px 0; font-size: 14px; }
</style>
