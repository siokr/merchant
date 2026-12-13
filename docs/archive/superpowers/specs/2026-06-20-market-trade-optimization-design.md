# 市场交易系统优化设计

**日期**: 2026-06-20
**状态**: 已确认
**方案**: B — 结构化重构（统一定价层 + 硬核信息屏蔽 + 酒馆增强 + 供给恢复）

---

## 1. 问题诊断

### 1.1 核心缺陷

| 问题 | 根因 | 影响 |
|------|------|------|
| 全知全能的市场概览 | `GET /api/market/overview` 无偿返回全部 5 城 × 8 商品 = 40 条完整价格 | 酒馆打听（10金+1天）失去价值 |
| 同城买卖价倒挂 | `data-init.sql` 中大量 sell_price > buy_price；`PriceDriftTask` 独立±15%漂移买卖价 | 同一城市无风险倒卖即可获利 |
| 价格可刷 | `calcFluctuatedPrice()` 每次调用独立生成 ±8% 随机抖动 | 玩家反复刷新"刷"出最优价格 |
| 供给不恢复 | `regenAllSupplies()` 方法存在但无定时任务调用 | 库存只减不增，后期无货可买 |

### 1.2 用户选择

- **信息透明度**：硬核模式 — 仅见当前城市实时价格，跨城需酒馆打听或亲自前往
- **同城价差**：sell_price ≤ buy_price × 0.85（强制约束）
- **酒馆**：大幅增强（更多城市/商品、深度打听、情报过期）
- **供给**：定时恢复（每 20 分钟向 max_supply 恢复 10-20%）

---

## 2. 数据模型变更

### 2.1 city_goods_price 约束（代码层）

数据库不添加 CHECK 约束，所有约束在 Java 代码层实施：

- **初始数据** (`data-init.sql`)：修正所有 sell_price > buy_price × 0.85 的行
- **价格漂移** (`PriceDriftTask`)：漂移后调用 `clampSellPrice()`，若 sell > buy × 0.85 则 `sell = buy × 0.85`
- **交易时** (`PriceService`)：以约束后的 sell_price 为准

### 2.2 新增 tavern_intel 表

```sql
CREATE TABLE tavern_intel (
    id INT PRIMARY KEY AUTO_INCREMENT,
    user_id INT NOT NULL,
    city_id INT NOT NULL,
    goods_id INT NOT NULL,
    buy_price DECIMAL(10,2),
    sell_price DECIMAL(10,2),
    reliability ENUM('exact','approximate') DEFAULT 'exact',
    expires_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user_expires (user_id, expires_at)
);
```

### 2.3 新增领域实体

- `TavernIntel.java` — 映射 tavern_intel 表
- `TavernIntelMapper.java` — CRUD + 过期查询

---

## 3. PriceService 统一定价层

### 3.1 职责边界

新建 `PriceService.java`，收口所有价格计算逻辑：

```
PriceService
├── getShopPrices(userId, cityId)        → 当前城市所有商品的实时价格
├── getSellPrice(cityId, goodsId)        → 指定城市指定商品的卖出价（含约束）
├── getBuyPrice(cityId, goodsId)         → 指定城市指定商品的买入价
├── applyFluctuation(basePrice, supply, maxSupply) → 供给稀缺 + 随机抖动
├── applyEventMultiplier(price, cityId, goodsId)   → 城市事件叠加
├── clampSellPrice(buyPrice, sellPrice)  → 强制 sell ≤ buy × 0.85
└── getPriceSnapshot(userId, cityId)     → 5分钟内返回缓存，防刷新刷价
```

### 3.2 价格计算链

```
数据库 base_price
  → applyFluctuation()     [供给稀缺度 0~+20%  + 随机抖动 ±8%]
  → applyEventMultiplier() [城市事件 ×0.65~×1.50]
  → 得到最终 buy_price
  → clampSellPrice()       [sell = min(sell_fluctuated, 最终buy_price × 0.85)]
                              // 注意：使用最终波动后的 buy_price 作为 clamp 基准
  → 得到最终 sell_price
```

### 3.3 价格快照缓存

- 使用 `ConcurrentHashMap<String, PriceSnapshot>` 本地缓存
- Key: `userId:cityId`
- TTL: 5 分钟（`expireAfterWrite`）
- 同一用户在同一城市 5 分钟内价格不变
- 防止玩家反复刷新页面"刷"出有利价格

### 3.4 影响范围

