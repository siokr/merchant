<template>
  <div class="bottom-tab-bar">
    <div
      v-for="tab in tabs"
      :key="tab.key"
      class="tab-item"
      :class="{ active: modelValue === tab.key }"
      @click="$emit('update:modelValue', tab.key)"
    >
      <Transition name="tab-icon" mode="out-in">
        <component
          :is="tab.icon"
          :key="modelValue === tab.key ? 'active' : 'inactive'"
          :size="20"
          :stroke-width="modelValue === tab.key ? 2.5 : 1.5"
          class="tab-icon"
        />
      </Transition>
      <span class="tab-label">{{ tab.label }}</span>
    </div>
  </div>
</template>

<script setup>
import { MapPin, TrendingUp, Package, Wine, ScrollText } from 'lucide-vue-next'

defineProps({
  modelValue: { type: String, default: 'trade' },
})

defineEmits(['update:modelValue'])

const tabs = [
  { key: 'trade', label: '商路', icon: MapPin },
  { key: 'market', label: '市场', icon: TrendingUp },
  { key: 'inventory', label: '背包', icon: Package },
  { key: 'tavern', label: '酒馆', icon: Wine },
  { key: 'profile', label: '档案', icon: ScrollText },
]
</script>

<style scoped>
.bottom-tab-bar {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  z-index: 100;
  display: flex;
  justify-content: space-around;
  align-items: flex-end;
  padding: 7px 8px calc(env(safe-area-inset-bottom, 8px) + 4px);
  background:
    linear-gradient(180deg, rgba(250,247,240,0.96), rgba(232,223,200,0.98));
  border-top: 1px solid var(--border-gold-etched);
  box-shadow: 0 -8px 24px rgba(44,36,32,0.10);
}

.bottom-tab-bar::before {
  content: '';
  position: absolute;
  left: 12px;
  right: 12px;
  top: 4px;
  height: 1px;
  background: linear-gradient(90deg, transparent, rgba(122,90,16,0.28), transparent);
  pointer-events: none;
}

.tab-item {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  min-width: 54px;
  padding: 6px 9px 5px;
  cursor: pointer;
  border-radius: var(--radius-badge);
  -webkit-tap-highlight-color: transparent;
  transition: transform 0.15s ease, background 0.2s ease, box-shadow 0.2s ease;
}

.tab-item:active {
  transform: scale(0.93);
}

.tab-item.active {
  background: rgba(201, 168, 76, 0.15);
  box-shadow: inset 0 0 0 1px rgba(122, 90, 16, 0.18);
}

.tab-item.active::after {
  content: '';
  position: absolute;
  bottom: -3px;
  width: 18px;
  height: 3px;
  border-radius: 999px;
  background: var(--gold-dark);
  box-shadow: 0 0 10px rgba(201,168,76,0.45);
}

.tab-icon {
  color: var(--ink-400);
  transition: color 0.2s ease, stroke-width 0.2s ease, transform 0.2s ease;
}

.tab-item.active .tab-icon {
  color: var(--gold-dark);
  transform: translateY(-1px);
}

.tab-label {
  font-size: 10px;
  font-family: var(--font-display);
  color: var(--ink-500);
  transition: color 0.2s ease;
  letter-spacing: 1px;
}

.tab-item.active .tab-label {
  color: var(--gold-dark);
  font-weight: 700;
}

.tab-icon-enter-active {
  transition: opacity 0.15s ease, transform 0.15s ease;
}
.tab-icon-leave-active {
  transition: opacity 0.1s ease, transform 0.1s ease;
}
.tab-icon-enter-from {
  opacity: 0;
  transform: translateY(4px) scale(0.8);
}
.tab-icon-leave-to {
  opacity: 0;
  transform: translateY(-4px) scale(0.8);
}
</style>
