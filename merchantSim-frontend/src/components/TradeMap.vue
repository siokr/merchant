<template>
  <div
    class="trade-map-container"
    ref="containerRef"
    @wheel.prevent="onWheel"
    @touchstart="onTouchStart"
    @touchmove="onTouchMove"
    @touchend="onTouchEnd"
    @mousedown="onMouseDown"
    @mousemove="onMouseMove"
    @mouseup="onMouseUp"
    @mouseleave="onMouseUp"
  >
    <!-- Map enlarge button (top-left) -->
    <button class="map-zoom-btn" @click.stop="openDialog" title="放大地图">
      <Maximize2 :size="16" :stroke-width="2" />
    </button>

    <!-- Zoom controls (bottom-right) -->
    <div class="zoom-controls">
      <button class="zoom-btn" @click.stop="zoomIn" title="放大">
        <Plus :size="16" :stroke-width="2" />
      </button>
      <button class="zoom-btn" @click.stop="zoomOut" title="缩小">
        <Minus :size="16" :stroke-width="2" />
      </button>
      <button class="zoom-btn" @click.stop="resetView" title="重置">
        <RotateCcw :size="14" :stroke-width="2" />
      </button>
    </div>

    <div class="map-legend" aria-label="路线风险图例">
      <span class="legend-item low"><i></i>安</span>
      <span class="legend-item mid"><i></i>险</span>
      <span class="legend-item high"><i></i>危</span>
      <span class="legend-item selected"><i></i>选</span>
    </div>

    <!-- Main map SVG -->
    <svg
      class="trade-map-svg"
      :viewBox="viewBox"
      xmlns="http://www.w3.org/2000/svg"
      preserveAspectRatio="xMidYMid meet"
    >
      <defs>
        <pattern id="map-texture" patternUnits="userSpaceOnUse" width="60" height="60">
          <circle cx="30" cy="30" r="0.25" fill="var(--ink-300)" opacity="0.2" />
          <circle cx="15" cy="45" r="0.2" fill="var(--ink-300)" opacity="0.15" />
        </pattern>
        <linearGradient id="route-grad" x1="0" y1="0" x2="1" y2="0">
          <stop offset="0%" stop-color="var(--ink-200)" stop-opacity="0.08" />
          <stop offset="50%" stop-color="var(--ink-200)" stop-opacity="0.3" />
          <stop offset="100%" stop-color="var(--ink-200)" stop-opacity="0.08" />
        </linearGradient>
        <radialGradient id="map-aged-wash" cx="50%" cy="45%" r="70%">
          <stop offset="0%" stop-color="var(--parchment-light)" stop-opacity="0.18" />
          <stop offset="58%" stop-color="var(--gold-light)" stop-opacity="0.08" />
          <stop offset="100%" stop-color="var(--ink-600)" stop-opacity="0.06" />
        </radialGradient>
      </defs>

      <rect :width="mapW" :height="mapH" fill="url(#map-texture)" rx="12" />
      <rect :width="mapW" :height="mapH" fill="url(#map-aged-wash)" rx="12" pointer-events="none" />

      <g class="map-folds" pointer-events="none">
        <line x1="150" y1="18" x2="150" y2="302" />
        <line x1="300" y1="18" x2="300" y2="302" />
        <line x1="450" y1="18" x2="450" y2="302" />
      </g>

      <g class="map-glyphs" pointer-events="none">
        <path d="M58 92 l10 -18 l10 18 M70 94 l8 -13 l8 13" />
        <path d="M502 244 l12 -20 l12 20 M518 247 l8 -13 l8 13" />
        <path d="M68 230 C110 212 142 238 185 220 S250 224 286 204" />
        <path d="M390 86 C430 72 470 78 512 60" />
        <path d="M420 206 q18 -12 36 0 t36 0" />
      </g>

      <g opacity="0.08">
        <path d="M0 100 Q150 80 300 110 T600 95" fill="none" stroke="var(--ink-600)" stroke-width="1" />
        <path d="M0 180 Q200 160 400 190 T600 170" fill="none" stroke="var(--ink-600)" stroke-width="0.8" />
        <path d="M0 250 Q180 230 350 260 T600 240" fill="none" stroke="var(--ink-600)" stroke-width="0.6" />
      </g>

      <g opacity="0.06" fill="var(--ink-700)">
        <polygon points="50,85 58,70 66,85" />
        <polygon points="42,88 50,75 58,88" />
        <polygon points="520,245 530,228 540,245" />
        <polygon points="510,248 518,236 526,248" />
      </g>

      <g :transform="`translate(${mapW - 38}, 28)`" opacity="0.18">
        <circle cx="0" cy="0" r="16" fill="none" stroke="var(--ink-600)" stroke-width="0.7" />
        <text x="0" y="-20" text-anchor="middle" fill="var(--ink-600)" font-size="9" font-family="var(--font-display)">北</text>
        <line x1="0" y1="-12" x2="0" y2="12" stroke="var(--ink-600)" stroke-width="0.5" />
        <line x1="-12" y1="0" x2="12" y2="0" stroke="var(--ink-600)" stroke-width="0.5" />
      </g>

      <RouteLine
        v-for="route in displayRoutes"
        :key="`${route.fromId}-${route.toId}`"
        :x1="getCityPos(route.fromId).x"
        :y1="getCityPos(route.fromId).y"
        :x2="getCityPos(route.toId).x"
        :y2="getCityPos(route.toId).y"
        :distance="route.distance"
        :danger-level="route.dangerLevel"
        :is-selected="selectedRouteId === route.id"
        :show-distance="true"
        @select="$emit('select-route', route)"
      />

      <CityNode
        v-for="(city, idx) in cityList"
        :key="city.id"
        :name="city.name"
        :x="getCityPos(city.id).x"
        :y="getCityPos(city.id).y"
        :is-current="city.id === currentCityId"
        :is-selected="selectedCityId === city.id"
        :style="{ animationDelay: `${idx * 100}ms` }"
        @select="onCitySelect(city)"
      />
    </svg>

    <!-- ========== Map Dialog ========== -->
    <van-overlay :show="showMapDialog" @click="showMapDialog = false" :z-index="1000" :duration="0.25">
      <div class="map-dialog-card" @click.stop>
        <div class="map-dialog-header">
          <span class="map-dialog-title font-display">商路地图</span>
          <button class="map-dialog-close" @click="showMapDialog = false">
            <X :size="20" :stroke-width="2" />
          </button>
        </div>
        <div
          class="map-dialog-body"
          ref="dialogRef"
          @wheel.prevent="onDialogWheel"
          @touchstart="onDialogTouchStart"
          @touchmove="onDialogTouchMove"
          @touchend="onDialogTouchEnd"
          @mousedown="onDialogMouseDown"
          @mousemove="onDialogMouseMove"
          @mouseup="onDialogMouseUp"
          @mouseleave="onDialogMouseUp"
        >
          <svg
            class="map-dialog-svg"
            :viewBox="dialogViewBox"
            xmlns="http://www.w3.org/2000/svg"
            preserveAspectRatio="xMidYMid meet"
          >
      <defs>
        <pattern id="map-texture-d" patternUnits="userSpaceOnUse" width="60" height="60">
          <circle cx="30" cy="30" r="0.25" fill="var(--ink-300)" opacity="0.2" />
          <circle cx="15" cy="45" r="0.2" fill="var(--ink-300)" opacity="0.15" />
        </pattern>
        <linearGradient id="route-grad-d" x1="0" y1="0" x2="1" y2="0">
          <stop offset="0%" stop-color="var(--ink-200)" stop-opacity="0.08" />
          <stop offset="50%" stop-color="var(--ink-200)" stop-opacity="0.3" />
          <stop offset="100%" stop-color="var(--ink-200)" stop-opacity="0.08" />
        </linearGradient>
        <radialGradient id="map-aged-wash-d" cx="50%" cy="45%" r="70%">
          <stop offset="0%" stop-color="var(--parchment-light)" stop-opacity="0.18" />
          <stop offset="58%" stop-color="var(--gold-light)" stop-opacity="0.08" />
          <stop offset="100%" stop-color="var(--ink-600)" stop-opacity="0.06" />
        </radialGradient>
      </defs>

            <rect width="600" height="320" fill="url(#map-texture-d)" rx="12" />
            <rect width="600" height="320" fill="url(#map-aged-wash-d)" rx="12" pointer-events="none" />

            <g class="map-folds" pointer-events="none">
              <line x1="150" y1="18" x2="150" y2="302" />
              <line x1="300" y1="18" x2="300" y2="302" />
              <line x1="450" y1="18" x2="450" y2="302" />
            </g>

            <g class="map-glyphs" pointer-events="none">
              <path d="M58 92 l10 -18 l10 18 M70 94 l8 -13 l8 13" />
              <path d="M502 244 l12 -20 l12 20 M518 247 l8 -13 l8 13" />
              <path d="M68 230 C110 212 142 238 185 220 S250 224 286 204" />
              <path d="M390 86 C430 72 470 78 512 60" />
              <path d="M420 206 q18 -12 36 0 t36 0" />
            </g>

            <g opacity="0.08">
              <path d="M0 100 Q150 80 300 110 T600 95" fill="none" stroke="var(--ink-600)" stroke-width="1" />
              <path d="M0 180 Q200 160 400 190 T600 170" fill="none" stroke="var(--ink-600)" stroke-width="0.8" />
              <path d="M0 250 Q180 230 350 260 T600 240" fill="none" stroke="var(--ink-600)" stroke-width="0.6" />
            </g>

            <g opacity="0.06" fill="var(--ink-700)">
              <polygon points="50,85 58,70 66,85" />
              <polygon points="42,88 50,75 58,88" />
              <polygon points="520,245 530,228 540,245" />
              <polygon points="510,248 518,236 526,248" />
            </g>

            <g transform="translate(562, 28)" opacity="0.18">
              <circle cx="0" cy="0" r="16" fill="none" stroke="var(--ink-600)" stroke-width="0.7" />
              <text x="0" y="-20" text-anchor="middle" fill="var(--ink-600)" font-size="9" font-family="var(--font-display)">北</text>
              <line x1="0" y1="-12" x2="0" y2="12" stroke="var(--ink-600)" stroke-width="0.5" />
              <line x1="-12" y1="0" x2="12" y2="0" stroke="var(--ink-600)" stroke-width="0.5" />
            </g>

            <RouteLine
              v-for="route in displayRoutes"
              :key="`d-${route.fromId}-${route.toId}`"
              :x1="getCityPos(route.fromId).x"
              :y1="getCityPos(route.fromId).y"
              :x2="getCityPos(route.toId).x"
              :y2="getCityPos(route.toId).y"
              :distance="route.distance"
              :danger-level="route.dangerLevel"
              :is-selected="selectedRouteId === route.id"
              :show-distance="true"
              @select="$emit('select-route', route)"
            />

            <CityNode
              v-for="(city, idx) in cityList"
              :key="'d-' + city.id"
              :name="city.name"
              :x="getCityPos(city.id).x"
              :y="getCityPos(city.id).y"
              :is-current="city.id === currentCityId"
              :is-selected="selectedCityId === city.id"
              @select="onDialogCitySelect(city)"
            />
          </svg>
        </div>
        <!-- Dialog zoom controls -->
        <div class="dialog-zoom-controls">
          <button class="zoom-btn" @click.stop="dialogZoomIn" title="放大">
            <Plus :size="16" :stroke-width="2" />
          </button>
          <button class="zoom-btn" @click.stop="dialogZoomOut" title="缩小">
            <Minus :size="16" :stroke-width="2" />
          </button>
          <button class="zoom-btn" @click.stop="resetDialogView" title="重置">
            <RotateCcw :size="14" :stroke-width="2" />
          </button>
        </div>
      </div>
    </van-overlay>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { Plus, Minus, RotateCcw, Maximize2, X } from 'lucide-vue-next'
