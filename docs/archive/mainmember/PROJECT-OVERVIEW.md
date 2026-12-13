# 旅行商人模拟器 (Travel Merchant Simulator) — 项目全景文档

> **文档用途**: 让 AI Chat / LLM 在无记忆状态下，读完本文即可完全理解项目结构、技术栈、业务逻辑，并能提出有效建议。
> **最后更新**: 2026-06-10

---

## 一、项目概述

### 1.1 这是什么？

一款**古风贸易模拟 Web 游戏**。玩家扮演旅行商人，在 5 座古城（洛阳、金陵、长安、敦煌、楼兰）之间穿梭，低买高卖商品，途中遭遇随机事件（山贼、暴雨、商机等），招募伙伴、收集道具、解锁成就，最终成为丝路大亨。

### 1.2 技术栈一览

| 层 | 技术 | 版本 |
|----|------|------|
| 后端框架 | Spring Boot | 3.4.0 |
| Java | JDK | 17 |
| ORM | MyBatis-Plus | 3.5.16 (boot3-starter) |
| 数据库 | MySQL | 8.0+ |
| 公式引擎 | Spring SpEL | (内置于 Spring) |
| 前端框架 | Vue 3 + Vite | 7.2.4 |
| UI 组件库 | Vant | 4.9.22 |
| HTTP 客户端 | Axios | 1.13.2 |
| 路由 | Vue Router | 4.6.3 |
| 构建工具 | Maven | (wrapper) |

### 1.3 项目目录结构

