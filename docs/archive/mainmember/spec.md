# 商旅模拟器 — 进阶更新规格说明书 (SPEC)

> 版本: v1.0  
> 日期: 2026-05-25  
> 状态: 已确认，待实施

---

## 一、更新概述

### 1.1 更新目标

在现有旅行商人模拟器基础上进行大规模玩法扩展：

1. **购物商品系统** — 多城市物价驱动的贸易玩法
2. **随机事件系统重做** — 事件模板库 + 动态公式计算
3. **角色系统扩展** — 新属性、伙伴槽位、道具背包

### 1.2 技术栈

| 层 | 技术 |
|----|------|
| 后端框架 | Spring Boot 3.4.0 |
| ORM | MyBatis-Plus（从 MyBatis 升级） |
| 数据库 | MySQL 8.0+ |
| 公式引擎 | Spring SpEL (Spring Expression Language) |
| 前端框架 | Vue 3 + Vite |
| UI 组件库 | Vant 4 |
| HTTP 客户端 | Axios |

### 1.3 实施策略

**方案：全量重写。** 废弃 `GameController` 中硬编码的城市/事件逻辑，全部由新表驱动。旧数据清空，预留 migration SQL。

### 1.4 核心设计原则

- 物价不由商品表直接存储，通过城市-商品中间关联表管理
- 事件内容手写模板，事件数值由当前状态通过 SpEL 动态计算
- **永远不信任前端传来的状态** — 城市/用户身份一律从后端 Session 中获取
- 涉及金钱统一使用 `BigDecimal`
- 伙伴/道具属性**动态聚合计算**，不写死进 `m_user` 表
- 所有交易/旅行操作必须挂 `@Transactional`

---

## 二、数据库设计

### 2.1 现有表修改

#### `m_user` — 玩家表

| 字段 | 类型 | 默认值 | 操作 | 说明 |
|------|------|--------|------|------|
| id | INT PK | AUTO_INCREMENT | 保留 | - |
| username | VARCHAR(255) | - | 保留 | 唯一 |
| password | VARCHAR(255) | - | 保留 | - |
| avatar | VARCHAR(255) | NULL | 保留 | 头像 URL |
| signature | VARCHAR(255) | '这个人很懒...' | 保留 | 个性签名 |
| money | DECIMAL(10,2) | 1000.00 | 保留 | 财富 |
| stamina | INT | 10 | 保留 | 当前体力 |
| max_stamina | INT | 10 | 保留 | 体力上限 |
| luck | INT | 5 | 保留 | 运气值 |
| current_city_id | INT FK→city | NULL | **修改** | 替代原 current_city VARCHAR |
| charm | INT | 5 | **新增** | 魅力，影响交易价格 |
| perception | INT | 5 | **新增** | 感知，影响事件触发概率 |
| carrying_capacity | DECIMAL(10,2) | 100.00 | **新增** | 基础负重上限（仅限制贸易商品） |
| cargo_value | DECIMAL(10,2) | 0.00 | **废弃** | 由 player_goods 表替代 |
| create_time | DATETIME | CURRENT_TIMESTAMP | 保留 | - |

#### `travel_log` — 旅行日志表

| 字段 | 类型 | 操作 | 说明 |
|------|------|------|------|
| id | INT PK | 保留 | - |
| user_id | INT FK | 保留 | - |
| from_city_id | INT | **新增** | 出发城市 |
| to_city_id | INT | **新增** | 目的城市 |
| route_id | INT | **新增** | 所走路线 |
| event_id | INT | **新增** | 触发的事件模板 ID（可为 NULL） |
| event_desc | TEXT | 保留 | 渲染后的事件描述 |
| img_url | VARCHAR(255) | 保留 | 配图 |
| profit | DECIMAL(10,2) | 保留 | 盈亏 |
| balance_snapshot | DECIMAL(10,2) | 保留 | 余额快照 |
| create_time | DATETIME | 保留 | - |

### 2.2 新增表

#### `city` — 城市表

| 字段 | 类型 | 说明 |
|------|------|------|
| id | INT PK AUTO_INCREMENT | - |
| name | VARCHAR(50) | 城市名称 |
| description | TEXT | 城市描述 |
| region | VARCHAR(50) | 所属区域（中原/江南/塞北/西域） |

**初始城市（5 个）**：洛阳（中原）、金陵（江南）、长安（中原）、敦煌（塞北）、楼兰（西域）

#### `goods` — 商品基础信息表

