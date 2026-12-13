# 前端大改设计文档 — 从「工具App」到「丝路游戏」

> 日期: 2026-06-15 | 状态: 已确认，待实施

---

## 一、改造目标

将当前"仿朋友圈/工具App"风格的前端，重新设计为具有游戏沉浸感的丝路商人主题界面。

**核心问题诊断**：
- 全站 Unicode/Emoji 作为图标，跨平台不一致，无品牌感
- 每页独立顶栏+返回按钮，10个页面各自独立，缺乏游戏导航体验
- 首页内容过载（状态条+快捷入口+路线选择+旅行日志堆叠）
- 卡片密集排列，视觉层次扁平，缺少年度感
- 零高级动效，只有 CSS transition
- Vant 默认样式使 App 呈通用模板感

---

## 二、设计决策汇总

| 维度 | 决策 |
|------|------|
| **视觉风格** | 温暖羊皮纸风 — 当前 Parchment & Ink 主题的进化版 |
| **导航架构** | A+D 融合：底部5Tab标签栏 + 商路Tab以丝路地图为核心 |
| **图标系统** | Lucide 线性描边（功能图标）+ 定制SVG印章（品牌元素） |
| **动效层次** | 第1层微交互全覆盖 + 第2层游戏氛围全覆盖 + 第3层品牌增强选择性添加 |

---

## 三、架构改造

### 3.1 从多页跳转 → 单页 Tab 架构

```
App.vue (始终包裹)
├── BottomTabBar (5个Tab，固定在底部)
├── Tab 1: 商路 (TradeMap)      ← 地图主页，核心交互界面
├── Tab 2: 市场 (MarketBoard)   ← 多城物价 + 套利 + 进货入口
├── Tab 3: 背包 (InventoryHub)  ← 商品/道具/伙伴 三子Tab
├── Tab 4: 酒馆 (TavernRoom)    ← 打探/闲聊/委托
├── Tab 5: 档案 (ProfileHub)    ← 资料/成就/排行
└── 全局覆盖层
    ├── EventModal        (旅行事件弹窗)
    ├── AchievementToast  (成就解锁通知)
    └── CityEventBanner   (城市事件横幅)
```

**路由简化**：Login/Register 保持独立路由，其余全部在 `Home.vue` 主视图内通过 Tab 切换，子页面（如进货详情、成就列表）通过局部路由或弹窗承载。

### 3.2 底部 Tab 定义

| Tab | 名称 | Lucide 图标 | 对应内容 |
|-----|------|------------|---------|
| 1 | 商路 | `MapPin` | 丝路地图 + 路线选择 + 出发 + 日志 |
| 2 | 市场 | `TrendingUp` | 多城物价矩阵 + 套利机会 + 进货入口 |
| 3 | 背包 | `Package` | 商品/道具/伙伴（三子Tab） |
| 4 | 酒馆 | `Wine` | 打探物价/打听路线/闲聊/委托 |
| 5 | 档案 | `ScrollText` | 个人资料/属性/成就/排行 |

---

## 四、页面设计

### 4.1 商路主页（Tab 1）— 核心交互界面

```
┌─────────────────────────────┐
│  状态浮层 (半透明)            │
│  [长安] [3,420金]  [体力环]  │
├─────────────────────────────┤
│                             │
│     丝 路 地 图 区 域        │
│                             │
│    ○敦煌    ○酒泉           │
│         ╲ ╱                 │
│       ◎ 长安 (当前城市)      │  ← 呼吸光晕动画
│        ╱  ╲                 │
│    ○襄阳    ○洛阳           │
│                             │
├─────────────────────────────┤
│  可选路线卡片 (横向滑动)      │
│  ┌───┐ ┌───┐               │
│  │洛阳│ │襄阳│  [出发] 按钮  │
│  └───┘ └───┘               │
├─────────────────────────────┤
│  快捷状态栏                  │
│  [幸运8] [魅力6] [旅馆] [露宿]│
├─────────────────────────────┤
│  旅行日志 (下拉展开区域)      │
│  · 长安→洛阳 +120金          │
│  · 洛阳→襄阳 -30金 ...       │
└─────────────────────────────┘
```

