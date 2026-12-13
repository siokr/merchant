# Frontend Upgrade Phase 1 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Upgrade the Vue frontend’s first-phase game feel by turning the Home trade loop into a “Caravan Atlas Ledger”: stronger design tokens, richer map/route states, clearer route decision flow, and a lightly polished bottom tab bar.

**Architecture:** Preserve the existing Vue 3 + Vant + lucide-vue-next stack and current `/home` tab/query architecture. Add reusable CSS tokens/utilities in `base.css`, then apply them to `Home.vue`, `TradeMap.vue`, `CityNode.vue`, `RouteLine.vue`, and `BottomTabBar.vue` without changing backend APIs or gameplay rules.

**Tech Stack:** Vue 3 `<script setup>`, Vite, Vant 4, lucide-vue-next, scoped CSS, global CSS variables in `src/assets/base.css`.

---

## File Structure and Responsibilities

**Modify:** `merchantSim-frontend/src/assets/base.css`
- Add missing ink tokens (`--ink-300`, `--ink-500`).
- Add surface, risk, border, shadow, typography semantic tokens.
- Add reusable visual utility classes: `.merchant-panel`, `.ledger-sheet`, `.route-slip`, `.seal-badge`, `.ink-divider`, `.gold-action`, `.danger-stamp`, and risk helpers.
- Keep existing Vant overrides and reduced-motion rules.

**Modify:** `merchantSim-frontend/src/views/Home.vue`
- Keep existing data loading, travel, rest, achievement, event, and tab logic.
- Wire `TradeMap` route selection instead of the current no-op `@select-route="() => {}"`.
- Reframe existing DOM/CSS into: status ledger → atlas map → route decision panel → rest choices → travel ledger.
- Preserve current route card click, city click, travel button, rest button, travel log, event modal, annual report popup.

**Modify:** `merchantSim-frontend/src/components/RouteLine.vue`
- Strengthen risk and selected-route SVG styling.
- Add route hit target so route taps are easier.
- Keep props and event contract compatible with `TradeMap.vue`.

**Modify:** `merchantSim-frontend/src/components/CityNode.vue`
- Improve current/selected city states as stamped atlas markers.
- Keep `name`, `x`, `y`, `isCurrent`, `isSelected`, and `select` event contract intact.

**Modify:** `merchantSim-frontend/src/components/TradeMap.vue`
- Preserve pan/zoom/touch/dialog behavior.
- Add atlas framing, decorative cartography layers, map legend, selected route/state classes.
- Ensure decorative SVG elements have `pointer-events="none"` or CSS `pointer-events: none`.

**Modify:** `merchantSim-frontend/src/components/BottomTabBar.vue`
- Lightly polish existing 5-tab dock as ledger/seal navigation.
- Preserve `v-model` contract and tab keys.

**Verify:** `merchantSim-frontend/package.json`
- Use existing `npm run build` command. Do not add dependencies.

---

### Task 1: Add Global Surface and Risk Tokens

**Files:**
- Modify: `merchantSim-frontend/src/assets/base.css:4-102`

- [ ] **Step 1: Inspect current token definitions**

Read `merchantSim-frontend/src/assets/base.css` and confirm these existing groups are present:

```css
:root {
  --ink-900: #1a1410;
  --ink-800: #2c2420;
  --ink-700: #3d3430;
  --ink-600: #5c5248;
  --ink-400: #a09888;
  --ink-200: #d4cec4;
  ...
}
```

- [ ] **Step 2: Add missing ink scale tokens**

In `merchantSim-frontend/src/assets/base.css`, inside `:root`, replace this block:

```css
  --ink-900: #1a1410;
  --ink-800: #2c2420;
  --ink-700: #3d3430;
  --ink-600: #5c5248;
  --ink-400: #a09888;
  --ink-200: #d4cec4;
```

with:

