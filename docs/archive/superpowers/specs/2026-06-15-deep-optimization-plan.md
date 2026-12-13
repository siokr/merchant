# 商旅模拟器深度优化计划

> 日期: 2026-06-15 | 状态: 待评审

---

## 一、前置分析摘要

经过对前后端代码库的完整审查，发现一个**阻断级缺陷** + **3 个用户报告的 Bug** + **4 个额外 Bug**。根因分析如下。

---

## 二、阻断级缺陷（影响所有游戏进程）

### Bug #0: `UserMapper` 缺失字段 — 游戏进度全部不持久化

**根因**: `UserMapper.java` 的 `findUserById` SQL 和 `updateUser` 动态 SQL 都缺失了 4 个字段：
- `visited_cities`（已访问城市列表）
- `travel_count`（旅行次数）
- `max_stamina_bonus`（体力上限加成）
- `title`（称号）

**影响范围**:
| 功能 | 表现 |
|------|------|
| 首次到达奖励 | 每次旅行都触发「首次抵达XXX」，无限刷 50-100 金币 |
| 体力升级机制 | 每旅行 3 次应该体力上限+2，但 `travel_count` 永远不持久化 |
| 称号升级 | 达到成就条件后称号不持久化，页面刷新即重置 |
| 成就进度 | `visit_2`、`visit_all`、`reach_dunhuang` 等探索成就永远无法达成 |

**修复方案**:
1. `findUserById` SQL 增加: `visited_cities, title, travel_count, max_stamina_bonus`
2. `updateUser` 动态 SQL 增加对应 `<if>` 块

**涉及文件**: `merchant-backend/src/main/java/com/sim/merchant/mapper/UserMapper.java`

---

## 三、用户报告 Bug 根因与修复方案

### Bug #1: 市场购买时不显示负重

**根因**: `CityGoodsPriceMapper.findMarketOverview()` SQL 没有 SELECT `g.weight`。前端 `MarketInfo.vue` 购买弹窗中的 `totalWeight` 依赖 `selectedGoods.weight`，该字段从 API 返回为 `undefined`，导致总重始终显示 `0.0`。

**但注意**: 后端 `ShopService.buy()` 中的负重校验是正确的（它用 `findGoodsByCity()` 获取 weight），所以后端会正确拒绝超重购买，但前端不预先提示，用户体验差。

**修复方案** (二选一):
- **方案 A（推荐）**: `findMarketOverview()` SQL 增加 `g.weight`，前端即可正确显示
- **方案 B**: 市场购买弹窗改为调用 `/api/shop` 获取含 weight 的数据

**涉及文件**:
- `merchant-backend/.../mapper/CityGoodsPriceMapper.java` (方案 A)
- `merchantSim-frontend/src/views/MarketInfo.vue` (如果 weight 字段路径不同需适配)

---

### Bug #2: 道具与伙伴功能"未实现"

**根因分析**: 后端 `ItemController` / `PartnerController` 的 CRUD 接口完整可用，前端 `Inventory.vue` 的展示/使用/丢弃/解雇 UI 也正确对接。**问题本质不是代码缺失，而是玩家无法通过正常游戏流程获取道具和伙伴**：

1. 道具和伙伴**唯一获取途径**是旅行随机事件中的 `partner_chance` / `item_chance`
2. 这些概率事件的触发取决于运气值和事件匹配，新玩家运气值低时几乎遇不到
3. 酒馆只有「打探物价」「打听路线」「闲聊」三个选项，没有「雇佣护卫」或「购买装备」入口
4. 从用户视角看：背包→道具 tab 永远是空的，伙伴 tab 永远是空的 → 等于功能没实现

**修复方案**:
1. **酒馆增加「雇佣护卫」选项**: 花费金币随机获得一个 guard 型伙伴（调用已有 `hirePartner` API）
   - 费用: 50-100 金币，随机得到「流浪佣兵」(guard 15%) 或「村中少女」(heal +2)