**关键交互**：
- 点击城市节点 → 高亮 + 显示该城市可达路线
- 选中路线卡片 → 路线虚线流动动画
- 点击出发 → EventModal 弹窗揭晓旅行结果
- 当前城市节点呼吸光晕动画（CSS `@keyframes pulse` 2s循环）
- 地图支持水平拖拽（当城市数量超出可视区时）

### 4.2 市场（Tab 2）

```
┌─────────────────────────────┐
│  [城市Tab: 长安|洛阳|敦煌|...]│  ← 横向滑动
│  [事件横幅: 长安丰收 粮价-20%]│  ← 醒目提示
├─────────────────────────────┤
│  当前城市物价矩阵            │
│  商品    | 买入  | 卖出  | 库存│
│  小麦    |  12   |  15   | 200│
│  丝绸    |  80   |  95   |  30│
├─────────────────────────────┤
│  套利机会卡片                │
│  长安小麦 → 洛阳 +8/件       │
│  [一键跳转进货]              │
└─────────────────────────────┘
```

**关键点**：合并当前 `MarketInfo.vue` 和 `Shop.vue` 的进货功能入口。

### 4.3 背包（Tab 3）

保留当前三子Tab结构（商品/道具/伙伴），视觉升级：
- 顶部负重环（SVG环形进度）
- 商品列表 + 快速卖出按钮
- 道具格（ItemSlot 组件升级，稀有度边框）
- 伙伴卡（PartnerCard 组件升级，统一游戏卡片样式）

### 4.4 酒馆（Tab 4）

保留当前菜单列表结构，视觉升级：
- 菜单项增加 Lucide 图标
- 情报弹窗增加游戏化呈现（地图标注、物价对比表）
- 预留委托任务系统入口

### 4.5 档案（Tab 5）

整合当前 `Profile.vue` + `Achievement.vue` + `Rank.vue`：
- 顶部：头像 + 商号 + 称号 + 格言
- 属性面板：资金/体力/运气/魅力/感知/负重（统一卡片样式）
- 成就列表：保留进度条 + 完成标记
- 排行榜入口：三个榜单切换
- 退出登录：弱化为底部次级链接

---

## 五、设计令牌升级

基于现有 `base.css` 的 "Parchment & Ink" 系统增强：

### 5.1 色彩系统

保留现有色板，新增游戏语义令牌：

```css
/* 现有保留 */
--ink-900~200, --parchment系列, --gold系列
--jade系列, --cinnabar系列, --amber系列, --sky系列

/* 新增游戏语义 */
--color-hp: var(--jade);              /* 体力 */
--color-currency: var(--gold-dark);   /* 金币 */
--color-danger-zone: var(--cinnabar); /* 高风险 */
--color-safe-zone: var(--jade);       /* 低风险 */
--color-rare: #8b5cf6;               /* 稀有道具 */
--color-event: var(--amber);          /* 事件提醒 */
```

### 5.2 阴影系统

```css
--shadow-card:  0 1px 3px rgba(44,36,32,0.06);   /* 卡片 */
--shadow-float: 0 4px 16px rgba(44,36,32,0.1);   /* 浮层/弹窗 */
--shadow-glow:  0 0 20px rgba(201,168,76,0.3);   /* 金色光晕 */
--shadow-map:   0 8px 32px rgba(44,36,32,0.15);  /* 地图卡片 */
```

### 5.3 字体系统

```css
--font-display: 'Noto Serif SC', serif;   /* 标题/地名/称号 */
--font-body: system-ui, sans-serif;        /* 正文/数据 */

/* 字号层级 */
.text-hero   28px   /* 页面大标题 */
.text-title  20px   /* 区块标题 */
.text-body   14px   /* 正文 */
.text-caption 12px  /* 辅助信息 */
.text-micro   10px  /* 标签/徽章 */
```

### 5.4 间距系统（8dp基准）