```
merchant/
├── merchant-backend/                    # Spring Boot 后端
│   ├── pom.xml                          # Maven 依赖配置
│   └── src/main/java/com/sim/merchant/
│       ├── MerchantApplication.java     # 启动类 (@EnableScheduling)
│       ├── config/
│       │   ├── AuthInterceptor.java     # 从 X-User-Id 头解析用户
│       │   └── WebConfig.java           # CORS + 拦截器 + 静态资源
│       ├── controller/
│       │   ├── Result.java              # 统一响应 {success, msg, data}
│       │   ├── UserController.java      # /api/users — 登录/注册/排行
│       │   ├── ShopController.java      # /api/shop — 购买/卖出
│       │   ├── TravelController.java    # /api — 路线/旅行/休息
│       │   ├── MarketController.java    # /api/market — 市场情报
│       │   ├── PartnerController.java   # /api/partner — 伙伴CRUD
│       │   ├── ItemController.java      # /api/item — 道具/使用/丢弃
│       │   ├── AchieveController.java   # /api/achieve — 成就查询
│       │   └── GameController.java      # @Deprecated — 旧接口已废弃
│       ├── service/
│       │   ├── UserService.java         # 登录/注册/头像上传
│       │   ├── ShopService.java         # 买卖逻辑+资金/负重/供给校验
│       │   ├── TravelService.java       # 旅行核心:事件匹配+SpEL计算+结算
│       │   ├── MarketService.java       # 全市场物价矩阵查询
│       │   ├── PartnerService.java      # 伙伴增删(3槽位)
│       │   ├── ItemService.java         # 道具使用/丢弃/装备(10格)
│       │   ├── AchieveService.java      # 成就检查+称号系统
│       │   ├── PlayerStatService.java   # 动态属性聚合计算
│       │   └── EffectCalculator.java    # SpEL 公式执行引擎
│       ├── domain/
│       │   ├── User.java                # 玩家实体 (17字段)
│       │   ├── Goods.java               # 商品基础信息
│       │   ├── City.java                # 城市
│       │   ├── Route.java               # 道路 (from→to, 距离/危险/路费)
│       │   ├── CityGoodsPrice.java      # 城市-商品物价关联
│       │   ├── EventTemplate.java       # 事件模板(SpEL公式+条件)
│       │   ├── TravelLog.java           # 旅行日志
│       │   ├── PlayerGoods.java         # 玩家持有商品
│       │   ├── PlayerPartner.java       # 玩家伙伴(槽位1-3)
│       │   ├── PlayerItem.java          # 玩家道具(槽位1-10)
│       │   ├── CityEvent.java           # 城市事件(预留)
│       │   ├── Achievement.java         # 成就定义
│       │   ├── PlayerAchievement.java   # 玩家成就进度
│       │   ├── Quest.java               # 委托任务(预留)
│       │   └── dto/
│       │       ├── PlayerStatsDTO.java  # 聚合属性传输对象
│       │       └── UserDTO.java         # (预留)
│       ├── mapper/
│       │   ├── UserMapper.java          # MyBatis注解式SQL
│       │   ├── RouteMapper.java         # extends BaseMapper<Route>
│       │   ├── CityGoodsPriceMapper.java# 三表JOIN查询+供给恢复
│       │   ├── EventTemplateMapper.java # 条件匹配查询
│       │   ├── TravelLogMapper.java     # 日志CRUD
│       │   ├── PlayerGoodsMapper.java   # extends BaseMapper
│       │   ├── PlayerPartnerMapper.java # 按槽位/用户查询
│       │   ├── PlayerItemMapper.java    # 按用户+聚合效果查询
│       │   ├── CityMapper.java          # extends BaseMapper
│       │   ├── AchievementMapper.java   # 成就CRUD
│       │   └── GoodsMapper.java         # extends BaseMapper
│       └── task/
│           └── SupplyRegenTask.java     # @Scheduled 每30分钟恢复供给
│
├── merchantSim-frontend/               # Vue 3 前端
│   ├── package.json                    # 依赖: vue3, vant4, axios, vue-router
│   ├── vite.config.js                  # Vite 配置(proxy /api → :8081)
│   └── src/
│       ├── main.js                     # 入口: createApp + Vant + Router
│       ├── App.vue                     # 根组件 <RouterView/>
│       ├── router/index.js             # 路由表(9条)+导航守卫
│       ├── store/playerStore.js        # 全局状态(reactive+localStorage)
│       ├── util/
│       │   ├── request.js              # axios 基础API(login/register/rank)
│       │   └── api.js                  # 全部业务API封装(shop/travel/partner/item等)
│       ├── views/
│       │   ├── Login.vue               # 登录页
│       │   ├── Register.vue            # 注册+初始属性分配
│       │   ├── Home.vue                # 主游戏界面(状态/路线/旅行/日志)
│       │   ├── Shop.vue                # 购物页(商品列表+购买弹窗)
│       │   ├── Inventory.vue           # 背包(商品+道具+伙伴三Tab)
│       │   ├── MarketInfo.vue          # 市场情报(全城物价矩阵+套利)
│       │   ├── Achievement.vue         # 成就页(分Tab展示)
│       │   ├── Profile.vue             # 个人档案+属性面板
│       │   └── Rank.vue                # 排行榜
│       └── components/
│           ├── EventModal.vue          # 旅行事件弹窗
│           ├── GoodsCard.vue           # 商品卡片(含价格等级/跨城比价)
│           ├── PartnerCard.vue         # 伙伴卡片(效果+解雇)
│           └── ItemSlot.vue            # 道具格子(使用/丢弃)
│
├── docs/superpowers/plans/             # 历史设计文档
│   ├── 2026-05-25-merchant-advanced-update.md
│   ├── 2026-06-01-merchant-audit-optimization-plan.md
│   ├── 2026-06-10-merchant-comprehensive-optimization-plan.md
│   └── 2026-06-10-merchant-deep-analysis.md
│
├── merchant_sim.sql                    # 数据库导出(m_user+travel_log)
├── uploads/                            # 用户头像上传目录
└── mainmember/                         # 本套文档
    ├── PROJECT-OVERVIEW.md             # ← 你正在读的文件
    ├── QUICK-REFERENCE.md              # 快速参考卡(AI速查)
    ├── ARCHITECTURE.md                 # 架构设计与关键决策
    ├── design-framework.md             # (旧)原始设计框架
    └── spec.md                         # (旧)原始规格说明书
```

---

## 二、数据库设计 (ER 与核心表)

### 2.1 实体关系图

