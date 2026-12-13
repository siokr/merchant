<template>
  <van-overlay :show="show" @click="close" :duration="0.2" :z-index="1000">
    <div class="event-modal" @click.stop>
      <!-- Arrival header -->
      <div v-if="event?.toCityName" class="arrival">
        <Building2 :size="18" :stroke-width="2" />
        <span class="arrival-text font-display">到达 {{ event.toCityName }}</span>
      </div>

      <!-- Event body -->
      <div class="event-body">
        <p class="event-desc">{{ event?.eventDesc || '一路平安，顺利抵达。' }}</p>

        <div class="event-stats" v-if="event?.profit != null">
          <div class="stat-line">
            <span>盈亏</span>
            <span :class="displayProfit >= 0 ? 'green' : 'red'">
              <TrendingUp v-if="displayProfit >= 0" :size="14" :stroke-width="2" />
              <TrendingDown v-else :size="14" :stroke-width="2" />
              {{ displayProfit >= 0 ? '+' : '' }}{{ displayProfit }}
            </span>
          </div>
          <div class="stat-line" v-if="event?.balanceSnapshot != null">
            <span>余额</span>
            <span class="balance">
              <Coins :size="14" :stroke-width="1.5" />
              {{ event.balanceSnapshot }}
            </span>
          </div>
        </div>
      </div>

      <!-- Two-choice block -->
      <div v-if="event?.hasChoice && event?.choicePending" class="choice-block">
        <button class="choice-btn a" :disabled="choosing" @click="doChoice('A')">
          {{ event.choiceALabel }}
        </button>
        <button class="choice-btn b" :disabled="choosing" @click="doChoice('B')">
          {{ event.choiceBLabel }}
        </button>
      </div>

      <!-- Continue button -->
      <button v-else class="close-btn font-display" @click="close">
        <ArrowRight :size="16" :stroke-width="2" />
        继续前行
      </button>
    </div>
  </van-overlay>
</template>

<script setup>
import { computed, ref } from 'vue'
import { doTravelChoose } from '../util/api.js'
import { getDisplayedTravelProfit } from '../util/travelLogAmounts.js'
import { showToast } from 'vant'
import { Building2, TrendingUp, TrendingDown, Coins, ArrowRight } from 'lucide-vue-next'

const props = defineProps({ show: Boolean, event: Object })
const emit = defineEmits(['update:show', 'chosen'])
const choosing = ref(false)
const displayProfit = computed(() => getDisplayedTravelProfit(props.event) ?? 0)

function close() { emit('update:show', false) }

async function doChoice(choice) {
  if (!props.event?.id) return
  choosing.value = true
  try {
    const res = await doTravelChoose(props.event.id, choice)
    if (res.success) { showToast('选择完成') } else { showToast(res.msg || '选择失败') }
    emit('chosen'); emit('update:show', false)
  } catch (e) { showToast('网络错误') }
  finally { choosing.value = false }
}
</script>

<style scoped>
.event-modal {
  position: absolute;
  top: 10%;
  left: 50%;
  transform: translateX(-50%);
  width: 88%;
  max-width: 360px;
  background: var(--parchment);
  border-radius: var(--radius-lg);
  overflow: hidden;
  box-shadow: 0 12px 40px rgba(44,36,32,0.25);
  border: 1px solid rgba(201,168,76,0.3);
  animation: modal-reveal 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
}

@keyframes modal-reveal {
  from {
    opacity: 0;
    transform: translateX(-50%) scale(0.9) translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateX(-50%) scale(1) translateY(0);
  }
}

.arrival {
  background: linear-gradient(135deg, var(--gold-dark), #6b4f0e);
  padding: 14px;
  text-align: center;
  color: white;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
}

.arrival-text {
  font-size: 16px;
  font-weight: 700;
  letter-spacing: 2px;
}

.event-body { padding: 18px 16px 12px; text-align: center; }

.event-desc {
  font-size: 14px;
  color: var(--ink-800);
  line-height: 1.6;
  margin: 0;
}

.event-stats {
  margin-top: 14px;
  border-top: 1px solid var(--border-light);
  padding-top: 10px;
}

.stat-line {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 14px;
  padding: 3px 0;
}

.green { color: var(--jade); font-weight: 700; display: flex; align-items: center; gap: 3px; }
.red { color: var(--cinnabar); font-weight: 700; display: flex; align-items: center; gap: 3px; }
.balance { color: var(--gold-dark); font-weight: 700; display: flex; align-items: center; gap: 3px; }

.choice-block { padding: 0 16px 16px; }

.choice-btn {
  width: 100%;
  padding: 12px;
  border: none;
  border-radius: var(--radius-btn-lg);
  font-family: var(--font-display);
  font-size: 15px;
  font-weight: 600;
  cursor: pointer;
  margin-top: 8px;
  transition: transform 0.15s ease, opacity 0.15s ease;
}

.choice-btn:active:not(:disabled) { transform: scale(0.97); }
.choice-btn:disabled { opacity: 0.5; cursor: not-allowed; }

.choice-btn.a {
  background: linear-gradient(135deg, var(--ink-700), var(--ink-900));
  color: white;
}

.choice-btn.b {
  background: linear-gradient(135deg, var(--amber), #b8700a);
  color: white;
}

.close-btn {
  width: calc(100% - 32px);
  margin: 0 16px 18px;
  padding: 12px;
  border: 1px solid var(--gold);
  border-radius: var(--radius-btn-lg);
  background: transparent;
  color: var(--gold-dark);
  font-size: 15px;
  font-weight: 600;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  transition: background 0.15s ease;
}

.close-btn:active { background: rgba(201,168,76,0.1); }
</style>
