# Frontend Trade & Intel Chain Upgrade Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Rebuild phase 1 of the frontend around the market → shop → inventory trade chain, while upgrading MarketInfo, Shop, Inventory, Tavern, and Profile into a coherent Silk Road merchant UI and demoting Home to a routing/entry shell.

**Architecture:** Preserve the existing Vue 3 + Vant + lucide-vue-next stack, keep backend APIs unchanged, and restore `Shop.vue` as the proper buying surface by wiring it into the router and the market flow. Use `base.css` for shared merchant-ledger tokens and patterns, then apply them to the five priority pages while keeping Home focused on tab/page handoff instead of being the visual center of phase 1.

**Tech Stack:** Vue 3 `<script setup>`, Vue Router 4, Vite, Vant 4, lucide-vue-next, scoped CSS, global CSS variables in `src/assets/base.css`.

---

## File Structure and Responsibilities

**Modify:** `merchantSim-frontend/src/router/index.js`
- Add a real `Shop.vue` route so the app can navigate to a proper buying page.
- Keep auth gating behavior consistent with `/home`.

**Modify:** `merchantSim-frontend/src/views/MarketInfo.vue`
- Remove the misleading per-row “购买” behavior that currently routes to inventory.
- Reframe the page as a pure intelligence/decision surface.
- Add clear page-level CTA(s) that route to the shop and tavern.

**Modify:** `merchantSim-frontend/src/views/Shop.vue`
- Promote existing buy flow into the formal purchasing page.
- Upgrade page structure and visual hierarchy, but keep current `getShopGoods` / `buyGoods` logic.
- Make it clear this page is for the current city only.

**Modify:** `merchantSim-frontend/src/views/Inventory.vue`
- Reframe inventory as a cargo ledger / asset management page.
- Keep goods/items/partners tabs and existing actions.
- Improve carrying-capacity emphasis and asset readability.

**Modify:** `merchantSim-frontend/src/views/Tavern.vue`
- Reframe the tavern into grouped intelligence/services sections.
- Keep all current tavern actions and APIs.
- Improve result presentation and in-world styling.

**Modify:** `merchantSim-frontend/src/views/Profile.vue`
- Reframe profile into a merchant archive / long-term progression page.
- Keep existing avatar, achievement, rank, and report flows.

**Modify:** `merchantSim-frontend/src/views/Home.vue`
- Stop using Home as the primary phase-1 visual focus.
- Keep tabs and shell behavior, but update navigation handoff if needed.
- Ensure market/shop/inventory/tavern/profile entry relationships make sense.

**Modify:** `merchantSim-frontend/src/assets/base.css`
- Add/expand shared tokens and reusable utility classes for ledger, notice, archive, and shop surfaces.
- Keep existing Parchment & Ink base direction.

**Modify:** `merchantSim-frontend/src/components/BottomTabBar.vue`
- Light consistency pass only, aligned with the new page focus.

**Potential Modify (only if repetition clearly warrants it):**
- `merchantSim-frontend/src/components/ItemSlot.vue`
- `merchantSim-frontend/src/components/PartnerCard.vue`
- small new presentational wrappers under `merchantSim-frontend/src/components/`

**Verify:** `merchantSim-frontend/package.json`
- Use existing `npm run build` command.
- Do not add dependencies.

---

### Task 1: Restore Shop as a Real Route and Fix the Broken Purchase Entry

**Files:**
- Modify: `merchantSim-frontend/src/router/index.js`
- Modify: `merchantSim-frontend/src/views/MarketInfo.vue`
- Read/Confirm: `merchantSim-frontend/src/views/Shop.vue`

- [ ] **Step 1: Add Shop route to the router**

In `merchantSim-frontend/src/router/index.js`, add the `Shop` import:

```js
import Shop from '../views/Shop.vue'
```

Then add a route entry between `/home` and `/login`:

```js
{ path: '/shop', name: 'shop', component: Shop, meta: { requiresAuth: true, showTabBar: false } },
```

The routes array should become:

```js
routes: [
  { path: '/', redirect: '/login' },
  { path: '/home', name: 'home', component: Home, meta: { requiresAuth: true, showTabBar: true } },
  { path: '/shop', name: 'shop', component: Shop, meta: { requiresAuth: true, showTabBar: false } },
  { path: '/login', name: 'login', component: Login },
  { path: '/register', name: 'register', component: Register },
]
```

- [ ] **Step 2: Remove per-row buy-button routing from the market table**

In `merchantSim-frontend/src/views/MarketInfo.vue`, replace the current table-row buy button:

```vue
<button class="col-buy-btn" @click="goToShop">购买</button>
```

with a non-transactional table cell that does not imply immediate purchase:

```vue
<span class="col-action">可采购</span>
```

Also replace the table header row so the last column is explicitly a status/action column instead of pretending to be an inline purchase action.

Change:

```vue
<span class="col-supply">库存</span>
```

into:

```vue
<span class="col-supply">库存</span>
<span class="col-action">状态</span>
```

- [ ] **Step 3: Make the market page CTA route to the real shop page**

In `MarketInfo.vue`, keep `goToShop()` but change its implementation from:

```js
function goToShop() {
  router.push({ path: '/home', query: { tab: 'inventory' } })
}
```

to:

```js
function goToShop() {
  router.push('/shop')
}
```

Keep the existing “前往商店交易” CTA button, but rename its text to make the page role explicit:

```vue
前往商店采购
```

- [ ] **Step 4: Update empty/redirect copy on the market page**

In `MarketInfo.vue`, replace any text that suggests the market page itself is the buying place. In particular, change copy like:

```vue
暂无酒馆情报，前往酒馆打探价格获取
```

only if needed for consistency, but keep the page’s role as intelligence-first. The key requirement is that no visible CTA on this page should route to inventory for buying.

- [ ] **Step 5: Run frontend build**

Run:

```bash
cd merchantSim-frontend && npm run build
```

Expected:

```text
✓ built in ...
```

Manual behavior to verify later:
- `/shop` route exists.
- Market page CTA goes to `/shop`.
- Market table no longer pretends to be the buying surface.

---

### Task 2: Turn MarketInfo into a True Merchant Intelligence Book

**Files:**
- Modify: `merchantSim-frontend/src/views/MarketInfo.vue`
- Modify: `merchantSim-frontend/src/assets/base.css`

- [ ] **Step 1: Update the page subtitle/header role**

In `MarketInfo.vue`, keep the title `商路情报簿`, and add a short subtitle under the page header:

```vue
<p class="page-subtitle">此城现价、酒馆消息与外埠机会一并记于此簿</p>
```

Place it directly below the title area, not inside the intel cards.

- [ ] **Step 2: Convert the current-city section into a ledger surface**

Wrap the current-city market block with the shared surface classes introduced in `base.css`.

Change the current market section wrapper from a generic section to:

```vue
<div class="section ledger-sheet current-ledger">
```

Add matching CSS in `MarketInfo.vue` for:
- `.page-subtitle`
- `.current-ledger`
- `.col-action`
- stronger ledger-row spacing and clearer current-city emphasis

- [ ] **Step 3: Add a dedicated action area at the bottom of the market page**

At the bottom of `MarketInfo.vue`, below the tavern intel section, add a 2-button action row:

```vue
<div class="market-actions merchant-panel">
  <button class="shop-cta font-display" @click="goToShop">
    <ShoppingCart :size="14" :stroke-width="1.5" />
    前往商店采购
  </button>
  <button class="tavern-btn font-display" @click="$router.push('/home?tab=tavern')">
    去酒馆继续打听
  </button>
</div>
```

Do not route tavern CTA to `/tavern` because the app’s main structure is inside `/home` tabs.

- [ ] **Step 4: Make tavern intel cards feel like paper slips**

In `MarketInfo.vue` scoped CSS, extend `.intel-card` and `.intel-card-header` to feel like clipped intelligence slips:

