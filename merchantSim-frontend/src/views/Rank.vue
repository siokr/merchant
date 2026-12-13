<template>
  <div class="rank-page">
    <van-tabs
      v-model:active="activeTab"
      @change="loadRank"
      title-active-color="var(--gold-dark)"
      title-inactive-color="var(--ink-400)"
    >
      <van-tab title="财富榜" />
      <van-tab title="成就榜" />
      <van-tab title="旅行榜" />
      <van-tab title="年度榜" />
    </van-tabs>

    <!-- 年度选择器（仅年度榜显示） -->
    <div v-if="activeTab === 3 && availableYears.length > 0" class="year-picker">
      <button
        v-for="y in availableYears"
        :key="y"
        class="year-chip"
        :class="{ active: selectedYear === y }"
        @click="selectedYear = y; loadRank()"
      >
        第{{ y }}年
      </button>
    </div>

    <div class="rank-list">
      <div
        v-for="(item, idx) in rankings"
        :key="idx"
        class="rank-row stagger-item"
        :style="{ animationDelay: `${idx * 40}ms` }"
      >
        <span class="rank-num" :class="'r' + (idx + 1)">
          <Trophy v-if="idx === 0" :size="18" :stroke-width="2" />
          <template v-else>{{ idx + 1 }}</template>
        </span>
        <van-image
          round width="40" height="40"
          :src="item.avatar || 'https://api.dicebear.com/7.x/adventurer/svg'"
        />
        <div class="rinfo">
          <div class="rname">{{ item.username }}
            <span v-if="item.title" class="rtitle">{{ item.title }}</span>
          </div>
          <div class="rsign">{{ item.signature || '' }}</div>
        </div>
        <span class="rvalue">
          <template v-if="activeTab === 3">
            <div class="score-block">
              <span class="score-num">{{ item.ratingScore != null ? Number(item.ratingScore).toFixed(1) : '0' }}</span>
              <span class="score-label">分</span>
            </div>
          </template>
          <template v-else>{{ rankValue(item) }}</template>
        </span>
      </div>
      <div v-if="rankings.length === 0" class="empty">暂无排名数据</div>
    </div>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { getRankApi } from '../util/request.js'
import { getRankByType, getRanking, getRankingYears } from '../util/api.js'
import { Trophy } from 'lucide-vue-next'

const rankings = ref([])
const activeTab = ref(0)
const availableYears = ref([])
const selectedYear = ref(null)

function rankValue(item) {
  if (activeTab.value === 0) return item.money ? Number(item.money).toFixed(0) + ' 金' : '0 金'
  if (activeTab.value === 1) return (item.achieve_count || 0) + ' 成就'
  return (item.travel_count || 0) + ' 次'
}

async function loadRank() {
  rankings.value = []
  try {
    if (activeTab.value === 0) {
      const res = await getRankApi(); if (res.success) rankings.value = res.data
    } else if (activeTab.value === 1) {
      const res = await getRankByType('achieve'); if (res.success) rankings.value = res.data
    } else if (activeTab.value === 2) {
      const res = await getRankByType('travel'); if (res.success) rankings.value = res.data
    } else if (activeTab.value === 3) {
      const year = selectedYear.value || undefined
      const res = await getRanking(year)
      if (res.success) rankings.value = res.data || []
    }
  } catch { }
}

// 切换到年度榜时加载年份列表
watch(activeTab, async (val) => {
  if (val === 3 && availableYears.value.length === 0) {
    try {
      const res = await getRankingYears()
      if (res.success && res.data) {
        availableYears.value = res.data
        if (res.data.length > 0 && !selectedYear.value) selectedYear.value = res.data[0]
        if (rankings.value.length === 0) loadRank()
      }
    } catch { }
  }
})

loadRank()
</script>

<style scoped>
.rank-page { padding-bottom: 16px; }

.rank-list { padding-top: 10px; }

.rank-row {
  display: flex; align-items: center; gap: 12px;
  background: var(--bg-card); border-radius: var(--radius-sm);
  padding: 12px; margin-bottom: 8px;
  box-shadow: var(--shadow-card); border: 1px solid var(--border-light);
  transition: transform 0.15s ease;
}

.rank-row:active { transform: scale(0.98); }

.rank-num {
  font-weight: 700; font-size: 16px; width: 28px; text-align: center;
  color: var(--ink-400); display: flex; align-items: center; justify-content: center;
}

.rank-num.r1 { color: var(--gold-dark); font-size: 22px; }
.rank-num.r2 { color: var(--ink-600); font-size: 18px; }
.rank-num.r3 { color: var(--amber); font-size: 17px; }

.rinfo { flex: 1; overflow: hidden; }

.rname { font-weight: 600; font-size: 14px; color: var(--ink-900); }

.rtitle {
  font-size: 10px; background: var(--gold); color: white;
  padding: 1px 5px; border-radius: 3px; margin-left: 4px;
}

.rsign {
  font-size: 11px; color: var(--ink-400);
  white-space: nowrap; overflow: hidden; text-overflow: ellipsis;
}

.rvalue { font-weight: 700; color: var(--gold-dark); font-size: 14px; white-space: nowrap; }

.empty { text-align: center; color: var(--ink-400); padding: 40px; }

/* === Year Picker === */
.year-picker {
  display: flex;
  gap: 8px;
  padding: 10px 0;
  flex-wrap: wrap;
}

.year-chip {
  font-family: var(--font-display);
  font-size: 12px;
  padding: 5px 14px;
  border-radius: var(--radius-badge);
  border: 1px solid var(--border-light);
  background: var(--bg-card);
  color: var(--ink-600);
  cursor: pointer;
  transition: all 0.2s;
}

.year-chip.active {
  background: var(--gold-dark);
  color: #fff;
  border-color: var(--gold-dark);
}

/* === Score Block === */
.score-block {
  display: flex;
  align-items: baseline;
  gap: 2px;
}

.score-num {
  font-size: 16px;
  font-weight: 900;
  font-family: var(--font-display);
  color: var(--gold-dark);
}

.score-label {
  font-size: 11px;
  color: var(--ink-400);
}
</style>