```css
  --ink-900: #1a1410;
  --ink-800: #2c2420;
  --ink-700: #3d3430;
  --ink-600: #5c5248;
  --ink-500: #766b5f;
  --ink-400: #a09888;
  --ink-300: #bcb3a4;
  --ink-200: #d4cec4;
```

- [ ] **Step 3: Add phase-1 surface tokens**

In the same `:root`, after the existing `--bg-card-hover` token block, add:

```css
  /* -- Artifact Surface Tokens -- */
  --surface-scroll: linear-gradient(145deg, #fbf4df 0%, #eadbb9 100%);
  --surface-ledger: #fff9eb;
  --surface-map: #efe0bd;
  --surface-tag: #f0dfb9;
  --surface-notice: #fff4d2;
  --surface-overlay-ink: rgba(26, 20, 16, 0.72);

  --border-ink-soft: rgba(92, 82, 72, 0.18);
  --border-gold-etched: rgba(122, 90, 16, 0.34);

  --shadow-paper-lift: 0 10px 28px rgba(44, 36, 32, 0.11);
  --shadow-map-depth: 0 14px 38px rgba(44, 36, 32, 0.18);
  --shadow-seal: 0 6px 16px rgba(122, 90, 16, 0.24);
  --shadow-selected: 0 0 0 2px rgba(201, 168, 76, 0.22), 0 10px 24px rgba(122, 90, 16, 0.18);
```

- [ ] **Step 4: Add risk and text role tokens**

After the existing `--color-event` token, add:

```css
  --risk-low: var(--jade);
  --risk-mid: var(--amber);
  --risk-high: var(--cinnabar);
  --risk-bg-low: var(--jade-bg);
  --risk-bg-mid: var(--amber-bg);
  --risk-bg-high: var(--cinnabar-bg);

  --text-label: var(--ink-500);
  --text-stat: var(--ink-800);
  --text-narrative: var(--ink-600);
```

- [ ] **Step 5: Add reusable utility classes**

After the existing `.card` class in `base.css`, add:

```css
/* -- Artifact surface utilities -- */
.merchant-panel {
  position: relative;
  background: var(--surface-scroll);
  border: 1px solid var(--border-ink-soft);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-paper-lift);
  overflow: hidden;
}

.merchant-panel::before {
  content: '';
  position: absolute;
  inset: 0;
  pointer-events: none;
  background:
    radial-gradient(circle at 12% 18%, rgba(201,168,76,0.10), transparent 26%),
    radial-gradient(circle at 85% 12%, rgba(176,64,48,0.06), transparent 22%),
    linear-gradient(90deg, rgba(92,82,72,0.035) 1px, transparent 1px);
  background-size: auto, auto, 28px 100%;
  opacity: 0.75;
}

.ledger-sheet {
  position: relative;
  background: var(--surface-ledger);
  border: 1px solid var(--border-ink-soft);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-card);
}

.route-slip {
  position: relative;
  background: linear-gradient(135deg, #fff8e6 0%, #ead8ad 100%);
  border: 1px solid var(--border-gold-etched);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-card);
}

.route-slip::before {
  content: '';
  position: absolute;
  left: 0;
  top: 10px;
  bottom: 10px;
  width: 3px;
  border-radius: 0 999px 999px 0;
  background: var(--gold-dark);
  opacity: 0.55;
}

.seal-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  min-height: 24px;
  padding: 3px 9px;
  color: var(--gold-dark);
  background: rgba(201, 168, 76, 0.14);
  border: 1px solid var(--border-gold-etched);
  border-radius: var(--radius-badge);
  font-family: var(--font-display);
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 1px;
}

.ink-divider {
  height: 1px;
  background: linear-gradient(90deg, transparent, var(--border-ink-soft), transparent);
}

.gold-action {
  color: #fff;
  background: linear-gradient(135deg, var(--gold), var(--gold-dark));
  border: 1px solid rgba(122, 90, 16, 0.32);
  box-shadow: var(--shadow-seal);
}

.danger-stamp {
  color: var(--cinnabar);
  background: var(--cinnabar-bg);
  border: 1px solid rgba(176, 64, 48, 0.22);
}

.risk-low { color: var(--risk-low); background: var(--risk-bg-low); }
.risk-mid { color: var(--risk-mid); background: var(--risk-bg-mid); }
.risk-high { color: var(--risk-high); background: var(--risk-bg-high); }
```

