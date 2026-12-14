<template>
  <div class="home-app">
    <!-- ========== TAB: 商路 (Trade Map) ========== -->
    <Transition name="tab" mode="out-in">
      <div v-if="activeTab === 'trade'" key="trade" class="tab-content trade-command-board">
        <!-- Status overlay (semi-transparent) -->
        <div class="status-overlay">
          <div class="so-city">
            <Building2 :size="16" :stroke-width="1.5" />
            <span class="so-city-name font-display">{{ playerStore.currentCityName || '加载中...' }}</span>
          </div>
          <div class="so-right">
            <div class="so-money">
              <Coins :size="14" :stroke-width="1.5" />
              <span class="number-flow" :class="coinFlash">{{ (playerStore.money || 0).toFixed(0) }}</span>
            </div>
            <div class="so-stamina-ring" :style="{ '--pct': staminaPercent }">
              <svg viewBox="0 0 36 36" class="mini-ring-svg">
                <circle cx="18" cy="18" r="14" class="mini-ring-bg" />
                <circle cx="18" cy="18" r="14" class="mini-ring-fill"
                  :stroke-dasharray="staminaPercent * 0.88 + ' 88'" />
              </svg>
              <span class="mini-ring-text">{{ playerStore.stamina }}</span>
            </div>
          </div>
        </div>

        <!-- Days / Year bar -->
        <div class="days-bar">
          <div class="days-left">
            <Calendar :size="13" :stroke-width="1.5" />
            <span class="days-text">第 {{ playerStore.totalDays || 0 }} 天</span>
            <span class="days-sep">·</span>
            <span class="days-text">第{{ playerStore.yearNumber || 1 }}年</span>
          </div>
          <div class="days-right">
            <span class="days-countdown">距结算 {{ playerStore.daysUntilSettlement || 0 }} 天</span>
          </div>
        </div>

        <!-- 进行中的委托（点击回到酒馆布告） -->
        <div v-if="activeQuests.length > 0" class="quest-strip" @click="goQuestBoard">
          <span class="quest-strip-tag font-display">委托 {{ activeQuests.length }}/3</span>
          <span class="quest-strip-line">{{ activeQuestLine }}</span>
          <ChevronRight :size="14" :stroke-width="1.5" />
        </div>

        <!-- Trade Map area -->
        <div class="atlas-panel merchant-panel">
          <TradeMap
            :cities="mapCities"
            :routes="mapRoutes"
            :current-city-id="playerStore.currentCityId"
            :selected-city-id="selectedCityId"
            :selected-route-id="selectedRouteId"
            @select-city="onMapCitySelect"
            @select-route="onMapRouteSelect"
          />
        </div>

        <!-- Route cards (horizontal scroll) + Depart button -->
        <div class="route-section ledger-sheet">
          <div class="section-header">
            <span class="section-label font-display">
              {{ selectedCityId ? '前往 ' + (selectedCityName || '目的地') : '选择目的地' }}
            </span>
            <span class="section-hint">
              <template v-if="selectedRouteId">已选路线，点击出发</template>
              <template v-else-if="selectedCityId">请选择一条路线</template>
              <template v-else>点击地图上的城市选择目的地</template>
            </span>
          </div>

          <div v-if="filteredRoutes.length > 0" class="route-scroll">
            <div
              v-for="r in filteredRoutes"
              :key="r.id"
              class="route-card route-slip"
              :class="[dangerBorderClass(r.danger_level), { 'route-card--selected': selectedRouteId === r.id }]"
              @click="onRouteCardClick(r)"
            >
              <div class="rc-top">
                <span class="rc-city font-display">{{ r.to_city_name }}</span>
                <span class="rc-danger" :class="dangerTextClass(r.danger_level)">险{{ r.danger_level }}</span>
              </div>
              <div class="rc-stats">
                <span>{{ r.distance }}里</span>
                <span>{{ (r.toll_fee || 0) }}~{{ Math.round((r.toll_fee || 0) * 1.5) }}金</span>
              </div>
              <div class="rc-cost">
                体力 {{ travelCost(r) }}
              </div>
              <div v-if="selectedRouteId === r.id" class="rc-check">
                <CheckCircle2 :size="16" :stroke-width="2" />
              </div>
            </div>
          </div>
          <div v-else class="route-empty">
            {{ selectedCityId ? '没有前往该城市的路线' : '点击地图上的城市选择目的地' }}
          </div>

          <!-- Depart button -->
          <button
            class="depart-btn"
            :disabled="!selectedRouteId || traveling || (selectedRoute && playerStore.stamina < travelCost(selectedRoute))"
            @click="handleTravel"
          >
            <ArrowRight v-if="!traveling" :size="18" :stroke-width="2.5" />
            <span v-if="departDisabledReason">{{ departDisabledReason }}</span>
            <span v-else>
              启程 ({{ playerStore.stamina }} &rarr; {{ playerStore.stamina - travelCost(selectedRoute) }})
            </span>
          </button>
        </div>

        <!-- Quick status chips -->
        <div class="quick-status">
          <StatChip label="幸运" :value="playerStore.effectiveLuck" :icon="Sparkles" variant="luck" />
          <StatChip label="魅力" :value="playerStore.effectiveCharm" :icon="Star" variant="charm" />
        </div>

        <!-- Rest section — more prominent -->
        <div class="rest-section merchant-panel">
          <div class="rest-header">
            <Heart :size="14" :stroke-width="1.5" />
            <span class="rest-label font-display">恢复体力</span>
            <span class="rest-current">{{ playerStore.stamina }}/{{ playerStore.maxStamina }}</span>
          </div>
          <div class="rest-btns">
            <button
              class="rest-btn inn"
              :disabled="playerStore.money < restCost || resting"
              @click="handleRest('paid')"
            >
              <div class="rest-btn-icon">
                <Bed :size="20" :stroke-width="1.5" />
              </div>
              <div class="rest-btn-text">
                <span class="rest-btn-title">住店休息</span>
                <span class="rest-btn-sub">{{ restCost }} 金币</span>
              </div>
            </button>
            <button
              class="rest-btn camp"
              :disabled="resting"
              @click="handleRest('free')"
            >
              <div class="rest-btn-icon">
                <Tent :size="20" :stroke-width="1.5" />
              </div>
              <div class="rest-btn-text">
                <span class="rest-btn-title">就地露宿</span>
                <span class="rest-btn-sub">免费 · 有露营风险</span>
                <span v-if="playerStore.guardDetails && playerStore.guardDetails.length > 0" class="rest-btn-tip">护卫保护中</span>
              </div>
            </button>
          </div>
        </div>

        <!-- Stamina warning -->
        <div v-if="playerStore.stamina < minStaminaRequired" class="warning-strip font-display">
          <AlertTriangle :size="14" />
          体力不足以出发，请先休息恢复
        </div>

        <!-- Travel log (下拉展开) -->
        <div class="log-section">
          <div class="section-header" @click="logExpanded = !logExpanded">
            <span class="section-label font-display">旅行记录</span>
            <ChevronDown
              :size="16"
              :stroke-width="1.5"
              class="log-chevron"
              :class="{ expanded: logExpanded }"
            />
          </div>
          <Transition name="tab">
            <div v-if="logExpanded" class="log-list">
              <div
                v-for="(log, idx) in logs"
                :key="log.id"
                class="log-card stagger-item"
                :style="{ animationDelay: `${idx * 50}ms` }"
              >
                <div class="log-route font-display">
                  {{ log.fromCityName }} <ArrowRight :size="12" /> {{ log.toCityName }}
                </div>
                <div class="log-desc">{{ log.eventDesc }}</div>
                <div class="log-footer">
                  <span :class="getDisplayedTravelProfit(log) >= 0 ? 'green' : 'red'">
                    {{ getDisplayedTravelProfit(log) >= 0 ? '+' : '' }}{{ getDisplayedTravelProfit(log) }}
                  </span>
                  <span class="log-balance">余额 {{ log.balanceSnapshot }}</span>
                </div>
              </div>
              <div v-if="logs.length === 0" class="log-empty">暂无旅行记录</div>
            </div>
          </Transition>
        </div>

        <!-- Event modal -->
        <EventModal v-model:show="showEvent" :event="lastEvent" @chosen="refreshStatus" />

        <!-- Annual report popup -->
        <AnnualReportPopup
          :show="showReport"
          :report="lastReport"
          @close="showReport = false"
        />
      </div>

      <!-- ========== TAB: 商路情报 ========== -->
      <div v-else-if="activeTab === 'market'" key="market" class="tab-content">
        <MarketBoard />
      </div>

      <!-- ========== TAB: 背包 (Inventory) ========== -->
      <div v-else-if="activeTab === 'inventory'" key="inventory" class="tab-content">
        <InventoryHub />
      </div>

      <!-- ========== TAB: 酒馆 (Tavern) ========== -->
      <div v-else-if="activeTab === 'tavern'" key="tavern" class="tab-content">
        <TavernRoom />
      </div>

      <!-- ========== TAB: 档案 (Profile) ========== -->
      <div v-else-if="activeTab === 'profile'" key="profile" class="tab-content">
        <ProfileHub />
      </div>
    </Transition>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch, inject, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { playerStore, syncFromServer, checkNewAchievements } from '../store/playerStore'
