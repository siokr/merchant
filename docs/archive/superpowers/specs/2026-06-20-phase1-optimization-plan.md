# 项目深度优化计划表（阶段一：分析 & 计划）

> **生成日期**: 2026-06-20  
> **范围**: 全项目代码、配置、数据库、架构文档分析  
> **状态**: ✅ 已审阅 — 决策已确认，进入阶段二实施

---

## 1. 项目现状概览

### 1.1 项目简介

"丝路商贾" — 一款古风贸易模拟 Web 游戏。玩家扮演穿梭于 5 座古城（洛阳、金陵、长安、敦煌、楼兰）之间的行商，低价买入商品、跨城高价卖出，途中遭遇随机事件（山贼、暴雨、商机等），招募伙伴、收集道具、解锁成就，最终成为丝路巨贾。

### 1.2 技术栈

| 层级 | 技术 | 版本 |
|------|------|------|
| 前端框架 | Vue 3 + Vite | 7.2.4 |
| UI 组件库 | Vant 4 | 4.9.22 |
| 后端框架 | Spring Boot | 3.4.0 |
| ORM | MyBatis-Plus | 3.5.16 |
| 公式引擎 | Spring SpEL | — |
| 数据库 | MySQL | 8.0.41 |
| Java | JDK | 17 |

### 1.3 核心模块

| 模块 | 关键文件 | 职责 |
|------|---------|------|
| 旅行系统 | `TravelService.java` (870行) | 出发、路线选择、事件触发、事件链、露营风险 |
| 商店系统 | `ShopService.java` (237行) | 商品买入/卖出、价格校验、资金/载重/库存管理 |
| 市场情报 | `MarketService.java` (101行) | 当前城市价格 + 酒馆情报聚合 |
| 酒馆系统 | `TavernService.java` (455行) | 打探物价、打探路线、闲聊、雇佣护卫、购买道具 |
| 成就系统 | `AchieveService.java` (180行) | 成就进度计算与解锁 |
| 价格服务 | `PriceService.java` (152行) | 统一价格层：波动、事件倍率、缓存快照 |
| 属性聚合 | `PlayerStatService.java` (125行) | 动态计算有效属性（基础+伙伴+道具） |
| 公式引擎 | `EffectCalculator.java` (49行) | SpEL 公式解析与执行 |
| 年度报告 | `ReportService.java` (262行) | 年度结算、排行榜、名人堂 |
| 定时任务 | `PriceDriftTask`, `SupplyRegenTask`, `CityEventTask` | 价格漂移、供给恢复、城市事件 |
| 前端主页 | `Home.vue` | 地图、路线选择、出发、休息、旅行日志 |
| 前端商店 | `Shop.vue`, `MarketInfo.vue` | 商品展示、购买、市场情报 |
| 前端酒馆 | `Tavern.vue` | 酒馆功能入口与结果展示 |
| 前端地图 | `TradeMap.vue`, `CityNode.vue`, `RouteLine.vue` | SVG 交互地图 |

### 1.4 核心数据流

```
用户登录 → localStorage 存 userId → Axios 带 X-User-Id header
→ AuthInterceptor 提取 userId → Controller @RequestAttribute Integer userId
→ Service @Transactional 处理业务 → Mapper SQL 持久化
→ 返回统一 Result {success, msg, data} → 前端 playerStore 刷新状态
```

### 1.5 数据库核心表（22 张表）

`m_user`, `city`, `goods`, `city_goods_price`, `route`, `event_template`, `travel_log`, `player_goods`, `player_partner`(3槽), `player_item`(10槽), `achievement`, `player_achievement`, `tavern_intel`, `city_event`, `city_reputation`, `event_chain`, `player_event_chain_progress`, `annual_report`, `annual_ranking`, `quest_template`, `player_quest`, `player_chain_progress`

---

## 2. 已知问题逐项分析表

### 2.1 用户报告的 10 个问题