```
m_user (玩家) ──1:N──► travel_log      (旅行日志)
m_user ──1:N──► player_goods           (持有商品, 替代旧 cargo_value)
m_user ──1:N──► player_partner         (伙伴, 最多3槽位, slot_index 1-3)
m_user ──1:N──► player_item            (道具, 最多10格, slot_index 1-10)
m_user ──1:N──► player_achievement     (成就进度)

city   ──1:N──► city_goods_price       (城市物价, 核心关联表)
goods  ──1:N──► city_goods_price       (同上)
city   ──1:N──► route (as from/to)     (城市间道路)

event_template — 独立表, 运行时按危险度+感知匹配
```

### 2.2 核心表字段速查

**m_user** (玩家):
`id, username, password, avatar, signature, money, stamina, max_stamina, luck, charm, perception, carrying_capacity, current_city_id, visited_cities, title, travel_count, max_stamina_bonus, create_time`

**city** (5座): `id, name, description, region`
- 洛阳(中原)、金陵(江南)、长安(中原)、敦煌(塞北)、楼兰(西域)

**goods** (8-10种): `id, name, category, base_price, weight, fragility, legality`
- 大米、丝绸、茶叶、香料、铁器、瓷器、玉石、药材

**city_goods_price** (核心关联, 约40-50行):
`id, city_id(FK), goods_id(FK), buy_price, sell_price, supply, last_updated`

**route** (约10-15条): `id, from_city_id, to_city_id, distance, danger_level, toll_fee`

**event_template** (12+个): `id, name, type(positive/negative/neutral), description_tpl, effect_formula(SpEL JSON), min_perception, route_danger_min, img_url_type`

**player_goods**: `id, user_id, goods_id, quantity, bought_at_city_id, bought_price`

**player_partner** (3槽位): `id, user_id, slot_index(1-3), partner_type, partner_name, effect_type(guard/heal/trade), effect_value, acquire_desc`

**player_item** (10格): `id, user_id, slot_index(1-10), item_type, item_name, effect_type(cargo/quality/heal/luck), effect_value, quantity, is_consumable(0/1)`

**travel_log**: `id, user_id, from_city_id, to_city_id, route_id, event_id, event_desc, img_url, profit, balance_snapshot, create_time`

**achievement** + **player_achievement**: 成就定义和玩家进度

---

## 三、核心业务逻辑

### 3.1 动态属性聚合 (PlayerStatService)

**原则**: `m_user` 仅存基础值。有效值 = 基础值 + 伙伴加成 + 道具加成，实时计算。

| 有效属性 | 计算公式 |
|----------|----------|
| 有效负重 | `m_user.carrying_capacity + Σ(item.effect_value WHERE effect_type='cargo')` |
| 有效魅力 | `m_user.charm + Σ(partner.effect_value WHERE effect_type='trade')` |
| 有效运气 | `m_user.luck + Σ(item.effect_value WHERE effect_type='luck' AND is_consumable=0)` |
| 有效感知 | `m_user.perception` (暂无可增益源) |
| 护卫系数 | `Σ(partner.effect_value WHERE effect_type='guard')` |
| 品质保护 | `Σ(item.effect_value WHERE effect_type='quality')` |

### 3.2 购物逻辑 (ShopService)

**购买校验链**:
1. `money >= buy_price × quantity`
2. `Σ(当前持有商品重量) + 新商品重量 × quantity <= 有效负重`
3. `supply >= quantity` (该城该商品库存足够)

**购买事务**: 扣钱 → 插/更新 player_goods(同城同商品合并,加权平均买入价) → 减 city_goods_price.supply

**卖出**: 卖出价 = `sell_price × quantity × (1 + 有效魅力 × 0.01)`。盈利用绿字，亏损用红字。

**价格等级标签**: 对比该商品在所有城市的平均买入价 → cheap(<90%均) / normal / expensive(>110%均)

**跨城比价**: 购买时显示该商品在其他城市能卖的最高价。

### 3.3 旅行核心流程 (TravelService.travel)

