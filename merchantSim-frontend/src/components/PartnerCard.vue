<template>
  <div class="partner-card">
    <div class="partner-avatar">
      <component :is="partnerIcon" :size="22" :stroke-width="1.5" />
    </div>
    <div class="p-info">
      <span class="p-name font-display">{{ partner.partnerName }}</span>
      <span class="p-effect">{{ effectDesc }}</span>
    </div>
    <button class="p-dismiss font-display" @click="$emit('dismiss', partner.id)">
      <UserMinus :size="12" :stroke-width="1.5" />
      解雇
    </button>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { Shield, Heart, Star, UserMinus } from 'lucide-vue-next'

const props = defineProps({ partner: { type: Object, required: true } })
defineEmits(['dismiss'])

const iconMap = {
  guard: Shield,
  heal: Heart,
  trade: Star,
}

const partnerIcon = computed(() => {
  return iconMap[props.partner.effectType] || Shield
})

const effectDesc = computed(() => {
  const v = props.partner.effectValue
  const m = {
    guard: '货物损失减免 ' + (v * 100).toFixed(0) + '%',
    heal: '体力恢复 +' + v,
    trade: '魅力 +' + v
  }
  return m[props.partner.effectType] || props.partner.effectType
})
</script>

<style scoped>
.partner-card {
  display: flex;
  align-items: center;
  gap: 10px;
  background: var(--bg-card);
  border-radius: var(--radius-sm);
  padding: 10px 12px;
  margin-bottom: 6px;
  box-shadow: var(--shadow-card);
  border: 1px solid var(--border-light);
  border-left: 3px solid var(--jade);
  transition: transform 0.15s ease, box-shadow 0.15s ease;
}

.partner-card:active { transform: scale(0.98); }

.partner-avatar {
  width: 40px; height: 40px;
  display: flex; align-items: center; justify-content: center;
  background: var(--jade-bg);
  border-radius: 50%;
  color: var(--jade);
  flex-shrink: 0;
}

.p-info { flex: 1; display: flex; flex-direction: column; }

.p-name {
  font-size: 14px;
  font-weight: 700;
  color: var(--ink-900);
}

.p-effect { font-size: 12px; color: var(--jade); margin-top: 1px; }

.p-dismiss {
  display: flex; align-items: center; gap: 3px;
  border: 1px solid var(--cinnabar);
  background: transparent; color: var(--cinnabar);
  font-size: 11px; padding: 4px 10px; border-radius: 12px; cursor: pointer;
  transition: background 0.15s ease;
}

.p-dismiss:active { background: var(--cinnabar-bg); }
</style>
