<template>
  <svg
    class="stamp-char"
    :class="[variantClass, sizeClass]"
    :viewBox="viewBox"
    xmlns="http://www.w3.org/2000/svg"
    :width="size"
    :height="size"
  >
    <!-- Outer ring / border -->
    <circle
      v-if="shape === 'circle'"
      cx="28" cy="28" r="26"
      fill="none"
      :stroke="stampColor"
      stroke-width="2.5"
    />
    <rect
      v-else
      x="3" y="3" width="50" height="50" rx="6"
      fill="none"
      :stroke="stampColor"
      stroke-width="2.5"
    />
    <!-- Inner character -->
    <text
      x="28" y="34"
      text-anchor="middle"
      :fill="stampColor"
      font-family="'Noto Serif SC', serif"
      font-weight="900"
      font-size="28"
      dominant-baseline="middle"
    >{{ char }}</text>
  </svg>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  /** The Chinese character to display */
  char: { type: String, default: '商' },
  /** 'circle' or 'square' */
  shape: { type: String, default: 'circle' },
  /** 'gold' | 'ink' | 'jade' | 'cinnabar' | 'amber' */
  variant: { type: String, default: 'gold' },
  /** pixel size (sets width & height) */
  size: { type: [Number, String], default: 56 },
})

const variantClass = computed(() => `stamp--${props.variant}`)
const sizeClass = computed(() => {
  const s = Number(props.size)
  return s <= 32 ? 'stamp--sm' : s <= 48 ? 'stamp--md' : 'stamp--lg'
})

const stampColor = computed(() => {
  const map = {
    gold: 'var(--gold-dark)',
    ink: 'var(--ink-800)',
    jade: 'var(--jade)',
    cinnabar: 'var(--cinnabar)',
    amber: 'var(--amber)',
  }
  return map[props.variant] || 'var(--gold-dark)'
})

const viewBox = '0 0 56 56'
</script>

<style scoped>
.stamp-char {
  display: inline-block;
  flex-shrink: 0;
  opacity: 0.85;
}
.stamp--sm { opacity: 0.9; }
.stamp--lg { filter: drop-shadow(0 2px 6px rgba(44,36,32,0.12)); }
</style>