| 文件 | 变更类型 | 说明 |
|------|----------|------|
| **新增** `PriceService.java` | 新建 | 统一定价服务 |
| `ShopService.java` | 修改 | 移除 `calcFluctuatedPrice()`，改为调用 PriceService |
| `MarketService.java` | 修改 | `getMarketOverview()` 移除，改为 `getIntelSummary()` |
| `PriceDriftTask.java` | 修改 | 漂移后调用 `priceService.clampSellPrice()` 确保约束 |
| `CityEventTask.java` | 不变 | 事件数据仍写入 city_event 表，由 PriceService 读取应用 |

---

## 4. API 层变更

### 4.1 端点对照表

| 方法 | 路径 | 变更 |
|------|------|------|
| GET | `/api/market/overview` | **删除** — 改为 `/api/market/intel` |
| GET | `/api/market/intel` | **新增** — 返回当前城市价格 + 有效酒馆情报 + 活跃事件 |
| GET | `/api/shop` | **修改** — 走 PriceService，移除 bestSellCityName/bestSellPrice 字段 |
| POST | `/api/shop/buy` | **修改** — 走 PriceService 约束价 |
| POST | `/api/shop/sell` | **修改** — 走 PriceService 约束价 |
| GET | `/api/shop/goods/my` | 不变 |
| POST | `/api/tavern/inquire-price` | **修改** — 升级参数 + 写入 tavern_intel 表 |
| POST | `/api/tavern/inquire-price-deep` | **新增** — 深度打听：指定城市全商品精确价格 |
| POST | `/api/tavern/inquire-route` | 不变 |
| GET | `/api/tavern/gossip` | **微调** — 20% 概率附带模糊价格趋势提示 |

### 4.2 `/api/market/intel` 返回结构

```json
{
  "currentCity": {
    "cityId": 1,
    "cityName": "洛阳",
    "region": "中原",
    "goods": [
      { "goodsId": 1, "goodsName": "大米", "category": "Food",
        "buyPrice": 8.50, "sellPrice": 6.80, "supply": 85, "priceTrend": "stable" }
    ]
  },
  "tavernIntel": [
    {
      "cityId": 2, "cityName": "金陵",
      "goods": [
        { "goodsId": 2, "goodsName": "丝绸", "buyPrice": 42.00, "sellPrice": 35.70,
          "reliability": "exact", "expiresAt": "2026-06-20T15:30:00", "isExpired": false }
      ],
      "expiresInMinutes": 23
    }
  ],
  "activeEvents": [
    { "cityId": 1, "cityName": "洛阳", "eventType": "festival",
      "goodsName": "香料", "multiplier": 1.35, "remainingMinutes": 18 }
  ]
}
```

---

## 5. 酒馆情报增强

### 5.1 打听价格 — 参数升级

| 参数 | 现状 | 升级后 |
|------|------|--------|
| 揭示城市数 | 1-2 个 | 2-3 个（感知≥8 固定 3 个） |
| 每城商品数 | 2-3 个 | 4-6 个（感知≥8 固定 6 个） |
| 精确率 | 70% | 感知 × 8%（感知5→40%，感知10→80%，感知15→100%） |
| 花费 | 10 金 + 1 天 | 不变 |
| 情报存储 | 仅前端内存 | 写入 tavern_intel 表，30 分钟过期 |
| approximate 处理 | 服务端随机偏离 | 存储时偏离 ±15%，前端显示 ~ 约前缀 |

### 5.2 深度打听（新增）

- **端点**: `POST /api/tavern/inquire-price-deep`
- **请求体**: `{ targetCityId: 3 }`
- **花费**: 20 金币 + 2 天
- **效果**: 返回目标城市全部 8 种商品的精确价格（精确率 100%）
- **存储**: 同样写入 tavern_intel 表，30 分钟过期

### 5.3 套利建议

`TavernService.inquirePrice()` 在存储情报后，自动计算所有已知有效情报中的最优跨城路线：

```
对每个已知城市的目标商品：
  利润 = 目标城市 sell_price - 当前城市 buy_price
  利润率 = 利润 / 当前城市 buy_price
  排序 → 返回前 3 条建议
```

### 5.4 闲聊微调

- 保持免费
- 20% 概率附带模糊价格趋势提示（如"听说长安的大米最近涨价了"）
- 不透露具体数字

---

## 6. 供给恢复调度

### 6.1 新增定时任务

新建 `SupplyRegenTask.java`：

```java
@Component
public class SupplyRegenTask {
    @Scheduled(fixedRate = 20 * 60 * 1000)  // 每 20 分钟
    public void regenSupplies() {
        // 调用 cityGoodsPriceMapper.regenAllSupplies()
        // 所有商品的 supply 向 max_supply 恢复 10-20%
    }
}
```

### 6.2 恢复公式

```
delta = (max_supply - supply) * random(0.10, 0.20)
supply = min(supply + delta, max_supply)
```

