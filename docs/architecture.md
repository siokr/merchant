# 架构说明

本文面向第一次阅读这个仓库的人，说明代码怎么分层、一次旅行/一次交易在系统里发生了什么，
以及几个关键设计决策背后的取舍。历史设计文档见 `docs/archive/`（保留是为了追溯，不代表当前实现）。

## 1. 分层

```
            ┌─────────────────────────────────────────┐
 浏览器 ──► │ Vue 3 SPA（views / components / store）   │
            └───────────────┬─────────────────────────┘
                            │ axios  /api/*（Vite proxy → 8081）
            ┌───────────────▼─────────────────────────┐
            │ Controller   参数校验、身份注入、统一返回 Result │
            ├─────────────────────────────────────────┤
            │ Service      业务规则（定价 / 旅行 / 交易 / 结算）│
            ├─────────────────────────────────────────┤
            │ Mapper       MyBatis-Plus + 注解 SQL       │
            ├─────────────────────────────────────────┤
            │ MySQL 8     结构与初始数据由 Flyway 管理     │
            └─────────────────────────────────────────┘
```

- **Controller 不写业务**：只做参数绑定/校验与 `Result` 包装。（`TravelController.rest()` 与
  `ReportController` 目前仍有业务代码，属于待重构项，见 ROADMAP P4。）
- **Service 是唯一改数据的地方**，多表变更使用 `@Transactional`。
- **Mapper 返回 `Map<String,Object>` 与实体混用**：这是现存的主要技术债之一
  （实测 137 处裸 Map），改造计划见 ROADMAP T4.2。

## 2. 一次旅行发生了什么

```
POST /api/travel {routeId}
  └─ TravelController.travel
      └─ TravelService.travel  @Transactional
          1. 校验体力（1 + 距离/300）并扣除
          2. 计算路费（基础路费 × (1 + 载重比 × 0.5)）
          3. 匹配事件：event_template WHERE 危险度 >= route_danger_min
                                         AND 感知   >= min_perception
          4. 运气加权选择事件类型（正面/负面/中性）
          5. 构建 SpEL 变量：dangerRate / luck / guardBonus / fragRate / goodsQty …
             → EffectCalculator 求值得到 loss_qty / money_gain / stamina_cost / …
          6. 结算货物损失（按易碎度加权选货，护卫与储物箱依次减免）
          7. 随机判定是否获得伙伴/道具（有空槽位才发放）
          8. 切换当前城市、累计旅行次数与体力上限
          9. 推进事件链（持久化在 player_event_chain_progress）
         10. 检查委托任务完成（QuestService.checkAndCompleteQuests）
         11. 推进天数 → 可能触发年度结算（ReportService.addDays）
         12. 写 travel_log
```

**为什么事件效果用公式而不是代码**：20 个事件模板的效果差异很大（有的扣货、有的给钱、
有的加伙伴概率），写成 `if (event.type == ...)` 会迅速失控。存成 SpEL 后，新增事件只是插一行数据。
代价：公式来自数据库，`StandardEvaluationContext` 能力过强，生产环境应换成
`SimpleEvaluationContext` 沙箱（见 ROADMAP P7）。

## 3. 一次购买发生了什么

```
POST /api/shop/buy {goodsId, quantity}
  └─ ShopService.buy  @Transactional
      1. 校验数量（>0 且 <=999，Controller 与 Service 各一层）
      2. priceService.getBuyPrice(userId, cityId, goodsId)   ← 与货架展示同一套计算
      3. 校验：资金 >= 总价、供给 >= 数量、负重 >= 当前+新增
      4. 扣款、合并或新增 player_goods（加权平均买入价）、扣减供给
      5. 记录连续交易衰减、年度采购成本、城市声望
      6. Controller 再调 AchieveService.checkAndAward 检查成就
```

### 关键不变量

| 不变量 | 保证方式 |
|---|---|
| 展示价 == 成交价 | 两者都从 `getShopPrices()` 取值（`getBuyPrice/getSellPrice` 只是取列） |
| 持有量不会为负 | `UPDATE ... SET quantity = quantity - ? WHERE id = ? AND quantity >= ?`，影响行数为 0 即失败 |
| 金额不丢精度 | 全链路 `BigDecimal` + 基点整数 + `HALF_UP(2)` |
| 身份不由客户端决定 | 当前为过渡方案（`X-User-Id` 头 → request attribute），JWT 改造见 ROADMAP T1.1 |

## 4. 三个关键设计决策

### 4.1 为什么物价放在 `city_goods_price` 中间表

如果价格挂在 `goods` 上，就无法表达「同一袋米在洛阳便宜、在楼兰贵」；如果挂在 `city` 上，
又无法表达单商品差异。关联表既能挂 `buy_price / sell_price / supply / max_supply`，
也能被 `city_event` 通过 `(city_id, goods_id)` 精确影响。

### 4.2 为什么有效属性实时聚合而不落库

`m_user` 只存基础值。有效负重 = 基础负重 + Σ(道具 cargo 效果)。如果落库，
换装备、道具用完、伙伴解雇时都要记得回滚，任何一条路径漏掉就会永久不一致。
代价是每次读都要聚合，用 `PlayerStatService.aggregate` 统一入口缓解。

### 4.3 为什么价格要「确定性」

见 README 技术亮点 1。核心矛盾：情报玩法要求「我打听到的价格是有意义的」，
而每读一次就随机会让情报立刻失效。时间桶 + 哈希种子把随机性变成
「同一窗口内恒定、跨窗口变化、完全可复现」的伪随机，从而既可测试又保留波动。

## 5. 已知取舍与下一步

| 现状 | 问题 | 计划 |
|---|---|---|
| 认证用 `X-User-Id` 头 | 任意客户端可冒充任意用户 | ROADMAP T1.1（JWT） |
| `Map<String,Object>` 跨层传递 | 字段名靠约定，编译器无感知 | T4.2（DTO 化） |
| `TravelService` 969 行 | 编排、事件、结算、事件链混在一起 | T4.1（拆分） |
| 吞异常 8 处 | 故障表现为「没有成就/没有声望」 | T4.4 |
| 无 schema 版本化 | ~~clone 后无处建库~~ | 已解决（Flyway V1~V4） |

完整的整改清单与排期见 [ROADMAP.md](../ROADMAP.md)。