import CityNode from './CityNode.vue'
import RouteLine from './RouteLine.vue'

const props = defineProps({
  cities: { type: Array, default: () => [] },
  routes: { type: Array, default: () => [] },
  currentCityId: { type: [Number, String], default: null },
  selectedRouteId: { type: [Number, String], default: null },
  selectedCityId: { type: [Number, String], default: null },
})

const emit = defineEmits(['select-city', 'select-route'])

// Map dimensions
const mapW = 600
const mapH = 320

// --- Dynamic city positioning ---
const cityPositions = computed(() => {
  const cities = props.cities
  if (cities.length === 0) return {}

  const pos = {}
  const count = cities.length
  const marginX = 90
  const marginY = 80
  const usableW = mapW - marginX * 2
  const usableH = mapH - marginY * 2
  const centerY = mapH / 2

  cities.forEach((city, i) => {
    const x = marginX + (usableW * i) / Math.max(count - 1, 1)
    const yOffset = Math.sin((i / Math.max(count - 1, 1)) * Math.PI) * (usableH * 0.3)
    const y = centerY - yOffset
    pos[city.id] = { x: Math.round(x), y: Math.round(y) }
  })

  return pos
})

function getCityPos(cityId) {
  return cityPositions.value[cityId] || { x: mapW / 2, y: mapH / 2 }
}