import { getUser } from '../util/auth'
import { getRoutes, doTravel, getTravelLogs, getPlayerStatus, doRest, getMyGoods, getAchievements, getLatestReport, getMyQuests } from '../util/api'
import { normalizeQuest, questSummary } from '../util/questView'
import { showToast } from 'vant'
import {
  Building2, Coins, ArrowRight, Bed, Tent, Sparkles, Star,
  AlertTriangle, ChevronDown, Heart, CheckCircle2, Calendar, ChevronRight
} from 'lucide-vue-next'

// Components
import TradeMap from '../components/TradeMap.vue'
import StatChip from '../components/StatChip.vue'
import EventModal from '../components/EventModal.vue'
import AnnualReportPopup from '../components/AnnualReportPopup.vue'
import MarketBoard from '../views/MarketInfo.vue'
import InventoryHub from '../views/Inventory.vue'
import TavernRoom from '../views/Tavern.vue'
import ProfileHub from '../views/Profile.vue'
import { getDisplayedTravelProfit } from '../util/travelLogAmounts.js'

const route = useRoute()
const router = useRouter()

// Active tab from query param
const activeTab = computed(() => {
  const tab = route.query.tab
  if (['trade', 'market', 'inventory', 'tavern', 'profile'].includes(tab)) return tab
  return 'trade'
})