- [ ] **Step 6: Run frontend build**

Run:

```bash
cd merchantSim-frontend && npm run build
```

Expected:

```text
✓ built in ...
```

No CSS variable or build errors.

---

### Task 2: Wire Map Route Selection in Home

**Files:**
- Modify: `merchantSim-frontend/src/views/Home.vue:42-50`
- Modify: `merchantSim-frontend/src/views/Home.vue:373-397`

- [ ] **Step 1: Confirm the current no-op route handler**

Read `Home.vue` and confirm `TradeMap` is currently used like this:

```vue
<TradeMap
  :cities="mapCities"
  :routes="mapRoutes"
  :current-city-id="playerStore.currentCityId"
  :selected-city-id="selectedCityId"
  :selected-route-id="selectedRouteId"
  @select-city="onMapCitySelect"
  @select-route="() => {}"
/>
```

- [ ] **Step 2: Replace the no-op with a real handler**

Change the `TradeMap` usage to:

```vue
<TradeMap
  :cities="mapCities"
  :routes="mapRoutes"
  :current-city-id="playerStore.currentCityId"
  :selected-city-id="selectedCityId"
  :selected-route-id="selectedRouteId"
  @select-city="onMapCitySelect"
  @select-route="onMapRouteSelect"
/>
```

- [ ] **Step 3: Add `onMapRouteSelect` beside `onRouteCardClick`**

In the `<script setup>` section, after the existing `onMapCitySelect(city)` function and before `onRouteCardClick(route)`, add:

```js
function onMapRouteSelect(route) {
  if (!route || !route.id) return
  selectedRouteId.value = selectedRouteId.value === route.id ? null : route.id
  if (selectedRouteId.value) {
    selectedCityId.value = route.toId
  }
}
```

- [ ] **Step 4: Verify data shape consistency**

Confirm `mapRoutes` returns route objects with `id`, `fromId`, and `toId`:

```js
const mapRoutes = computed(() => {
  return routes.value.map(r => ({
    id: r.id,
    fromId: r.from_city_id,
    toId: r.to_city_id,
    distance: r.distance,
    dangerLevel: r.danger_level,
  }))
})
```

Do not change this shape unless a later task explicitly requires it.

- [ ] **Step 5: Run frontend build**

Run:

```bash
cd merchantSim-frontend && npm run build
```

Expected:

```text
✓ built in ...
```

Manual behavior to verify later in browser:
- Clicking a city selects a destination.
- Clicking a visible route line toggles that route.
- Clicking a route card still toggles the same route.

---

### Task 3: Upgrade RouteLine Risk, Hit Area, and Selected State

**Files:**
- Modify: `merchantSim-frontend/src/components/RouteLine.vue`

- [ ] **Step 1: Replace the route template with layered paths**

In `RouteLine.vue`, replace the current `<template>` content with:

```vue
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
```

- [ ] **Step 2: Add risk-level and dash-pattern computed values**

In the `<script setup>` section, after `const midY = computed(...)`, add:

```js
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
```

Keep the existing `lineColor` and `labelColor` computed properties.

- [ ] **Step 3: Replace the scoped CSS**

Replace the entire `<style scoped>` block with:

```css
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
```

- [ ] **Step 4: Run frontend build**

Run:

```bash
cd merchantSim-frontend && npm run build
```

Expected:

```text
✓ built in ...
```

Manual behavior to verify later:
- Route lines have larger click/tap target.
- Low/mid/high danger routes look visually different.
- Selected route is clearly gold-highlighted and animated.

---

### Task 4: Upgrade CityNode as Stamped Atlas Markers

**Files:**
- Modify: `merchantSim-frontend/src/components/CityNode.vue`