2. **酒馆增加「杂货铺」选项**: 花费金币购买一个随机道具
   - 费用: 30-80 金币，随机得到「疗伤药膏」「幸运挂坠」「储物箱」等
3. **首次旅行保底**: 在 `TravelService` 中，对 `travelCount == 0` 的用户第一次旅行时强制触发一个简单事件，赠送一个道具或伙伴

**涉及文件**:
- `merchantSim-frontend/src/views/Tavern.vue` — 新增菜单项 + 调用 API
- `merchantSim-frontend/src/util/api.js` — 确认 `hirePartner` / `equip` 可用
- （可选）`merchant-backend/.../service/TravelService.java` — 首次旅行保底

---

### Bug #3: 事件文本 BUG

#### Bug 3a: 每次旅行都显示「首次抵达」

**根因**: 同 Bug #0 — `UserMapper.findUserById()` 不查询 `visited_cities`，所以 `user.getVisitedCities()` 始终为 `null`。`TravelService.travel()` 中 `if (visitedCities == null || ...)` 始终为 true。

**修复**: 随 Bug #0 一起修复 `UserMapper` 即可。

#### Bug 3b: 事件文本矛盾 — "有人要加入商队！你独自一人，"

**根因**: 事件模板 #13（路遇佣兵）、#16（山寺奇遇）、#18（富商招揽）、#20（旅人结伴）的描述模板以 `{partner_desc}` 结尾。在 `buildContextVars` 中，当玩家没有 guard 型伙伴时 `partner_desc` = `"你独自一人，"`。

旅行时 `travel()` 方法：
1. 先用 `buildContextVars` 设置 `partner_desc` = "你独自一人，"
2. 检查 `partner_chance` 公式 — 如果随机失败或槽位满 → `partnerDesc` 不变
3. 最终 `eventDesc.replace("{partner_desc}", partnerDesc)` → "遇到了一位武艺高强的旅人，对方表示愿意加入你的商队！你独自一人，"

**修复方案**:

在 `TravelService.travel()` 中，伙伴获取逻辑（约第 258-288 行）增加失败处理：

```java
// 伙伴获取
Object partnerChance = results.get("partner_chance");
boolean partnerAttempted = false;
if (partnerChance != null) {
    partnerAttempted = true;
    double chance = toDouble(partnerChance);
    if (random.nextDouble() < chance) {
        String acquiredPartner = tryAcquirePartner(userId);
        if (acquiredPartner != null) {
            partnerDesc = "幸运的是，" + acquiredPartner + "加入了你的商队！";
            bonusTriggers.add("获得伙伴: " + acquiredPartner + "!");
        } else {
            partnerDesc = "可惜你的商队已满，未能收留对方。";
        }
    } else {
        partnerDesc = "但对方最终婉拒了你的邀请。";
    }
}

// 如果模板提到了伙伴但没获得，清空 partner_desc 避免矛盾
if (partnerAttempted && partnerDesc.equals(vars.getOrDefault("partner_desc", "").toString())) {
    partnerDesc = "";
}
```

**涉及文件**: `merchant-backend/.../service/TravelService.java`

---

## 四、额外发现的 Bug

### Bug #4: 体力耗尽惩罚中 `tryLoseRandomItem` 触发频率过高

**位置**: `TravelService.java:317-332`

每次体力耗尽（`finalStamina <= 0`）都会丢失一个道具，但体力恢复逻辑允许体力归零即使只差 1 点。对于新玩家体力值低，这可能导致频繁丢道具。

**修复**: 将体力耗尽阈值从 `<= 0` 改为 `< 0`（即扣到负数才触发惩罚），或降低惩罚概率。

---

### Bug #5: `TravelService.getRoutes()` 没有设置 `toll_fee` 默认值

**位置**: `TravelService.java:98-103`

```java
public List<Map<String, Object>> getRoutes(Integer userId) {
    User user = userMapper.findUserById(userId);
    List<Map<String, Object>> routes = routeMapper.findRoutesFromCity(user.getCurrentCityId());
    return routes;
}
```