// Ensure default tab on mount
onMounted(() => {
  if (!route.query.tab) {
    router.replace({ path: '/home', query: { tab: 'trade' } })
  }
})

// -- Trade tab state --
const routes = ref([])
const logs = ref([])
const selectedRouteId = ref(null)
const selectedCityId = ref(null)
const traveling = ref(false)
const resting = ref(false)
const showEvent = ref(false)
const lastEvent = ref(null)
const logExpanded = ref(false)

// Annual report popup
const showReport = ref(false)
const lastReport = ref(null)

// Coin number flow animation
const coinFlash = ref('')
let prevMoney = playerStore.money
watch(() => playerStore.money, (newVal) => {
  if (newVal > prevMoney) coinFlash.value = 'up'
  else if (newVal < prevMoney) coinFlash.value = 'down'
  else return
  prevMoney = newVal
  nextTick(() => { setTimeout(() => { coinFlash.value = '' }, 400) })
})

const triggerAchievement = inject('triggerAchievement', () => {})

const staminaPercent = computed(() =>
  playerStore.maxStamina > 0 ? (playerStore.stamina / playerStore.maxStamina) * 100 : 0
)

const selectedRoute = computed(() =>
  routes.value.find(r => r.id === selectedRouteId.value)
)

const departDisabledReason = computed(() => {
  if (!selectedRouteId.value) return '请选择目的地'
  if (traveling.value) return '出发中...'
  if (selectedRoute.value && playerStore.stamina < travelCost(selectedRoute.value)) return '体力不足，请先休息'
  return ''
})

const restCost = computed(() => {
  const id = playerStore.currentCityId
  if (id === 1 || id === 3) return 15; if (id === 2) return 20
  if (id === 4) return 25; if (id === 5) return 30; return 20
})

const minStaminaRequired = computed(() => {
  if (routes.value.length === 0) return Infinity
  return Math.min(...routes.value.map(r => travelCost(r)))
})

function travelCost(route) {
  if (!route) return 0
  return 1 + Math.floor(route.distance / 300)
}

function dangerBorderClass(level) {
  if (level >= 50) return 'danger-high'
  if (level >= 25) return 'danger-mid'
  return 'danger-low'
}

function dangerTextClass(level) {
  if (level >= 50) return 'text-danger'
  if (level >= 25) return 'text-warn'
  return 'text-safe'
}

const cityNameFallback = {
  1: '洛阳',
  2: '金陵',
  3: '长安',
  4: '敦煌',
  5: '楼兰',
}

