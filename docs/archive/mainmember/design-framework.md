# 商旅模拟器 — 进阶更新设计框架

## 一、总览

### 1.1 更新目标

本次更新在现有基础上进行大规模玩法扩充，主要包括：
- 购物商品系统（商品、城市、物价、交易盈亏）
- 随机事件系统重做（事件模板 + 动态参数计算）
- 角色系统扩展（属性、伙伴、道具/装备）

### 1.2 技术栈

- 后端：Spring Boot + MyBatis Plus
- 数据库：MySQL 8.0+
- 前端：Vue 3 + Vue Router

### 1.3 设计原则

- 物价不由商品表直接存储，通过城市-商品中间关联表管理
- 事件内容手写模板，事件数值由当前状态动态计算
- 新增表必须有关联查询和关联插入的设计
- 旧版玩法大量废弃，底层逻辑重写

---

## 二、数据库设计

### 2.1 现有表（保留并修改）

#### `m_user` — 玩家表

| 操作 | 说明 |
|------|------|
| 保留字段 | `id`, `username`, `password`, `avatar`, `signature`, `create_time` |
| 保留但逻辑改变 | `money`(财富), `stamina`(体力→改为消耗型), `max_stamina`(体力上限), `luck`(运气), `current_city`(所在城市) |
| 废弃 | `cargo_value`（由 `player_goods` 表替代） |
| 新增属性 | `charm`(魅力，影响交易价格), `perception`(感知，影响事件发现概率), `carrying_capacity`(负重上限) |

---

### 2.2 新增表

#### `goods` — 商品基础信息

| 字段 | 类型 | 说明 |
|------|------|------|
| id | INT PK | - |
| name | VARCHAR(100) | 商品名称 |
| category | VARCHAR(50) | 分类（如：粮食、布匹、香料、武器） |
| base_price | DECIMAL(10,2) | 基准参考价（仅用于比对，不直接作为交易价） |
| weight | DECIMAL(8,2) | 单件重量（影响负重上限） |
| fragility | INT(0-100) | 易损系数（影响事件中的货物损失率） |
| legality | INT(0-100) | 合法系数（某些城市对某些商品有管制） |

#### `city` — 城市表

| 字段 | 类型 | 说明 |
|------|------|------|
| id | INT PK | - |
| name | VARCHAR(50) | 城市名称 |
| description | TEXT | 城市描述 |
| region | VARCHAR(50) | 所属区域（如：中原、江南、塞北） |

#### `city_goods_price` — 城市物价关联表（核心关联表）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | INT PK | - |
| city_id | FK → city | 城市 |
| goods_id | FK → goods | 商品 |
| buy_price | DECIMAL(10,2) | 该城买入价 |
| sell_price | DECIMAL(10,2) | 该城卖出价 |
| supply | INT | 供给量（玩家大量买入时减少，影响价格波动） |

> **关联查询场景**：查询某城市所有商品及价格 → `city` JOIN `city_goods_price` JOIN `goods`
> **关联插入场景**：初始化城市时批量写入该城市的所有商品物价记录

#### `route` — 城市道路表

| 字段 | 类型 | 说明 |
|------|------|------|
| id | INT PK | - |
| from_city_id | FK → city | 出发城市 |
| to_city_id | FK → city | 到达城市 |
| distance | INT | 距离（影响体力消耗和路费） |
| danger_level | INT(0-100) | 道路危险度（影响事件严重程度） |
| toll_fee | DECIMAL(10,2) | 基础路费 |

#### `event_template` — 事件模板表

| 字段 | 类型 | 说明 |
|------|------|------|
| id | INT PK | - |
| name | VARCHAR(100) | 事件名 |
| type | ENUM('positive','negative','neutral') | 事件类型 |
| description_tpl | VARCHAR(500) | 描述模板（如"在{city_name}遇到了{event_detail}"） |
| effect_formula | VARCHAR(500) | 效果计算公式（JSON或表达式，由后端解析） |
| min_perception | INT | 触发所需最低感知 |
| route_danger_min | INT | 触发所需最低道路危险度 |
| img_url_type | ENUM('random','grayscale','fixed') | 配图策略 |