const cityList = computed(() => props.cities)

const displayRoutes = computed(() => {
  // Always show routes from current city (selectedCityId = destination, not route filter)
  if (props.currentCityId) {
    return props.routes.filter(r => r.fromId === props.currentCityId)
  }
  return props.routes
})

function onCitySelect(city) {
  emit('select-city', city)
}

// ============================
// Main map: zoom & pan
// ============================
const containerRef = ref(null)
const viewX = ref(0)
const viewY = ref(0)
const zoom = ref(1)
const MIN_ZOOM = 0.6
const MAX_ZOOM = 2.5
const ZOOM_STEP = 0.2

const viewBoxW = computed(() => Math.round(mapW / zoom.value))
const viewBoxH = computed(() => Math.round(mapH / zoom.value))
const viewBox = computed(() => `${viewX.value} ${viewY.value} ${viewBoxW.value} ${viewBoxH.value}`)

function clampView() {
  const vw = viewBoxW.value
  const vh = viewBoxH.value
  viewX.value = Math.max(0, Math.min(mapW - vw, viewX.value))
  viewY.value = Math.max(0, Math.min(mapH - vh, viewY.value))
}

function zoomIn() {
  const cx = viewX.value + viewBoxW.value / 2
  const cy = viewY.value + viewBoxH.value / 2
  zoom.value = Math.min(MAX_ZOOM, zoom.value + ZOOM_STEP)
  viewX.value = cx - viewBoxW.value / 2
  viewY.value = cy - viewBoxH.value / 2
  clampView()
}