```css
--space-xs: 4px;   --space-sm: 8px;
--space-md: 16px;  --space-lg: 24px;
--space-xl: 32px;  --space-2xl: 48px;
```

---

## 六、图标系统

### 6.1 技术方案

| 用途 | 方案 | 来源 |
|------|------|------|
| 功能图标 | `lucide-vue-next` 线性描边 | npm 包，按需引入 |
| 品牌印章 | 内联 SVG `<StampChar>` 组件 | 自建，4-5个印章 |
| 商品分类色点 | 内联 SVG 色块 | 已有 catColor 逻辑 |

### 6.2 Lucide 图标映射

```
商路 Tab → MapPin          城市 → Building2
市场 Tab → TrendingUp       体力 → Heart
背包 Tab → Package          金币 → Coins
酒馆 Tab → Wine            幸运 → Sparkles
档案 Tab → ScrollText       魅力 → Star
出发     → ArrowRight       负重 → Weight
旅馆     → Bed              成就 → Trophy
```

### 6.3 品牌印章组件

`<StampChar>` 组件：SVG 圆形/方形印章，文字为古风汉字（商/路/货/馆），用于：
- Logo 位
- 成就徽章
- 城市徽记
- 稀有道具标记

---

## 七、动效系统

### 7.1 第1层：微交互（全部页面，必须）

| 动效 | 触发 | 实现 | 时长 |
|------|------|------|------|
| 按钮按下缩放 | tap/click | CSS `:active scale(0.96)` | 80ms |
| Tab 图标切换 | Tab click | `<Transition>` fade+slide | 200ms |
| 弹窗进出 | modal | spring scale(0.92→1)+fade | 300ms |
| 数字变更 | store watch | CSS transition on value | 300ms |
| 卡片悬浮 | hover (桌面端) | `translateY(-2px)` + shadow | 200ms |

### 7.2 第2层：游戏氛围（推荐，全部实施）

| 动效 | 位置 | 实现方式 |
|------|------|---------|
| 当前城市呼吸光晕 | `CityNode` | CSS `@keyframes pulse` 2s 循环 |
| 路线流动虚线 | `RouteLine` | SVG `stroke-dashoffset` animation |
| 事件卡片揭晓 | `EventModal` | 卡片翻转/揭开 400ms spring |
| 成就解锁通知 | `AchievementToast` | slideDown + 粒子 confetti |
| 地图页面入场 | `TradeMap` | 城市节点依次 scale-in (stagger 100ms) |

### 7.3 第3层：品牌增强（选择性，不干扰前两层）

| 动效 | 位置 | 备注 |
|------|------|------|
| 日志列表交错入场 | 商路旅行日志 | stagger 50ms/条，仅首屏 |
| 地图背景微视差 | 商路地图区 | 仅桌面端，轻微偏移 |
| 金币数字滚动 | 顶部金币显示 | 变化时从旧值滚动到新值 |

### 7.4 动效原则

- 所有动效使用 `transform` / `opacity`（GPU 加速）
- 微交互 ≤ 300ms，氛围动效 ≤ 500ms
- 尊重 `prefers-reduced-motion`
- 动效不可阻塞用户操作
- 禁止动画改变布局（避免 CLS）

---

## 八、组件库规划

### 8.1 新增组件

| 组件 | 职责 | 动效 |
|------|------|------|
| `BottomTabBar` | 底部5Tab导航 | Tab切换transition |
| `TradeMap` | 丝路SVG地图 | CityNode呼吸+入场stagger |
| `CityNode` | 城市圆形节点 | pulse呼吸动画 |
| `RouteLine` | 城市间路径连线 | 虚线流动 |
| `StatChip` | 属性芯片 | hover微上移 |
| `StampChar` | 品牌印章 | 无（静态SVG） |
| `AchievementToast` | 成就通知 | slideDown+confetti |
| `NumberFlow` | 数字滚动 | 值变化滚动 |

### 8.2 重构组件

| 组件 | 改动点 |
|------|--------|
| `EventModal` | 揭晓动画 + 旅途图片背景 + 二选一按钮游戏化 |
| `PartnerCard` | 游戏化卡片样式 + 稀有度边框 |
| `ItemSlot` | 道具格增强 + 稀有度光效 |

