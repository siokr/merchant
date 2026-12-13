# 酒馆情报与露宿风险优化 — 设计文档

> 日期: 2026-06-16 | 状态: 已确认

---

## 一、优化目标

1. **酒馆情报不再鸡肋**：市场套利区块删除，所有跨城比价整合进酒馆打探结果
2. **露宿不再白嫖**：免费露宿添加露营事件风险，guard 型护卫减免损失

---

## 二、酒馆情报与套利重构

### 2.1 后端：`TavernService.inquirePrice()` 增强

在返回结果中增加 `arbitrages` 数组，对每个被揭露的商品自动计算跨城套利：

```json
{
  "reports": [{
    "cityId": 2, "cityName": "金陵",
    "reliability": "精确",
    "goods": [...],
    "arbitrages": [
      {
        "goodsName": "丝绸",
        "buyCityId": 1, "buyCityName": "洛阳",
        "buyPrice": 50, "sellCityId": 2, "sellCityName": "金陵",
        "sellPrice": 65, "profit": 15
      }
    ]
  }],
  "balance": 300
}
```

**计算逻辑**：对每个揭露商品，遍历当前所在城市的价格，若当前城市买入价 < 揭露城市卖出价 → 产生一条套利。过滤掉利润 ≤ 0 的无效套利。

**涉及文件**：`TavernService.java`

### 2.2 前端：删除市场套利区 + 酒馆弹窗展示套利

**`MarketInfo.vue`**：
- 删除 `arbitrages` computed
- 删除模板中「套利机会」区块

**`Tavern.vue`**（打探物价弹窗）：
- 在价格表下方展示套利卡片
- 每条：`{goodsName} | {buyCity} {buyPrice} → {sellCity} {sellPrice} | +{profit}💰`
- 绿色高亮利润值
- 可靠度为「大概」时，套利区标注"⚠ 情报精度有限，实际可能有偏差"

**涉及文件**：`MarketInfo.vue`、`Tavern.vue`

---

## 三、露宿风险系统

### 3.1 后端：`TravelController.rest()` free 分支增强

```
POST /game/rest { type: "free" }
  → 恢复一半体力（不变）
  → roll 露营事件判定
```

**露营事件参数**：

| 参数 | 值 |
|------|-----|
| 基础触发概率 | 30% |
| 每个 guard 伙伴减免 | -5% 触发率（最多 3 个 → 最低 15%） |
| 损失件数 | 1~3 件随机（`1 + random.nextInt(3)`） |
| guard 减免损失 | 损失件数减半（`Math.ceil(lossQty * (1 - guardBonus))`），最少 1 件 |
| 选货规则 | 按 `fragility` 权重随机选中（复用 `TravelService.selectGoodsByFragility`） |

**返回值**：在成功消息中附加露营结果描述。

**涉及文件**：`TravelController.java`

### 3.2 前端：露宿卡片文案更新

**`Home.vue`** 露宿区域：
- 副标题从「免费 / 少量恢复」→「免费 · 有露营风险」
- 若有 guard 伙伴，额外显示「🛡️ 护卫保护中」
- `showToast` 展示完整露营结果文本

**涉及文件**：`Home.vue`

---

## 四、改动清单

| # | 文件 | 操作 | 说明 |
|---|------|------|------|
| 1 | `TavernService.java` | 修改 | `inquirePrice` 返回增加 arbitrages 计算 |
| 2 | `TravelController.java` | 修改 | `rest` free 分支增加露营事件判定 |
| 3 | `MarketInfo.vue` | 修改 | 删除套利区块 |
| 4 | `Tavern.vue` | 修改 | 打探弹窗增加套利卡片展示 |
| 5 | `Home.vue` | 修改 | 露宿卡片文案 + 结果 toast 展示 |

---

## 五、核心守则

- 所有金额计算使用 `BigDecimal`，禁止 `double`/`float`
- 用户认证一律从 `@RequestAttribute Integer userId` 提取
- 写操作必须 `@Transactional`
- 不信任前端传来的数据

## 六、非目标（本次不做）

- 情报持久化（刷新后情报保留）
- 露营事件的视觉弹窗（仅文本 toast）
- 酒馆对路线的套利支持