function zoomOut() {
  const cx = viewX.value + viewBoxW.value / 2
  const cy = viewY.value + viewBoxH.value / 2
  zoom.value = Math.max(MIN_ZOOM, zoom.value - ZOOM_STEP)
  viewX.value = cx - viewBoxW.value / 2
  viewY.value = cy - viewBoxH.value / 2
  clampView()
}

function resetView() {
  zoom.value = 1
  viewX.value = 0
  viewY.value = 0
}

function onWheel(e) {
  const rect = containerRef.value?.getBoundingClientRect()
  if (!rect) return
  const mouseX = ((e.clientX - rect.left) / rect.width) * viewBoxW.value + viewX.value
  const mouseY = ((e.clientY - rect.top) / rect.height) * viewBoxH.value + viewY.value
  const delta = e.deltaY > 0 ? -ZOOM_STEP : ZOOM_STEP
  const newZoom = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, zoom.value + delta))
  const newVW = mapW / newZoom
  const newVH = mapH / newZoom
  zoom.value = newZoom
  viewX.value = mouseX - ((e.clientX - rect.left) / rect.width) * newVW
  viewY.value = mouseY - ((e.clientY - rect.top) / rect.height) * newVH
  clampView()
}

// Main pan state
const isPanning = ref(false)
const panStart = ref({ x: 0, y: 0 })
const panViewStart = ref({ x: 0, y: 0 })
const lastTouchDist = ref(0)
const lastPinchZoom = ref(1)

function onMouseDown(e) {
  if (e.target.closest('.zoom-controls') || e.target.closest('.dialog-zoom-controls') || e.target.closest('.map-zoom-btn')) return
  isPanning.value = true
  panStart.value = { x: e.clientX, y: e.clientY }
  panViewStart.value = { x: viewX.value, y: viewY.value }
}