| # | 问题描述 | 涉及文件 | 根因猜测 | 修复建议 | 风险 | 优先级 |
|---|---------|---------|---------|---------|------|-------|
| 1 | 体力消耗不是越远越多，出发页没有显示消耗天数 | `TravelService.java` 体力公式、`Home.vue` 路线卡片 | 体力消耗公式可能使用了固定值而非 distance 线性关系；前端路线卡片未渲染 `travelCost` 和天数 | 修改体力消耗为 `distance / K` 线性公式；前端在路线卡片上显示预计体力消耗和天数 | 中 | P1 |
| 2 | 酒馆打探物价情报过多，确认按钮超出屏幕 | `Tavern.vue` 结果弹窗 | `van-dialog` 内容区没有 `max-height` + `overflow-y: auto`，情报列表过长时撑出屏幕 | 给弹窗内容区加 `max-height: 60vh; overflow-y: auto` | 低 | P1 |
| 3 | 地图按钮（放大缩小、安危度）层级太高，遮挡事件弹框 | `TradeMap.vue` zoom-controls z-index | 地图控件 z-index 为 10，但事件弹框（`EventModal`）可能没有设置更高的 z-index，或弹框渲染在父容器的 stacking context 内 | 事件弹框设置 `z-index: 1001`（高于 Vant overlay 的 1000），或使用 `teleport` 渲染到 body | 中 | P1 |
| 4 | 酒馆免费打探情报次数无限 | `TavernService.java` `inquirePrice()` | 没有每日免费次数限制，`/api/tavern/inquire-price` 无任何限流 | 添加每日免费次数字段 `free_intel_count`，默认每日 2 次免费，超出收费 | 中 | P1 |
| 5 | 一年天数偏长，整体流程偏慢 | `ReportService.java` 年度边界计算、`application.yml` | 一年按 360 天计算，每次旅馆休息 2 天、露宿 4 天、旅行耗 2-4 天，约需 100+ 次行动过一年 | 评估是否将一年压缩到 180-240 天，或提高单次行动消耗天数 | 低 | P2 |
| 6 | 事件文案写加钱但实际结算减钱 | `EventTemplate` effect_formula、`EffectCalculator.java` | 某些事件的 `description_tpl` 写的 "获得金币" 但 `effect_formula` 中的 `money_gain` 实际计算结果为负数；或 SpEL 公式变量引用错误 | 逐条审查 20 个事件模板的 description_tpl 与 effect_formula 是否一致；增加事件结算日志 | 高 | P0 |
| 7 | 事件显示获得道具但实际未入库 | `TravelService.java` 道具获取逻辑、`ItemService.java` | `partner_chance` / `item_chance` 概率判定后，实际写入 `player_item` 的逻辑可能遗漏或事务回滚 | 审查 TravelService 中道具发放链路；确保 item insert 在 `@Transactional` 内 | 高 | P0 |
| 8 | 商品购买金额显示小数点后多位 | `Shop.vue` / `Inventory.vue` 格式化 | `Inventory.vue:98` 使用 `.toFixed(2)` 显示售价利润；后端 `BigDecimal` 计算后未统一 `setScale(0)` | 前端统一使用 `.toFixed(0)` 显示金额；后端统一 `setScale(0, HALF_UP)` | 低 | P1 |
| 9 | 免费休息惩罚偏轻 | `TravelController.java` rest 方法 + `TravelService.handleCampingRisk()` | 露营恢复一半体力但只消耗 4 天，触发风险概率 30%，最多丢 1-3 件货物；与旅馆（全恢复+2天+花钱）比惩罚不够 | 评估提高露营风险概率到 40-50%，或降低体力恢复比例到 1/3，或增加资金丢失风险 | 中 | P2 |
| 10 | 成就计算 TODO（如 three_partners, five_items 进度计算未完成） | `AchieveService.java` `checkAndAward()` | 代码中 `three_partners` 和 `five_items` 的进度逻辑可能使用了 TODO 占位或未正确计数伙伴/道具数量 | 实现伙伴数量查询 → 更新 `three_partners` 进度；实现道具数量查询 → 更新 `five_items` 进度；`full_equip` 需两者都满足 | 中 | P0 |

### 2.2 代码审查发现的额外问题

| # | 问题描述 | 涉及文件 | 根因 | 修复建议 | 风险 | 优先级 |
|---|---------|---------|------|---------|------|-------|
| 11 | `UserMapper` 动态 UPDATE SQL 缺少字段 | `UserMapper.java` | `updateUser` 使用 `<if>` 动态 SQL，可能遗漏 `visited_cities` / `travel_count` / `max_stamina_bonus` / `title` / `total_days` / `year_*` 字段的 `<if>` 条件 | 补全所有字段的 `<if test>` 条件 | 高 | P0 |
| 12 | `AchieveService` 无 `@Transactional` | `AchieveService.java:26` | `checkAndAward()` 插入 PlayerAchievement + 更新 User title，无事务保护 | 添加 `@Transactional` | 高 | P0 |
| 13 | `inquirePrice()` 无 `@Transactional` | `TavernService.java:76` | 扣钱 + 插入多条 intel 记录，无事务保护 | 添加 `@Transactional` | 高 | P0 |
| 14 | 同城买入价低于卖出价（无风险套利） | `city_goods_price` 数据 | 多行 `sell_price > buy_price * 0.85` 甚至 `sell_price > buy_price`（如 ID=1: buy=7.65, sell=11.48; ID=36: buy=46.23, sell=66.79） | SQL 修复所有违规行：`UPDATE ... SET sell_price = buy_price * 0.85 WHERE sell_price > buy_price * 0.85` | 高 | P0 |
| 15 | `ReputationService` 异常吞噬 | `ReputationService.java:39-42` | `catch (Exception e)` 仅 log.warn，调用方不知道声望变更失败 | 抛出运行时异常或返回结果状态；让 `@Transactional` 回滚 | 中 | P1 |
| 16 | `EffectCalculator` SpEL 异常静默 | `EffectCalculator.java:41-47` | 公式解析失败返回默认值 {stamina_cost:0, money_gain:0}，没有日志 | 添加 `log.error` 记录失败公式 | 中 | P1 |
| 17 | 事件链进度非线程安全 | `TravelService.java:503-552` | `checkAndAdvanceChain` 使用实例级 HashMap，多请求并发可能重复插入 | 改用数据库 `player_event_chain_progress` 表 + `INSERT ... ON DUPLICATE KEY` | 中 | P2 |
| 18 | `getReputationBonus` 返回 `double[]` 精度问题 | `ReputationService.java:77-94` | 折扣值 -0.10 等在 IEEE 754 中无法精确表示 | 改为返回 `BigDecimal` | 低 | P2 |
| 19 | 前端 NaN 显示风险 | `Inventory.vue:35,98` | `current_sell_price - bought_price` 可能为 NaN；`sellProfit.toFixed(2)` 显示小数 | 加 NaN 守卫；统一格式化 | 低 | P1 |
| 20 | 前端年度报告除零风险 | `AnnualReportPopup.vue:106` | `profit / days` 当 days=0 时输出 Infinity | 加 `days > 0` 守卫 | 低 | P2 |