function resolveCityName(cityId, apiName) {
  if (apiName) return apiName
  if (cityId == playerStore.currentCityId && playerStore.currentCityName) return playerStore.currentCityName
  return cityNameFallback[Number(cityId)] || '未知城市'
}

// Map data
const mapCities = computed(() => {
  // Deduplicate cities from routes
  const cityMap = new Map()
  for (const r of routes.value) {
    if (!cityMap.has(r.from_city_id)) {
      cityMap.set(r.from_city_id, { id: r.from_city_id, name: resolveCityName(r.from_city_id, r.from_city_name) })
    }
    if (!cityMap.has(r.to_city_id)) {
      cityMap.set(r.to_city_id, { id: r.to_city_id, name: resolveCityName(r.to_city_id, r.to_city_name) })
    }
  }
  return Array.from(cityMap.values())
})

const mapRoutes = computed(() => {
  return routes.value.map(r => ({
    id: r.id,
    fromId: r.from_city_id,
    toId: r.to_city_id,
    distance: r.distance,
    dangerLevel: r.danger_level,
  }))
})

const selectedCityName = computed(() => {
  if (!selectedCityId.value) return ''
  const city = mapCities.value.find(c => c.id == selectedCityId.value)
  return city ? city.name : ''
})

// Filter routes: from current city TO selected destination (or all from current city)
const filteredRoutes = computed(() => {
  const fromId = playerStore.currentCityId
  if (!fromId) return []
  const destId = selectedCityId.value
  if (destId) {
    return routes.value.filter(r => r.from_city_id == fromId && r.to_city_id == destId)
  }
  return routes.value.filter(r => r.from_city_id == fromId)
})

function onMapCitySelect(city) {
  if (selectedCityId.value === city.id) {
    // Deselect if clicking the same city
    selectedCityId.value = null
    selectedRouteId.value = null
    return
  }
  // Clicking current city: you're already here, just show all outgoing routes
  if (city.id == playerStore.currentCityId) {
    selectedCityId.value = null
    selectedRouteId.value = null
    showToast('你已在此城')
    return
  }
  selectedCityId.value = city.id
  // Auto-select route from current city to this destination (if exactly one)
  const matching = routes.value.filter(
    r => r.from_city_id == playerStore.currentCityId && r.to_city_id == city.id
  )
  selectedRouteId.value = matching.length === 1 ? matching[0].id : null
}

function onMapRouteSelect(route) {
  if (!route || !route.id) return
  selectedRouteId.value = selectedRouteId.value === route.id ? null : route.id
  if (selectedRouteId.value) {
    selectedCityId.value = route.toId
  }
}

function onRouteCardClick(route) {
  selectedRouteId.value = selectedRouteId.value === route.id ? null : route.id
}

async function refreshStatus() {
  const oldYear = playerStore.lastSettledYear || playerStore.yearNumber || 1
  const [statsRes, goodsRes] = await Promise.all([getPlayerStatus(), getMyGoods()])
  if (statsRes.success) {
    syncFromServer(statsRes.data)
    // 检测年度结算触发
    const newYear = statsRes.data.yearNumber || 1
    if (newYear > oldYear && oldYear > 0) {
      playerStore.lastSettledYear = newYear
      const reportRes = await getLatestReport()
      if (reportRes.success && reportRes.data) {
        lastReport.value = reportRes.data
        showReport.value = true
      }
    }
  }
  if (goodsRes.success) playerStore.goods = goodsRes.data
}

async function loadRoutes() {
  const res = await getRoutes()
  if (res.success) routes.value = res.data
}

async function loadLogs() {
  const res = await getTravelLogs()
  if (res.success) logs.value = res.data
}

// ===== 进行中的委托（商路页顶部提示条） =====
const activeQuests = ref([])
const activeQuestLine = computed(() => activeQuests.value.map(questSummary).join('；'))

async function loadQuests() {
  try {
    const res = await getMyQuests()
    if (res && res.success) activeQuests.value = (res.data || []).map(normalizeQuest)
  } catch {
    // 错误提示已由 util/http.js 统一处理
  }
}

function goQuestBoard() {
  router.replace({ path: '/home', query: { tab: 'tavern' } })
}