function onMouseMove(e) {
  if (!isPanning.value) return
  const cw = containerRef.value?.clientWidth || 1
  const ch = containerRef.value?.clientHeight || 1
  const dx = ((e.clientX - panStart.value.x) / cw) * viewBoxW.value
  const dy = ((e.clientY - panStart.value.y) / ch) * viewBoxH.value
  viewX.value = panViewStart.value.x - dx
  viewY.value = panViewStart.value.y - dy
  clampView()
}

function onMouseUp() { isPanning.value = false }

function onTouchStart(e) {
  if (e.target.closest('.zoom-controls') || e.target.closest('.dialog-zoom-controls') || e.target.closest('.map-zoom-btn')) return
  if (e.touches.length === 2) {
    isPanning.value = false
    lastTouchDist.value = Math.hypot(
      e.touches[0].clientX - e.touches[1].clientX,
      e.touches[0].clientY - e.touches[1].clientY
    )
    lastPinchZoom.value = zoom.value
  } else if (e.touches.length === 1) {
    isPanning.value = true
    panStart.value = { x: e.touches[0].clientX, y: e.touches[0].clientY }
    panViewStart.value = { x: viewX.value, y: viewY.value }
  }
}

function onTouchMove(e) {
  if (e.touches.length === 2) {
    const dist = Math.hypot(
      e.touches[0].clientX - e.touches[1].clientX,
      e.touches[0].clientY - e.touches[1].clientY
    )
    const scale = dist / lastTouchDist.value
    zoom.value = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, lastPinchZoom.value * scale))
    clampView()
  } else if (e.touches.length === 1 && isPanning.value) {
    const cw = containerRef.value?.clientWidth || 1
    const ch = containerRef.value?.clientHeight || 1
    const dx = ((e.touches[0].clientX - panStart.value.x) / cw) * viewBoxW.value
    const dy = ((e.touches[0].clientY - panStart.value.y) / ch) * viewBoxH.value
    viewX.value = panViewStart.value.x - dx
    viewY.value = panViewStart.value.y - dy
    clampView()
  }
}

function onTouchEnd() {
  isPanning.value = false
  lastTouchDist.value = 0
}

// ============================
// Dialog map: zoom & pan (independent)
// ============================
const dialogRef = ref(null)
const dViewX = ref(0)
const dViewY = ref(0)
const dZoom = ref(1)

const dViewBoxW = computed(() => Math.round(mapW / dZoom.value))
const dViewBoxH = computed(() => Math.round(mapH / dZoom.value))
const dialogViewBox = computed(() => `${dViewX.value} ${dViewY.value} ${dViewBoxW.value} ${dViewBoxH.value}`)

function dialogClampView() {
  const vw = dViewBoxW.value
  const vh = dViewBoxH.value
  dViewX.value = Math.max(0, Math.min(mapW - vw, dViewX.value))
  dViewY.value = Math.max(0, Math.min(mapH - vh, dViewY.value))
}

function dialogZoomIn() {
  const cx = dViewX.value + dViewBoxW.value / 2
  const cy = dViewY.value + dViewBoxH.value / 2
  dZoom.value = Math.min(MAX_ZOOM, dZoom.value + ZOOM_STEP)
  dViewX.value = cx - dViewBoxW.value / 2
  dViewY.value = cy - dViewBoxH.value / 2
  dialogClampView()
}

function dialogZoomOut() {
  const cx = dViewX.value + dViewBoxW.value / 2
  const cy = dViewY.value + dViewBoxH.value / 2
  dZoom.value = Math.max(MIN_ZOOM, dZoom.value - ZOOM_STEP)
  dViewX.value = cx - dViewBoxW.value / 2
  dViewY.value = cy - dViewBoxH.value / 2
  dialogClampView()
}

function resetDialogView() {
  dZoom.value = 1
  dViewX.value = 0
  dViewY.value = 0
}