---

## 3. 数值平衡优化计划

### 3.1 体力消耗公式

**现状**：`TravelService.java` 中体力消耗由 `EventTemplate.effect_formula` 中的 `stamina_cost` 字段决定，公式为 `1 + dangerRate * 2` 或 `2 + dangerRate * 3` 等。路线距离 (`distance`) 似乎未直接参与体力消耗计算。

**问题**：用户反馈"体力消耗不是越远越多"。距离远的路线和距离近的路线体力消耗没有明显差别。

**建议公式**：
```
stamina_cost = baseDistanceCost + dangerCost
  baseDistanceCost = ceil(distance / 150)    // 距离每150里耗1体力，长途3-6体力
  dangerCost = dangerLevel * 0.3              // 风险加成
```

**预期范围**：
- 短途安全路线 (distance=200, danger=1): ceil(1.33) + 0.3 = 2
- 长途危险路线 (distance=900, danger=8): ceil(6) + 2.4 = 9
- 最大消耗约 10 体力，对比初始 max_stamina=10~20 合理

### 3.2 路线距离与天数消耗

**现状**：`TravelService.travel()` 第 120 行附近有天数消耗逻辑（`reportService.addDays()`），但前端未显示天数消耗。

**建议**：
```
travel_days = ceil(distance / 200)   // 每200里耗1天
短途: 1-2天
中途: 2-3天  
长途: 3-5天
```

前端每条路线卡片显示：`📏{distance}里 ⚡{staminaCost}体力 📅{travelDays}天`

### 3.3 休息成本与免费休息惩罚

**现状**：
- 旅馆：消耗 2 天，花费 15-30 金，体力回满
- 露宿：消耗 4 天，免费，恢复一半体力，30% 概率丢 1-3 件货物

**问题**：旅馆消耗 2 天 + 花钱，露宿消耗 4 天 + 免费，惩罚不对称。玩家倾向一直露宿。

**建议调整**：

| 休息方式 | 天数 | 费用 | 体力恢复 | 风险 |
|---------|------|------|---------|------|
| 旅馆（当前） | 2天 | 15-30金 | 全恢复 | 无 |
| 露宿（当前） | 4天 | 免费 | 50% | 30%丢1-3货 |
| 旅馆（建议） | 2天 | 15-30金 | 全恢复 + 声望折扣 | 无 |
| 露宿（建议） | 3天 | 免费 | 40% | 40%丢1-3货 + 10%丢5%资金 |

### 3.4 酒馆情报次数、价格和准确度

**现状**：
- `inquirePrice()` 无每日限制，费用 10 金 + 1 天
- 准确度 = `perception * 8%`，最高 100%
- 返回 2-3 个城市各 4-6 种商品价格

**问题**：免费次数无限（用户报告 #4），情报可靠性波动大。

**建议**：
```
每日免费打探：2 次（perception >= 8 时 3 次）
超出后每次：10 金 + 1 天
深度打探：20 金 + 2 天，100% 准确，指定 1 个城市全部 8 种商品
闲聊免费：每天 1 次，20% 概率含价格趋势暗示
```

### 3.5 商品价格波动

**现状**：`PriceDriftTask` 每 30 分钟选中 20% 商品，价格在 ±15% 内随机漂移。`CityEventTask` 每 30 分钟 30% 概率触发城市事件，价格倍率 1.15x-1.50x 或 0.65x-0.85x。

**建议**：
- 漂移幅度从 ±15% 扩大到 ±12%~±25%（根据商品类别差异化：粮食 ±20%，珍宝 ±25%，武器 ±12%）
- 城市事件影响范围从单一商品扩大到该城市同品类商品
- 引入"连续交易衰减"：玩家在同一个城市连续买入同一商品，每次买入后价格上浮 2%

### 3.6 买卖利润空间

**现状**：约束 `sell <= buy * 0.85`（代码约束），但数据库中仍有大量违规行。实际利润空间取决于跨城价差、事件倍率。