async function handleTravel() {
  if (!selectedRouteId.value) return
  traveling.value = true
  try {
    const res = await doTravel(selectedRouteId.value)
    if (res.success) {
      lastEvent.value = res.data
      showEvent.value = true
      await refreshStatus()
      await loadLogs()
      await loadRoutes()
      await loadQuests()
      const newAch = await checkNewAchievements({ getAchievements })
      if (newAch.length > 0) {
        triggerAchievement(newAch[0])
        showToast(newAch[0] + (newAch.length > 1 ? ' 等' + newAch.length + '项成就解锁' : ' 成就解锁'))
      }
      selectedRouteId.value = null
      selectedCityId.value = null
    } else {
      showToast(res.msg || '旅行失败')
    }
  } catch (e) {
    showToast('网络错误')
  } finally {
    traveling.value = false
  }
}

async function handleRest(type) {
  resting.value = true
  try {
    const res = await doRest(type)
    if (res.success) {
      await refreshStatus()
      showToast(res.data || '休息完毕')
    } else {
      showToast(res.msg)
    }
  } catch (e) { showToast('休息失败') }
  finally { resting.value = false }
}

onMounted(async () => {
  const u = getUser()
  if (u) {
    playerStore.id = u.id; playerStore.username = u.username; playerStore.avatar = u.avatar
  }
  await refreshStatus()
  await loadRoutes()
  await loadLogs()
  await loadQuests()
})
</script>

<style scoped>
.home-app {
  min-height: 100vh;
  padding-bottom: 16px;
}

.tab-content {
  padding: 0 12px 32px;
}

/* === Status Overlay === */
.status-overlay {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 4px 8px;
  position: sticky;
  top: 0;
  z-index: 10;
  background: linear-gradient(180deg, var(--parchment-light) 80%, transparent);
}

.so-city {
  display: flex;
  align-items: center;
  gap: 6px;
  color: var(--gold-dark);
}

.so-city-name {
  font-size: 18px;
  font-weight: 700;
  color: var(--ink-900);
  letter-spacing: 2px;
}

.so-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.so-money {
  display: flex;
  align-items: center;
  gap: 3px;
  background: linear-gradient(135deg, var(--gold), var(--gold-dark));
  color: white;
  padding: 4px 10px;
  border-radius: var(--radius-badge);
  font-size: 13px;
  font-weight: 600;
}

.so-stamina-ring {
  width: 36px; height: 36px; position: relative; flex-shrink: 0;
}

.mini-ring-svg { width: 100%; height: 100%; transform: rotate(-90deg); }

.mini-ring-bg {
  fill: none; stroke: var(--ink-200); stroke-width: 4;
}

.mini-ring-fill {
  fill: none; stroke: var(--jade); stroke-width: 4; stroke-linecap: round;
  transition: stroke-dasharray 0.4s ease;
}

.mini-ring-text {
  position: absolute; inset: 0; display: flex; align-items: center;
  justify-content: center; font-size: 10px; font-weight: 700; color: var(--jade);
}

/* === Days Bar === */
.days-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 4px 4px 4px;
  font-size: 11px;
  color: var(--ink-500);
}

.days-left {
  display: flex;
  align-items: center;
  gap: 4px;
}

.days-text {
  font-family: var(--font-display);
  letter-spacing: 1px;
}

.days-sep {
  color: var(--ink-300);
}

.days-countdown {
  font-family: var(--font-display);
  color: var(--amber);
  font-weight: 600;
}

/* === Route Section === */
.route-section {
  background: var(--bg-card);
  border-radius: var(--radius-md);
  padding: 14px;
  margin-top: 10px;
  box-shadow: var(--shadow-card);
  border: 1px solid var(--border-light);
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}

.section-label {
  font-size: 15px;
  font-weight: 700;
  color: var(--ink-800);
}

.section-hint {
  font-size: 11px;
  color: var(--ink-400);
}

.route-scroll {
  display: flex;
  gap: 8px;
  overflow-x: auto;
  padding-bottom: 4px;
  -webkit-overflow-scrolling: touch;
  scrollbar-width: none;
}

.route-scroll::-webkit-scrollbar { display: none; }

.route-card {
  position: relative;
  flex-shrink: 0;
  width: 130px;
  background: var(--parchment-light);
  border-radius: var(--radius-sm);
  padding: 10px 12px;
  border-left: 3px solid var(--border-light);
  cursor: pointer;
  transition: transform 0.15s ease, box-shadow 0.15s ease, border-color 0.2s ease, background 0.2s ease;
}

.route-card:active { transform: scale(0.96); }