- [ ] **Step 1: Replace current city stamp foreignObject with SVG-native stamp**

In `CityNode.vue`, remove the existing `<foreignObject>` block:

```vue
<foreignObject
  v-if="isCurrent"
  x="-10" y="-10" width="20" height="20"
>
  <div class="city-stamp-inner" v-html="stampMark"></div>
</foreignObject>
```

Replace it with:

```vue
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
```

- [ ] **Step 2: Add selected city ring**

Immediately before the main city circle, add:

```vue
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
```

- [ ] **Step 3: Remove unused `stampMark` computed**

In the `<script setup>` section, remove this computed property entirely:

```js
const stampMark = computed(() => {
  // Tiny decorative seal for current city
  return `<svg viewBox="0 0 20 20" xmlns="http://www.w3.org/2000/svg">
    <circle cx="10" cy="10" r="9" fill="none" stroke="var(--gold-dark)" stroke-width="1.5"/>
    <text x="10" y="14" text-anchor="middle" fill="var(--gold-dark)" font-size="12" font-weight="900" font-family="'Noto Serif SC', serif">城</text>
  </svg>`
})
```

Keep `computed` import because `radius`, `fillColor`, `strokeColor`, and `labelColor` still use it.

- [ ] **Step 4: Replace color computed values**

Replace `fillColor`, `strokeColor`, and `labelColor` computed blocks with:

```js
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
```

- [ ] **Step 5: Replace scoped CSS**

Replace the `<style scoped>` block with:

```css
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
```

- [ ] **Step 6: Run frontend build**

Run:

```bash
cd merchantSim-frontend && npm run build
```

Expected:

```text
✓ built in ...
```

Manual behavior to verify later:
- Current city appears like a gold stamped marker.
- Selected destination has a ring and clear label.
- City labels remain readable on the map background.

---

### Task 5: Add Atlas Details and Legend to TradeMap

**Files:**
- Modify: `merchantSim-frontend/src/components/TradeMap.vue`

- [ ] **Step 1: Add richer map definitions**

In both SVG `<defs>` blocks in `TradeMap.vue`, add a radial gradient named `map-aged-wash` and `map-aged-wash-d` respectively.

For the main SVG `<defs>`, after the existing `<linearGradient id="route-grad" ...>...</linearGradient>`, add:

```vue
<radialGradient id="map-aged-wash" cx="50%" cy="45%" r="70%">
  <stop offset="0%" stop-color="var(--parchment-light)" stop-opacity="0.18" />
  <stop offset="58%" stop-color="var(--gold-light)" stop-opacity="0.08" />
  <stop offset="100%" stop-color="var(--ink-600)" stop-opacity="0.06" />
</radialGradient>
```

For the dialog SVG `<defs>`, after `<linearGradient id="route-grad-d" ...>...</linearGradient>`, add:

```vue
<radialGradient id="map-aged-wash-d" cx="50%" cy="45%" r="70%">
  <stop offset="0%" stop-color="var(--parchment-light)" stop-opacity="0.18" />
  <stop offset="58%" stop-color="var(--gold-light)" stop-opacity="0.08" />
  <stop offset="100%" stop-color="var(--ink-600)" stop-opacity="0.06" />
</radialGradient>
```

- [ ] **Step 2: Add aged wash overlay to both SVGs**

Immediately after the existing map `<rect>` in the main SVG:

```vue
<rect :width="mapW" :height="mapH" fill="url(#map-aged-wash)" rx="12" pointer-events="none" />
```

Immediately after the existing dialog map `<rect width="600" height="320" ...>`:

```vue
<rect width="600" height="320" fill="url(#map-aged-wash-d)" rx="12" pointer-events="none" />
```

- [ ] **Step 3: Add fold lines and cartography details to main SVG**

After the aged wash overlay in the main SVG, add:

```vue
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
```

- [ ] **Step 4: Add matching fold lines and cartography details to dialog SVG**

After the aged wash overlay in the dialog SVG, add the same two groups:

```vue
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
```

- [ ] **Step 5: Add a map legend overlay**

In the outer `.trade-map-container`, after the zoom controls block and before the main SVG, add:

```vue
<div class="map-legend" aria-label="路线风险图例">
  <span class="legend-item low"><i></i>安</span>
  <span class="legend-item mid"><i></i>险</span>
  <span class="legend-item high"><i></i>危</span>
  <span class="legend-item selected"><i></i>选</span>
</div>
```

- [ ] **Step 6: Add atlas container classes**

In the `<style scoped>` block, add these rules near the top:

```css
.trade-map-container {
  position: relative;
  background:
    linear-gradient(145deg, rgba(250,247,240,0.92), rgba(232,223,200,0.92)),
    radial-gradient(circle at 20% 10%, rgba(201,168,76,0.16), transparent 28%);
  border: 1px solid var(--border-gold-etched);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-map-depth);
  overflow: hidden;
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

.trade-map-svg,
.map-dialog-svg {
  display: block;
  width: 100%;
  height: auto;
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
```

Important: If `.trade-map-container`, `.trade-map-svg`, or `.map-dialog-svg` already have rules later in the file, merge the new properties rather than duplicating conflicting blocks.

- [ ] **Step 7: Run frontend build**

Run:

```bash
cd merchantSim-frontend && npm run build
```

Expected:

```text
✓ built in ...
```

Manual behavior to verify later:
- Map still pans/zooms.
- Full map dialog still opens and pans/zooms.
- City and route taps still work.
- Decorative details do not block pointer interactions.

---

### Task 6: Reframe Home as Status → Atlas → Route Decision → Rest → Log

**Files:**
- Modify: `merchantSim-frontend/src/views/Home.vue`

- [ ] **Step 1: Add semantic wrapper classes without changing data logic**

In `Home.vue`, inside the `activeTab === 'trade'` block, add or rename wrapper classes so the structure reads:

```vue
<div v-if="activeTab === 'trade'" key="trade" class="tab-content trade-command-board">
```

The map area should be wrapped as:

```vue
<div class="atlas-panel merchant-panel">
  <TradeMap ... />
</div>
```

The route area should remain `.route-section`, but add `ledger-sheet`:

```vue
<div class="route-section ledger-sheet">
```

The rest area should remain `.rest-section`, but add `merchant-panel`:

```vue
<div class="rest-section merchant-panel">
```

Do not remove existing event modal, annual report popup, `Transition`, or tab behavior.

- [ ] **Step 2: Update route card classes**

In the route card loop, change:

```vue
class="route-card"
```

to:

```vue
class="route-card route-slip"
```

Keep the existing dynamic class binding:

```vue
:class="[dangerBorderClass(r.danger_level), { 'route-card--selected': selectedRouteId === r.id }]"
```

- [ ] **Step 3: Add disabled reason computed value**

In `<script setup>`, after `selectedRoute`, add:

```js
const departDisabledReason = computed(() => {
  if (!selectedRouteId.value) return '请选择目的地'
  if (traveling.value) return '出发中...'
  if (selectedRoute.value && playerStore.stamina < travelCost(selectedRoute.value)) return '体力不足，请先休息'
  return ''
})
```

- [ ] **Step 4: Update depart button text without changing action logic**

Replace the depart button inner text block:

```vue
<ArrowRight v-if="!traveling" :size="18" :stroke-width="2.5" />
<span v-if="traveling">出发中...</span>
<span v-else-if="!selectedRouteId">请选择目的地</span>
<span v-else>
  出发 ({{ playerStore.stamina }} &rarr; {{ playerStore.stamina - travelCost(selectedRoute) }})
</span>
```

with:

```vue
<ArrowRight v-if="!traveling" :size="18" :stroke-width="2.5" />
<span v-if="departDisabledReason">{{ departDisabledReason }}</span>
<span v-else>
  启程 ({{ playerStore.stamina }} &rarr; {{ playerStore.stamina - travelCost(selectedRoute) }})
</span>
```

