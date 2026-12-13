# 商旅模拟器 — 架构设计文档

> **用途**: 深入理解项目的架构决策、数据流、分层设计。适合需要做重大改动的 AI/开发者。

---

## 一、分层架构

```
┌─────────────────────────────────────────────────┐
│                   Frontend (Vue 3)               │
│  Views ← Components ← playerStore (reactive)    │
│    │         │              │                    │
│    └─────────┴──────────────┘                    │
│              │ Axios + X-User-Id Header          │
├──────────────┼──────────────────────────────────┤
│              ▼                                   │
│         Controller 层                            │
│  @RestController + @RequestMapping               │
│  解析参数 → 调用 Service → 返回 Result            │
│              │                                   │
│              ▼                                   │
│          Service 层                              │
│  @Service + @Transactional                       │
│  业务逻辑编排、校验、聚合计算                      │
│              │                                   │
│         ┌────┴────┐                              │
│         ▼         ▼                              │
│     Mapper 层   EffectCalculator                 │
│  (MyBatis-Plus  (SpEL 公式引擎)                  │
│   + 注解SQL)                                     │
│         │                                        │
│         ▼                                        │
│       MySQL 8.0                                  │
├──────────────────────────────────────────────────┤
│              Config / Task 层                     │
│  AuthInterceptor (X-User-Id 解析)                │
│  WebConfig (CORS + 拦截器注册 + 静态资源)         │
│  SupplyRegenTask (@Scheduled 供给恢复)            │
└──────────────────────────────────────────────────┘
```

---

## 二、数据流详解

### 2.1 旅行完整数据流

```
用户点击"出发"
  │
  ▼
Home.vue: handleTravel()
  │ POST /api/travel { routeId }   Header: X-User-Id
  ▼
TravelController.travel(userId, body)
  │ @RequestAttribute Integer userId  ← AuthInterceptor 注入
  ▼
TravelService.travel(userId, routeId)
  │
  ├─ 1. 查询: userMapper.findUserById(userId)
  ├─ 2. 查询: routeMapper.findById(routeId)
  ├─ 3. 聚合: playerStatService.aggregate(userId)
  │         ├─ userMapper.findUserById(userId)
  │         ├─ playerPartnerMapper.findByUserId(userId) → 聚合 guard/trade
  │         ├─ playerItemMapper.findByUserId(userId) → 聚合 cargo/quality/luck
  │         └─ playerGoodsMapper.findPlayerGoodsForEvent(userId) → 计算已用负重
  │
  ├─ 4. 校验: 体力 >= 消耗
  ├─ 5. 事件匹配: eventTemplateMapper.findAllMatchingEvents(dangerLevel, perception)
  ├─ 6. 运气加权: selectEventByLuck(candidates, effectiveLuck)
  ├─ 7. SpEL 执行: effectCalculator.calculate(event.effectFormula, contextVars)
  │         ├─ 构建变量: dangerRate, guardBonus, fragRate, goodsQty, luck...
  │         ├─ 解析 JSON → Map<String,String>
  │         └─ SpEL: parser.parseExpression(formula).getValue(context)
  │
  ├─ 8. 货物损失: 按fragility权重选商品 → 护卫/品质减免 → 扣减player_goods
  ├─ 9. 伙伴/道具获取: 按概率从PARTNER_POOL/ITEM_POOL随机
  ├─ 10. 结算: 金钱+体力变动 → userMapper.updateUser(user)
  └─ 11. 日志: travelLogMapper.insert(log)
  │
  ▼
返回 TravelLog → Controller → Result.success(log)
  │
  ▼
Home.vue: 接收 { success, data: travelLog }
  │ showEvent.value = travelLog → EventModal 弹窗
  │ await refreshStatus() → 重新获取 PlayerStatsDTO → syncFromServer
  │ await loadRoutes() → 新城市的路线列表
  │ await loadLogs() → 旅行日志刷新
```

### 2.2 购买数据流

```
用户点击商品"购买" → GoodsCard @buy
  │
  ▼
Shop.vue: showBuyDialog(goods)
  │ van-dialog 确认 → confirmBuy()
  │ POST /api/shop/buy { goodsId, quantity }
  ▼
ShopController.buy(userId, body)
  ▼
ShopService.buy(userId, goodsId, quantity)
  │
  ├─ 1. 查用户: userMapper.findUserById(userId)
  ├─ 2. 聚合: playerStatService.aggregate(userId)
  ├─ 3. 查物价: cityGoodsPriceMapper.findGoodsByCity(cityId) → 找目标商品
  ├─ 4. 校验资金: money >= buyPrice × quantity
  ├─ 5. 校验供给: supply >= quantity
  ├─ 6. 校验负重: usedCapacity + weight × quantity <= effectiveCarryingCapacity
  │
  ├─ 7. 扣钱: user.setMoney(...) → userMapper.updateUser(user)
  ├─ 8. 插/更新 player_goods:
  │     同城同商品 → 合并 quantity, 加权平均 boughtPrice
  │     新商品 → INSERT
  └─ 9. 减供给: cityGoodsPriceMapper.updateById(supply - quantity)
  │
  ▼
返回 Result.success("购买成功")
  │
  ▼
Shop.vue: showToast → refreshStatus() → 刷新商品列表
```