> **动态计算逻辑**：事件模板存储公式和条件，实际数值在触发时计算：
> - 损失百分比 = `道路危险度 × (1 - 伙伴护卫系数) × 商品易损系数`
> - 盈利金额 = `城市物价差 × 商品数量 × (1 + 魅力加成)`

#### `player_partner` — 玩家伙伴关联表

| 字段 | 类型 | 说明 |
|------|------|------|
| id | INT PK | - |
| user_id | FK → m_user | 玩家 |
| partner_type | VARCHAR(50) | 伙伴类型（如：雇佣兵、村中少女、老商人） |
| partner_name | VARCHAR(100) | 伙伴名称 |
| effect_type | VARCHAR(50) | 效果类型（如：guard/物品保护, heal/体力恢复, trade/交易加成） |
| effect_value | DECIMAL(8,2) | 效果数值 |
| acquire_desc | VARCHAR(255) | 获取途径描述 |

> **关联插入场景**：玩家通过事件获得伙伴 → 插入 `player_partner` 记录

#### `player_item` — 玩家道具表

| 字段 | 类型 | 说明 |
|------|------|------|
| id | INT PK | - |
| user_id | FK → m_user | 玩家 |
| item_type | VARCHAR(50) | 道具类型（如：马车、储存箱、药品） |
| item_name | VARCHAR(100) | 道具名称 |
| effect_type | VARCHAR(50) | 效果类型（如：speed/速度, cargo/运货量, quality/品质保护） |
| effect_value | DECIMAL(8,2) | 效果数值 |
| quantity | INT | 数量 |
| is_consumable | TINYINT(1) | 是否消耗品(0=装备型, 1=消耗型) |

#### `player_goods` — 玩家持有商品表（替代原 cargo_value）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | INT PK | - |
| user_id | FK → m_user | 玩家 |
| goods_id | FK → goods | 商品 |
| quantity | INT | 持有数量 |
| bought_at_city_id | FK → city | 购入城市 |
| bought_price | DECIMAL(10,2) | 购入单价 |

---

### 2.3 ER 关系总览

```
m_user ──1:N──► travel_log      (保留，日志记录)
m_user ──1:N──► player_partner  (新增，玩家伙伴)
m_user ──1:N──► player_item     (新增，玩家道具)
m_user ──1:N──► player_goods    (新增，玩家商品)

city   ──1:N──► city_goods_price (新增，物价)
goods  ──1:N──► city_goods_price (新增，物价)
city   ──1:N──► route (as from/to)

event_template   (独立，运行时根据状态匹配触发)
```

---

## 三、功能模块

### 3.1 购物商品系统

**核心逻辑**：
1. 玩家到达某城市 → 前端请求该城市可购买的商品列表（`city JOIN city_goods_price JOIN goods`）
2. 玩家选择商品和数量 → 校验资金是否足够、负重是否足够
3. 购买成功 → 扣减资金、增加 `player_goods` 记录、减少该城市 `city_goods_price.supply`
4. 玩家到达另一城市 → 可卖出持有的部分/全部商品
5. 卖出价格 = 该城市该商品的 `sell_price`（可受魅力属性加成）
6. 盈亏 = 卖出总价 - 购入总价

**需处理的问题**（原文档问题1的解答）：
- 物价不需要每次去不同城市都修改商品数据库
- 物价存储在 `city_goods_price` 中间表中，与商品表独立
- 价格波动通过 `supply` 字段自动化（供需机制），而非手动逐城调价
- 每个城市初始化时一次写入物价记录即可

**涉及的关联操作**：
- 关联查询：城市 → 物价 → 商品（三表 JOIN）
- 关联插入：
  - 购买时：插入 `player_goods`（关联 user + goods + city）
  - 卖出时：更新 `player_goods`（减少持有量或删除记录）、更新 `m_user.money`
  - 初始化城市物价：插入 `city_goods_price`

---

### 3.2 随机事件系统

**总体方案**：手写事件模板库 + 动态参数计算

**事件模板示例**：

```json
{
  "name": "山贼袭击",
  "type": "negative",
  "description_tpl": "在{road}上遭遇山贼！损失了{loss_percent}%的货物。",
  "effect_formula": {
    "loss_percent": "route.danger_level * (1 - partner.guard_bonus) * avg(goods.fragility)",
    "stamina_cost": "1 + route.danger_level / 30"
  },
  "trigger_condition": {
    "route_danger_min": 20,
    "min_perception": 0
  },
  "img_url_type": "grayscale"
}
```