| 字段 | 类型 | 说明 |
|------|------|------|
| id | INT PK AUTO_INCREMENT | - |
| name | VARCHAR(100) | 商品名称 |
| category | VARCHAR(50) | 分类（粮食/布匹/香料/武器/瓷器） |
| base_price | DECIMAL(10,2) | 基准参考价（仅用于对比） |
| weight | DECIMAL(8,2) | 单件重量 |
| fragility | INT(0-100) | 易损系数 |
| legality | INT(0-100) | 合法系数 |

**初始商品（8-10 种）**：大米、丝绸、茶叶、香料、铁器、瓷器、玉石、药材

#### `city_goods_price` — 城市物价关联表（核心）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | INT PK AUTO_INCREMENT | - |
| city_id | INT FK→city | 城市 |
| goods_id | INT FK→goods | 商品 |
| buy_price | DECIMAL(10,2) | 该城买入价（玩家买入） |
| sell_price | DECIMAL(10,2) | 该城卖出价（玩家卖出） |
| supply | INT | 当前供给量 |
| last_updated | TIMESTAMP | 最后更新时间（预留物价波动） |

> **关联查询**: `city` JOIN `city_goods_price` JOIN `goods` — 查询某城市所有可交易商品  
> **关联插入**: 初始化城市时批量写入该城市所有商品的物价记录  
> **区域偏好**: 中原粮贱、江南丝贱、西域香料贱 — 写入时按 `base_price` 乘以区域系数

#### `route` — 城市道路表

| 字段 | 类型 | 说明 |
|------|------|------|
| id | INT PK AUTO_INCREMENT | - |
| from_city_id | INT FK→city | 出发城市 |
| to_city_id | INT FK→city | 到达城市 |
| distance | INT | 距离（影响体力消耗） |
| danger_level | INT(0-100) | 道路危险度 |
| toll_fee | DECIMAL(10,2) | 基础路费 |

#### `event_template` — 事件模板表

| 字段 | 类型 | 说明 |
|------|------|------|
| id | INT PK AUTO_INCREMENT | - |
| name | VARCHAR(100) | 事件名称 |
| type | ENUM('positive','negative','neutral') | 事件类型 |
| description_tpl | VARCHAR(500) | 描述模板，如 `在{road_desc}遭遇{event_name}！` |
| effect_formula | TEXT | SpEL 公式 JSON，如 `{"loss_qty": "goodsQty * dangerRate * (1 - guardBonus) * fragRate"}` |
| min_perception | INT DEFAULT 0 | 触发所需最低感知 |
| route_danger_min | INT DEFAULT 0 | 触发所需最低道路危险度 |
| img_url_type | ENUM('random','grayscale','fixed') | 配图策略 |

> **动态计算**: 模板仅存公式，实际数值在触发时由 `EffectCalculator`（SpEL）注入当前状态变量计算

#### `player_goods` — 玩家持有商品表

| 字段 | 类型 | 说明 |
|------|------|------|
| id | INT PK AUTO_INCREMENT | - |
| user_id | INT FK→m_user | 玩家 |
| goods_id | INT FK→goods | 商品 |
| quantity | INT | 持有数量 |
| bought_at_city_id | INT FK→city | 购入城市 |
| bought_price | DECIMAL(10,2) | 购入单价 |

> **关联插入**: 购买时写入，关联 user + goods + city  
> **负重计算**: `Σ(player_goods.quantity × goods.weight) <= 有效负重(carrying_capacity + 道具增益)`

#### `player_partner` — 玩家伙伴表（3 槽位硬限制）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | INT PK AUTO_INCREMENT | - |
| user_id | INT FK→m_user | 玩家 |
| slot_index | TINYINT(1-3) | 槽位编号 |
| partner_type | VARCHAR(50) | 伙伴类型（mercenary/village_girl/old_merchant） |
| partner_name | VARCHAR(100) | 伙伴名称 |
| effect_type | VARCHAR(50) | 效果类型（guard/heal/trade） |
| effect_value | DECIMAL(8,2) | 效果数值 |
| acquire_desc | VARCHAR(255) | 获取途径描述 |

> **槽位逻辑**: 获取伙伴时找空 slot_index INSERT 或指定 slot_index UPDATE 替换  
> **动态聚合**: `有效魅力 = m_user.charm + Σ(player_partner WHERE effect_type='trade'.effect_value)`