**建议利润区间**：
```
正常利润：买入价的 5%~20%（跨城套利）
事件加成：可达 30%~50%（需冒险 + 情报）
同城买卖：保证亏损 15%+（sell <= buy * 0.85）
禁止套利空间：sell_price 绝不超过 buy_price
```

### 3.7 年度周期长度

**现状**：一年 = 360 天。旅馆 2 天、露宿 4 天、旅行 2-4 天、酒馆 1 天。

以平均每次行动 2.5 天计算，360/2.5 = 144 次行动过一年。玩家可能需要数小时真实时间才能看到年度结算。

**建议**：一年压缩为 **180 天**（当前的一半）。其他数值同比缩放。或者在保持 360 天的同时提高行动消耗天数。

### 3.8 事件奖励 / 惩罚范围

**现状**：事件 money_gain 范围 10-200 金。起始资金 1000 金。

**建议标准化**：
```
正面事件 money_gain：30 + luck * 5 ~ 80 + luck * 15
负面事件 money_loss：20 + dangerRate * 3 ~ 80 + dangerRate * 8  
中性事件：-20 ~ +20（接近零和）
道具获取概率：0.10 + luck * 0.02 ~ 0.35 + perception * 0.03
伙伴获取概率：0.15 + luck * 0.02 ~ 0.35 + luck * 0.03
```

---

## 4. 游戏趣味性优化计划

### 4.1 动态供需系统（建议引入）

**核心机制**：每个城市的商品供需随时间变化，影响价格和可用库存。

```
需求侧：
- 城市特色需求：洛阳需求铁器（军事），金陵需求丝绸（纺织），楼兰需求茶叶（贸易）
- 玩家大量卖出某商品后，该城市该商品价格下跌 5%（饱和效应）
- 连续买入某商品后，价格上浮 2%/次（稀缺效应）

供应侧：
- 城市特色产出：洛阳产大米，金陵产丝绸，敦煌产玉石，楼兰产香料
- 产出地 buy_price 天然低 20-30%
- 供给每 20 分钟恢复 10-20%
```

### 4.2 风险收益机制（建议引入）

```
高风险路线（dangerLevel >= 6）：
- 货物损失概率 +50%
- 但正面事件 money_gain 倍率 x1.5
- 稀有道具/伙伴获取概率 x2

低风险路线（dangerLevel <= 2）：
- 货物损失概率 -50%
- 但正面事件 money_gain 倍率 x0.7
- 稀有道具/伙伴获取概率 x0.5
```

### 4.3 情报有效期（已部分实现，建议完善）

**现状**：`tavern_intel` 表有 `expires_at` 字段（30 分钟 TTL）。

**建议增强**：
- 情报卡片前端显示倒计时进度条
- 过期情报标记"已失效"但保留历史记录
- 价格漂移事件发生时，所有相关城市情报准确度下降 20%

### 4.4 套利路线衰减（建议引入）

**机制**：玩家反复走同一条买卖路线，利润递减。

```
连续 N 次走同一路线（A城→B城）：
第1-2次：正常利润
第3-5次：利润 -10%
第6-10次：利润 -20%
第11+次：利润 -30%
冷却：每走一次其他路线，衰减恢复 1 级
```

### 4.5 城市特色商品（建议完善）

**现状**：每个城市有 `specialty` 字段但未在价格体系中充分利用。

**建议**：

| 城市 | 特产（买入便宜） | 稀缺（卖出高价） | 风格 |
|------|----------------|----------------|------|
| 洛阳 | 大米、铁器 | 玉石、香料 | 中原粮仓 |
| 金陵 | 丝绸、茶叶 | 铁器、药材 | 江南富庶 |
| 长安 | 铁器、瓷器 | 香料、玉石 | 军工重镇 |
| 敦煌 | 玉石 | 大米、茶叶 | 丝路咽喉 |
| 楼兰 | 香料、药材 | 丝绸、瓷器 | 西域终点 |

### 4.6 随机事件权重（建议调整）

**现状**：正面事件基础概率 25% + luck*3%，上限 55%。

**建议**：
- 引入路线风险对事件类型的加权：高风险路线负面事件概率 +15%
- 引入感知属性对正面事件发现的加成：perception >= 8 时隐藏正面事件发现概率 +10%
- 事件链完成后，该链相关事件权重降低

### 4.7 成就与长期目标（建议扩展）

**现状**：15 个成就（4 财富 + 4 探索 + 2 交易 + 3 收集 + 2 风险）。

**建议新增成就**：
```
年度冠军：在某年度排名第1
情报大师：累计打探情报 50 次
酒馆常客：在所有 5 个城市酒馆消费过
商路专家：走遍所有路线
暴利商人：单次交易利润 >= 2000
零损旅行：完成 10 次无货物损失的旅行
慈善商人：累计在事件中帮助他人 5 次
```

---

## 5. 技术重构计划

### 5.1 金额 BigDecimal 改造