```css
.intel-card {
  background: linear-gradient(145deg, #fff9eb, #f0dfb9);
  border-radius: var(--radius-sm);
  padding: 10px;
  margin-bottom: 8px;
  border: 1px solid var(--border-gold-etched);
  box-shadow: var(--shadow-card);
}

.intel-card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
  padding-bottom: 6px;
  border-bottom: 1px dashed rgba(92, 82, 72, 0.18);
}
```

Keep exact/approx tags, but ensure the visual language matches the ledger/book theme.

- [ ] **Step 5: Run frontend build**

Run:

```bash
cd merchantSim-frontend && npm run build
```

Expected:

```text
✓ built in ...
```

Manual behavior to verify later:
- Market page reads as intelligence-first.
- Main CTA clearly says shop/purchase.
- Tavern CTA clearly says continue investigating.

---

### Task 3: Promote Shop into the Formal Purchasing Page

**Files:**
- Modify: `merchantSim-frontend/src/views/Shop.vue`
- Modify: `merchantSim-frontend/src/assets/base.css`

- [ ] **Step 1: Upgrade the page title and top-bar copy**

In `Shop.vue`, change the top bar title from:

```vue
<span class="page-title">进货</span>
```

to:

```vue
<span class="page-title font-display">本城商栈</span>
```

Under the top bar, add a page intro block:

```vue
<div class="shop-intro ledger-sheet">
  <div class="shop-intro-title font-display">采购账页</div>
  <div class="shop-intro-sub">此处仅列当前城市可采购的货品，成交后即时计入背包与负重</div>
</div>
```

- [ ] **Step 2: Convert goods cards into merchant stock slips**

In `Shop.vue`, keep the existing goods loop and click-to-open-buy-dialog behavior, but add a second surface class:

Change:

```vue
class="goods-card"
```

to:

```vue
class="goods-card route-slip"
```

Keep `:class="priceBorder(g)"` unchanged.

- [ ] **Step 3: Improve the buy dialog wording without changing logic**

Inside the `van-dialog` body in `Shop.vue`, replace the current summary labels:

```vue
<div class="dialog-summary">
  <div>总价 <span :class="canAfford ? 'green' : 'red'">{{ totalCost }}</span></div>
  <div>总重 <span :class="overWeight ? 'red' : ''">{{ totalWeight.toFixed(1) }}</span>
    / 剩余 {{ remainingCapacity.toFixed(1) }}</div>
</div>
```

with:

```vue
<div class="dialog-summary">
  <div>应付 <span :class="canAfford ? 'green' : 'red'">{{ totalCost }}</span></div>
  <div>载重 <span :class="overWeight ? 'red' : ''">{{ totalWeight.toFixed(1) }}</span>
    / 余量 {{ remainingCapacity.toFixed(1) }}</div>
</div>
```

And add a purchase note below it:

```vue
<p class="dialog-note">成交后将立即计入背包，若超重或资金不足则无法成交</p>
```

- [ ] **Step 4: Strengthen empty state and success context**

In `Shop.vue`, update the empty state block:

```vue
<div v-if="goods.length === 0" class="empty-state">
  <span class="empty-icon">&#x2616;</span>
  <p>该城市暂无可采购货物</p>
  <p class="empty-hint">可先回市场查看情报，或前往其他城市寻找机会</p>
</div>
```

Also add `.empty-hint` and `.dialog-note` CSS styles to the scoped stylesheet.

- [ ] **Step 5: Run frontend build**

Run:

```bash
cd merchantSim-frontend && npm run build
```

Expected:

```text
✓ built in ...
```

Manual behavior to verify later:
- `/shop` opens normally.
- Goods cards still open the buy dialog.
- Buy dialog still enforces affordability and capacity checks.
- Purchase success still refreshes goods and player status.

---

### Task 4: Reframe Inventory as a Cargo Ledger

**Files:**
- Modify: `merchantSim-frontend/src/views/Inventory.vue`
- Potential Modify: `merchantSim-frontend/src/components/ItemSlot.vue`
- Potential Modify: `merchantSim-frontend/src/components/PartnerCard.vue`

- [ ] **Step 1: Add a top-level cargo overview strip**

In `Inventory.vue`, directly below the page header and before `van-tabs`, add:

```vue
<div class="cargo-overview merchant-panel">
  <div class="cargo-title font-display">货栈账册</div>
  <div class="cargo-meta">
    <span>当前负重 {{ (playerStore.usedCapacity || 0).toFixed(0) }}/{{ playerStore.effectiveCarryingCapacity }}</span>
    <span>{{ myGoods.length }}种货物 / {{ totalQty }}件</span>
  </div>
</div>
```

- [ ] **Step 2: Reframe the goods list as cargo rows**

In the goods tab, keep the existing loop and sell logic, but add a cargo-ledger class:

Change:

```vue
<div v-for="g in myGoods" :key="g.id" class="goods-row">
```

to:

```vue
<div v-for="g in myGoods" :key="g.id" class="goods-row ledger-sheet cargo-row">
```

Also add a new goods meta line under `购入 {{ g.bought_price }}`:

```vue
<div class="gr-meta">数量 {{ g.quantity }} / 已占货位按总量计入负重</div>
```

Keep the existing sell button and profit calculation.

- [ ] **Step 3: Strengthen the empty-state CTA wording**

In the goods empty state in `Inventory.vue`, replace:

```vue
<p class="empty-hint">去市场进货吧</p>
```

with:

```vue
<p class="empty-hint">先去市场看行情，再前往商店采购</p>
```

This reflects the new corrected trade chain.

- [ ] **Step 4: Add inventory phase-1 CSS**

At the end of `Inventory.vue` scoped CSS, add:

```css
.cargo-overview {
  padding: 12px 14px;
  margin-bottom: 10px;
}

.cargo-title {
  font-size: 15px;
  font-weight: 700;
  color: var(--ink-900);
  margin-bottom: 4px;
}

.cargo-meta {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  flex-wrap: wrap;
  font-size: 12px;
  color: var(--ink-600);
}

.cargo-row {
  background: var(--surface-ledger);
}
```

- [ ] **Step 5: Run frontend build**

Run:

```bash
cd merchantSim-frontend && npm run build
```

Expected:

```text
✓ built in ...
```

Manual behavior to verify later:
- Inventory still loads goods/items/partners.
- Sell dialog still works.
- The page now reads as asset management instead of a generic list.

---

### Task 5: Turn Tavern into an Intelligence & Services Board

**Files:**
- Modify: `merchantSim-frontend/src/views/Tavern.vue`

- [ ] **Step 1: Split tavern actions into labeled groups**

In `Tavern.vue`, insert group labels around the menu list:

Above the `打探物价` item, add:

```vue
<div class="menu-group-label font-display">情报</div>
```

Above the `雇佣护卫` item, add:

```vue
<div class="menu-group-label font-display">服务</div>
```

Keep the existing menu item order and actions.

- [ ] **Step 2: Reframe the main list as a tavern notice board**

Change the root list wrapper from:

```vue
<div class="menu-list">
```

to:

```vue
<div class="menu-list merchant-panel tavern-board">
```

- [ ] **Step 3: Improve result dialog phrasing**

In the price result dialog and other result dialogs, keep the current data and behavior, but add a consistent result subtitle inside `.dlg-body` before the dynamic content:

For example, in the “物价情报” dialog:

```vue
<p class="dlg-note">掌柜把打听来的消息记在纸条上递给了你。</p>
```

For the “路线情报” dialog:

```vue
<p class="dlg-note">这是一份关于商路安危的口头回执。</p>
```

For “商人闲聊”:

```vue
<p class="dlg-note">邻桌商旅低声交谈，留下了这条消息。</p>
```

- [ ] **Step 4: Add tavern group-label and note styles**

In the scoped CSS of `Tavern.vue`, add:

```css
.menu-group-label {
  padding: 12px 14px 6px;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 2px;
  color: var(--gold-dark);
}

.tavern-board {
  overflow: hidden;
}

.tavern-board::before {
  opacity: 0.45;
}

.dlg-note {
  margin: 0 0 10px;
  font-size: 12px;
  color: var(--ink-500);
  font-style: italic;
  line-height: 1.6;
}
```