.route-card--selected {
  border-left-width: 4px;
  box-shadow: var(--shadow-md);
  transform: translateY(-1px);
  background: linear-gradient(135deg, rgba(201,168,76,0.06), var(--parchment-light));
}

.rc-check {
  position: absolute;
  top: 6px;
  right: 6px;
  color: var(--jade);
}

.route-card.danger-low { border-left-color: var(--jade); }
.route-card.danger-mid { border-left-color: var(--amber); }
.route-card.danger-high { border-left-color: var(--cinnabar); }

.rc-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 4px;
}

.rc-city {
  font-size: 15px;
  font-weight: 700;
  color: var(--ink-900);
}

.rc-danger {
  font-size: 10px;
  font-weight: 700;
  padding: 1px 5px;
  border-radius: 4px;
}

.rc-danger.text-safe { color: var(--jade); background: var(--jade-bg); }
.rc-danger.text-warn { color: var(--amber); background: var(--amber-bg); }
.rc-danger.text-danger { color: var(--cinnabar); background: var(--cinnabar-bg); }

.rc-stats {
  font-size: 11px;
  color: var(--ink-600);
  display: flex;
  gap: 6px;
  margin-bottom: 2px;
}

.rc-cost {
  font-size: 10px;
  color: var(--jade);
  font-weight: 600;
}

.route-empty {
  font-size: 13px;
  color: var(--ink-400);
  padding: 16px 0;
  text-align: center;
}