#### `player_item` — 玩家道具表（10 格硬限制）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | INT PK AUTO_INCREMENT | - |
| user_id | INT FK→m_user | 玩家 |
| slot_index | TINYINT(1-10) | 槽位编号 |
| item_type | VARCHAR(50) | 道具类型（cart/storage_box/medicine/lucky_charm） |
| item_name | VARCHAR(100) | 道具名称 |
| effect_type | VARCHAR(50) | 效果类型（cargo/quality/heal/luck） |
| effect_value | DECIMAL(8,2) | 效果数值 |
| quantity | INT | 堆叠数量 |
| is_consumable | TINYINT(1) | 0=装备型, 1=消耗型 |

> **不计算在 carrying_capacity 内** — 两套系统边界清晰  
> **堆叠逻辑**: 同类型消耗品 INSERT 时叠加 quantity；装备型每格独立  
> **使用逻辑**: `UPDATE quantity = quantity - N` → 结算后 `quantity <= 0` 则 `DELETE` 释放槽位  
> **动态聚合**: `有效负重 = m_user.carrying_capacity + Σ(player_item WHERE effect_type='cargo'.effect_value)`

### 2.3 ER 关系总览

```
m_user ──1:N──► travel_log
m_user ──1:N──► player_goods
m_user ──1:N──► player_partner (slot_index 1-3)
m_user ──1:N──► player_item    (slot_index 1-10)

city   ──1:N──► city_goods_price
goods  ──1:N──► city_goods_price
city   ──1:N──► route (as from / to)

event_template — 独立表，运行时按 route 状态匹配触发
```

---

## 三、API 接口设计

### 3.1 安全原则

- 所有涉及城市/用户身份的接口，**不从前端传参**，一律从后端 Session/Token 中获取
- 财富计算统一使用 `BigDecimal`
- 所有写操作（交易/旅行）必须 `@Transactional`

### 3.2 商品与购物

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/shop` | GET | 查询当前城市可购商品列表（city→city_goods_price→goods 三表 JOIN） |
| `/api/shop/buy` | POST | 购买商品（body: goods_id, quantity）— 事务：扣钱+插player_goods+减supply |
| `/api/shop/sell` | POST | 卖出商品（body: player_goods_id, quantity）— 事务：加钱+减/删player_goods+增supply |
| `/api/goods/my` | GET | 查看玩家持有商品（JOIN goods + 当前城市卖出价对比） |

**购买校验**:
1. `money >= buy_price × quantity`
2. `Σ(player_goods.weight × qty) + new_goods.weight × qty <= 有效负重`
3. `city_goods_price.supply >= quantity`

**卖出价格公式** (BigDecimal):
```
卖出总价 = sell_price × quantity × (1 + 有效魅力 × 0.01)
盈亏 = 卖出总价 - bought_price × quantity
```

### 3.3 旅行与事件

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/routes` | GET | 查询从当前城市出发的所有路线 |
| `/api/travel` | POST | 执行旅行（body: route_id）— @Transactional 全流程 |
| `/api/travel/logs` | GET | 当前用户旅行日志（user_id 从 Session 取） |

**`/api/travel` 核心流程**:
```
1. 校验体力 >= 路线消耗（distance 相关）
2. 扣减体力
3. 从 event_template 筛选匹配事件（route.danger_level >= route_danger_min, player.perception >= min_perception）
4. 随机抽取一个事件（考虑 luck 修正正负面概率）
5. 目标选中: 若事件涉及货物损失，按 fragility 权重随机选中具体商品
6. SpEL 执行: 构建上下文 Map 注入变量，解析 effect_formula
   - 变量: dangerRate, guardBonus, fragRate, goodsQty, priceDiff 等
7. 应用结果: 商品数量变动/金钱变动/体力变动
   - 约束: loss_qty <= 实际持有量
8. 切换 city: m_user.current_city_id = route.to_city_id
9. 消耗型道具结算（幸运符等一次性效果在旅行结算后清除）
10. 记录 travel_log
```

### 3.4 角色与伙伴

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/partner` | GET | 查看伙伴阵容（按 slot_index 排序） |
| `/api/partner/hire` | POST | 获取伙伴（body: partner_type, slot_index?）自动找空位 |
| `/api/partner/replace` | POST | 替换指定槽位（body: slot_index, partner_type） |
| `/api/partner/dismiss` | POST | 解雇伙伴（body: slot_index 或 partner_id） |

### 3.5 道具

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/item` | GET | 查看背包道具（按 slot_index 排序） |
| `/api/item/use` | POST | 使用消耗品（body: item_id, quantity） |
| `/api/item/discard` | POST | 丢弃道具（body: item_id, quantity）— 释放槽位 |
| `/api/item/equip` | POST | 装备道具到空槽位 |