- 低库存商品恢复更快（绝对值更大）
- 已满库存不受影响
- 与价格漂移任务错开执行（漂移 H:00, H:30 / 供给恢复 H:10, H:30, H:50）

---

## 7. 前端变更

### 7.1 MarketInfo.vue → 改造为"商路情报簿"

**改造前**：全城全商品价格一览表（Tab 切换城市）
**改造后**：

```
┌─────────────────────────────┐
│  商路情报簿                   │
├─────────────────────────────┤
│  📍 当前所在地：长安           │
│  ┌─────────────────────┐    │
│  │ 长安市场（实时）        │    │
│  │ 大米 买入8 卖出6 库存85  │    │
│  │ ...                   │    │
│  └─────────────────────┘    │
│                              │
│  🍺 酒馆情报                 │
│  ┌─────────────────────┐    │
│  │ 洛阳 · 23分钟后过期     │    │
│  │ 铁器 买入~35 卖出~28    │    │
│  └─────────────────────┘    │
│                              │
│  ⚠️ 活跃事件                 │
│  🎪 洛阳庆典: 香料+35%       │
│                              │
│  [去酒馆打听价格]             │
└─────────────────────────────┘
```

### 7.2 Shop.vue

- 移除每个商品卡片的跨城最佳售价提示行（bestSellCityName/bestSellPrice）
- 保留：价格趋势箭头、库存量、事件标记
- 新增：若玩家拥有该商品的有效酒馆情报，显示情报图标（点击跳转情报簿）

### 7.3 Tavern.vue

- 打听按钮旁新增"深度打听"按钮（20金+2天）
- 深度打听弹窗：选择目标城市 → 确认 → 返回全商品精确价格
- 打听结果展示区分精确（正常字体）和约莫（斜体 + ~ 前缀）

### 7.4 Home.vue

- 快速入口 "市场行情" → 改为 "商路情报"（跳转改造后的情报簿）

### 7.5 api.js

- 新增 `getMarketIntel()` 替代 `getMarketOverview()`
- 新增 `inquirePriceDeep(targetCityId)`
- 保留 `inquirePrice()`、`inquireRoute()`、`getGossip()`

---

## 8. 文件变更清单

### 后端 — 新增文件 (4)

| 文件 | 说明 |
|------|------|
| `service/PriceService.java` | 统一定价服务 |
| `domain/TavernIntel.java` | 情报实体 |
| `mapper/TavernIntelMapper.java` | 情报 Mapper |
| `task/SupplyRegenTask.java` | 供给恢复调度 |

### 后端 — 修改文件 (7)

| 文件 | 说明 |
|------|------|
| `service/ShopService.java` | 移除 calcFluctuatedPrice，调用 PriceService；移除跨城提示字段 |
| `service/MarketService.java` | getMarketOverview → getIntelSummary |
| `service/TavernService.java` | 升级打听参数 + 深度打听 + 写入 tavern_intel |
| `controller/MarketController.java` | 端点改为 /api/market/intel |
| `controller/TavernController.java` | 新增深度打听端点 |
| `task/PriceDriftTask.java` | 漂移后调用 clampSellPrice |
| `resources/data-init.sql` | 修正 sell_price > buy_price × 0.85 的初始数据 |

### 前端 — 修改文件 (6)

| 文件 | 说明 |
|------|------|
| `views/MarketInfo.vue` | 重构为"商路情报簿" |
| `views/Shop.vue` | 移除跨城提示行，新增情报图标 |
| `views/Tavern.vue` | 新增深度打听入口 + 结果区分展示 |
| `views/Home.vue` | "市场行情" → "商路情报" |
| `util/api.js` | 新增/修改 API 函数 |
| `store/playerStore.js` | 移除 tavernIntel 前端存储（改为服务端 tavern_intel 表） |
```

---

## 9. 实施约束

- **金额处理**：必须使用 `BigDecimal`，禁止 `double`/`float`
- **用户认证**：一律从 `@RequestAttribute Integer userId` 提取
- **事务性**：酒馆打听（扣钱 + 扣天数 + 写情报）使用 `@Transactional`
- **Lombok**：使用 `@RequiredArgsConstructor` 注入依赖
- **Mapper**：使用 MyBatis 注解（非 XML）

---

## 10. 验收标准

1. 玩家无法查看非当前城市的实时价格
2. 任意城市任意商品的 sell_price ≤ buy_price × 0.85
3. 同一城市买卖同一商品必然亏损
4. 酒馆打听后情报出现在情报簿，30 分钟后自动消失
5. 深度打听返回目标城市全部商品精确价格
6. 商品库存每 20 分钟自动向 max_supply 恢复
7. 同一玩家同一城市 5 分钟内价格不变
8. 所有金额计算使用 BigDecimal，用户 ID 从 @RequestAttribute 提取
