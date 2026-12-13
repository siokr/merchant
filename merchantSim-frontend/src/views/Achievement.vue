<template>
  <div class="ach-page">
    <!-- Title badge -->
    <div class="title-badge">
      <Trophy :size="22" :stroke-width="2" />
      <span class="title-text font-display">{{ title }}</span>
    </div>

    <van-tabs
      v-model:active="activeTab"
      title-active-color="var(--gold-dark)"
      title-inactive-color="var(--ink-400)"
      sticky
    >
      <van-tab title="全部" />
      <van-tab title="财富" />
      <van-tab title="探索" />
      <van-tab title="交易" />
      <van-tab title="收藏" />
      <van-tab title="风险" />
    </van-tabs>

    <div class="ach-list">
      <div
        v-for="(a, idx) in filteredAchievements"
        :key="a.achieveId"
        class="ach-card stagger-item"
        :class="{ done: a.completed }"
        :style="{ animationDelay: `${idx * 40}ms` }"
      >
        <span class="ach-icon">{{ a.icon }}</span>
        <div class="ach-info">
          <span class="ach-name">{{ a.name }}</span>
          <span class="ach-desc">{{ a.description }}</span>
          <div class="ach-bar-wrap">
            <div class="ach-bar">
              <div class="ach-fill" :class="{ full: a.completed }"
                :style="{ width: achievePercent(a) + '%' }"></div>
            </div>
            <span class="ach-num">{{ a.progress }}/{{ a.targetValue }}</span>
          </div>
        </div>
        <CheckCircle v-if="a.completed" :size="20" :stroke-width="2" class="done-mark" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { getAchievements } from '../util/api'
import { showToast } from 'vant'
import { Trophy, CheckCircle } from 'lucide-vue-next'

const achievements = ref([])
const title = ref('行脚商人')
const activeTab = ref(0)
const tabMap = ['', 'wealth', 'explore', 'trade', 'collection', 'risk']

const filteredAchievements = computed(() => {
  const cat = tabMap[activeTab.value]
  if (!cat) return achievements.value
  return achievements.value.filter(a => a.category === cat)
})

function achievePercent(a) {
  if (a.completed) return 100
  if (a.targetValue <= 0) return 0
  return Math.min(100, (a.progress / a.targetValue) * 100)
}

onMounted(async () => {
  try {
    const res = await getAchievements()
    if (res.success) {
      achievements.value = res.data.achievements || []
      title.value = res.data.title || '行脚商人'
    }
  } catch { showToast('加载失败') }
})
</script>

<style scoped>
.ach-page { padding-bottom: 16px; }

.title-badge {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  background: linear-gradient(135deg, var(--gold), var(--gold-dark));
  color: white;
  padding: 16px;
  border-radius: var(--radius-md);
  margin-bottom: 10px;
  box-shadow: 0 4px 14px rgba(139,105,20,0.2);
}

.title-text {
  font-size: 22px;
  font-weight: 700;
  letter-spacing: 3px;
}

.ach-list { padding-top: 8px; }

.ach-card {
  display: flex;
  align-items: center;
  gap: 12px;
  background: var(--bg-card);
  border-radius: var(--radius-sm);
  padding: 12px;
  margin-bottom: 6px;
  box-shadow: var(--shadow-card);
  border: 1px solid var(--border-light);
  transition: border-color 0.2s ease;
}

.ach-card.done {
  border-color: var(--jade);
  background: #f8faf6;
}

.ach-icon { font-size: 28px; flex-shrink: 0; }

.ach-info { flex: 1; min-width: 0; }

.ach-name { font-weight: 700; font-size: 14px; color: var(--ink-900); }

.ach-desc { font-size: 11px; color: var(--ink-400); display: block; margin: 1px 0 4px; }

.ach-bar-wrap { display: flex; align-items: center; gap: 8px; }

.ach-bar {
  flex: 1; height: 5px; background: var(--ink-200);
  border-radius: 3px; overflow: hidden;
}

.ach-fill {
  height: 100%; background: var(--gold);
  border-radius: 3px; transition: width 0.4s ease;
}

.ach-fill.full { background: var(--jade); }

.ach-num { font-size: 11px; color: var(--ink-600); white-space: nowrap; }

.done-mark { color: var(--jade); flex-shrink: 0; }
</style>