**影响文件**：
- `ReputationService.java:77-94` — `getReputationBonus()` 返回 `double[]` → 改为 `BigDecimal[]`
- `ShopService.java:75,173` — `BigDecimal.valueOf(repBonus[0])` 引入 double 近似值
- `PriceDriftTask.java:45` — `double driftFactor` → 改为 `BigDecimal` 运算
- `CityEventTask.java:76-78` — `double multMin/multMax/multiplier` → 改为 `BigDecimal`
- `PriceService.java:82-85` — `double scarcityFactor/randomFactor/multiplier` → 改为 `BigDecimal`

**改造方案**：所有与金额相关的中间计算使用 `BigDecimal`，最终 `setScale(0, HALF_UP)` 或 `setScale(2, HALF_UP)` 取决于业务需求（显示金额整数，数据库保留 2 位小数）。

### 5.2 事件结算统一化

**影响文件**：
- `TravelService.java` — 事件触发 → SpEL 计算 → 资金/体力/货物修改
- `EffectCalculator.java` — SpEL 公式执行
- 20 个 `EventTemplate` 行 — effect_formula JSON

**改造方案**：
1. 创建 `EventSettlementService` 作为统一的事件结算层
2. 结算步骤标准化：解析公式 → 计算效果 → 应用效果（资金、体力、货物、道具、伙伴）→ 记录日志
3. 确保 `description_tpl` 中的文案变量与实际结算结果完全一致
4. 所有结算操作在 `@Transactional` 内

### 5.3 道具发放一致性

**影响文件**：
- `TravelService.java` — 旅行事件中道具/伙伴获取逻辑
- `ItemService.java` — 道具 slot 管理
- `PartnerService.java` — 伙伴 slot 管理

**改造方案**：
1. 创建 `RewardDispatcher` 统一处理事件奖励（道具、伙伴、资金）
2. 道具发放：查空闲 slot → insert → 失败回滚
3. 伙伴发放：查空闲 slot → insert → 失败回滚
4. 如果 slot 已满，改为发放等价金币（友好降级）

### 5.4 成就计算 TODO 修复

**影响文件**：
- `AchieveService.java` — `checkAndAward()` 中 `three_partners` / `five_items` 进度计算

**具体修复**：
```java
// three_partners: 拥有 3 个伙伴
int partnerCount = playerPartnerMapper.countByUserId(userId);
updateProgress(userId, "three_partners", Math.min(partnerCount, 3));

// five_items: 拥有 5 件道具
int itemCount = playerItemMapper.countByUserId(userId);
updateProgress(userId, "five_items", Math.min(itemCount, 5));

// full_equip: 3伙伴 + 5道具
updateProgress(userId, "full_equip", Math.min(partnerCount >= 3 ? 1 : 0, itemCount >= 5 ? 1 : 0));
```

### 5.5 前端弹窗层级管理

**影响文件**：
- `TradeMap.vue` — `.zoom-controls { z-index: 10 }`, `.map-zoom-btn { z-index: 10 }`
- `EventModal.vue` — 弹窗组件
- `BottomTabBar.vue` — `.bottom-tab-bar { z-index: 100 }`
- `AchievementToast.vue` — `.achievement-toast { z-index: 1000 }`

**改造方案**：
```
z-index 层级规范：
  0-9:   页面内容
  10-49: 浮动控件（地图按钮、悬浮工具栏）
  50-99: 固定导航（BottomTabBar = 100）  
  100-499: 弹窗遮罩
  500-999: 弹窗内容（EventModal = 500, 地图大图 = 600）
  1000+:  全局提示（AchievementToast = 1000, 系统通知 = 1100）
```

### 5.6 前端长内容滚动容器

**影响文件**：
- `Tavern.vue` — 酒馆情报结果弹窗
- `MarketInfo.vue` — 市场情报表格
- `Inventory.vue` — 货物列表
- `EventModal.vue` — 事件详情

**改造方案**：
1. 所有可能超出屏幕的弹窗内容容器加 `max-height: 60vh; overflow-y: auto; -webkit-overflow-scrolling: touch`
2. 弹窗底部确认按钮使用 `position: sticky; bottom: 0; background: var(--surface-popup)` 固定在弹窗底部
3. 统一使用 CSS 变量 `--safe-area-bottom` 适配刘海屏

### 5.7 后端 userId 获取方式统一

**现状**：所有 Controller 已使用 `@RequestAttribute Integer userId`。✅ 合规。

**需检查**：
- `UserController.java` 中 `login()` 和 `register()` 不使用 `@RequestAttribute` — 正确（登录/注册不需要认证）
- `UserController.java:113-126` 排行榜接口不使用 `@RequestAttribute` — 正确（公开数据）
- 确保没有 Controller 从 `@RequestBody` 中读取 userId

### 5.8 事务边界与异常处理

**需添加 `@Transactional` 的方法**：
1. `AchieveService.checkAndAward()` — 插入 PlayerAchievement + 更新 User
2. `TavernService.inquirePrice()` — 扣钱 + 插入多条 intel
3. `TavernService.inquireRoute()` — 扣钱 + 更新
4. `UserService.register()` — 插入 User
5. `ReputationService.addReputation()` — INSERT + SELECT + UPDATE