```
1. 校验体力 >= 路线消耗 (1 + distance/200)
2. 扣体力 + 路费 (toll_fee)
3. 首次到达城市 → 记录 visited_cities + 城市介绍
4. 事件匹配:
   - 从 event_template 筛选: route_danger_min <= danger_level AND min_perception <= perception
   - 运气加权随机选类型:
     正面概率 = 25% + (luck-5)×3%  (上限55%)
     负面概率 = 40% - (luck-5)×3%  (下限5%)
     中性概率 = 35%
   - 在选中类型的候选池中随机选一个事件
5. SpEL 执行:
   - 构建上下文变量: dangerRate, guardBonus, fragRate, goodsQty, luck, perception 等
   - EffectCalculator 解析 effect_formula JSON 并通过 SpEL 计算
   - 返回结果: loss_qty, money_gain, money_loss, stamina_cost, partner_chance, item_chance 等
6. 货物损失处理:
   - 按 fragility 权重随机选中商品
   - 护卫减免: loss × (1 - guardBonus) 
   - 品质保护: 再减免 qualityBonus%
   - 扣减 player_goods.quantity, 数量归零则删除
7. 伙伴/道具获取: 按概率随机从预定义池获取
8. 体力升级: 每旅行5次, 体力上限+2 (上限+10)
9. 切换城市: current_city_id = route.to_city_id
10. 结算写入: 更新 m_user → INSERT travel_log
```

### 3.4 SpEL 公式引擎 (EffectCalculator)

事件效果不在代码中硬编码，而是存在 `event_template.effect_formula` 字段中(JSON格式)：

```json
{
  "loss_qty": "goodsQty * dangerRate * (1 - guardBonus) * fragRate",
  "money_gain": "tollFee * 2 * luck / 10",
  "stamina_cost": "1 + dangerLevel / 30",
  "partner_chance": "0.15 * luck / 10",
  "item_chance": "0.20 * luck / 10"
}
```

`EffectCalculator` 用 Spring SpEL 解析这些表达式，注入运行时变量后计算结果。

### 3.5 供给恢复定时任务

`SupplyRegenTask` 每 30 分钟执行一次:
```sql
UPDATE city_goods_price 
SET supply = LEAST(max_supply, supply + CEIL(max_supply * 0.05)) 
WHERE supply < max_supply
```

### 3.6 成就系统

触发类型: `first_money`(资产>2000), `rich_10k`, `rich_50k`, `visit_2`(访问2城), `visit_all`(全5城), `reach_dunhuang`, `reach_loulan`, `travel_count`

称号升级: <5成就→行脚商人, ≥5→商会掌柜, ≥10→丝路大亨, ≥100000金币→商界巨擘, ≥15成就→传奇商旅

---

## 四、API 接口全景

### 4.1 认证机制

所有需要登录的接口通过 HTTP Header `X-User-Id` 传递用户ID。`AuthInterceptor` 拦截 `/api/**` 路径，从请求头提取 userId 并注入 `request.setAttribute("userId", ...)`。Controller 通过 `@RequestAttribute Integer userId` 获取。

### 4.2 接口清单

| 方法 | 路径 | Controller | 说明 |
|------|------|-----------|------|
| POST | `/api/users/login` | UserController | 登录 |
| POST | `/api/users` | UserController | 注册(含头像上传) |
| GET | `/api/users/{id}` | UserController | 查用户 |
| PUT | `/api/users` | UserController | 更新用户信息 |
| POST | `/api/users/{id}/avatar` | UserController | 上传头像 |
| GET | `/api/users/rank` | UserController | 财富排行榜 |
| GET | `/api/shop` | ShopController | 当前城市商品列表 |
| POST | `/api/shop/buy` | ShopController | 购买 `{goodsId, quantity}` |
| POST | `/api/shop/sell` | ShopController | 卖出 `{playerGoodsId, quantity}` |
| GET | `/api/shop/goods/my` | ShopController | 我的商品(含当前城卖出价) |
| GET | `/api/routes` | TravelController | 当前城市出发路线 |
| POST | `/api/travel` | TravelController | 执行旅行 `{routeId}` |
| GET | `/api/travel/logs` | TravelController | 旅行日志 |
| GET | `/api/game/status` | TravelController | 聚合状态(PlayerStatsDTO) |
| POST | `/api/game/rest` | TravelController | 休息(旅馆/露宿) |
| GET | `/api/market/overview` | MarketController | 全市场物价矩阵 |
| GET | `/api/partner` | PartnerController | 伙伴列表 |
| POST | `/api/partner/hire` | PartnerController | 雇佣伙伴 |
| POST | `/api/partner/replace` | PartnerController | 替换槽位 |
| POST | `/api/partner/dismiss` | PartnerController | 解雇 |
| GET | `/api/item` | ItemController | 道具列表 |
| POST | `/api/item/use` | ItemController | 使用消耗品 |
| POST | `/api/item/discard` | ItemController | 丢弃道具 |
| POST | `/api/item/equip` | ItemController | 装备道具 |
| GET | `/api/achieve` | AchieveController | 成就列表+进度 |

