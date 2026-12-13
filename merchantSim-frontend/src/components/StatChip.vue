<template>
  <div class="stat-chip" :class="[`chip--${variant}`, { 'chip--clickable': clickable }]"
    @click="clickable && $emit('click')">
    <component :is="icon" v-if="icon" :size="iconSize" :stroke-width="1.5" class="chip-icon" />
    <span class="chip-label">{{ label }}</span>
    <span class="chip-value">{{ value }}</span>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  label: { type: String, default: '' },
  value: { type: [String, Number], default: '' },
  icon: { type: [Object, Function], default: null },
  variant: { type: String, default: 'default' },
  clickable: { type: Boolean, default: false },
})

defineEmits(['click'])

const iconSize = computed(() => 14)
</script>

<style scoped>
.stat-chip {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  background: rgba(201,168,76,0.08);
  color: var(--ink-700);
  padding: 4px 10px;
  border-radius: var(--radius-badge);
  white-space: nowrap;
  transition: transform 0.15s ease, box-shadow 0.15s ease;
}
.chip--clickable {
  cursor: pointer;
}
.chip--clickable:active {
  transform: scale(0.96);
}
.chip-icon {
  flex-shrink: 0;
  color: var(--ink-500);
}
.chip-label {
  color: var(--ink-500);
  font-size: 11px;
}
.chip-value {
  font-weight: 700;
  color: var(--ink-800);
}

/* Variants */
.chip--hp { background: var(--jade-bg); }
.chip--hp .chip-value { color: var(--jade); }
.chip--luck { background: rgba(201,168,76,0.12); }
.chip--luck .chip-value { color: var(--gold-dark); }
.chip--charm { background: var(--sky-bg); }
.chip--charm .chip-value { color: var(--sky); }
.chip--danger { background: var(--cinnabar-bg); }
.chip--danger .chip-value { color: var(--cinnabar); }
.chip--weight { background: rgba(92,82,72,0.06); }
.chip--weight .chip-value { color: var(--ink-700); }
</style>