**需修复异常处理**：
1. `ReputationService` — 不吞噬异常
2. `AchieveService` — 不吞噬异常 + 添加日志
3. `EffectCalculator` — 添加错误日志

---

## 6. 实施优先级路线图

### P0：严重 Bug 和数据错误（预计 2-3 天）

**目标**：修复数据不一致、资金错误、道具丢失等直接影响游戏可玩性的问题。

**包含任务**：
| 任务 | 涉及文件 | 工作量 |
|------|---------|--------|
| 修复 `city_goods_price` 中 sell > buy 的数据 | SQL 迁移 | 0.5h |
| 修复 `UserMapper.updateUser` 缺失字段 | UserMapper.java | 1h |
| 审查并修复事件文案与结算不一致 | 20 条 EventTemplate + EffectCalculator | 3h |
| 修复道具发放链路（事件说给但未入库） | TravelService + ItemService | 2h |
| 添加 `@Transactional` 到 AchieveService / TavernService | 3 个 Service | 1h |
| 修复成就 TODO（three_partners / five_items） | AchieveService + Mapper | 2h |
| 添加酒馆免费情报次数限制 | TavernService + DB migration | 2h |

**预期收益**：消除数据错误和逻辑死胡同，游戏可正常游玩。

**风险**：事务改造可能影响已有业务流程，需逐条测试。

**验收标准**：
- 所有 `city_goods_price` 行满足 `sell_price <= buy_price * 0.85`
- `UserMapper.updateUser` 覆盖所有字段
- 20 个事件模板文案与公式一致
- 道具获取概率触发后确实入库
- 每日免费情报超过次数后扣费
- 伙伴 3 个/道具 5 个成就可正常解锁

---

### P1：影响体验的 UI / 数值问题（预计 3-4 天）

**目标**：修复前端显示问题、统一金额格式、修复 z-index 冲突、优化体力公式。

**包含任务**：
| 任务 | 涉及文件 | 工作量 |
|------|---------|--------|
| 体力消耗公式改为 distance 线性 | TravelService + Home.vue | 2h |
| 前端路线卡片显示体力消耗和天数 | Home.vue | 2h |
| 酒馆情报弹窗滚动容器 | Tavern.vue | 1h |
| 地图按钮 z-index 与事件弹窗冲突 | TradeMap.vue + EventModal.vue | 1h |
| 前端金额统一格式化（去除 .toFixed(2) + NaN 守卫） | Inventory.vue, Profile.vue, AnnualReportPopup.vue | 2h |
| ReputationService 异常处理 + BigDecimal 改造 | ReputationService | 1.5h |
| EffectCalculator 添加错误日志 | EffectCalculator | 0.5h |
| 修复前端除零 / NaN 风险 | 3 个 Vue 文件 | 1h |
| 统一前端弹窗 sticky 按钮 | 全局 CSS base.css | 1h |
| 删除 MarketInfo.vue 中重复的购买弹窗逻辑 | MarketInfo.vue | 1h |

**预期收益**：消除 UI 卡顿/遮挡/显示异常，数值关系更合理，代码更健壮。

**风险**：z-index 调整需全面回归测试所有弹窗。

**验收标准**：
- 长路线体力消耗明显高于短路线
- 路线卡片显示预计天数
- 酒馆弹窗可滚动 + 按钮始终可见
- 事件弹窗不被地图按钮遮挡
- 所有金额显示为整数（无小数点）
- 无 NaN / Infinity 显示

---

### P2：玩法深度和动态系统（预计 5-7 天）

**目标**：引入动态供需、风险收益、套利衰减、城市特色等提升策略性的机制。

**包含任务**：
| 任务 | 涉及文件 | 工作量 |
|------|---------|--------|
| 城市供需动态系统（买入涨/卖出跌） | PriceService + ShopService | 4h |
| 风险收益机制（高风险=高回报） | TravelService + EventTemplate | 3h |
| 套利路线衰减 | TravelService + DB 新表 | 4h |
| 城市特色商品价格差异化 | city_goods_price 数据 + PriceService | 2h |
| 情报准确度动态衰减 | TavernIntel + PriceDriftTask | 2h |
| 年度周期评估与调整 | ReportService + application.yml | 2h |
| 露宿惩罚增强 | TravelController + TravelService | 2h |
| 新增成就 | SQL 迁移 + AchieveService | 2h |
| 事件链持久化（替换 HashMap） | TravelService + player_event_chain_progress | 3h |

**预期收益**：游戏从"低价买高价卖"变为有策略深度的经济模拟。

**风险**：动态系统复杂度高，需充分测试平衡性。

**验收标准**：
- 同一商品连续买入后价格上升
- 高风险路线正面事件回报高于低风险路线
- 同一路线反复走利润递减
- 特产城市价格优势明显
- 年度可在 30-50 次行动内完成

---

### P3：长期架构优化（预计 3-5 天）

**目标**：技术债务清理、性能优化、可测试性提升。