Keep the existing `:disabled` expression and `@click="handleTravel"`.

- [ ] **Step 5: Add Home phase-1 CSS at the end of scoped style**

At the end of `Home.vue` scoped style, add:

```css
.trade-command-board {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.atlas-panel {
  padding: 8px;
}

.atlas-panel :deep(.trade-map-container) {
  min-height: 226px;
}

.route-section.ledger-sheet,
.rest-section.merchant-panel {
  padding: 14px;
  overflow: hidden;
}

.route-section.ledger-sheet::before,
.rest-section.merchant-panel::before {
  opacity: 0.42;
}

.route-card.route-slip {
  min-width: 132px;
  border-color: var(--border-gold-etched);
  background: linear-gradient(145deg, #fff9ea, #efdfba);
}

.route-card.route-slip.route-card--selected {
  box-shadow: var(--shadow-selected);
  transform: translateY(-2px);
}

.route-card.route-slip .rc-city {
  color: var(--ink-900);
  letter-spacing: 1px;
}

.depart-btn {
  position: relative;
  overflow: hidden;
}

.depart-btn:not(:disabled) {
  color: #fff;
  background: linear-gradient(135deg, var(--gold), var(--gold-dark));
  box-shadow: var(--shadow-seal);
}

.depart-btn:not(:disabled)::after {
  content: '';
  position: absolute;
  inset: 0;
  pointer-events: none;
  background: linear-gradient(90deg, transparent, rgba(255,255,255,0.22), transparent);
  transform: translateX(-120%);
  animation: depart-glint 2.8s ease-in-out infinite;
}

.rest-btn {
  position: relative;
  border-color: var(--border-ink-soft);
  background: rgba(255, 249, 235, 0.82);
}

.rest-btn.inn {
  box-shadow: inset 3px 0 0 rgba(201,168,76,0.45);
}

.rest-btn.camp {
  box-shadow: inset 3px 0 0 rgba(91,140,90,0.38);
}

.log-card {
  position: relative;
  border-left: 3px solid rgba(201,168,76,0.42);
  background: rgba(255, 249, 235, 0.72);
}

@keyframes depart-glint {
  0%, 45% { transform: translateX(-120%); }
  70%, 100% { transform: translateX(120%); }
}

@media (prefers-reduced-motion: reduce) {
  .depart-btn:not(:disabled)::after {
    animation: none;
  }
}
```

If any of these selectors already exist in `Home.vue`, merge carefully so existing sizing/layout behavior is preserved.

- [ ] **Step 6: Run frontend build**

Run:

```bash
cd merchantSim-frontend && npm run build
```

Expected:

```text
✓ built in ...
```

Manual behavior to verify later:
- Trade tab layout still renders.
- Route selection, travel, rest, event modal, and logs still work.
- Disabled depart text explains no route / traveling / stamina insufficient.

---

### Task 7: Lightly Polish BottomTabBar as Ledger Navigation

**Files:**
- Modify: `merchantSim-frontend/src/components/BottomTabBar.vue`

- [ ] **Step 1: Replace scoped CSS with ledger-dock styling**

Replace the full `<style scoped>` block in `BottomTabBar.vue` with:

```css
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
```

- [ ] **Step 2: Run frontend build**

Run:

```bash
cd merchantSim-frontend && npm run build
```

Expected:

```text
✓ built in ...
```

Manual behavior to verify later:
- All five tabs still switch.
- Query-tab behavior in `Home.vue` still works.
- Bottom tab bar remains constrained to the centered app container on desktop by existing global `.bottom-tab-bar` rules in `base.css`.

---

### Task 8: End-to-End Verification

**Files:**
- Test: `merchantSim-frontend/package.json`
- Test manually in browser at the Vite dev server.

- [ ] **Step 1: Run a clean frontend build**

Run:

```bash
cd merchantSim-frontend && npm run build
```

Expected:

```text
vite v... building client environment for production...
✓ ... modules transformed.
✓ built in ...
```