### 3.6 用户与通用（保留）

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/users/login` | POST | 登录 |
| `/api/users` | POST | 注册 |
| `/api/users/{id}` | GET | 用户信息 |
| `/api/users` | PUT | 更新用户 |
| `/api/users/{id}/avatar` | POST | 上传头像 |
| `/api/users/rank` | GET | 排行榜 |
| `/api/game/rest` | POST | 休息恢复体力 |

---

## 四、动态属性聚合计算

### 4.1 原则

`m_user` 表只存**基础值**，有效值 = 基础值 + 装备/伙伴增益，每次查询时实时计算。

### 4.2 聚合公式

| 有效属性 | 计算公式 |
|----------|----------|
| 有效负重 | `m_user.carrying_capacity + Σ(player_item WHERE effect_type='cargo'.effect_value)` |
| 有效魅力 | `m_user.charm + Σ(player_partner WHERE effect_type='trade'.effect_value)` |
| 有效运气 | `m_user.luck + Σ(player_item WHERE effect_type='luck' AND is_consumable=0.effect_value)` |
| 有效感知 | `m_user.perception`（暂无可增益来源，预留聚合接口） |
| 护卫系数 | `Σ(player_partner WHERE effect_type='guard'.effect_value)` — 用于事件损失计算 |

### 4.3 实现方式

后端提供 `PlayerStatService.aggregate(userId)` 方法，返回聚合后的 `PlayerStats` DTO，前端展示和所有校验均使用聚合值。

### 4.4 前端状态管理

使用 Vue 3 原生 `reactive()` 创建全局单例 store，辅以 `localStorage` 做持久化：

```js
// src/store/playerStore.js
import { reactive, watch } from 'vue'

const state = reactive({
  money: 1000,
  stamina: 10,
  maxStamina: 10,
  luck: 5,
  charm: 5,
  perception: 5,
  carryingCapacity: 100,
  currentCityId: null,
  currentCityName: '',
  partners: [],    // 伙伴数组 (最多3)
  items: [],       // 道具数组 (最多10个槽位)
  goods: [],       // 持有商品
})

// 页面刷新恢复状态
const saved = localStorage.getItem('playerState')
if (saved) Object.assign(state, JSON.parse(saved))

// 自动持久化
watch(() => ({ ...state }), (val) => {
  localStorage.setItem('playerState', JSON.stringify(val))
}, { deep: true })