function onDialogWheel(e) {
  const rect = dialogRef.value?.getBoundingClientRect()
  if (!rect) return
  const mouseX = ((e.clientX - rect.left) / rect.width) * dViewBoxW.value + dViewX.value
  const mouseY = ((e.clientY - rect.top) / rect.height) * dViewBoxH.value + dViewY.value
  const delta = e.deltaY > 0 ? -ZOOM_STEP : ZOOM_STEP
  const newZoom = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, dZoom.value + delta))
  const newVW = mapW / newZoom
  const newVH = mapH / newZoom
  dZoom.value = newZoom
  dViewX.value = mouseX - ((e.clientX - rect.left) / rect.width) * newVW
  dViewY.value = mouseY - ((e.clientY - rect.top) / rect.height) * newVH
  dialogClampView()
}

// Dialog pan state
const dIsPanning = ref(false)
const dPanStart = ref({ x: 0, y: 0 })
const dPanViewStart = ref({ x: 0, y: 0 })
const dLastTouchDist = ref(0)
const dLastPinchZoom = ref(1)

function onDialogMouseDown(e) {
  if (e.target.closest('.dialog-zoom-controls')) return
  dIsPanning.value = true
  dPanStart.value = { x: e.clientX, y: e.clientY }
  dPanViewStart.value = { x: dViewX.value, y: dViewY.value }
}

function onDialogMouseMove(e) {
  if (!dIsPanning.value) return
  const cw = dialogRef.value?.clientWidth || 1
  const ch = dialogRef.value?.clientHeight || 1
  const dx = ((e.clientX - dPanStart.value.x) / cw) * dViewBoxW.value
  const dy = ((e.clientY - dPanStart.value.y) / ch) * dViewBoxH.value
  dViewX.value = dPanViewStart.value.x - dx
  dViewY.value = dPanViewStart.value.y - dy
  dialogClampView()
}

function onDialogMouseUp() { dIsPanning.value = false }

function onDialogTouchStart(e) {
  if (e.target.closest('.dialog-zoom-controls')) return
  if (e.touches.length === 2) {
    dIsPanning.value = false
    dLastTouchDist.value = Math.hypot(
      e.touches[0].clientX - e.touches[1].clientX,
      e.touches[0].clientY - e.touches[1].clientY
    )
    dLastPinchZoom.value = dZoom.value
  } else if (e.touches.length === 1) {
    dIsPanning.value = true
    dPanStart.value = { x: e.touches[0].clientX, y: e.touches[0].clientY }
    dPanViewStart.value = { x: dViewX.value, y: dViewY.value }
  }
}

function onDialogTouchMove(e) {
  if (e.touches.length === 2) {
    const dist = Math.hypot(
      e.touches[0].clientX - e.touches[1].clientX,
      e.touches[0].clientY - e.touches[1].clientY
    )
    const scale = dist / dLastTouchDist.value
    dZoom.value = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, dLastPinchZoom.value * scale))
    dialogClampView()
  } else if (e.touches.length === 1 && dIsPanning.value) {
    const cw = dialogRef.value?.clientWidth || 1
    const ch = dialogRef.value?.clientHeight || 1
    const dx = ((e.touches[0].clientX - dPanStart.value.x) / cw) * dViewBoxW.value
    const dy = ((e.touches[0].clientY - dPanStart.value.y) / ch) * dViewBoxH.value
    dViewX.value = dPanViewStart.value.x - dx
    dViewY.value = dPanViewStart.value.y - dy
    dialogClampView()
  }
}

function onDialogTouchEnd() {
  dIsPanning.value = false
  dLastTouchDist.value = 0
}

// Dialog open/close
const showMapDialog = ref(false)

function openDialog() {
  // Reset dialog view to show full map
  dZoom.value = 1
  dViewX.value = 0
  dViewY.value = 0
  showMapDialog.value = true
}

function onDialogCitySelect(city) {
  emit('select-city', city)
  showMapDialog.value = false
}
</script>

<style scoped>
.trade-map-container {
  position: relative;
  width: 100%;
  overflow: hidden;
  border-radius: var(--radius-lg);
  background:
    linear-gradient(145deg, rgba(250,247,240,0.92), rgba(232,223,200,0.92)),
    radial-gradient(circle at 20% 10%, rgba(201,168,76,0.16), transparent 28%);
  border: 1px solid var(--border-gold-etched);
  box-shadow: var(--shadow-map-depth);
  touch-action: none;
  user-select: none;
  -webkit-user-select: none;
  cursor: grab;
}