**包含任务**：
| 任务 | 涉及文件 | 工作量 |
|------|---------|--------|
| 提取重复的 `getCityName()` 到 `CityUtils` | 4 个 Service | 1h |
| 提取重复的 slot 扫描到共享方法 | 4 个 Service | 1.5h |
| 替换 `JdbcTemplate` 为 MyBatis Mapper（QuestService / ReputationService） | 2 个 Service | 2h |
| 统一 `Random` 实例注入（替代 `Math.random()`） | PriceService + PriceDriftTask | 1h |
| 添加单元测试基础设施 | 测试框架 + 示例测试 | 3h |
| 添加 SLF4J 日志到所有 Service | 全部 Service | 1.5h |
| 密码哈希（BCrypt） | UserService + UserMapper | 2h |
| 注册用户名唯一约束（DB + 代码） | SQL 迁移 + UserService | 1h |

**预期收益**：代码可维护性、可测试性大幅提升，安全基线改善。

**风险**：MyBatis 迁移可能引入 SQL 行为差异。

**验收标准**：
- `getCityName()` 只在一处定义
- 所有 Service 有 `@Slf4j` 日志
- 关键 Service 有单元测试
- 密码以 BCrypt 哈希存储
- 用户名重复注册被拒绝

---

## 7. 验收标准

### 7.1 单元测试

| 测试对象 | 测试内容 | 预期 |
|---------|---------|------|
| EffectCalculator | 20 个事件公式解析 | 无异常，返回值符合预期范围 |
| PriceService | 买入/卖出价格计算 | 波动在 ±15% 内，sell <= buy*0.85 |
| AchieveService | 15 个成就进度计算 | 每个成就进度正确递增 |
| PlayerStatService | 属性聚合计算 | 基础+伙伴+道具 = 有效值 |
| ShopService | 买卖逻辑 | 资金校验、库存变更、事务回滚 |
| TravelService | 体力消耗/事件匹配 | distance 对应体力，概率范围正确 |

### 7.2 接口测试

| 接口 | 测试场景 | 验收条件 |
|------|---------|---------|
| POST /api/travel | 短途/中途/长途 | 体力消耗与距离正相关，事件正确触发 |
| POST /api/shop/buy | 正常购买/资金不足/超重/库存不足 | 正确的错误消息，资金/货物/库存一致 |
| POST /api/shop/sell | 正常卖出/卖出数量>持有 | 资金增加正确，库存减少正确 |
| POST /api/tavern/inquire-price | 免费次数内/外/过期 | 免费2次后扣费，intel 30分钟过期 |
| POST /api/game/rest | 旅馆/露宿 | 体力恢复正确，露营风险概率正确 |
| GET /api/achieve | 新用户/部分完成/全完成 | 进度值和完成状态正确 |

### 7.3 手动测试路径

1. **新用户全流程**：注册 → 看行情 → 去商店买入 → 出发 → 遭遇事件 → 到达 → 去商店卖出 → 查成就
2. **酒馆情报链**：打探物价 → 查看情报 → 情报过期 → 重新打探
3. **露营风险**：连续露宿 5 次 → 确认有损失事件
4. **长路线体力**：选最长路线出发 → 确认体力消耗显著高于短路线
5. **同城买卖**：在同一城市买入后立即卖出 → 确认亏损

### 7.4 前端显示检查

| 页面 | 检查项目 |
|------|---------|
| Home | 路线卡片显示距离+体力+天数；地图按钮不遮挡弹窗 |
| Shop | 金额整数显示；购买弹窗按钮始终可见 |
| MarketInfo | 无重复购买按钮；CTA 跳转正确 |
| Tavern | 情报列表可滚动；确认按钮固定底部；免费次数显示 |
| Inventory | 利润显示整数；无 NaN |
| Achievement | 进度条正确；道具/伙伴成就可完成 |
| AnnualReport | 无 Infinity；天数不为零 |
| EventModal | 弹出时不被地图控件遮挡 |

### 7.5 数值回归检查

| 检查项 | 方法 |
|--------|------|
| 所有 city_goods_price 满足 sell <= buy * 0.85 | SQL 查询验证 |
| 体力消耗 = ceil(distance/150) + danger*0.3 | 代码审查 + 日志输出 |
| 免费情报每日 2 次 | 数据库 `free_intel_count` 字段检查 |
| 露营恢复 40%（非 50%） | 代码审查 |
| 年度 180 天（或确认保持 360 天） | 配置文件检查 |

---

## 8. 需要您确认的决策点

以下是需要项目负责人确认的关键决策。每个决策都附带推荐方案和理由。

### 8.1 一年天数 → ✅ 已确认：保持 360 天，提高行动消耗天数

**确认方案**：不压缩年度总天数，而是等比提高各项行动的天数消耗，达到相同节奏效果。

| 行动 | 当前消耗 | 调整后消耗 |
|------|---------|-----------|
| 旅行 | 2 + dist/200 + danger/30（≈3-5天） | **3 + dist/150 + danger/20**（≈5-9天） |
| 旅馆休息 | 2 天 | **3 天** |
| 露宿 | 4 天 | **5 天** |
| 标准打探物价 | 1 天 | **2 天** |
| 深度打探物价 | 2 天 | **3 天** |
| 打探路线 | 1 天 | **2 天** |