### 8.3 删除内容

- 所有 `&#xXXXX;` Unicode/Emoji 替换为 Lucide/SVG
- 所有页面的独立顶栏+返回按钮（改为统一 Tab 导航）
- `action-grid` 快捷入口（融入地图页设计）

---

## 九、技术实现说明

### 9.1 依赖变更

```json
// 新增
"lucide-vue-next": "^0.x"   // SVG 图标库
// 移除
// 无移除，vant 保留用于 Dialog/Toast/Stepper/Tabs 等功能组件
```

### 9.2 文件变更清单

| 操作 | 文件 |
|------|------|
| **重写** | `App.vue` — Tab架构 |
| **重写** | `views/Home.vue` — 商路地图主页 |
| **重写** | `views/MarketInfo.vue` — 市场矩阵 |
| **重写** | `views/Shop.vue` — 进货页（融入市场或独立） |
| **重构** | `views/Inventory.vue` — 背包视觉升级 |
| **重构** | `views/Tavern.vue` — 酒馆视觉升级 |
| **整合** | `views/Profile.vue` — 档案+成就+排行入口 |
| **重构** | `views/Achievement.vue` — 成就列表 |
| **重构** | `views/Rank.vue` — 排行榜 |
| **重构** | `components/EventModal.vue` — 动画升级 |
| **重构** | `components/PartnerCard.vue` — 样式升级 |
| **重构** | `components/ItemSlot.vue` — 样式升级 |
| **新增** | `components/BottomTabBar.vue` |
| **新增** | `components/TradeMap.vue` |
| **新增** | `components/CityNode.vue` |
| **新增** | `components/RouteLine.vue` |
| **新增** | `components/StatChip.vue` |
| **新增** | `components/StampChar.vue` |
| **新增** | `components/AchievementToast.vue` |
| **升级** | `assets/base.css` — 新增 design tokens |
| **修改** | `router/index.js` — 路由简化 |
| **保留** | `store/playerStore.js` — 无结构性变化 |
| **保留** | `util/api.js` / `util/request.js` — 无变化 |

### 9.3 不修改的部分

- 后端 API 接口
- 数据模型（playerStore 结构不变）
- 认证流程（Login/Register 保留）
- 核心业务逻辑

### 9.4 浏览器兼容

- 目标：移动端优先（Chrome/Safari 最新两版）
- 桌面端作为增强体验
- 使用 CSS `@supports` 检测 backdrop-filter 等特性

---

## 十、实施顺序

```
Phase 1 — 基础架构 (预计工作量最大)
  ├── 安装 lucide-vue-next
  ├── 升级 base.css design tokens
  ├── 创建 BottomTabBar / StampChar 组件
  ├── 重构 App.vue 为 Tab 架构
  ├── 重构 router 简化路由
  └── 创建页面占位骨架

Phase 2 — 商路主页 (核心体验)
  ├── 创建 TradeMap / CityNode / RouteLine 组件
  ├── 重写 Home.vue 为地图式布局
  ├── 实现第2层动效（呼吸/流动/事件揭晓）
  └── 创建 AchievementToast

Phase 3 — 其他页面升级
  ├── 重写 MarketInfo.vue + Shop.vue 整合
  ├── 重构 Inventory.vue / Tavern.vue / Profile.vue
  ├── 重构 Achievement.vue / Rank.vue
  ├── 重构 EventModal / PartnerCard / ItemSlot
  └── 第1层动效全覆盖

Phase 4 — 打磨
  ├── 第3层动效选择性添加
  ├── 全站一致性检查
  ├── 暗色模式？(视需要)
  └── 性能检查 (Lighthouse / CLS)
```

---

## 十一、非目标（本次不做）

- 暗色模式（保留后续扩展空间，通过 CSS 变量已可支持）
- PWA/离线支持
- 国际化
- 桌面端独立布局
- 动画库引入（GSAP 暂不引入，先用 CSS + Vue Transition 覆盖需求）