.trade-map-container::before {
  content: '';
  position: absolute;
  inset: 8px;
  border: 1px solid rgba(122, 90, 16, 0.18);
  border-radius: calc(var(--radius-lg) - 4px);
  pointer-events: none;
  z-index: 1;
}

.trade-map-container:active {
  cursor: grabbing;
}

.trade-map-svg,
.map-dialog-svg {
  width: 100%;
  height: auto;
  display: block;
}

.map-folds line {
  stroke: rgba(92, 82, 72, 0.10);
  stroke-width: 1;
  stroke-dasharray: 6 8;
}

.map-glyphs path {
  fill: none;
  stroke: rgba(92, 82, 72, 0.16);
  stroke-width: 1.1;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.map-legend {
  position: absolute;
  left: 12px;
  bottom: 10px;
  z-index: 2;
  display: flex;
  gap: 6px;
  padding: 5px 7px;
  background: rgba(250, 247, 240, 0.82);
  border: 1px solid var(--border-ink-soft);
  border-radius: var(--radius-badge);
  box-shadow: var(--shadow-card);
  backdrop-filter: blur(2px);
}

.legend-item {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  font-family: var(--font-display);
  font-size: 10px;
  color: var(--ink-600);
}

.legend-item i {
  width: 12px;
  height: 3px;
  border-radius: 999px;
  display: inline-block;
}

.legend-item.low i { background: var(--risk-low); }
.legend-item.mid i { background: var(--risk-mid); }
.legend-item.high i { background: var(--risk-high); }
.legend-item.selected i { background: var(--gold-dark); box-shadow: 0 0 0 2px rgba(201,168,76,0.18); }

/* Enlarge button (top-left) */
.map-zoom-btn {
  position: absolute;
  top: 8px;
  left: 8px;
  z-index: 10;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  border: 1px solid var(--border-light);
  background: var(--parchment-light);
  color: var(--ink-600);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  box-shadow: var(--shadow-card);
  transition: background 0.15s ease, transform 0.1s ease;
}

.map-zoom-btn:active {
  background: var(--parchment-dark);
  transform: scale(0.92);
}

/* Zoom controls */
.zoom-controls {
  position: absolute;
  bottom: 8px;
  right: 8px;
  z-index: 10;
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.zoom-btn {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  border: 1px solid var(--border-light);
  background: var(--parchment-light);
  color: var(--ink-600);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  box-shadow: var(--shadow-card);
  transition: background 0.15s ease, transform 0.1s ease;
}

.zoom-btn:active {
  background: var(--parchment-dark);
  transform: scale(0.92);
}

/* ===== Map Dialog ===== */
.map-dialog-card {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  width: 95vw;
  max-width: 640px;
  max-height: 88vh;
  background: var(--parchment);
  border-radius: var(--radius-lg);
  box-shadow: 0 8px 40px rgba(26, 20, 16, 0.4);
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.map-dialog-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 14px 0;
  flex-shrink: 0;
}

.map-dialog-title {
  font-size: 16px;
  font-weight: 700;
  color: var(--ink-800);
  letter-spacing: 2px;
}

.map-dialog-close {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  border: none;
  background: transparent;
  color: var(--ink-400);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: background 0.15s ease;
}

.map-dialog-close:active {
  background: var(--parchment-dark);
}

.map-dialog-body {
  flex: 1;
  overflow: hidden;
  padding: 8px 10px;
  touch-action: none;
  user-select: none;
  -webkit-user-select: none;
  cursor: grab;
}

.map-dialog-body:active {
  cursor: grabbing;
}

.map-dialog-svg {
  width: 100%;
  height: 100%;
  display: block;
  border-radius: var(--radius-md);
}

/* Dialog zoom controls */
.dialog-zoom-controls {
  position: absolute;
  bottom: 16px;
  right: 18px;
  z-index: 10;
  display: flex;
  flex-direction: column;
  gap: 3px;
}
</style>
