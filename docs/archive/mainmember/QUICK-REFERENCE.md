# 商旅模拟器 — AI 快速参考卡

> **用途**: AI/LLM 秒级理解项目，快速定位文件和建议切入点。详细内容见 `PROJECT-OVERVIEW.md`。

---

## 一句话总结

**古风贸易模拟 Web 游戏** — Spring Boot 3.4 + Vue 3 + MySQL，玩家在 5 座古城间倒卖商品，途中触发 SpEL 公式驱动的随机事件。

---

## 技术栈速记

```
后端: Spring Boot 3.4 | Java 17 | MyBatis-Plus 3.5.16 | MySQL 8.0 | SpEL
前端: Vue 3 | Vite 7 | Vant 4 | Axios | Vue Router 4
端口: 后端 :8081 | 前端 Vite 自动
数据库: merchant_sim
```

---

## 项目文件地图 (按修改频率)

### 🔥 高频修改区 (核心业务)

| 文件 | 作用 | 什么时候改 |
|------|------|-----------|
| `merchant-backend/.../service/TravelService.java` | 旅行核心:事件匹配+SpEL结算 | 改事件逻辑/旅行流程 |
| `merchant-backend/.../service/ShopService.java` | 买卖逻辑 | 改交易规则 |
| `merchant-backend/.../service/PlayerStatService.java` | 属性聚合计算 | 加新属性/改聚合公式 |
| `merchant-backend/.../service/EffectCalculator.java` | SpEL公式引擎 | 改公式执行方式 |
| `merchantSim-frontend/src/views/Home.vue` | 主游戏界面 | 改主界面布局/交互 |
| `merchantSim-frontend/src/store/playerStore.js` | 前端状态 | 加新状态字段 |

### 🟡 中频修改区 (数据/配置)

| 文件 | 作用 |
|------|------|
| `merchant-backend/.../domain/*.java` | 实体类 (17个) |
| `merchant-backend/.../mapper/*.java` | SQL 映射 (10个) |
| `merchant-backend/.../controller/*.java` | API 接口 (9个) |
| `merchant-backend/.../config/WebConfig.java` | CORS+拦截器+静态资源 |
| `merchantSim-frontend/src/util/api.js` | 所有API封装 |

### 🟢 低频修改区

| 文件 | 作用 |
|------|------|
| `merchant-backend/pom.xml` | Maven 依赖 |
| `merchant-backend/.../application.yml` | 数据库/端口/日志配置 |
| `merchantSim-frontend/src/router/index.js` | 路由表 |
| `merchantSim-frontend/src/main.js` | 应用入口 |

---

## 关键数字速查

| 项 | 值 |
|----|-----|
| 城市数 | 5 (洛阳/金陵/长安/敦煌/楼兰) |
| 商品种类 | 8-10 |
| 事件模板 | 12+ |
| 路线数 | ~10-15 |
| 伙伴槽位 | 3 |
| 道具格数 | 10 |
| 初始资金 | 1000 💰 |
| 初始体力 | 20 (注册时体+运≤20) |
| 体力消耗 | `1 + distance/200` |
| 旅馆费用 | 15/20/25/30 (按城市分级) |
| 供给恢复 | 每30分钟 +5% |
| 体力升级 | 每5次旅行 +2 (最多+10) |
| 正面事件基础概率 | 25% (每点运气+3%, 上限55%) |
| 魅力加成 | 卖出价 × (1 + 魅力 × 0.01) |
| 护卫减免 | 损失 × (1 - guardBonus) |

---

## API 速查

```
认证: 所有 /api/** 通过 Header X-User-Id 鉴权
响应: { success: bool, msg: string, data: any }

POST /api/users/login          # 登录
POST /api/users                # 注册(FormData含avatar)
GET  /api/users/{id}           # 查用户
GET  /api/users/rank           # 财富榜
GET  /api/shop                 # 当前城市商品
POST /api/shop/buy             # {goodsId, quantity}
POST /api/shop/sell            # {playerGoodsId, quantity}
GET  /api/shop/goods/my        # 我的商品
GET  /api/routes               # 当前城市路线
POST /api/travel               # {routeId}
GET  /api/travel/logs          # 旅行日志
GET  /api/game/status          # 聚合状态
POST /api/game/rest            # {type: "free"/"paid"}
GET  /api/market/overview      # 全市场物价
GET  /api/partner              # 伙伴列表
POST /api/partner/hire         # {...}
POST /api/partner/replace      # {slotIndex, ...}
POST /api/partner/dismiss      # {partnerId}
GET  /api/item                 # 道具列表
POST /api/item/use             # {itemId, quantity}
POST /api/item/discard         # {itemId, quantity}
POST /api/item/equip           # {itemType, itemName, ...}
GET  /api/achieve              # 成就+称号
```

---

## 核心设计模式

### 1. 动态属性聚合
```
有效值 = m_user.基础值 + Σ(伙伴增益) + Σ(道具增益)
→ PlayerStatService.aggregate(userId) → PlayerStatsDTO
→ 前端 syncFromServer(stats) → playerStore 响应式更新
```

### 2. 事件公式驱动
```
event_template.effect_formula (JSON/SpEL) 
→ EffectCalculator.calculate(formula, contextVars) 
→ Map<String, Object> results 
→ TravelService 应用结果到玩家状态
```

### 3. 前端状态管理
```
API返回 → playerStore 直接赋值 → 所有组件自动响应
localStorage 仅用于页面刷新恢复，不作跨组件通信
```

### 4. 槽位管理 (伙伴/道具)
```
伙伴: 1-3 槽位, 找空位INSERT或指定槽位替换
道具: 1-10 格, 消耗品堆叠quantity, 用完DELETE释放槽位
```

---

## 已知待办 (快速贡献入口)

| 优先级 | 事项 | 位置 |
|--------|------|------|
| 🔴 | `three_partners` / `five_items` 成就进度计算 | AchieveService.java:82-83 |
| 🔴 | 数据库可能缺少 achievement 表 | SQL迁移 |
| 🟡 | 委托任务(Quest)系统未实现 | 全栈新功能 |
| 🟡 | 城市动态事件(CityEvent)未接入 | 后端+前端 |
| 🟡 | 排行榜成就榜/旅行榜数据源 | Rank.vue + 后端 |
| 🟢 | 供给恢复的 max_supply 列可能未添加 | SQL DDL |

---

## 修改代码前必读

1. **金额用 BigDecimal**, 不要用 double/float
2. **写操作加 @Transactional**
3. **不信任前端传来的城市/用户ID** — 用 `@RequestAttribute Integer userId`
4. **新增属性** → 改 m_user 表 + User.java + UserMapper.xml + PlayerStatService + PlayerStatsDTO + playerStore
5. **新增事件** → 改 event_template 表 + effect_formula (SpEL表达式)
6. **新增商品** → 改 goods 表 + city_goods_price 表(每个城市一行)
