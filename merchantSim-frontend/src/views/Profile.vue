<template>
  <div class="profile-page">
    <!-- Page header with stamp -->
    <div class="page-header">
      <h2 class="page-title font-display text-title">商籍档案</h2>
      <p class="archive-subtitle">记述你的商号、资质、荣誉与往年商旅记录</p>
      <StampChar char="商" variant="ink" :size="40" />
    </div>

    <div class="profile-card">
      <!-- Avatar section -->
      <div class="avatar-section">
        <van-uploader :after-read="onAvatarUpdate">
          <van-image
            round width="72" height="72"
            :src="user.avatar || 'https://api.dicebear.com/7.x/adventurer/svg'"
            class="avatar-img"
          />
          <div class="avatar-tip">点击更换</div>
        </van-uploader>
        <h3 class="username font-display">{{ user.username }}</h3>
        <p class="signature">"{{ user.signature || '暂无格言' }}"</p>
        <div class="title-badge">
          <Award :size="14" :stroke-width="1.5" />
          <span>{{ playerStore.title || '行脚商人' }}</span>
        </div>
      </div>

      <!-- Stat grid -->
      <div class="stat-grid">
        <div class="stat-cell">
          <span class="sc-label">资金</span>
          <span class="sc-value gold">
            <Coins :size="14" :stroke-width="1.5" />
            {{ (playerStore.money || 0).toFixed(0) }}
          </span>
        </div>
        <div class="stat-cell">
          <span class="sc-label">体力</span>
          <span class="sc-value">
            <Heart :size="14" :stroke-width="1.5" />
            {{ playerStore.stamina }}/{{ playerStore.maxStamina }}
          </span>
        </div>
        <div class="stat-cell">
          <span class="sc-label">运气</span>
          <span class="sc-value">
            <Sparkles :size="14" :stroke-width="1.5" />
            {{ playerStore.luck }}
          </span>
        </div>
        <div class="stat-cell">
          <span class="sc-label">魅力</span>
          <span class="sc-value">
            <Star :size="14" :stroke-width="1.5" />
            {{ playerStore.charm }}
            <span class="eff">/{{ playerStore.effectiveCharm }}</span>
          </span>
        </div>
        <div class="stat-cell">
          <span class="sc-label">感知</span>
          <span class="sc-value">
            <Eye :size="14" :stroke-width="1.5" />
            {{ playerStore.perception }}
          </span>
        </div>
        <div class="stat-cell">
          <span class="sc-label">负重</span>
          <span class="sc-value">
            <Weight :size="14" :stroke-width="1.5" />
            {{ playerStore.usedCapacity }}/{{ playerStore.effectiveCarryingCapacity }}
          </span>
        </div>
      </div>

      <!-- Location info -->
      <div class="meta-row">
        <span>
          <Building2 :size="12" :stroke-width="1" />
          所在地: {{ playerStore.currentCityName }}
        </span>
      </div>

      <!-- Quick links -->
      <div class="link-grid">
        <button class="link-card ledger-sheet" @click="activeSubTab = 'achievement'">
          <Trophy :size="20" :stroke-width="1.5" />
          <span>成就册</span>
        </button>
        <button class="link-card ledger-sheet" @click="activeSubTab = 'rank'">
          <BarChart3 :size="20" :stroke-width="1.5" />
          <span>商会榜</span>
        </button>
        <button class="link-card ledger-sheet" @click="onOpenReports">
          <ScrollText :size="20" :stroke-width="1.5" />
          <span>年终账簿</span>
        </button>
      </div>

      <!-- Achievement sub-view -->
      <Transition name="tab">
        <div v-if="activeSubTab === 'achievement'" key="ach" class="sub-tab">
          <div class="sub-header">
            <button class="sub-back font-display" @click="activeSubTab = ''">
              <ArrowLeft :size="14" :stroke-width="1.5" />
              返回档案
            </button>
          </div>
          <AchievementList />
        </div>
      </Transition>

      <!-- Rank sub-view -->
      <Transition name="tab">
        <div v-if="activeSubTab === 'rank'" key="rank" class="sub-tab">
          <div class="sub-header">
            <button class="sub-back font-display" @click="activeSubTab = ''">
              <ArrowLeft :size="14" :stroke-width="1.5" />
              返回档案
            </button>
          </div>
          <RankList />
        </div>
      </Transition>

      <!-- Annual Reports sub-view -->
      <Transition name="tab">
        <div v-if="activeSubTab === 'reports'" key="reports" class="sub-tab">
          <div class="sub-header">
            <button class="sub-back font-display" @click="activeSubTab = ''">
              <ArrowLeft :size="14" :stroke-width="1.5" />
              返回档案
            </button>
          </div>
          <div v-if="reportsLoading" class="reports-loading">加载中...</div>
          <div v-else-if="annualReports.length === 0" class="reports-empty">
            暂无年度报告<br/>
            <span class="reports-hint">每360天自动结算一次</span>
          </div>
          <div v-else class="reports-list">
            <div
              v-for="r in annualReports"
              :key="r.id"
              class="report-card-mini stagger-item"
            >
              <div class="rm-header">
                <span class="rm-year font-display">第{{ r.yearNumber }}年</span>
                <span class="rm-title">{{ r.titleAwarded || '行脚商人' }}</span>
              </div>
              <div class="rm-stats">
                <span>利润 {{ formatNum(r.yearProfit) }}💰</span>
                <span>评分 {{ Number(r.ratingScore || 0).toFixed(1) }}</span>
                <span>出行 {{ r.travelCount || 0 }}次</span>
              </div>
              <div class="rm-best" v-if="r.bestGoodsName && r.bestGoodsName !== '无'">
                最畅销: {{ r.bestGoodsName }} ×{{ r.bestGoodsQty || 0 }}
              </div>
              <div class="rm-footer">
                {{ formatNum(r.finalAssets) }}💰 · {{ r.totalDays }}天 · {{ r.createdAt ? r.createdAt.slice(0, 10) : '' }}
              </div>
            </div>
          </div>
        </div>
      </Transition>

      <!-- Logout -->
      <button v-if="activeSubTab === ''" class="logout-btn font-display" @click="logout">退出登录</button>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, defineAsyncComponent } from 'vue'