export const playerStore = state
```

**原则**：
- API 请求返回后直接写入 `playerStore`，所有页面自动响应
- 不复用 localStorage 作跨组件通信，localStorage 仅用于页面刷新恢复
- 不引入 Pinia/Vuex，不通过 props 跨路由传递玩家状态

---

## 五、前端规划

### 5.1 路由表

| 路径 | 页面 | 说明 |
|------|------|------|
| `/login` | Login.vue | 登录（基本不变） |
| `/register` | Register.vue | 注册（基本不变） |
| `/home` | Home.vue | **大改** — 主游戏界面 |
| `/shop` | Shop.vue | **新增** — 购物页 |
| `/inventory` | Inventory.vue | **新增** — 背包+交易合并 |
| `/profile` | Profile.vue | **扩展** — 角色面板 |
| `/rank` | Rank.vue | 排行榜（不变） |

### 5.2 页面详情

**Home.vue（大改）**:
- 当前城市信息卡片（名称、区域、描述）
- 玩家状态栏（金钱/体力/运气/魅力/负重比）
- 目的地选择器 → 路线展示（距离/危险度/路费）
- 出发按钮 → 旅行动画 → EventModal 弹窗
- 持有商品快览（前 3 条 + "查看全部"入口）

**Shop.vue（新增）**:
- 商品卡片列表（名称/分类/买入价/负重/供给量）
- 数量步进器
- 购买确认弹窗（显示总价、剩余负重、剩余资金）

**Inventory.vue（新增，合并原 Trade.vue）**:
- 贸易商品 Tab — 持有商品列表，显示购入价 vs 当前城市卖出价（绿盈红亏）
  - 在城市内：点商品弹出卖出确认 + 数量选择
  - 在旅途中：卖出按钮置灰/隐藏
- 道具 Tab — 10 格网格，点击使用（消耗型）/ 查看详情
- 伙伴 Tab — 3 张卡片（或空槽位 + 号）

**Profile.vue（扩展）**:
- 基础属性面板（魅力/感知/负重 — 显示基础值 + 增益后有效值）
- 伙伴阵容展示（3 槽位卡片）
- 道具背包快览

### 5.3 通用组件

| 组件 | 用途 |
|------|------|
| EventModal | 旅行事件弹窗 — 事件描述 + 结果数值动画 |
| PartnerCard | 伙伴卡片 — 名称/效果描述/替换/解雇按钮 |
| ItemSlot | 道具格子 — 图标/名称/数量角标/使用按钮 |
| GoodsCard | 商品卡片 — 名称/价格/负重/供给量 |
| NumberStepper | 数量步进器（复用 Vant Stepper） |

---

## 六、数据初始化

### 6.1 初始化数据量

| 表 | 初始行数 | 说明 |
|----|----------|------|
| city | 5 | 洛阳、金陵、长安、敦煌、楼兰 |
| goods | 8-10 | 大米、丝绸、茶叶、香料、铁器、瓷器、玉石、药材 |
| city_goods_price | 40-50 | 每个城市 × 每种商品 × 区域价格系数 |
| route | 10-15 | 各城市间的主要路线（不完全连通，体现贸易网络） |
| event_template | 10-15 | 正/负/中性事件模板 |

### 6.2 初始化方式

提供 `data-init.sql` 脚本，或通过 Spring Boot `CommandLineRunner` 在首次启动时初始化。

---

## 七、迁移策略

### 7.1 旧数据处理

- 开发阶段：**清空所有数据**
- 提供 `migration.sql` 脚本（预留）：ALTER TABLE 新增字段 + 数据迁移逻辑

### 7.2 技术升级

- MyBatis → MyBatis-Plus：引入 `mybatis-plus-boot-starter`，Mapper 继承 `BaseMapper<T>`，Service 继承 `IService<T>`
- 现有注解式 SQL 逐步替换为 MyBatis-Plus 内置方法
- 关联查询使用 `@Select` 手写 JOIN SQL（MyBatis-Plus 不擅长多表）

---

## 八、事件模板库（初始 12 个）

### 负面事件

| 名称 | 触发条件 | 效果简述 |
|------|----------|----------|
| 山贼袭击 | danger≥20 | 按 fragility 权重选中商品，损失 N% 数量 |
| 暴雨毁货 | danger≥10 | 随机商品损失，fragility 高的损失更大 |
| 官卡盘查 | danger≥15 | 若持有 legality<50 的商品，被没收部分 |
| 路途迷路 | danger≥30 | 额外消耗体力，无商品损失 |

### 正面事件

| 名称 | 触发条件 | 效果简述 |
|------|----------|----------|
| 偶遇商队 | perception≥5 | 目的地某商品卖出价临时提升 |
| 发现捷径 | perception≥8 | 体力消耗减半，提前到达 |
| 路边宝箱 | luck≥6 | 获得随机金钱 |
| 贵族急购 | 无 | 到达后某商品额外 +20% 卖出价 |

### 中性事件

| 名称 | 触发条件 | 效果简述 |
|------|----------|----------|
| 旅人问路 | 无 | 无实质影响，增加旅途叙述 |
| 夜市偶遇 | 无 | 可能触发伙伴获取 |
| 天象异变 | danger≥40 | 随机正向或负向效果 |
| 渡口等候 | 无 | 消耗额外时间（体力小扣），但可能遇到伙伴 |

---

## 九、风险评估

| 风险 | 等级 | 应对 |
|------|------|------|
| SpEL 公式复杂度超出预期 | 中 | 先用几个简单公式验证可行性，复杂公式降级为硬编码计算 |
| MyBatis-Plus 与现有注解式 SQL 冲突 | 低 | 仅新增代码用 MyBatis-Plus，旧 Mapper 方法保持不变 |
| 前端状态管理复杂度 | 低 | Vue 3 reactive() 单例 + localStorage 持久化，不引入 Pinia |
| 事件公式中货物目标选中逻辑复杂 | 中 | 先实现"随机选中一件商品"，后续迭代再加权重排序 |

---

## 十、不在本次范围内的内容

- AI 接入生成事件（手写模板库足够 MVP）
- 临时 Buff/Debuff 状态管理
- 物价随时间波动机制（预留 `last_updated` 字段）
- 伙伴失去/死亡机制
- 游戏存档多槽位
- 音效/BGM
