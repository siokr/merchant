<script setup>
import { ref, computed } from 'vue'
import { RouterView, useRoute } from 'vue-router'
import BottomTabBar from './components/BottomTabBar.vue'
import AchievementToast from './components/AchievementToast.vue'

const route = useRoute()

// Only show tab bar on main app pages (not login/register)
const showTabBar = computed(() => {
  return route.path === '/home' || route.meta?.showTabBar
})

// Achievement toast state (reactive, provided globally)
const achievementQueue = ref([])
const currentAchievement = ref(null)
const showAchievement = ref(false)

// Provide achievement trigger for child components
function triggerAchievement(name, icon) {
  achievementQueue.value.push({ name, icon })
  if (!showAchievement.value) {
    dequeueNext()
  }
}

function dequeueNext() {
  if (achievementQueue.value.length === 0) {
    showAchievement.value = false
    currentAchievement.value = null
    return
  }
  currentAchievement.value = achievementQueue.value.shift()
  showAchievement.value = true
}

function onAchievementDone() {
  dequeueNext()
}

// Expose for child components via provide
import { provide } from 'vue'
provide('triggerAchievement', triggerAchievement)
</script>

<template>
  <div class="app-shell" :class="{ 'has-tab-bar': showTabBar }">
    <div class="app-container">
      <RouterView v-slot="{ Component }">
        <Transition name="page" mode="out-in">
          <component :is="Component" />
        </Transition>
      </RouterView>

      <!-- Bottom Tab Bar (only on main app pages) -->
      <BottomTabBar
        v-if="showTabBar"
        :model-value="route.query.tab || 'trade'"
        @update:model-value="(tab) => $router.replace({ path: '/home', query: { tab } })"
      />
    </div>

    <!-- Global overlays (outside container for full-screen coverage) -->
    <AchievementToast
      :show="showAchievement"
      :name="currentAchievement?.name || ''"
      :icon="currentAchievement?.icon || ''"
      @done="onAchievementDone"
    />
  </div>
</template>

<style>
body {
  margin: 0;
  padding: 0;
  background: var(--bg-page);
}

.app-shell {
  min-height: 100vh;
}

.app-shell.has-tab-bar {
  padding-bottom: 64px; /* space for BottomTabBar */
}
</style>