### 2.3 属性聚合数据流

```
任意需要玩家状态的接口
  │
  ▼
PlayerStatService.aggregate(userId)
  │
  ├─ m_user 基础值 (money, stamina, luck, charm, perception, carryingCapacity)
  ├─ player_partner 聚合:
  │   ├─ SUM(effect_value) WHERE effect_type='guard' → guardBonus
  │   └─ SUM(effect_value) WHERE effect_type='trade' → tradeBonus
  ├─ player_item 聚合:
  │   ├─ SUM(effect_value) WHERE effect_type='cargo' AND is_consumable=0 → cargoBonus
  │   ├─ SUM(effect_value) WHERE effect_type='quality' AND is_consumable=0 → qualityBonus
  │   └─ SUM(effect_value) WHERE effect_type='luck' AND is_consumable=0 → luckBonus
  ├─ 计算有效值:
  │   ├─ effectiveCarryingCapacity = carryingCapacity + cargoBonus
  │   ├─ effectiveCharm = charm + tradeBonus
  │   └─ effectiveLuck = luck + luckBonus
  ├─ 计算已用负重: Σ(player_goods.weight × quantity)
  ├─ 组装 BonusDetail[] (来源明细，用于前端展示)
  └─ 返回 PlayerStatsDTO
```

---

## 三、数据库设计决策

### 3.1 为什么用 city_goods_price 中间表而非存商品上?

**问题**: 如果每个商品的买入/卖出价写在 goods 表上，那么同一个商品在不同城市有不同的价格怎么办？

**决策**: 使用 city → city_goods_price ← goods 三表关联：
- goods 表只存商品基础信息(name, category, base_price, weight, fragility, legality)
- city_goods_price 存储每个城市×每个商品的买入价、卖出价、供给量
- 查询某城市商品: `SELECT ... FROM city_goods_price cgp JOIN goods g ON cgp.goods_id = g.id WHERE cgp.city_id = ?`

### 3.2 为什么不把伙伴/道具效果存进 m_user?

**问题**: 伙伴(护卫)+15%减免，道具(马车)+20负重，这些加成要不要冗余存进 m_user？

**决策**: m_user 只存基础值。有效值 = 基础值 + Σ(partner增益) + Σ(item增益)，每次通过 PlayerStatService 实时计算。

**理由**:
- 避免数据不一致 (伙伴被解雇时忘记回退)
- 增益来源可追溯 (前端 BonusDetail 显示"流浪佣兵 +0.15 护卫")
- 扩展性好 (新增增益类型只需改聚合SQL，不改表结构)

### 3.3 为什么用 SpEL 而非硬编码事件效果?

**问题**: 事件效果(山贼损失多少货物、捡到多少钱)是写在 Java 代码里还是存数据库?

**决策**: 事件效果公式存储在 event_template.effect_formula 字段中 (JSON)，运行时通过 Spring SpEL 解析执行。

**权衡**:
- 优点: 新增/修改事件只需改数据库，不需重新部署；公式可灵活引用任意上下文变量
- 风险: SpEL 表达式复杂度受限，复杂计算需要预定义变量；错误处理需要 fallback

### 3.4 为什么槽位不用数组/JSON字段?

**问题**: 伙伴 3 个、道具 10 格，为什么不用 JSON 字段存数组，而要用独立表+slot_index?

**决策**: 使用独立表 player_partner / player_item，每条记录一个槽位，通过 slot_index 标识位置。

**理由**:
- MySQL JSON 字段不擅长聚合查询 (SUM WHERE effect_type='guard')
- 独立表可以利用索引和外键
- slot_index 逻辑(找空槽位/替换指定槽位)在 SQL 和 Java 代码中都很直观

---

## 四、安全设计

### 4.1 认证机制

当前实现为**简化认证**：
- 登录成功后前端存储用户信息到 localStorage
- 后续请求通过 `X-User-Id` Header 传递用户ID
- `AuthInterceptor` 从 Header 提取 userId 注入 Request attribute
- Controller 通过 `@RequestAttribute Integer userId` 获取

**局限性**: 无 Token/Session 机制，用户可以伪造 X-User-Id。适合开发/演示阶段。

### 4.2 防作弊

- 注册时属性校验: `stamina + luck <= 20`
- 后端从不信任前端传来的城市ID/用户ID
- 金钱计算统一用 BigDecimal 防精度漏洞

---

## 五、扩展点与未来方向

### 5.1 预留但未实现

| 功能 | 相关文件 | 状态 |
|------|----------|------|
| 委托任务(Quest) | Quest.java | 表结构已定义，无实现 |
| 城市动态事件 | CityEvent.java | 表结构已定义，未接入 |
| 物价波动机制 | CityGoodsPrice.lastUpdated | 字段预留，无波动逻辑 |
| AI 生成事件 | — | spec.md 中提到但未采用 |

### 5.2 建议的架构升级方向

1. **认证升级**: JWT Token 替代 X-User-Id Header
2. **API 版本化**: `/api/v1/...` 路径前缀
3. **缓存层**: Redis 缓存城市物价 (减少重复的三表JOIN)
4. **WebSocket**: 旅行事件实时推送 (替代轮询)
5. **微服务拆分**: 用户服务/交易服务/事件服务 (当前 Spring Boot 单体)
