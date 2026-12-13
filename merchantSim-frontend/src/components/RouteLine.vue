<template>
  <g
    class="route-line"
    :class="[`risk-${riskLevel}`, { 'is-selected': isSelected, 'is-hovered': isHovered }]"
    @mouseenter="isHovered = true"
    @mouseleave="isHovered = false"
    @click="$emit('select')"
  >
    <line
      :x1="x1" :y1="y1" :x2="x2" :y2="y2"
      stroke="transparent"
      stroke-width="18"
      stroke-linecap="round"
      class="route-hit-area"
    />

    <line
      v-if="isSelected"
      :x1="x1" :y1="y1" :x2="x2" :y2="y2"
      stroke="var(--gold-light)"
      stroke-width="7"
      stroke-linecap="round"
      opacity="0.32"
      class="route-glow"
    />

    <line
      :x1="x1" :y1="y1" :x2="x2" :y2="y2"
      :stroke="lineColor"
      :stroke-width="isSelected ? 3.4 : 2"
      :stroke-dasharray="dashPattern"
      stroke-linecap="round"
      class="route-path"
      :class="{ 'dash-flow': isSelected }"
    />

    <circle
      v-if="isSelected"
      :cx="midX"
      :cy="midY"
      r="4"
      fill="var(--gold-dark)"
      stroke="var(--parchment-light)"
      stroke-width="1.5"
      class="route-seal-dot"
    />

    <text
      v-if="showDistance"
      :x="midX" :y="midY - 7"
      text-anchor="middle"
      :fill="labelColor"
      font-size="9"
      font-family="var(--font-body)"
      :opacity="isSelected || isHovered ? 0.95 : 0.62"
      class="dist-label"
    >{{ distance }}里</text>
  </g>
</template>

<script setup>
import { ref, computed } from 'vue'

const props = defineProps({
  x1: { type: Number, required: true },
  y1: { type: Number, required: true },
  x2: { type: Number, required: true },
  y2: { type: Number, required: true },
  distance: { type: Number, default: 0 },
  dangerLevel: { type: Number, default: 0 },
  isSelected: { type: Boolean, default: false },
  showDistance: { type: Boolean, default: true },
})

defineEmits(['select'])

const isHovered = ref(false)

const midX = computed(() => (props.x1 + props.x2) / 2)
const midY = computed(() => (props.y1 + props.y2) / 2)

const riskLevel = computed(() => {
  if (props.dangerLevel >= 50) return 'high'
  if (props.dangerLevel >= 25) return 'mid'
  return 'low'
})

const dashPattern = computed(() => {
  if (props.isSelected) return '9 5'
  if (props.dangerLevel >= 50) return '4 6'
  if (props.dangerLevel >= 25) return '7 7'
  return '11 6'
})

const lineColor = computed(() => {
  if (props.isSelected) return 'var(--gold-dark)'
  if (props.dangerLevel >= 50) return 'var(--cinnabar)'
  if (props.dangerLevel >= 25) return 'var(--amber)'
  return 'var(--jade)'
})

const labelColor = computed(() => {
  if (props.dangerLevel >= 50) return 'var(--cinnabar)'
  if (props.dangerLevel >= 25) return 'var(--amber)'
  return 'var(--ink-400)'
})
</script>

<style scoped>
.route-line {
  cursor: pointer;
}

.route-hit-area {
  pointer-events: stroke;
}

.route-path {
  transition: stroke 0.25s ease, stroke-width 0.25s ease, stroke-dasharray 0.25s ease, opacity 0.2s ease;
  filter: drop-shadow(0 1px 1px rgba(44, 36, 32, 0.14));
}

.route-line:not(.is-selected):not(.is-hovered) .route-path {
  opacity: 0.78;
}

.route-line.is-hovered .route-path,
.route-line.is-selected .route-path {
  opacity: 1;
}

.route-glow {
  pointer-events: none;
  filter: drop-shadow(0 0 6px rgba(201, 168, 76, 0.35));
}

.route-path.dash-flow {
  animation: dash-move 0.75s linear infinite;
}

.route-seal-dot {
  pointer-events: none;
  filter: drop-shadow(0 2px 4px rgba(122, 90, 16, 0.3));
}

.dist-label {
  transition: opacity 0.2s ease, fill 0.2s ease;
  pointer-events: none;
  paint-order: stroke;
  stroke: var(--parchment-light);
  stroke-width: 2px;
  stroke-linejoin: round;
}

@keyframes dash-move {
  to {
    stroke-dashoffset: -18;
  }
}

@media (prefers-reduced-motion: reduce) {
  .route-path.dash-flow {
    animation: none;
  }
}
</style>