- [ ] **Step 2: Start or use existing frontend dev server**

If no Vite server is running, run:

```bash
cd merchantSim-frontend && npm run dev
```

Expected:

```text
Local:   http://localhost:5173/
```

- [ ] **Step 3: Ensure backend is running**

The frontend proxies `/api` to `http://localhost:8081` from `merchantSim-frontend/vite.config.js`. Ensure Spring Boot is running on port `8081`.

Manual check:

```bash
curl -s http://localhost:8081/api/routes -H "X-User-Id: 1"
```

Expected JSON includes:

```json
{"success":true,"data":[...]}
```

- [ ] **Step 4: Browser manual test — Home trade tab**

Open:

```text
http://localhost:5173/home?tab=trade
```

Verify:
- The page still loads with no blank screen.
- The map appears as the main visual object.
- Current city marker is visibly different.
- City labels are readable.
- Route line colors match danger levels.
- The legend appears and does not cover critical interactions.
- Clicking a destination city filters route cards.
- Clicking a route line selects the same route.
- Clicking a route card highlights the route on the map.
- Clicking the selected route/card again can deselect without breaking state.

- [ ] **Step 5: Browser manual test — Travel and disabled states**

On the trade tab, verify:
- With no route selected, depart button says `请选择目的地`.
- With a selected route and enough stamina, depart button says `启程 (...)`.
- If stamina is insufficient, depart button says `体力不足，请先休息`.
- Clicking `启程` still opens the existing travel event modal.
- After travel, status refresh, route reload, logs reload, and selection resets still work.

- [ ] **Step 6: Browser manual test — Rest states**

Verify:
- `住店休息` still calls the existing paid rest flow.
- `就地露宿` still calls the existing free rest flow.
- Stamina/money display updates after rest.
- Rest styling does not hide disabled states.

- [ ] **Step 7: Browser manual test — Map dialog**

Open map dialog using the top-left maximize button.

Verify:
- Dialog opens.
- Dialog map includes the same atlas details.
- Zoom controls work.
- Mouse/touch pan still works.
- City taps still select city and close dialog through existing `onDialogCitySelect` behavior.
- Route taps in dialog select route through the existing event emission.

- [ ] **Step 8: Browser manual test — Bottom tabs**

Verify all tabs still work:

```text
商路 → 市场 → 背包 → 酒馆 → 档案
```

Expected:
- URL query updates or active content changes exactly as before.
- Active tab styling is clear.
- No tab label wraps or overlaps on 480px width.

- [ ] **Step 9: Check console warnings**

In browser DevTools console, verify no new Vue warnings were introduced. Existing unrelated warnings should not be increased by this change.

- [ ] **Step 10: Record verification result**

At the end of implementation, report:
- `npm run build` result
- Manual Home trade tab checks completed or skipped
- Any known visual compromises or remaining second-phase work

---

## Self-Review Notes

Spec coverage:
- `base.css` tokens/utilities: Task 1
- Home hierarchy and route-selection wiring: Tasks 2 and 6
- `RouteLine.vue` risk/selected styling: Task 3
- `CityNode.vue` stamped city states: Task 4
- `TradeMap.vue` atlas details and legend: Task 5
- `BottomTabBar.vue` light polish: Task 7
- Verification: Task 8

Placeholder scan:
- No `TBD`, `TODO`, or unspecified implementation placeholders remain.

Type/prop consistency:
- `TradeMap` route objects continue using `{ id, fromId, toId, distance, dangerLevel }`.
- `RouteLine` keeps `dangerLevel`, `isSelected`, and `select` event contract.
- `CityNode` keeps `name`, `x`, `y`, `isCurrent`, `isSelected`, and `select` event contract.
- `BottomTabBar` keeps `modelValue` and `update:modelValue` contract.

Out of scope:
- No backend changes.
- No new frontend dependencies.
- No full redesign of MarketInfo/Tavern/Inventory/Profile in phase 1.
