<template>
  <div class="item-slot" :class="[`rarity--${rarity}`]">
    <div class="item-icon-wrap">
      <component :is="itemIcon" :size="22" :stroke-width="1.5" />
    </div>
    <div class="i-info">
      <span class="i-name">{{ item.itemName }}
        <span class="i-badge" :class="item.isConsumable ? 'consume' : 'equip'">
          {{ item.isConsumable ? '消耗' : '装备' }}
        </span>
      </span>
      <span class="i-effect">{{ effectDesc }}</span>
      <span v-if="item.quantity > 1" class="i-qty">x{{ item.quantity }}</span>
    </div>
    <div class="i-acts">
      <button v-if="item.isConsumable" class="i-use font-display" @click="$emit('use',{itemId:item.id,quantity:1})">
        使用
      </button>
      <button class="i-discard font-display" @click="$emit('discard',{itemId:item.id,quantity:1})">
        <Trash2 :size="10" :stroke-width="1.5" />
      </button>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { Package, Gem, Heart, Sparkles, Shield, Trash2 } from 'lucide-vue-next'

const props = defineProps({
  item: { type: Object, required: true },
  rarity: { type: String, default: 'common' },
})

defineEmits(['use', 'discard'])

const iconMap = {
  cargo: Package,
  quality: Shield,
  heal: Heart,
  luck: Sparkles,
}

const itemIcon = computed(() => {
  return iconMap[props.item.effectType] || Gem
})

const effectDesc = computed(() => {
  const v = props.item.effectValue
  const m = {
    cargo: '+' + v + ' 负重',
    quality: '品质保护 ' + (v * 100).toFixed(0) + '%',
    heal: '体力恢复 +' + (v || 2),
    luck: '+' + v + ' 幸运'
  }
  return m[props.item.effectType] || props.item.effectType
})
</script>

<style scoped>
.item-slot {
  display: flex;
  align-items: center;
  gap: 10px;
  background: var(--bg-card);
  border-radius: var(--radius-sm);
  padding: 10px 12px;
  margin-bottom: 6px;
  box-shadow: var(--shadow-card);
  border: 1px solid var(--border-light);
  transition: border-color 0.2s ease, box-shadow 0.2s ease;
}

/* Rarity borders */
.item-slot.rarity--common { border-left: 3px solid var(--ink-200); }
.item-slot.rarity--uncommon { border-left: 3px solid var(--jade); }
.item-slot.rarity--rare { border-left: 3px solid var(--color-rare); box-shadow: var(--shadow-glow); }
.item-slot.rarity--epic { border-left: 3px solid var(--amber); box-shadow: 0 0 12px rgba(212,146,42,0.15); }
.item-slot.rarity--legendary { border-left: 3px solid var(--gold); box-shadow: var(--shadow-glow); }

.item-icon-wrap {
  width: 36px; height: 36px;
  display: flex; align-items: center; justify-content: center;
  background: rgba(201,168,76,0.06);
  border-radius: var(--radius-sm);
  color: var(--gold-dark);
  flex-shrink: 0;
}

.i-info { flex: 1; display: flex; flex-direction: column; }

.i-name { font-weight: 700; font-size: 14px; color: var(--ink-900); }

.i-badge { font-size: 9px; border-radius: 4px; padding: 1px 5px; margin-left: 6px; }

.i-badge.consume { background: var(--amber-bg); color: var(--amber); }
.i-badge.equip { background: var(--jade-bg); color: var(--jade); }

.i-effect { font-size: 12px; color: var(--ink-600); margin-top: 1px; }

.i-qty { font-size: 11px; color: var(--ink-400); }

.i-acts { display: flex; gap: 6px; }

.i-use {
  border: 1px solid var(--gold);
  background: transparent; color: var(--gold-dark);
  font-size: 11px; padding: 4px 10px; border-radius: 12px; cursor: pointer;
  transition: background 0.15s ease;
}

.i-use:active { background: rgba(201,168,76,0.1); }

.i-discard {
  border: 1px solid var(--ink-200);
  background: transparent; color: var(--ink-600);
  font-size: 11px; padding: 4px 6px; border-radius: 12px; cursor: pointer;
  display: flex; align-items: center;
  transition: color 0.15s ease, border-color 0.15s ease;
}

.i-discard:active { color: var(--cinnabar); border-color: var(--cinnabar); }
</style>