import { useRouter } from 'vue-router'
import { showConfirmDialog, showToast, showLoadingToast, closeToast } from 'vant'
import { updateAvatarApi } from '../util/request.js'
import { getMyReports } from '../util/api.js'
import { playerStore, clearState } from '../store/playerStore'
import { clearSession, getUser } from '../util/auth'
import {
  Coins, Heart, Sparkles, Star, Eye, Weight,
  Award, Trophy, BarChart3, ChevronRight, Building2, ArrowLeft, ScrollText
} from 'lucide-vue-next'
import StampChar from '../components/StampChar.vue'

// Lazy-load achievement and rank views
const AchievementList = defineAsyncComponent(() => import('./Achievement.vue'))
const RankList = defineAsyncComponent(() => import('./Rank.vue'))

const router = useRouter()
const user = ref({})
const activeSubTab = ref('')

// Annual reports
const annualReports = ref([])
const reportsLoading = ref(false)

async function onOpenReports() {
  activeSubTab.value = 'reports'
  reportsLoading.value = true
  try {
    const res = await getMyReports()
    if (res.success) annualReports.value = res.data || []
  } catch { annualReports.value = [] }
  finally { reportsLoading.value = false }
}

function formatNum(val) {
  if (val == null) return '0'
  const n = Number(val)
  if (!Number.isFinite(n)) return '0'
  if (Number.isInteger(n)) return n.toString()
  return n.toFixed(0)
}

onMounted(() => {
  const current = getUser()
  if (current) user.value = current
  else router.push('/login')
})

const onAvatarUpdate = async (fileInfo) => {
  const toast = showLoadingToast({ message: '上传中...', forbidClick: true })
  try {
    const res = await updateAvatarApi(user.value.id, fileInfo.file)
    if (res.success) {
      user.value.avatar = res.data; playerStore.avatar = res.data
      localStorage.setItem('user', JSON.stringify(user.value))
      showToast('头像更新成功')
    } else showToast('上传失败')
  } catch { showToast('上传出错') }
  finally { closeToast() }
}

const logout = () => {
  showConfirmDialog({ title: '退出', message: '确定要退出游戏并返回登录页吗？' })
    .then(() => { clearState(); clearSession(); router.replace('/login') })
    .catch(() => { })
}
</script>

<style scoped>
.profile-page { padding-top: 4px; }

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