- [ ] **Step 5: Run frontend build**

Run:

```bash
cd merchantSim-frontend && npm run build
```

Expected:

```text
✓ built in ...
```

Manual behavior to verify later:
- All tavern actions still fire.
- Grouping is visible.
- Result dialogs still show returned data.

---

### Task 6: Reframe Profile as a Merchant Archive

**Files:**
- Modify: `merchantSim-frontend/src/views/Profile.vue`

- [ ] **Step 1: Change the page title and framing copy**

In `Profile.vue`, change the title from:

```vue
<h2 class="page-title font-display text-title">商队档案</h2>
```

to:

```vue
<h2 class="page-title font-display text-title">商籍档案</h2>
```

Then add a short archive subtitle below the page header:

```vue
<p class="archive-subtitle">记述你的商号、资质、荣誉与往年商旅记录</p>
```

- [ ] **Step 2: Reframe the main profile card as an archive surface**

Change:

```vue
<div class="profile-card">
```

to:

```vue
<div class="profile-card merchant-panel archive-card">
```

- [ ] **Step 3: Reframe the quick links as archive tabs/cards**

Keep the existing achievement / rank / annual report quick-link behavior, but add a more archive-oriented wrapper class:

Change:

```vue
<button class="link-card" @click="activeSubTab = 'achievement'">
```

and the other two `link-card` buttons to:

```vue
<button class="link-card ledger-sheet" @click="...">
```

- [ ] **Step 4: Add archive subtitle and card CSS**

In `Profile.vue` scoped CSS, add:

```css
.archive-subtitle {
  margin: -6px 0 12px;
  font-size: 12px;
  color: var(--ink-500);
  line-height: 1.6;
}

.archive-card {
  overflow: hidden;
}

.archive-card::before {
  opacity: 0.42;
}
```

- [ ] **Step 5: Run frontend build**

Run:

```bash
cd merchantSim-frontend && npm run build
```

Expected:

```text
✓ built in ...
```

Manual behavior to verify later:
- Profile still loads avatar, title, stats.
- Achievement / rank / reports sub-views still open.
- Logout still works.

---

### Task 7: Reposition Home as Shell / Handoff Page Instead of Phase-1 Centerpiece

**Files:**
- Modify: `merchantSim-frontend/src/views/Home.vue`
- Modify: `merchantSim-frontend/src/components/BottomTabBar.vue`
- Modify: `merchantSim-frontend/src/assets/base.css`

- [ ] **Step 1: Remove misleading market-to-inventory assumptions from Home**

In `Home.vue`, verify the market tab embed remains:

```vue
<MarketBoard @navigate-shop="activeTab = 'inventory'" />
```

Replace it with:

```vue
<MarketBoard />
```

Do not keep any event contract that implies the market goes to inventory for buying.

- [ ] **Step 2: Ensure Home continues to serve as the tabbed shell only**

Do not add major new Home trade-page redesign work in this plan. The point of this task is to keep Home’s role focused on:
- tabs
- shell
- route/query handling
- rendering the five main sections

If any existing Home code assumes inventory is the buying destination, remove that assumption.

- [ ] **Step 3: Keep BottomTabBar as a consistency pass only**

If `BottomTabBar.vue` already has a polished merchant style from earlier work, only make compatibility tweaks here if needed for the widened phase-1 scope. Do not let tab bar polish consume the main implementation time.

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
- Home tabs still switch correctly.
- Market tab no longer implies inventory is the purchase destination.

---

### Task 8: Expand Shared Merchant Styles in base.css for Multi-Page Reuse

**Files:**
- Modify: `merchantSim-frontend/src/assets/base.css`

- [ ] **Step 1: Add phase-1 multi-page surface helpers**

In `base.css`, after the existing merchant utility classes from the prior plan, add:

```css
.notice-sheet {
  background: var(--surface-notice);
  border: 1px solid var(--border-gold-etched);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-card);
}

.archive-sheet {
  background: linear-gradient(145deg, #f8f1de, #eadfc4);
  border: 1px solid var(--border-ink-soft);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-paper-lift);
}

.page-intro {
  font-size: 12px;
  color: var(--ink-500);
  line-height: 1.6;
}
```