/* === Depart Button === */
.depart-btn {
  width: 100%;
  margin-top: 12px;
  padding: 12px;
  border: none;
  border-radius: var(--radius-btn-lg);
  background: linear-gradient(135deg, var(--gold-dark), #6b4f0e);
  color: white;
  font-family: var(--font-display);
  font-size: 15px;
  font-weight: 700;
  letter-spacing: 2px;
  cursor: pointer;
  box-shadow: 0 4px 14px rgba(139,105,20,0.3);
  transition: transform 0.15s ease, opacity 0.15s ease;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
}

.depart-btn:disabled { opacity: 0.4; cursor: not-allowed; transform: none; }
.depart-btn:active:not(:disabled) { transform: scale(0.97); }

/* === Quick Status === */
.quick-status {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 4px;
  flex-wrap: wrap;
}

/* === Rest Section === */
.rest-section {
  background: var(--bg-card);
  border-radius: var(--radius-md);
  padding: 12px 14px;
  margin: 8px 4px;
  box-shadow: var(--shadow-card);
  border: 1px solid var(--border-light);
}

.rest-header {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 10px;
  color: var(--jade);
}

.rest-label {
  font-size: 14px;
  font-weight: 700;
  color: var(--ink-800);
  flex: 1;
}

.rest-current {
  font-size: 12px;
  color: var(--jade);
  font-weight: 700;
}

.rest-btns {
  display: flex;
  gap: 8px;
}

.rest-btn {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px;
  border-radius: var(--radius-md);
  cursor: pointer;
  font-family: var(--font-display);
  transition: all 0.15s ease;
  border: 2px solid transparent;
}

.rest-btn:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

.rest-btn:active:not(:disabled) {
  transform: scale(0.96);
}

.rest-btn.inn {
  background: linear-gradient(135deg, rgba(201,168,76,0.1), rgba(201,168,76,0.05));
  border-color: var(--gold);
}

.rest-btn.inn:hover:not(:disabled) {
  background: linear-gradient(135deg, rgba(201,168,76,0.2), rgba(201,168,76,0.1));
}

.rest-btn.camp {
  background: linear-gradient(135deg, rgba(92,82,72,0.06), rgba(92,82,72,0.02));
  border-color: var(--ink-300);
}

.rest-btn.camp:hover:not(:disabled) {
  background: linear-gradient(135deg, rgba(92,82,72,0.12), rgba(92,82,72,0.06));
}

.rest-btn-icon {
  width: 36px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  flex-shrink: 0;
}

.rest-btn.inn .rest-btn-icon {
  background: var(--gold);
  color: white;
}

.rest-btn.camp .rest-btn-icon {
  background: var(--ink-300);
  color: white;
}

.rest-btn-text {
  display: flex;
  flex-direction: column;
  text-align: left;
}

.rest-btn-title {
  font-size: 14px;
  font-weight: 700;
  color: var(--ink-800);
}

.rest-btn-sub {
  font-size: 11px;
  color: var(--ink-500);
  margin-top: 1px;
}

.rest-btn-tip {
  font-size: 10px;
  color: var(--jade);
  font-weight: 600;
  margin-top: 2px;
}

/* === Warning === */
.warning-strip {
  display: flex;
  align-items: center;
  gap: 6px;
  background: var(--cinnabar-bg);
  color: var(--cinnabar);
  font-size: 13px;
  padding: 8px 12px;
  border-radius: var(--radius-sm);
  margin: 8px 4px;
}

/* === Travel Log === */
.log-section {
  margin-top: 8px;
  padding: 0 4px;
}

.section-header {
  cursor: pointer;
  user-select: none;
}

.log-chevron {
  color: var(--ink-400);
  transition: transform 0.25s ease;
}

.log-chevron.expanded {
  transform: rotate(180deg);
}

.log-list {
  margin-top: 8px;
}

.log-card {
  background: var(--bg-card);
  border-radius: var(--radius-sm);
  padding: 10px 12px;
  margin-bottom: 6px;
  box-shadow: var(--shadow-card);
  border: 1px solid var(--border-light);
}

.log-route {
  font-size: 12px;
  color: var(--gold-dark);
  font-weight: 600;
  margin-bottom: 3px;
  display: flex;
  align-items: center;
  gap: 4px;
}

.log-desc { font-size: 13px; color: var(--ink-800); margin-bottom: 4px; line-height: 1.5; }

.log-footer { display: flex; justify-content: space-between; font-size: 12px; }

.green { color: var(--jade); font-weight: 700; }
.red { color: var(--cinnabar); font-weight: 700; }
.log-balance { color: var(--ink-400); }

.log-empty {
  text-align: center;
  color: var(--ink-400);
  font-size: 13px;
  padding: 16px;
}

.trade-command-board {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.atlas-panel {
  padding: 8px;
}

.atlas-panel :deep(.trade-map-container) {
  min-height: 226px;
}

.route-section.ledger-sheet,
.rest-section.merchant-panel {
  padding: 14px;
  overflow: hidden;
}

.route-section.ledger-sheet::before,
.rest-section.merchant-panel::before {
  opacity: 0.42;
}

.route-card.route-slip {
  min-width: 132px;
  border-color: var(--border-gold-etched);
  background: linear-gradient(145deg, #fff9ea, #efdfba);
}

.route-card.route-slip.route-card--selected {
  box-shadow: var(--shadow-selected);
  transform: translateY(-2px);
}

.route-card.route-slip .rc-city {
  color: var(--ink-900);
  letter-spacing: 1px;
}

.depart-btn {
  position: relative;
  overflow: hidden;
}

.depart-btn:not(:disabled) {
  color: #fff;
  background: linear-gradient(135deg, var(--gold), var(--gold-dark));
  box-shadow: var(--shadow-seal);
}

.depart-btn:not(:disabled)::after {
  content: '';
  position: absolute;
  inset: 0;
  pointer-events: none;
  background: linear-gradient(90deg, transparent, rgba(255,255,255,0.22), transparent);
  transform: translateX(-120%);
  animation: depart-glint 2.8s ease-in-out infinite;
}

.rest-btn {
  position: relative;
  border-color: var(--border-ink-soft);
  background: rgba(255, 249, 235, 0.82);
}

.rest-btn.inn {
  box-shadow: inset 3px 0 0 rgba(201,168,76,0.45);
}

.rest-btn.camp {
  box-shadow: inset 3px 0 0 rgba(91,140,90,0.38);
}

.log-card {
  position: relative;
  border-left: 3px solid rgba(201,168,76,0.42);
  background: rgba(255, 249, 235, 0.72);
}

@keyframes depart-glint {
  0%, 45% { transform: translateX(-120%); }
  70%, 100% { transform: translateX(120%); }
}

@media (prefers-reduced-motion: reduce) {
  .depart-btn:not(:disabled)::after {
    animation: none;
  }
}

/* 进行中的委托提示条 */
.quest-strip {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0 14px 10px;
  padding: 8px 12px;
  font-size: 11px;
  color: var(--gold-dark);
  background: var(--amber-bg);
  border: 1px solid var(--border-gold-etched);
  border-radius: var(--radius-sm);
  cursor: pointer;
}
.quest-strip-tag {
  font-weight: 700;
  letter-spacing: 1px;
  white-space: nowrap;
  flex-shrink: 0;
}
.quest-strip-line {
  flex: 1;
  min-width: 0;
  color: var(--ink-600);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