`RouteMapper.findRoutesFromCity` 返回的数据如果 `toll_fee` 为 null，前端 `Home.vue` 的 `rc-stats` 会显示 `NaN~NaN金`（`Math.round(undefined * 1.5)`）。

**修复**: 确保返回值中 `toll_fee` 序列化时有默认值 `0`，或前端做防御性处理。

---

### Bug #6: `MarketInfo.vue` 套利计算使用浮动前的原始 price

**位置**: `MarketInfo.vue:129-150`

套利机会计算使用的是 `g.buyPrice` 和 `og.sellPrice`，但这些是后端已经做完稀缺浮动+城市事件修正后的价格。如果某城市有事件让买入价翻倍，套利计算仍会显示「套利机会」但实际上买入价已经很高，利润可能为负。

**修复**: 确认价格已正确应用所有修正，或在套利计算中增加利润下限过滤。

---

### Bug #7: `AchievementToast` 的 `triggerAchievement` 只在 Trade Tab 上下文有效

**位置**: `App.vue` + `Home.vue`

`App.vue` 通过 `provide('triggerAchievement')` 提供全局成就通知，但 `AchievementToast` 组件在 `App.vue` 中。`Home.vue` 通过 `inject` 获取并调用。问题是：在 `MarketInfo.vue`（市场Tab）中购买成功后触发的成就检查使用了 `showToast` 而非 `triggerAchievement`，成就不会有弹窗动画。

**修复**: 统一所有页面使用 `inject('triggerAchievement')` 或让 `MarketInfo` 也注入该函数。

---

## 五、完整修复清单

| # | 严重度 | 类别 | 描述 | 涉及文件 |
|---|--------|------|------|---------|
| 0 | **阻断** | 数据持久化 | UserMapper 缺失 4 个字段，游戏进度全部丢失 | `UserMapper.java` |
| 1 | 高 | 市场UI | 市场购买弹窗不显示负重 | `CityGoodsPriceMapper.java` + `MarketInfo.vue` |
| 2 | 高 | 道具/伙伴 | 玩家无途径获取道具和伙伴 | `Tavern.vue` + `api.js` + (可选)`TravelService.java` |
| 3a | 高 | 事件 | 每次旅行都是「首次到达」 | 随 Bug #0 修复 |
| 3b | 高 | 事件 | 事件文本出现矛盾描述 | `TravelService.java` |
| 4 | 中 | 体力 | 体力耗尽惩罚过严 | `TravelService.java` |
| 5 | 低 | 路线UI | toll_fee 为 null 时显示 NaN | `TravelService.java` 或 `Home.vue` |
| 6 | 低 | 套利 | 套利计算可能未考虑事件修正 | `MarketInfo.vue` |
| 7 | 低 | 成就 | 非 Trade Tab 无成就弹窗动画 | `MarketInfo.vue` |

---

## 六、实施顺序

```
Step 1 — 先修 Bug #0（阻断级，影响其他所有 Bug 的验证）
  └── UserMapper.java: findUserById + updateUser 补全字段

Step 2 — 事件系统修复（Bug #3a 随 #0 修好，Bug #3b 单独处理）
  └── TravelService.java: partner_desc 矛盾文本修复

Step 3 — 市场体重显示 + 套利计算（Bug #1 + #6）
  └── CityGoodsPriceMapper.java + MarketInfo.vue

Step 4 — 道具/伙伴获取入口（Bug #2）
  └── Tavern.vue: 新增雇佣护卫 + 杂货铺选项

Step 5 — 体力惩罚优化（Bug #4）
  └── TravelService.java

Step 6 — 剩余轻微 Bug（#5 #7）
  └── Home.vue + MarketInfo.vue 小修

Step 7 — 全量回归验证
```

---

## 七、核心守则（重申）

- 所有金额计算使用 `BigDecimal`，禁止 `double`/`float`
- 用户认证一律从 `@RequestAttribute Integer userId` 提取
- 写操作必须 `@Transactional`
- 不信任前端传来的数据，后端做所有校验
