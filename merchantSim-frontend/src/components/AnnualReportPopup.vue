<template>
  <van-overlay :show="show" :duration="0.3" :z-index="2000" @click="close">
    <div class="report-overlay" @click.stop>
      <div class="report-card">

        <!-- 标题 -->
        <div class="report-header">
          <div class="year-badge font-display">第{{ report?.yearNumber }}年</div>
          <div class="report-title font-display">年度商旅报告</div>
          <div class="report-subtitle">商帮总会 · 年度结算</div>
        </div>

        <!-- 评级 -->
        <div class="rating-section">
          <div class="rating-score">{{ formattedScore }}</div>
          <div class="rating-divider"></div>
          <div class="rating-title font-display">{{ report?.titleAwarded || '行脚商人' }}</div>
        </div>

        <!-- 核心数据 -->
        <div class="stats-grid">
          <div class="stat-item">
            <div class="stat-icon">💰</div>
            <div class="stat-value">{{ report?.yearProfit != null ? formatNum(report.yearProfit) : '0' }}</div>
            <div class="stat-label">年度净利润</div>
          </div>
          <div class="stat-item">
            <div class="stat-icon">📦</div>
            <div class="stat-value">{{ report?.travelCount || 0 }}</div>
            <div class="stat-label">出行次数</div>
          </div>
          <div class="stat-item">
            <div class="stat-icon">⚔️</div>
            <div class="stat-value">{{ report?.banditCount || 0 }}</div>
            <div class="stat-label">遭遇山贼</div>
          </div>
          <div class="stat-item">
            <div class="stat-icon">📋</div>
            <div class="stat-value">{{ report?.questCount || 0 }}</div>
            <div class="stat-label">委托完成</div>
          </div>
        </div>

        <!-- 最佳商品 -->
        <div class="best-goods" v-if="report?.bestGoodsName && report.bestGoodsName !== '无'">
          <div class="best-label">本年度最畅销</div>
          <div class="best-name font-display">{{ report.bestGoodsName }}</div>
          <div class="best-detail">
            售出 {{ report.bestGoodsQty || 0 }} 件 · 获利 {{ report.bestGoodsProfit != null ? formatNum(report.bestGoodsProfit) : '0' }}💰
          </div>
        </div>

        <!-- 资产 -->
        <div class="assets-line">
          <div class="assets-item">
            <span class="assets-label">结算时总资产</span>
            <span class="assets-value">{{ report?.finalAssets != null ? formatNum(report.finalAssets) : '0' }}💰</span>
          </div>
          <div class="assets-item">
            <span class="assets-label">累计天数</span>
            <span class="assets-value">{{ report?.totalDays || 0 }} 天</span>
          </div>
          <div class="assets-item">
            <span class="assets-label">日均收益</span>
            <span class="assets-value">{{ dailyAvg }}💰/天</span>
          </div>
        </div>

        <button class="close-btn font-display" @click="close">
          开始新的一年
        </button>
      </div>
    </div>
  </van-overlay>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  show: Boolean,
  report: Object,
})

const emit = defineEmits(['close'])

function close() {
  emit('close')
}

function formatNum(val) {
  const n = Number(val)
  if (!Number.isFinite(n)) return '0'
  if (Number.isInteger(n)) return n.toString()
  return n.toFixed(0)
}

const formattedScore = computed(() => {
  if (!props.report?.ratingScore) return '0'
  return Number(props.report.ratingScore).toFixed(1)
})

const dailyAvg = computed(() => {
  if (!props.report) return '0'
  const days = Math.max(1, props.report.yearDays || 1)
  const profit = Number(props.report.yearProfit || 0)
  const val = profit / days
  return Number.isFinite(val) ? val.toFixed(1) : '0'
})
</script>

<style scoped>
.report-overlay {
  position: fixed;
  inset: 0;
  z-index: 1000;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px 16px;
  background: rgba(0,0,0,0.5);
}

.report-card {
  width: 100%;
  max-width: 380px;
  max-height: 92vh;
  overflow-y: auto;
  background: var(--parchment);
  border-radius: var(--radius-lg);
  box-shadow: 0 8px 40px rgba(26, 20, 16, 0.4);
  padding: 28px 24px 24px;
  text-align: center;
}

/* 标题区 */
.report-header {
  margin-bottom: 20px;
}

.year-badge {
  display: inline-block;
  background: var(--gold-dark);
  color: #fff;
  padding: 4px 16px;
  border-radius: var(--radius-badge);
  font-size: 13px;
  letter-spacing: 2px;
  margin-bottom: 10px;
}

.report-title {
  font-size: 22px;
  font-weight: 700;
  color: var(--ink-900);
  letter-spacing: 3px;
}

.report-subtitle {
  font-size: 11px;
  color: var(--ink-400);
  margin-top: 4px;
}

/* 评级区 */
.rating-section {
  background: linear-gradient(135deg, var(--ink-800), var(--ink-900));
  border-radius: var(--radius-md);
  padding: 18px;
  margin-bottom: 20px;
}

.rating-score {
  font-size: 36px;
  font-weight: 900;
  font-family: var(--font-display);
  color: var(--gold-light);
  line-height: 1;
}

.rating-divider {
  width: 48px;
  height: 1px;
  background: rgba(232, 212, 139, 0.4);
  margin: 10px auto;
}

.rating-title {
  font-size: 18px;
  font-weight: 700;
  color: var(--gold);
  letter-spacing: 3px;
}

/* 数据网格 */
.stats-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  margin-bottom: 16px;
}

.stat-item {
  background: var(--parchment-light);
  border-radius: var(--radius-sm);
  padding: 12px 8px;
  border: 1px solid var(--border-light);
}

.stat-icon {
  font-size: 20px;
  margin-bottom: 4px;
}

.stat-value {
  font-size: 18px;
  font-weight: 700;
  font-family: var(--font-display);
  color: var(--ink-900);
}

.stat-label {
  font-size: 10px;
  color: var(--ink-400);
  margin-top: 2px;
}

/* 最佳商品 */
.best-goods {
  background: linear-gradient(135deg, #fef7e8, #fdf0ee);
  border-radius: var(--radius-sm);
  padding: 14px;
  margin-bottom: 16px;
  border: 1px solid var(--amber-light);
}

.best-label {
  font-size: 10px;
  color: var(--ink-400);
  letter-spacing: 2px;
}

.best-name {
  font-size: 20px;
  font-weight: 700;
  color: var(--gold-dark);
  margin: 4px 0;
}

.best-detail {
  font-size: 12px;
  color: var(--ink-600);
}

/* 资产区 */
.assets-line {
  background: var(--parchment-light);
  border-radius: var(--radius-sm);
  padding: 12px;
  margin-bottom: 20px;
  border: 1px solid var(--border-light);
}

.assets-item {
  display: flex;
  justify-content: space-between;
  padding: 6px 0;
  font-size: 13px;
}

.assets-item + .assets-item {
  border-top: 1px solid var(--border-light);
}

.assets-label {
  color: var(--ink-400);
}

.assets-value {
  color: var(--ink-800);
  font-weight: 600;
  font-family: var(--font-display);
}

/* 按钮 */
.close-btn {
  width: 100%;
  padding: 12px;
  background: var(--gold-dark);
  color: #fff;
  border: none;
  border-radius: var(--radius-btn-sm);
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 2px;
  cursor: pointer;
  transition: background 0.2s;
}

.close-btn:hover {
  background: #6b4d0e;
}

.close-btn:active {
  transform: scale(0.97);
}
</style>