### 4.3 统一响应格式

```json
{
  "success": true/false,
  "msg": "操作成功" / "错误信息",
  "data": { ... }
}
```

---

## 五、前端架构

### 5.1 路由表

| 路径 | 组件 | 认证 | 说明 |
|------|------|------|------|
| `/` | — | — | → 重定向到 /login |
| `/login` | Login.vue | 否 | 登录 |
| `/register` | Register.vue | 否 | 注册+初始属性分配 |
| `/home` | Home.vue | 是 | **主界面**(状态/路线/旅行) |
| `/shop` | Shop.vue | 是 | 购物 |
| `/inventory` | Inventory.vue | 是 | 背包(商品+道具+伙伴三Tab) |
| `/market` | MarketInfo.vue | 是 | 市场情报 |
| `/achievement` | Achievement.vue | 是 | 成就 |
| `/profile` | Profile.vue | 否 | 个人档案 |
| `/rank` | Rank.vue | 否 | 排行榜 |

### 5.2 状态管理

使用 Vue 3 `reactive()` 创建全局单例 store (`playerStore.js`)，配合 `localStorage` 做持久化。

**关键设计**:
- API 返回后直接写入 `playerStore`，所有页面自动响应
- 不引入 Pinia/Vuex
- `localStorage` 仅用于页面刷新恢复，不作跨组件通信
- `syncFromServer(stats)` 方法将后端 `PlayerStatsDTO` 同步到 store

### 5.3 前端组件树

```
App.vue
└── <RouterView>
    ├── Login.vue
    ├── Register.vue
    ├── Home.vue
    │   ├── van-nav-bar (城市名/金钱/导航)
    │   ├── 状态栏 (体力进度条/属性行)
    │   ├── 休息按钮 (旅馆/露宿)
    │   ├── 快捷入口 (进货/背包/市场/成就)
    │   ├── 路线选择 (van-radio-group)
    │   ├── 出发按钮
    │   ├── EventModal (事件弹窗)
    │   └── 旅行日志列表
    ├── Shop.vue
    │   ├── GoodsCard[] (商品卡片)
    │   └── van-dialog (购买确认弹窗)
    ├── Inventory.vue
    │   ├── van-tabs (商品/道具/伙伴)
    │   │   ├── 商品Tab: 货物行+卖出弹窗
    │   │   ├── 道具Tab: ItemSlot[] 
    │   │   └── 伙伴Tab: PartnerCard[]
    │   └── van-dialog (卖出确认弹窗)
    ├── MarketInfo.vue (城市Tab+价格表+套利机会)
    ├── Achievement.vue (称号横幅+分类筛选+成就列表)
    ├── Profile.vue (头像/属性/退出)
    └── Rank.vue (三榜切换)
```

---

## 六、关键设计决策与约束

### 6.1 必须遵守的规则

