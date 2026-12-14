# 旅行商人 · 丝路贸易模拟器

> 一款古代贸易主题的 Web 模拟游戏：在洛阳、金陵、长安、敦煌、楼兰五座城市之间低买高卖，
> 途中遭遇随机事件、招募伙伴、打探行情，最终成为丝路大亨。
>
> 后端 Spring Boot 3 + MyBatis-Plus + MySQL，前端 Vue 3 + Vite + Vant。

![Java](https://img.shields.io/badge/Java-17-informational)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4-brightgreen)
![Vue](https://img.shields.io/badge/Vue-3.5-42b883)
![MySQL](https://img.shields.io/badge/MySQL-8.0-4479A1)
![License](https://img.shields.io/badge/license-MIT-blue)

<p align="center">
  <img src="docs/images/02-map.webp" width="250" alt="商路舆图：五座城市与路线危险度" />
  <img src="docs/images/03-event.webp" width="250" alt="旅途事件：首次抵达、随机事件与结算明细" />
  <img src="docs/images/05-intel.webp" width="250" alt="酒馆情报：其他城市物价与套利机会" />
</p>

---

## 这是什么

玩家是一名旅行商人：在 A 城低价买入商品，运到 B 城高价卖出，赚差价。途中会触发基于
**路况危险度 + 玩家属性** 匹配的随机事件（山贼、暴雨、商机……），事件后果由一个
**可配置的公式引擎**计算，而不是硬编码在代码里。

游戏的世界状态（城市物价、库存供给、活跃事件）是持续演化的：供给会随时间恢复，
价格随稀缺度浮动，酒馆情报有有效期，城市事件会临时改变某些商品的价格。

## 界面一览

| 登录 | 市场行情 | 本城商栈 |
|---|---|---|
| <img src="docs/images/01-login.webp" width="230" alt="登录页" /> | <img src="docs/images/04-market.webp" width="230" alt="市场情报：当前城市物价与活跃事件" /> | <img src="docs/images/06-shop.webp" width="230" alt="商栈：买入价、重量、库存" /> |

| 买入确认 | 商籍档案 | 委托布告 |
|---|---|---|
| <img src="docs/images/07-trade.webp" width="230" alt="买入弹窗：单价、数量、应付与载重" /> | <img src="docs/images/08-profile.webp" width="230" alt="档案：属性、称号、成就入口" /> | <img src="docs/images/09-quests.webp" width="230" alt="委托布告：进行中与可接取的委托" /> |

> 截图来自实际运行的版本（本地 MySQL + Flyway 建库 + `npm run dev`），未经后期修图。

## 功能

| 模块 | 说明 |
|---|---|
| 商路舆图 | 5 座城市、14 条路线，SVG 手绘地图支持拖拽/缩放，按危险度分色 |
| 旅行与事件 | 事件按「危险度 ≥ 阈值 且 感知 ≥ 阈值」匹配，运气值加权决定正面/负面/中性 |
| 交易 | 买入校验资金/负重/供给；卖出受魅力与城市声望加成；同城同商品加权平均买入价 |
| 市场情报 | 当前城市实时行情 + 酒馆情报批次（含有效期与可靠度）+ 活跃城市事件 |
| 价格构成 | 点击行情表里任意商品的 `?`，展开「基准买价 → 供给稀缺 → 时间桶波动 → 特产折扣 → 连续交易衰减 → 城市事件」的逐项拆解 |
| 城市声望 | 五档声望（陌生人 → 熟客 → 常客 → 贵宾 → 名誉市民），对应买入折扣与卖出加成；行情页实时显示本城档位与升级门槛 |
| 酒馆 | 打探物价（每日免费次数）、深度打听、打听路线、听商人闲聊、雇护卫、买杂货 |
| 委托任务 | 在酒馆接取送货委托（最多 3 单同时进行）；携带指定货物抵达目标城市自动结算赏金与声望 |
| 体力与休息 | 体力消耗随距离与危险度变化；住店恢复（收费）/ 露宿（免费但有露营风险） |
| 伙伴与道具 | 3 个伙伴槽位、10 个道具格，属性实时聚合（基础值 + 伙伴 + 道具） |
| 成长 | 20 项成就、称号升级、体力上限随旅行次数成长 |
| 年度系统 | 每 360 天结算一次年度报告，含评分、称号、年度排行榜 |

## 技术亮点

### 1. 确定性定价：把「随机波动」变成可测试的伪随机

价格波动如果直接用 `Math.random()`，同一商品在两次刷新之间就会变价，情报玩法立刻失去意义。
本项目采用**时间桶 + 哈希种子**：

```
bucket  = now / 5min
offset  = mix(cityId, goodsId, bucket) % 1601 - 800   // ±8%
price   = basePrice × (1 + 稀缺度 + offset + 特产折扣 + 连续交易衰减) × 事件倍率
```

- 同一 5 分钟窗口内，同一商品价格**恒定**（可写确定性单元测试）；
- 跨窗口价格会变化，且完全由 `(cityId, goodsId, bucket)` 决定，可复现；
- 全部用**基点整数**（万分之一）运算，避免浮点误差。

见 `PriceService` 与 `PriceServiceDeterministicTest`。

<p align="center">
  <img src="docs/images/10-price-breakdown.webp" width="300" alt="价格构成明细：基准价 17.56 经时间桶波动、特产折扣、连续交易衰减后得到 14.31" />
</p>

每一档修正都会原样返回到前端的「为什么是这个价」面板里（上图），
而且**成交价与展示价取自同一段计算** —— 不是两套代码各算一遍。

### 2. 数据驱动的事件引擎

事件效果不写在 `if/else` 里，而是存在 `event_template.effect_formula` 字段中，运行时
用 Spring SpEL 求值：

```json
{
  "loss_qty":       "goodsQty * dangerRate * (1 - guardBonus) * fragRate",
  "money_gain":     "tollFee * 2 * luck / 10",
  "stamina_cost":   "1 + dangerLevel / 30",
  "partner_chance": "0.15 * luck / 10"
}
```

新增一个事件 = 插一行数据，不用改代码。代价是公式来自数据库，因此生产环境需要
`SimpleEvaluationContext` 沙箱（见 Roadmap）。

### 3. 服务端权威 + 全链路 BigDecimal

- 身份由 Spring Security 校验服务端签发的 JWT 令牌，客户端无法通过改参数冒充他人；
- 城市、价格、负重全部以服务端为准；
- 所有金额使用 `BigDecimal` 与 `HALF_UP` 两位小数，禁止 `double`；
- 属性不落冗余字段：有效负重 = 基础负重 + 道具加成，每次查询实时聚合。

## 技术栈

| 层 | 技术 |
|---|---|
| 后端 | Spring Boot 3.4 / JDK 17 / MyBatis-Plus 3.5 / Spring SpEL / Bean Validation |
| 认证 | Spring Security + JWT（无状态，`Authorization: Bearer`） |
| 数据库 | MySQL 8.0，Flyway 管理结构版本 |
| 前端 | Vue 3（Composition API）/ Vite 7 / Vue Router 4 / Vant 4 / axios / lucide-vue-next |
| 测试 | JUnit 5 + Mockito；前端 `node:test` |

## 快速开始

### 方式 A：Docker Compose（推荐，一条命令起全栈）

需要本机已安装 Docker（含 compose v2）：

```bash
cp .env.example .env        # 可选：修改数据库口令与 JWT 密钥
docker compose up --build
```

首次启动时 MySQL 会初始化空库，后端启动时由 Flyway 自动建表并写入世界初始数据。
打开 <http://localhost:8080> 即可游玩；前端由 nginx 托管并反向代理 `/api` 到后端。

> 停止：`docker compose down`；连数据一起清掉：`docker compose down -v`。

### 方式 B：本地运行

### 前置要求

- JDK 17+、Node.js 20.19+（或 22.12+）、MySQL 8.0+

### 1. 准备数据库

只需建一个空库，**表结构与初始数据由 Flyway 在应用启动时自动创建**：

```sql
CREATE DATABASE merchant_sim CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
```

### 2. 配置数据库口令

复制模板并按自己的环境修改（该文件已被 `.gitignore` 排除，不会提交）：

```bash
cd merchant-backend/src/main/resources
cp application-local.yml.example application-local.yml
# 编辑其中的 password
```

也可以不用这个文件，改用环境变量：`DB_URL` / `DB_USER` / `DB_PASSWORD`。

### 3. 启动后端（端口 8081）

```bash
cd merchant-backend
./mvnw spring-boot:run        # Windows: .\mvnw.cmd spring-boot:run
```

启动日志中出现 `Successfully applied N migrations` 即表示建库成功。

### 4. 启动前端（端口 5173）

```bash
cd merchantSim-frontend
npm install
npm run dev
```

打开 <http://localhost:5173>，注册一个角色即可开始。

## 目录结构

```
merchant/
├── merchant-backend/                 # Spring Boot 后端
│   ├── src/main/java/com/sim/merchant/
│   │   ├── config/                   # 拦截器、CORS、静态资源
│   │   ├── controller/               # REST 入口（统一返回 Result）
│   │   ├── service/                  # 业务逻辑（定价 / 旅行 / 交易 / 酒馆 / 年度结算）
│   │   ├── mapper/                   # MyBatis-Plus + 注解 SQL
│   │   ├── domain/                   # 实体与 DTO
│   │   ├── task/                     # 定时任务（供给恢复 / 价格漂移 / 城市事件）
│   │   ├── exception/                # 全局异常出口
│   │   └── util/                     # 城市常量、金额解析等
│   └── src/main/resources/db/migration/   # Flyway 迁移脚本 V1~V4
├── merchantSim-frontend/             # Vue 3 前端
│   └── src/{views,components,store,util,router}
├── docs/                             # 设计文档与历史归档
└── ROADMAP.md                        # 整改计划与已知问题
```

## 数据库设计要点

- **`city_goods_price` 中间表**：物价既不存 `goods` 也不存 `city`，而是城市×商品的关联行。
  这样同一商品在不同城市有独立的价格与库存，且能挂事件倍率。
- **属性动态聚合**：伙伴/道具效果不写回 `m_user`，避免「卸下装备后忘记扣回」这类不一致。
- **Flyway 版本化**：`V1` 基线结构、`V2` 世界初始数据、`V3` 数据规整、`V4` 约束与索引。

## 测试

```bash
# 后端（需要可用的 MySQL）
cd merchant-backend && ./mvnw test

# 前端（纯函数工具测试，无需浏览器）
cd merchantSim-frontend && npm test
```

## 开发状态

原计划中「功能补全」类的未完成项已全部收口；剩余的是工程性重构与测试补强
（拆分大型 Service、DTO 化、测试金字塔等），进度与取舍见 [ROADMAP.md](ROADMAP.md)。

## 许可

[MIT](LICENSE)