- [ ] **Step 2: Keep token naming aligned with the new first-phase scope**

Do not remove the Home/map-oriented tokens added earlier, but ensure the new page work uses the shared semantic surface language instead of inventing one-off colors in each page.

- [ ] **Step 3: Run frontend build**

Run:

```bash
cd merchantSim-frontend && npm run build
```

Expected:

```text
✓ built in ...
```

---

### Task 9: End-to-End Verification of the New First-Phase Chain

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

- [ ] **Step 2: Ensure frontend dev server is running**

If needed, run:

```bash
cd merchantSim-frontend && npm run dev
```

Expected:

```text
Local:   http://localhost:5173/
```

- [ ] **Step 3: Ensure backend API is available**

Check at least one known route API:

```bash
curl -s http://localhost:8081/api/routes -H "X-User-Id: 1"
```

Expected JSON includes:

```json
{"success":true,"data":[...]}
```

- [ ] **Step 4: Manual verify — market intelligence page**

Open:

```text
http://localhost:5173/home?tab=market
```

Verify:
- Market page loads.
- Current-city price ledger renders.
- Tavern intel cards render if data exists.
- “前往商店采购” routes to `/shop`.
- “去酒馆继续打听” routes to `/home?tab=tavern`.
- No CTA routes to inventory for buying.

- [ ] **Step 5: Manual verify — shop purchase flow**

Open:

```text
http://localhost:5173/shop
```

Verify:
- Shop page loads with current-city goods.
- Goods open the buy dialog.
- Quantity stepper works.
- Money/weight warnings display correctly.
- Purchase success refreshes goods + player stats.

- [ ] **Step 6: Manual verify — inventory after purchase**

Open:

```text
http://localhost:5173/home?tab=inventory
```

Verify:
- Purchased goods appear in inventory.
- Weight/summary reflects the purchase.
- Sell dialog still works.
- Empty-state copy, if shown, now matches the corrected market→shop→inventory flow.

- [ ] **Step 7: Manual verify — tavern and profile**

Open:

```text
http://localhost:5173/home?tab=tavern
http://localhost:5173/home?tab=profile
```

Verify:
- Tavern actions still work.
- Group labels render.
- Profile archive layout renders.
- Achievement / rank / reports subviews still open.

- [ ] **Step 8: Manual verify — Home shell and tabs**

Open:

```text
http://localhost:5173/home
```

Verify:
- Tab switching still works.
- Shop route is separate from Home tabs.
- Home still acts as the shell, not the buying destination.

- [ ] **Step 9: Check console warnings**

Verify no new Vue/runtime warnings were introduced during the new flow.

- [ ] **Step 10: Record verification result**

At the end of implementation, report:
- `npm run build` result
- Whether market→shop→inventory flow was observed working
- Whether tavern/profile shell changes were observed working
- Any Home-shell compromises left for phase 2

---

## Self-Review Notes

Spec coverage:
- trade chain repair: Tasks 1, 2, 3, 4, 7, 9
- MarketInfo intelligence-first role: Task 2
- Shop restoration as purchase page: Tasks 1 and 3
- Inventory as cargo ledger: Task 4
- Tavern as intelligence/services board: Task 5
- Profile as merchant archive: Task 6
- Home demotion to shell/hand-off: Task 7
- shared visual system: Task 8
- verification: Task 9

Placeholder scan:
- No `TBD`, `TODO`, or unspecified implementation placeholders remain.

Type/contract consistency:
- Router keeps `/home`, `/login`, `/register`, and adds `/shop`.
- Shop still uses `getShopGoods` and `buyGoods`.
- Inventory still uses `getMyGoods`, `sellGoods`, `getItems`, `getPartners`.
- Tavern keeps existing action methods.
- Profile keeps existing archive/achievement/rank/report behaviors.

Out of scope:
- No backend changes.
- No heavy new dependencies.
- No second-phase deep map redesign as the primary focus.