1. **不信任前端传来的状态**: 城市/用户身份一律从后端获取（`@RequestAttribute Integer userId`）
2. **金额统一 BigDecimal**: 所有涉及金钱的计算使用 `BigDecimal`，禁止 `double`/`float`
3. **写操作加事务**: 交易/旅行等涉及多表变更的方法必须 `@Transactional`
4. **属性动态聚合**: 有效值 = 基础值 + 伙伴/道具增益，每次查询实时计算，不存冗余字段
5. **物价独立于商品**: 物价存在 `city_goods_price` 中间表中，每个城市独立
6. **事件模板驱动**: 事件效果用 SpEL 公式存储，不在代码中硬编码

### 6.2 数值平衡

| 参数 | 值 |
|------|-----|
| 初始资金 | 1000 💰 |
| 初始体力上限 | 20 (注册时体+运≤20) |
| 初始运气 | 5 (范围1-19) |
| 初始魅力/感知 | 5 |
| 初始负重 | 100 |
| 体力升级 | 每5次旅行 +2上限 (最多+10) |
| 伙伴槽位 | 3 个 |
| 道具格数 | 10 格 |
| 供给恢复 | 每30分钟恢复 max_supply × 5% |

### 6.3 已废弃/预留

- **GameController**: 完全废弃，所有功能已迁移至新 Controller
- **cargo_value**: m_user 表中该字段已由 player_goods 替代
- **Quest.java**: 委托任务系统，表结构已定义但未实现
- **CityEvent.java**: 城市动态事件，表结构已定义但未实现

---

## 七、当前已知问题与待办

### 已发现的待优化项 (来自 2026-06-10 优化计划)

**第一期 — 信息透明化**:
- [ ] 购买页显示跨城价差和负重明细 ✅ 已部分实施
- [ ] 背包页盈亏可视化 ✅ 已实施
- [ ] 伙伴/道具效果来源全链路可见 ✅ 已实施(BonusDetail)
- [ ] 体力不足以出发时主动引导休息 ✅ 已实施

**第二期 — 经济活力**:
- [ ] 供给恢复机制 ✅ 已实施(SupplyRegenTask)
- [ ] 价格动态浮动 ✅ 已实施(calcFluctuatedPrice)
- [ ] 城市事件(丰收/灾害/节日) — 表已建但未接入
- [ ] max_supply 列迁移 — SupplyRegenTask 中有容错

**第三期 — RPG深度**:
- [ ] 成就系统完善 ✅ 已实施
- [ ] 委托任务系统 — Quest 表已建但未实现
- [ ] 城市发现图文 — 首次到达描述已实施
- [ ] three_partners / five_items 成就进度计算 — TODO

### 技术债务

1. `AchieveService.calcProgress` 中 `three_partners` 和 `five_items` 两个成就的进度计算标记为 TODO
2. `SupplyRegenTask` 对 `max_supply` 列不存在有容错处理(吞异常)，说明该列可能尚未在数据库中添加
3. 前端 `Rank.vue` 的"成就榜"和"旅行榜"目前复用财富榜数据
4. 数据库可能缺少 `achievement` 和 `player_achievement` 表（AchieveService 对此有 try-catch 容错）

---

## 八、如何运行

### 后端
```bash
cd merchant-backend
# 确保 MySQL 运行, 数据库 merchant_sim 已创建
# 修改 application.yml 中的数据库连接信息
./mvnw spring-boot:run    # 端口 8081
```

### 前端
```bash
cd merchantSim-frontend
npm install
npm run dev               # Vite 开发服务器, proxy /api → :8081
```

### 数据库
```bash
# 导入基础数据
mysql -u root -p merchant_sim < merchant_sim.sql
# 还需要执行城市、商品、物价、路线、事件模板的初始化SQL (见 data-init.sql)
```

---

## 九、给 AI 的建议入口

当阅读本文档后，你可以从以下角度提出建议：

1. **架构层面**: 分层是否合理、耦合度、可扩展性
2. **业务层面**: 玩法平衡性、新功能创意
3. **代码层面**: 重复代码、性能优化、安全漏洞
4. **数据层面**: 表设计、索引、查询优化
5. **前端层面**: 用户体验、组件复用、状态管理
6. **未完成功能**: Quest 委托系统、CityEvent 动态事件、成就完善
