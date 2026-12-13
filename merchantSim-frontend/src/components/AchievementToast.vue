<template>
  <Transition name="slide-down">
    <div v-if="show" class="achievement-toast" @click="dismiss">
      <div class="ach-toast-inner">
        <div class="ach-toast-icon">
          <Trophy :size="22" :stroke-width="2" />
        </div>
        <div class="ach-toast-text">
          <span class="ach-toast-prefix">成就解锁</span>
          <span class="ach-toast-name">{{ name }}</span>
        </div>
        <!-- Confetti particles -->
        <span v-for="i in 8" :key="i" class="confetti-particle" :style="confettiStyle(i)" />
      </div>
    </div>
  </Transition>
</template>

<script setup>
import { Trophy } from 'lucide-vue-next'

const props = defineProps({
  show: { type: Boolean, default: false },
  name: { type: String, default: '' },
  icon: { type: String, default: '' },
})

const emit = defineEmits(['done'])

let timer = null

import { watch } from 'vue'
watch(() => props.show, (val) => {
  if (val) {
    timer = setTimeout(() => {
      emit('done')
    }, 2500)
  }
})

function dismiss() {
  clearTimeout(timer)
  emit('done')
}

function confettiStyle(i) {
  const colors = ['var(--gold)', 'var(--jade)', 'var(--amber)', 'var(--cinnabar)', 'var(--sky)']
  // Pre-calculated positions for 8 particles around a circle
  const positions = [
    { x: 0, y: -60 }, { x: 42, y: -42 }, { x: 60, y: 0 }, { x: 42, y: 42 },
    { x: 0, y: 60 }, { x: -42, y: 42 }, { x: -60, y: 0 }, { x: -42, y: -42 },
  ]
  return {
    '--tx': `${positions[i]?.x || 0}px`,
    '--ty': `${positions[i]?.y || 0}px`,
    '--delay': `${i * 0.06}s`,
    'background': colors[i % colors.length],
  }
}
</script>

<style scoped>
.achievement-toast {
  position: fixed;
  top: 16px;
  left: 50%;
  transform: translateX(-50%);
  z-index: 1000;
  cursor: pointer;
}

.ach-toast-inner {
  position: relative;
  display: flex;
  align-items: center;
  gap: 10px;
  background: linear-gradient(135deg, var(--ink-800), var(--ink-900));
  color: var(--gold-light);
  padding: 12px 20px;
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-glow);
  border: 1px solid rgba(201,168,76,0.3);
  overflow: hidden;
}

.ach-toast-icon {
  flex-shrink: 0;
  color: var(--gold);
}

.ach-toast-text {
  display: flex;
  flex-direction: column;
}

.ach-toast-prefix {
  font-size: 10px;
  color: var(--gold-light);
  opacity: 0.8;
  font-family: var(--font-display);
}

.ach-toast-name {
  font-family: var(--font-display);
  font-size: 15px;
  font-weight: 700;
  color: var(--gold-light);
  letter-spacing: 1px;
}

/* Confetti particles */
.confetti-particle {
  position: absolute;
  top: 50%;
  left: 50%;
  width: 6px;
  height: 6px;
  border-radius: 1px;
  animation: confetti-burst 0.6s ease-out forwards;
  animation-delay: var(--delay);
  opacity: 0;
}

@keyframes confetti-burst {
  0% {
    opacity: 1;
    transform: translate(0, 0) scale(1);
  }
  100% {
    opacity: 0;
    transform:
      translate(var(--tx), var(--ty))
      scale(0.3);
  }
}

/* Slide down transition */
.slide-down-enter-active {
  transition: opacity 0.35s ease, transform 0.35s cubic-bezier(0.34, 1.56, 0.64, 1);
}
.slide-down-leave-active {
  transition: opacity 0.2s ease, transform 0.2s ease;
}
.slide-down-enter-from {
  opacity: 0;
  transform: translateX(-50%) translateY(-24px);
}
.slide-down-leave-to {
  opacity: 0;
  transform: translateX(-50%) translateY(-12px);
}
</style>
