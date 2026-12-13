<template>
  <!-- Outer <g> handles positioning via SVG attribute transform -->
  <g
    :transform="`translate(${x}, ${y})`"
    @click="$emit('select')"
    style="cursor: pointer;"
  >
    <!-- Inner <g> handles entrance animation (CSS transform, won't conflict) -->
    <g
      class="city-node"
      :class="{ 'is-current': isCurrent, 'is-selected': isSelected }"
    >
      <!-- Outer glow ring (current city only) -->
      <circle
        v-if="isCurrent"
        cx="0" cy="0" r="28"
        fill="none"
        stroke="var(--gold)"
        stroke-width="1.5"
        opacity="0.3"
        class="glow-ring"
      />
      <circle
        v-if="isCurrent"
        cx="0" cy="0" r="38"
        fill="none"
        stroke="var(--gold)"
        stroke-width="1"
        opacity="0.15"
        class="glow-ring-outer"
      />

      <circle
        v-if="isSelected && !isCurrent"
        cx="0" cy="0" r="22"
        fill="none"
        stroke="var(--gold)"
        stroke-width="1.5"
        stroke-dasharray="4 4"
        opacity="0.75"
        class="selected-ring"
      />

      <!-- City circle -->
      <circle
        cx="0" cy="0" :r="radius"
        :fill="fillColor"
        :stroke="strokeColor"
        :stroke-width="isSelected ? 3 : 2"
        class="city-circle"
      />

      <!-- Stamp icon for current city -->
      <g v-if="isCurrent" class="city-stamp-mark" pointer-events="none">
        <circle cx="0" cy="0" r="9" fill="rgba(255,255,255,0.18)" />
        <text
          x="0" y="4"
          text-anchor="middle"
          fill="var(--gold-dark)"
          font-size="10"
          font-weight="900"
          font-family="var(--font-display)"
        >城</text>
      </g>

      <!-- City name label -->
      <text
        :y="radius + 16"
        text-anchor="middle"
        :fill="labelColor"
        font-family="var(--font-display)"
        font-weight="700"
        :font-size="isCurrent ? 14 : 12"
        class="city-label"
      >{{ name }}</text>
    </g>
  </g>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  name: { type: String, required: true },
  x: { type: Number, required: true },
  y: { type: Number, required: true },
  isCurrent: { type: Boolean, default: false },
  isSelected: { type: Boolean, default: false },
  dangerLevel: { type: Number, default: 0 },
})

defineEmits(['select'])

const radius = computed(() => props.isCurrent ? 16 : 12)

const fillColor = computed(() => {
  if (props.isCurrent) return 'var(--gold-light)'
  if (props.isSelected) return 'var(--parchment-light)'
  return 'var(--surface-ledger)'
})

const strokeColor = computed(() => {
  if (props.isCurrent) return 'var(--gold-dark)'
  if (props.isSelected) return 'var(--gold)'
  return 'var(--ink-500)'
})

const labelColor = computed(() => {
  if (props.isCurrent || props.isSelected) return 'var(--gold-dark)'
  return 'var(--ink-700)'
})
</script>

<style scoped>
.city-node {
  -webkit-tap-highlight-color: transparent;
}

.city-circle {
  transition: fill 0.25s ease, stroke 0.25s ease, stroke-width 0.25s ease, r 0.25s ease, filter 0.25s ease;
  filter: drop-shadow(0 2px 3px rgba(44, 36, 32, 0.2));
}

.city-node.is-current .city-circle {
  filter: drop-shadow(0 5px 9px rgba(122, 90, 16, 0.32));
}

.city-node.is-selected .city-circle {
  filter: drop-shadow(0 3px 8px rgba(201, 168, 76, 0.28));
}

.city-label {
  transition: fill 0.25s ease, opacity 0.25s ease;
  user-select: none;
  letter-spacing: 1px;
  paint-order: stroke;
  stroke: rgba(250, 247, 240, 0.9);
  stroke-width: 3px;
  stroke-linejoin: round;
}

.city-stamp-mark {
  opacity: 0.92;
}

.selected-ring {
  animation: selected-ring-flow 2.6s linear infinite;
}

.glow-ring {
  animation: seal-pulse 2.4s ease-in-out infinite;
}
.glow-ring-outer {
  animation: seal-pulse-outer 2.4s ease-in-out infinite;
}

@keyframes seal-pulse {
  0%, 100% { r: 27; opacity: 0.22; }
  50%      { r: 32; opacity: 0.42; }
}

@keyframes seal-pulse-outer {
  0%, 100% { r: 37; opacity: 0.10; }
  50%      { r: 45; opacity: 0.20; }
}

@keyframes selected-ring-flow {
  to { stroke-dashoffset: -16; }
}

.city-node {
  opacity: 0;
  animation: node-enter 0.38s ease forwards;
}

@keyframes node-enter {
  from { opacity: 0; transform: scale(0.76); }
  to   { opacity: 1; transform: scale(1); }
}

@media (prefers-reduced-motion: reduce) {
  .selected-ring,
  .glow-ring,
  .glow-ring-outer,
  .city-node {
    animation: none;
    opacity: 1;
  }
}
</style>