**触发流程**：
1. 玩家选择出发城市和目的城市 → 查询 `route` 获得道路信息
2. 根据道路危险度 + 玩家感知属性 → 从 `event_template` 筛选匹配事件
3. 随机选取一个事件 → 解析 `effect_formula` 进行计算
4. 计算结果应用于玩家状态（商品损失、体力变化、金钱变化等）
5. 记录到 `travel_log`
6. 前端展示事件详情 + 盈亏结算

**事件与商品/城市/道路的关联方式**：
- 事件本身不直接硬编码关联具体商品或城市
- 事件公式引用当前状态变量（如 `avg(goods.fragility)` 取玩家当前持有商品的平均易损系数）
- 这使得同一个"山贼袭击"事件在不同路线、不同商品组合下产生不同结果

---

### 3.3 角色系统扩展

#### 3.3.1 属性扩展

从现有的 3 个属性（体力、运气、财富）扩展到：

| 属性 | 说明 | 影响 |
|------|------|------|
| 体力 (stamina) | 现有，改为行动消耗型 | 旅行、交易消耗体力 |
| 运气 (luck) | 现有 | 影响事件正负面概率 |
| 财富 (money) | 现有 | 交易资金 |
| 魅力 (charm) | 新增 | 买卖价格加成 |
| 感知 (perception) | 新增 | 发现隐藏事件/避免负面事件 |
| 负重 (carrying_capacity) | 新增 | 可携带商品总量 |

#### 3.3.2 伙伴系统

- 永久性加成（后续可扩展失去机制，初期不涉及）
- 获取途径：特定事件、交易
- 存储在 `player_partner` 表

| 伙伴类型 | 效果 | 获取方式示例 |
|----------|------|-------------|
| 雇佣兵 | 商品保护(N%)，降低事件损失 | 城市雇佣、事件 |
| 村中少女 | 体力恢复、烹饪（提升体力上限） | 事件 |
| 老商人 | 交易价格加成 | 事件 |

#### 3.3.3 道具/装备系统

- 功能弱于伙伴，但更易获取
- 分消耗型和装备型（`is_consumable` 字段区分）

| 道具类型 | 效果 | 类型 |
|----------|------|------|
| 马车 | 提升速度、增加运货量 | 装备型 |
| 储存箱 | 保护商品品质、提升运输量 | 装备型 |
| 药品 | 恢复体力 | 消耗型 |
| 幸运符 | 临时提升运气 | 消耗型 |

---

## 四、前端页面规划

### 4.1 现有页面改动

| 页面 | 改动 |
|------|------|
| Home.vue | 大改：增加商品购买、持有商品查看、贸易路线选择 |
| Profile.vue | 扩展：展示新属性（魅力、感知、负重）、伙伴列表、道具背包 |
| Login.vue / Register.vue | 基本不变 |

### 4.2 新增页面

| 页面 | 功能 |
|------|------|
| Shop.vue | 购物页：根据当前城市展示可购商品列表+价格，支持数量选择 |
| Inventory.vue | 背包页：查看持有商品、道具、伙伴，支持卖出商品 |
| Trade.vue | 交易页：到达城市后，卖出持有的商品 |
| EventModal (组件) | 事件弹窗：旅行途中触发事件时展示，包含事件描述和结果 |

### 4.3 前端路由新增

```
/shop       → Shop.vue      (购物)
/inventory  → Inventory.vue (背包)
/trade      → Trade.vue     (交易)
```

---

## 五、待定/需要进一步确认的问题

1. **体力系统**：旅行消耗体力、交易是否消耗体力？体力不足时如何限制？
2. **城市数量**：初始计划多少个城市？各城市商品是否有偏好（如沿海城市香料更便宜）？
3. **服务器初始化**：城市、商品、物价、道路数据是否需要提供初始化脚本/SQL？
4. **伙伴/道具的上限**：伙伴是否有上限？道具是否有格数限制？
5. **旧数据兼容**：现有 `m_user` 和 `travel_log` 数据如何处理？直接清空还是迁移？