日均消耗从 ~2.5 → ~5 天，一年约 70-80 次行动。

### 8.2 免费情报次数 → ✅ 已确认：每日 2 次

高感知（perception >= 8）额外 +1 次。超出后标准打探 10 金 + 2 天。情报已绑定天数消耗（当前 1 天，调整后 2 天）。

### 8.3 露宿惩罚 → ✅ 已确认：概率 40% + 体力恢复 40%

露宿消耗从 4 天调整为 5 天。旅馆保持安全可靠（3 天全满）。

### 8.4 利润区间 → ✅ 已确认：10%-25%

高风险路线正面事件回报倍率 x1.5，可达 30%+。

### 8.5 动态供需 → ✅ 已确认：先引入连续交易衰减

同一城市连续买入同一商品每次价格上浮 2%，连续卖出每次价格下跌 3%。完整供需系统留后续迭代。

### 8.6 出发页显示体力消耗和天数 → 实施阶段处理

每条路线卡片显示：距离、预计体力消耗、预计天数。

### 8.7 成就计算时机 → 实施阶段处理

旅行结算、酒馆购买、道具使用后统一触发 `checkAndAward`。

### 8.8 手续费/关税 → ✅ 已确认：暂不引入

---

## 附录 A：当前数值一览

| 参数 | 当前值 | 建议值 |
|------|--------|--------|
| 初始资金 | 1000 金 | 1500 金 |
| 初始体力 | 10-20 | 10-20（不变） |
| 初始运气 | 5-15 | 5-15（不变） |
| 体力上限增长 | 每 5 次旅行 +2，上限 +10 | 每 3 次旅行 +2，上限 +10 |
| 一年天数 | 360 天 | 180 天（待确认） |
| 旅馆休息天数 | 2 天 | 2 天（不变） |
| 露宿休息天数 | 4 天 | 3 天 |
| 露宿体力恢复 | 50% | 40% |
| 露宿风险概率 | 30% | 40% |
| 体力消耗基础 | 事件 SpEL 公式 | `ceil(distance/150) + danger*0.3` |
| 旅行天数 | 无固定公式 | `ceil(distance/200)` |
| 免费打探次数 | 无限 | 2 次/日 |
| 价格漂移幅度 | ±15% | ±12%~±25%（按品类） |
| 价格快照 TTL | 5 分钟 | 5 分钟（不变） |
| 情报 TTL | 30 分钟 | 30 分钟（不变） |
| 正面事件基础概率 | 25% + luck*3% | 25% + luck*3%（不变） |
| charm 买卖加成 | 1%/点 | 2%/点 |
| 同城卖价上限 | buy * 0.85 | buy * 0.85（代码强制） |

---

## 附录 B：事件模板审查清单

需要逐条检查的 20 个事件模板（event_template 表）：

| ID | 名称 | 类型 | 需检查项 |
|----|------|------|---------|
| 1 | 山贼袭击 | negative | loss_qty 公式是否合理；choice A 扣 80 金是否合适 |
| 2 | 暴雨毁货 | negative | "暴雨"文案但实际扣货逻辑一致？ |
| 3 | 官卡盘查 | negative | legality 属性是否正确影响 loss |
| 4 | 路途迷路 | negative | stamina_cost 额外消耗是否与 distance 有关 |
| 5 | 偶遇商队 | positive | price_boost 是否真正在卖出时生效 |
| 6 | 发现捷径 | positive | stamina_save 公式合理性 |
| 7 | 路边宝箱 | positive | money_gain 文案与公式是否一致 |
| 8 | 贵族急购 | positive | bonus_qty 是否正确计算 |
| 9 | 旅人问路 | neutral | 是否真的是零和事件 |
| 10 | 夜市偶遇 | neutral | partner_chance 是否正确触发 |
| 11 | 天象异变 | neutral | is_positive 分支是否正确 |
| 12 | 渡口等候 | neutral | partner_chance 是否正确 |
| 13 | 路遇佣兵 | positive | partner 发放是否入库 |
| 14 | 商队赠礼 | positive | item 发放是否入库 |
| 15 | 遗迹探索 | positive | item 发放是否入库 |
| 16 | 山寺奇遇 | positive | partner 发放是否入库 |
| 17 | 药农赠药 | positive | item 发放是否入库 |
| 18 | 富商招揽 | positive | partner 发放是否入库 |
| 19 | 沙漠遗珍 | positive | item 发放是否入库 |
| 20 | 旅人结伴 | positive | partner 发放是否入库 |

**重点审查**：ID 13-20（正面事件中涉及 partner/item 发放），确认道具/伙伴获取链路完整（概率判定 → 空闲 slot 检查 → 写入 player_item/player_partner → 前端显示）。

---

> **下一步**：请审阅本计划表，确认决策点后，我们将进入阶段二：按 P0 → P1 → P2 → P3 顺序逐步实施。