.profile-card {
  background: var(--surface-ledger);
  border-radius: var(--radius-lg);
  padding: 28px 16px 24px;
  box-shadow: var(--shadow-md);
  border: 1px solid var(--border-ink-soft);
}

.archive-subtitle {
  margin: -6px 0 12px;
  font-size: 12px;
  color: var(--ink-500);
  line-height: 1.6;
}

.avatar-section { text-align: center; margin-bottom: 22px; }
.avatar-img { box-shadow: 0 4px 12px rgba(0,0,0,0.1); }
.avatar-tip { font-size: 11px; color: var(--gold-dark); margin-top: 6px; }
.username { font-size: 20px; margin: 10px 0 2px; color: var(--ink-900); }
.signature { font-size: 13px; color: var(--ink-400); font-style: italic; margin: 0 0 8px; }

.title-badge {
  display: inline-flex; align-items: center; gap: 4px;
  background: linear-gradient(135deg, var(--gold), var(--gold-dark));
  color: white; padding: 6px 14px; border-radius: var(--radius-badge);
  font-size: 13px; font-weight: 600; letter-spacing: 1px;
}

.stat-grid {
  display: grid; grid-template-columns: repeat(3, 1fr); gap: 8px; margin-bottom: 14px;
}

.stat-cell {
  background: var(--parchment-light); border-radius: var(--radius-sm);
  padding: 10px 8px; text-align: center; border: 1px solid var(--border-light);
}

.sc-label { font-size: 11px; color: var(--ink-400); display: block; margin-bottom: 4px; }

.sc-value {
  font-size: 14px; font-weight: 700; color: var(--ink-800);
  display: flex; align-items: center; justify-content: center; gap: 3px;
}

.sc-value.gold { color: var(--gold-dark); }
.eff { font-weight: 400; font-size: 11px; color: var(--ink-400); }

.meta-row {
  display: flex; align-items: center; gap: 4px;
  font-size: 13px; color: var(--ink-600);
  padding: 10px 0; border-top: 1px solid var(--border-light);
  margin-bottom: 14px;
}

.link-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 6px; margin-bottom: 16px; }

.link-card {
  display: flex; flex-direction: column; align-items: center; gap: 4px;
  background: var(--parchment-light); border: 1px solid var(--border-light);
  border-radius: var(--radius-md); padding: 12px 6px; cursor: pointer;
  font-size: 12px; font-weight: 600; color: var(--ink-800);
  font-family: var(--font-display); text-align: center;
  transition: transform 0.15s ease, box-shadow 0.15s ease;
}

.link-card:active { transform: scale(0.96); }
.link-arrow { margin-left: auto; color: var(--ink-400); }

.sub-tab { margin-top: 8px; }

.sub-header { margin-bottom: 10px; }

.sub-back {
  display: inline-flex; align-items: center; gap: 4px;
  background: none; border: none; color: var(--gold-dark);
  font-size: 13px; cursor: pointer; padding: 4px 0;
}

.logout-btn {
  width: 100%; padding: 12px; border: 1px solid var(--cinnabar); border-radius: 24px;
  background: transparent; color: var(--cinnabar); cursor: pointer;
  font-size: 14px; letter-spacing: 1px;
  transition: background 0.15s ease;
}

.logout-btn:active { background: var(--cinnabar-bg); }

/* === Annual Reports === */
.reports-loading,
.reports-empty {
  text-align: center;
  padding: 32px 0;
  color: var(--ink-400);
  font-size: 13px;
}

.reports-hint {
  font-size: 11px;
  color: var(--ink-300);
}

.reports-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.report-card-mini {
  background: var(--parchment-light);
  border-radius: var(--radius-sm);
  padding: 12px;
  border: 1px solid var(--border-light);
}

.rm-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}

.rm-year {
  font-size: 14px;
  font-weight: 700;
  color: var(--ink-900);
  letter-spacing: 1px;
}

.rm-title {
  font-size: 11px;
  background: var(--gold);
  color: #fff;
  padding: 2px 8px;
  border-radius: var(--radius-badge);
  font-weight: 600;
}

.rm-stats {
  display: flex;
  gap: 12px;
  font-size: 12px;
  color: var(--ink-600);
}

.rm-best {
  font-size: 11px;
  color: var(--amber);
  margin-top: 4px;
}

.rm-footer {
  font-size: 10px;
  color: var(--ink-400);
  margin-top: 6px;
}
</style>
