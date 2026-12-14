# 旅行商人模拟器 · 项目整改与求职作品化计划

| 项 | 内容 |
|---|---|
| 版本 | v1.0 |
| 编制日期 | 2026-12-13 |
| 代码基线 | 后端 73 个 `.java` / 5,833 行；前端 22 个 `.vue` / 6,190 行 + 11 个 `.js` / 680 行；数据库 23 张表 |
| 文档基线 | `docs/superpowers/{specs,plans}` 13 篇 / 7,885 行；`mainmember/` 5 篇 / 1,691 行 |
| 依据 | 全量源码通读 + 本地实机启动验证（MySQL 8 / JDK 17 / Node 22）+ 数据库结构导出 + 前后端各一份深度审计 |
| 目标 | 3 周内把它变成「能跑、可信、讲得清」的 GitHub 求职作品 |

> 📌 **当前进度：v1.5（2026-12-15）** —— P0 全部完成；T1.1–T1.5 全部完成；T2.1/T2.2 完成；
> T3.1–T3.3 完成（委托任务、价格解释层、城市声望）；C9–C12、F7 已修；T6.4 Docker Compose 已就绪（未在本机实测）；
> 10 张界面截图已接入 README。明细见 §4 的「本轮完成情况 v1.1 – v1.5」五张表。
> 下方第 1、2 章描述的是**整改前**的基线状态，保留作对照。

> ⚠️ **公开提醒**：本文第 2 章与附录 A 包含**尚未修复的安全漏洞细节**（含可复现路径）。在 P1 阶段完成修复前，**不要将本文件随仓库公开**；修复完成后再公开，并考虑把漏洞细节移到单独的安全说明里。

---

## 0. 摘要（TL;DR）

**结论：这是一个被低估的项目，它现在的问题不是「技术不行」，而是「看起来没做完」。**

技术底子是够的——用 SpEL 公式驱动的事件系统、5 分钟时间桶 + 哈希种子的**确定性定价**、全链路 `BigDecimal` 货币、属性动态聚合（基础值 + 伙伴 + 道具实时计算）、40 组城市×商品价格联动。这些是能写进简历、能在面试里讲 10 分钟的东西。

但它当前作为求职作品有 5 个致命伤：

1. **不是 git 仓库**（`git status` → `fatal: not a git repository`），没有提交历史；
2. **没有建库脚本**——数据库结构只存在于本机 MySQL 里，别人 clone 下来**必然跑不起来**；
3. **没有任何 README**，`README.md` 还是 Vite 模板原文，`index.html` 标题还是 `<title>Vite App</title>`；
4. **认证是假的**：身份完全来自客户端 `X-User-Id` 请求头，改一个数字就能操作别人的账号（本次已实测成功）；登录接口还把 BCrypt 密码哈希返回给前端并存进 localStorage；
5. **经济系统有一个可无限刷钱的洞**（购买数量传负数，本次已实测：余额 +110.90、库存 +10、货架出现数量为 -10 的货物行）。

**整改主线只有一句：先让它「可信 + 能跑 + 能讲」，再考虑「加玩法」。**

| 阶段 | 目标 | 工期（2–3h/天） |
|---|---|---|
| P0 基线 | 变成一个别人能 clone 就跑起来的正经仓库 | 0.5–1 天 |
| P1 安全 | 认证、越权、参数信任全部闭环 | 1–1.5 天 |
| P2 经济正确性 | 刷钱洞、定价失效、丢数据、并发竞态 | 1–1.5 天 |
| P3 玩法闭环 | 打通 1 条完整可演示的主循环（委托任务） | 1.5–2 天 |
| P4 工程质量 | 异常体系 / DTO / Mapper / 测试金字塔 | 3–4 天 |
| P5 前端工程化 | axios 实例 / store action / 错误态 / 性能 | 3–4 天 |
| P6 作品化 | README、架构图、GIF、演示视频、部署 | 1–2 天 |

**MVP = P0 + P1 + P2 + P3(精简) + P6 ≈ 5–6 个工作日**，做完即可用于投递。P4/P5 用于「面试前一周」继续打磨。

---

## 1. 现状基线（实测，非推测）

### 1.1 实际能跑的部分（这是好消息）

| 验证项 | 命令 | 结果 |
|---|---|---|
| 后端编译 | `cd merchant-backend && .\mvnw.cmd -B -DskipTests compile` | ✅ BUILD SUCCESS（`-o` 离线模式会因本地缓存的仓库 ID 与 aliyun 镜像不一致而失败，联网正常） |
| 后端单元/集成测试 | `.\mvnw.cmd -B test` | ✅ 17 个用例全绿（但依赖本机 MySQL 已启动） |
| 后端启动 | `.\mvnw.cmd spring-boot:run` | ✅ 监听 8081，`GET /api/users/rank` → 200 |
| 前端构建 | `cd merchantSim-frontend && npm run build` | ✅ 2111 modules，12s 完成 |
| 前端测试 | `node --test src/util/*.test.js`（无 npm 脚本） | ✅ 31 个用例全绿 |
| 数据库 | 本机 `merchant_sim` | ✅ 23 张表，含 4 个测试用户、105 条旅行日志、158 条情报 |

**即项目本身是活的**，不是半截烂尾。这决定了整改策略应该是「修 + 补 + 包装」，而**不是推倒重写**。

### 1.2 与「求职作品」的差距清单

| 维度 | 现状 | 招聘方看到后 |
|---|---|---|
| 版本管理 | 无 `.git`，无提交历史 | 「这是临时拼的」 |
| 可复现性 | 无 DDL / 无 seed 数据 / 密码硬编码 `root/123456` | 「跑不起来」→ 直接关页面 |
| 门面 | README 是 Vite 模板；标题 `Vite App`；无截图 | 「没做完」 |
| 认证 | `X-User-Id` 明文头 | 打开 Network 一眼看穿 → 减分最狠的一项 |
| 代码整洁度 | 1,050 行 `Home.vue`、508 行 `TavernService`、`Map<String,Object>` 满天飞 | 「不理解分层」 |
| 仓库卫生 | `.superpowers/`（AI 头脑风暴产物）、`findings.md`、`progress.md`、`task_plan.md`、`.claude/settings.local.json`、`.github/java-upgrade/`、`uploads/` 测试头像、`city_goods_price_backup_20260620` 表 | 「把工作区直接传上来了」 |
| 文档 | 7,885 行 AI 过程文档 > 代码量的一半 | 噪音盖过信号 |

### 1.3 数据库结构速览（问题已标注）

| 表 | 行数 | 状态 |
|---|---|---|
| `city` / `goods` / `city_goods_price` / `route` | 5 / 8 / 40 / 14 | ✅ 核心数据完整 |
| `event_template` | 20 | ✅ SpEL 公式驱动 |
| `tavern_intel` | 158 | ⚠️ 只增不删（`deleteExpired*` 从未被调用） |
| `travel_log` | 105 | ⚠️ 缺 `(user_id, create_time)` 索引 |
| `player_quest` / `quest_template` | 0 / 16 | ⚠️ **后端齐备，前端完全没入口** |
| `city_reputation` | 7 | ⚠️ **无实体、无 Mapper，纯 JdbcTemplate，前端不展示** |
| `annual_report` | 2 | ⚠️ 缺 `UNIQUE(user_id, year_number)` |
| `event_chain` | 3 | ❌ 死表（同样内容硬编码在 `TravelService.EVENT_CHAINS`） |
| `player_chain_progress` | 0 | ❌ 废弃表，实际用 `player_event_chain_progress` |
| `city_goods_price_backup_20260620` | 40 | ❌ 手工备份表遗留在库里 |

---

## 2. 问题诊断

按「对求职作品的杀伤力」排序，而不是按技术严重度。

### 2.1 A 类：一眼就没戏的门面问题（P0，必须先修）

| # | 问题 | 证据 |
|---|---|---|
| A1 | 不是 git 仓库，无历史 | `git status` → `fatal: not a git repository` |
| A2 | 无建库脚本；`PROJECT-OVERVIEW.md` 提到的 `merchant_sim.sql`、`data-init.sql` 在仓库里**不存在** | 全仓 `*.sql` 检索仅命中 2 处 `CREATE TABLE tavern_intel`（在文档里） |
| A3 | README 是 Vite 模板；无项目介绍/截图/运行说明 | `merchantSim-frontend/README.md` |
| A4 | 页面标题 `Vite App`，`<html lang="">` 为空 | `index.html:2,7` |
| A5 | AI 工作残留物直接躺在根目录 | `.superpowers/`、`.claude/`、`findings.md`、`progress.md`、`task_plan.md`、`.github/java-upgrade/` |
| A6 | 21.05 MB 静态资源，只有 1 张 3.14 MB（`bgday.png`）被用到，其余 17.9 MB 是死图 | `src/assets/` 全量引用检索 |
| A7 | `uploads/` 里 8 张测试用户头像随仓库走 | 目录实测 |
| A8 | 无 LICENSE、无 `.editorconfig`、无 CI、无 `.env.example` | — |

### 2.2 B 类：安全（P0，招聘方最可能试的一刀）

| # | 问题 | 证据 | 实测 |
|---|---|---|---|
| B1 | **身份 = 客户端请求头**。`AuthInterceptor` 只做 `Integer.parseInt(X-User-Id)` 并塞进 request attribute，无签名、无 token、无过期 | `AuthInterceptor.java:14-18` | ✅ 无任何凭证，仅发 `X-User-Id: 1` 即可读取用户 1 的全部状态；发 `X-User-Id: 14` 读取用户 14 |
| B2 | **登录返回 BCrypt 密码哈希**，前端把整个响应 `JSON.stringify` 存进 `localStorage.user` | `UserController.java:24-27` + `User.java:11` + `Login.vue:64-67` | ✅ 登录响应中 `password` 字段为 `$2a$10$...` |
| B3 | **`effectValue` 由客户端决定**：雇佣伙伴/装备道具的数值全部取自请求体，服务端不查表、不设上限 | `PartnerController.java:22-32`、`ItemController.java:40-50` | 代码证据充分 |
| B4 | **`POST /api/report/settle` 任何玩家都能调用**，年份由客户端可见的报告列表推导，无幂等、无权限。代码注释自己写着「调试/测试用，后续可加权限限制」 | `ReportController.java:71-89` | 代码证据充分（未实际调用，避免污染数据） |
| B5 | **无凭证 ≠ 401**：缺少头时返回 400；头是垃圾字符串时 `Integer.parseInt` 抛异常 → 500 | 实测 | ✅ `abc` → 500 |
| B6 | CORS `allowedOriginPatterns("*")` + `allowCredentials(true)` | `WebConfig.java:22-28` | — |
| B7 | `/images/**` 不经过拦截器，上传文件对匿名公开；上传固定存成 `.jpg`，不校验 MIME/内容 | `WebConfig.java:32-35`、`UserService.java:117-146` | — |
| B8 | 数据库口令 `root/123456` 明文写在 `application.yml` | `application.yml:16-17` | — |
| B9 | 开发库中仍有**明文密码**账号（登录时才惰性升级为 BCrypt） | `UserService.java:32-43` + 库内实测 | ✅ 存在 2 个明文账号 |
| B10 | 前端路由守卫只判断 `localStorage.user` 是否存在，任意字符串即可通过 | `router/index.js:18-26` | — |

### 2.3 C 类：经济与数据正确性（P0/P1，玩法可信度的根）

| # | 问题 | 证据 | 实测 |
|---|---|---|---|
| C1 | **负数量购买 = 无限刷钱**。`quantity` 无正数校验：总价变负 → 资金校验通过 → `money - (-x)` 加钱 → `supply - (-x)` 加库存 → 写入负数量货物行 | `ShopController.java:29` → `ShopService.java:61-141` | ✅ `{goodsId:1, quantity:-10}` → 余额 2980 → 3090.90，supply 180 → 190，出现 `quantity = -10` 的行 |
| C2 | 同类问题存在于卖出、道具使用/丢弃、`reduceQuantity`（`UPDATE ... SET quantity = quantity - ?` 无 `quantity >= ?` 守卫） | `PlayerItemMapper.java:24`、`PlayerGoodsMapper.java:31` | 代码证据充分 |
| C3 | **`max_supply` 从未被读取** → 稀缺度定价永久失效。`city_goods_price.max_supply` 列真实存在（默认 100），但 `findGoodsByCity` 的 SELECT 漏了它，`PriceService` 只能回退常量 `100` | `CityGoodsPriceMapper.java:16-20`、`PriceService.java:116-121` | ✅ 列存在；且库内存在 `supply=155 > max_supply=100` 的不一致数据 |
| C4 | **背包丢货物**：`findPlayerGoodsWithDetail` 用 `JOIN city ON pg.bought_at_city_id = c.id`，而该列在 schema 中是 `NULL` 允许的 → 来源城市为空的货物从背包静默消失 | `PlayerGoodsMapper.java:16-24` + schema | 代码证据充分 |
| C5 | 异常信息直接回显给前端，技术栈细节泄露 | `ShopService` 除法 → 实测返回 `{"msg":"/ by zero"}`；`ReportController.java:86-88` 拼接 `e.getMessage()` | ✅ |
| C6 | 「检查—写入」竞态：免费打探次数、伙伴/道具槽位、库存扣减全非原子；`ConcurrentHashMap` 实现的交易衰减/路线衰减**重启即丢**且无上限增长 | `TavernService.java:90-103`、`TravelService.java:41-63`、`PriceService.java:72-90` | 代码证据充分 |
| C7 | 金额精度破口：`double` 混入金额链路（负重合计、声望折扣、评分） | `PlayerStatService.java:80-90`、`ReputationService.java:77-93`、`ReportService.java:191-195` | 代码证据充分 |
| C8 | 前端的成本/收益显示与后端实扣不一致：旅馆费用、旅行体力、声望折扣、魅力加成前端各写一份规则 | `Home.vue:310-324` vs `TravelController.java:94-121`；`Shop.vue:75-79` vs `ShopService.java:77-83` | 代码证据充分 |
| C9 | **货架展示价 ≠ 实际成交价**：展示走 `getShopPrices()`（含特产折扣、连续交易衰减），成交走 `getBuyPrice()`（另一份独立实现，两者都漏）→ 洛阳大米展示 13.43 实际扣 17.86（+33%）。这直接破坏「情报→比价→套利」的可信度 | `PriceService.java:105-183` vs `:211-265` | ✅ 已实测并修复（v1.1） |
| C10 | 同名问题的卖出侧：卖出实际不计算连续交易衰减，与货架展示不一致 | `PriceService.java:240-265` | ✅ 已实测并修复（v1.1） |
| C11 | 酒馆情报弹窗把内部批次号直接展示给玩家：`批次:d7a75ca8-68ac-44b6-a498-2163c8790bae` | `Tavern.vue`（批次徽标） | ✅ 截图时发现（v1.2 待修，1 行改动：只显示「免费/付费」与剩余时间） |
| C12 | 市场页城市事件类型显示英文标识 `famine` 而非中文（数据库存的是英文枚举，前端未做映射） | `MarketInfo.vue` 事件卡片 | ✅ 截图时发现（v1.2 待修，需补 `eventType` → 中文映射） |

### 2.4 D 类：半成品功能（P1/P2，决定「完成度」观感）

这是最需要做取舍的一类。**判据：后端已完成度 + 能否串进主循环。**

| 功能 | 后端 | 前端 | 建议 |
|---|---|---|---|
| 委托任务（16 个模板 / 4 个端点 / 达成自动结算 hook） | 85% | **0%**（`api.js` 里连函数都没有） | ✅ **补全**——性价比最高，1 天做出「接单→带货→送达→结算」闭环 |
| 城市声望（7 行数据 / 服务层 / 买卖折扣加成） | 90% | **0%**（`/api/users/reputation` 无人调用） | ✅ **补全**——半天的展示 + 折扣说明 |
| 价格解释层（`priceExplanation` 14 个字段：稀缺度、时间桶、特产地折扣、连续交易衰减、事件倍率） | 100% | **0%**（`MarketInfo.vue` 完全没读这个字段） | ✅ **补全**——后端算完白扔，前端展示出来就是「有设计」的加分点 |
| 城市事件 | 60%（1 条活跃，3 条事件链硬编码在 Java 里） | 20%（只有横幅） | ⚠️ **最小可用**：在市场页标出「哪个商品被事件影响、倍率多少」 |
| 装备接口 `POST /api/item/equip` | 100% | **0%**（无 API 封装、无 UI） | ❌ **删除**——道具本来靠事件自动获得，「装备」这个动作在玩法里不存在 |
| 名人堂 / 年度报告详情 | 100% | 0%（`getHallOfFame`、`getReportByYear` 已封装但无 UI） | ⚠️ 二选一：补一个详情页（0.5 天，增加「长期目标」感）或删端点 |
| 年度排行榜 `/api/ranking` | 100% | 有 UI（`Rank.vue`）但接口存在竞态与「读接口写库」问题 | 🔧 修 |
| 道具/伙伴的 `cargoDetails`/`tradeDetails` 加成明细 | 100% | 数据进了 store 但**模板从不渲染** | ✅ 补一处展示（极小成本，直接提升「信息透明」观感） |

### 2.5 E 类：后端工程质量（P1/P2）

| # | 问题 | 代表位置 |
|---|---|---|
| E1 | 上帝类：`TravelService` 969 行、`TavernService` 508 行，混着业务规则、随机数、文案模板、硬编码常量池 | `TravelService.java`、`TavernService.java:40-79` |
| E2 | `Map<String,Object>` 汤：跨层用裸 Map 传结构，字段名靠约定（同一含义有 `buy_price`/`buyPrice`/`current_sell_price` 三种叫法） | `SharedService` 全线、`MarketService.java:49-84` |
| E3 | 吞异常：`catch (Exception e) { return List.of(); }` 等 8 处，故障表现为「没有成就/没有声望」，无告警 | `AchieveService.java:35-39,171-178`、`ReputationService.java:39-42,56-59`、`EffectCalculator.java:46-52` |
| E4 | 无全局异常处理（全仓无 `@RestControllerAdvice`），`Result` 永远 HTTP 200 且无 `code` | — |
| E5 | 硬编码业务常量：城市 1–5、商品 1–8、休息费用、价格区间、事件链、伙伴池、道具池散落在 Java 里，与数据库重复 | `CityUtils`、`PriceService.java:44-56`、`TravelService.java:66-113`、`TravelController.java:113-121` |
| E6 | MyBatis-Plus 与 `JdbcTemplate` 混用无边界：`city_reputation` 无实体无 Mapper；`player_quest` 无 Mapper，全靠拼 SQL | `ReputationService`、`QuestService` |
| E7 | 无 schema 版本化（无 Flyway/Liquibase/`schema.sql`），这是所有「表可能尚未创建」注释的根因 | — |
| E8 | SQL 缺陷：`SELECT *` 约 20 处；`findLogsByUserId` 无 LIMIT 且被一次购买调用两次；`EventTemplateMapper` 用 `ORDER BY RAND()`；`findAllActive` 返回全服事件却当成本城事件用 | 各 mapper |
| E9 | 可测性差：`new Random()`、`Math.random()`、`LocalDateTime.now()`、`new ObjectMapper()` 到处直接调用，无法注入 Clock/Random | `TravelService.java:35`、`SupplyRegenTask.java:19`、`EffectCalculator.java:18-19` |
| E10 | 日志：`com.sim.merchant: debug` 会打印每条 SQL 与参数（含注册时的密码参数） | `application.yml:28-33` |

### 2.6 F 类：前端工程质量（P1/P2）

| # | 问题 | 代表位置 |
|---|---|---|
| F1 | 路由只有 4 条，5 个主页面靠 `?tab=` 在 `Home.vue` 内部 `v-if` 切换，`views/` 之间互相 import | `router/index.js:7-16`、`Home.vue:244-247` |
| F2 | 状态无 action：8 处直接 mutate 单例 store；同一份数据有三套来源（store / `Inventory` 自己的 ref / `Tavern` 回写） | `playerStore.js`、`Inventory.vue:119-121` |
| F3 | 5 处重复「刷新状态 + 同步 + 查成就 + 拉列表」链路 | `Home`、`MarketInfo`、`Shop`、`Inventory`、`Tavern` |
| F4 | 无 axios 实例/拦截器：32 个 API 各自拼 header、各自 `.then(r => r.data)`；`request.js` 与 `api.js` 两套返回约定 | `api.js:19-129`、`request.js` |
| F5 | 空 catch 伪装成空数据（「暂无排名」其实是请求失败）；付费操作无 in-flight 锁，可重复扣钱 | `Rank.vue:81-96`、`Inventory.vue:158-163`、`Tavern.vue:10-82` |
| F6 | 测试存在但不可发现：3 个 `node:test` 文件全绿，`package.json` 没有 `test` 脚本、没有 lint/format | `package.json:9-25` |
| F7 | 稀缺度标签永远不显示：后端返回 `HIGH/MEDIUM/LOW`，前端比较中文 `紧缺/充足`，且单测 fixture 也用中文，**测试绿着把 bug 藏住了** | `priceReasons.js:10-12`、`priceReasons.test.js:13-19` |
| F8 | 成就误报：`completedAchieveIds` 只在内存，刷新后所有历史成就被当成「新达成」再弹一次 | `playerStore.js:93-109` |
| F9 | 性能：Vant 全量注册（CSS 263 KB / JS 452 KB）、4 个 tab 全静态进首包、`bgday.png` 3.14 MB 直接进首屏 | `main.js:5-16`、`Home.vue:244-247` |
| F10 | 无 TS / 无 JSDoc，7,000 行源码零编译期类型检查 | `jsconfig.json` 无 `checkJs` |
| F11 | 未使用代码：`getReportByYear`、`getHallOfFame`、`hirePartner`、`replacePartner`、`deepReports`、`ChevronRight`、`@` 别名（0 次使用） | — |

### 2.7 G 类：文档与仓库卫生

- `docs/superpowers/` 13 篇 / 7,885 行，是 AI 协作过程留痕，包含大量「Step 1/Step 2」式执行清单和已被推翻的方案。**保留 2 篇、重写 1 篇、其余归档删除。**
- `mainmember/` 5 篇 / 1,691 行，其中 `ARCHITECTURE.md`（设计决策：为什么用 `city_goods_price` 中间表、为什么用 SpEL、为什么槽位不用 JSON）**内容有价值**，应提炼成面向读者的 `docs/architecture.md`；`noteTemp.txt`（课程作业要求草稿）应删除。
- 根目录 `findings.md` / `progress.md` / `task_plan.md` 是上一轮 AI 会话的临时文件，与仓库无关。

---

## 3. 改善总策略

### 3.1 三条主线（按顺序，不并行）

```
可信  →  完整  →  好讲
(安全+数据)  (1 条演示闭环)  (README/截图/讲解)
```

**不要反过来先做「加玩法」**。招聘方不会因为你多做了一个酒馆小游戏而忽略「数据库跑不起来」。

### 3.2 取舍规则（Scope Control）

对每个未完成功能，只允许三种处置，不允许「先放着」：

| 处置 | 判据 | 应用到 |
|---|---|---|
| **补全** | 后端 ≥ 70% 完成 **且** 能串进「情报→采购→运输→销售」主循环 | 委托任务、城市声望、价格解释层、加成明细 |
| **最小可用** | 后端有数据但玩法价值弱 | 城市事件（只做「标出受影响商品 + 倍率」） |
| **删除** | 后端有端点但玩法里没有这个动作，或前端 0 入口且不在主循环上 | `POST /item/equip`、名人堂、`/report/settle`（改为内部/管理端点）、`event_chain` 死表、`player_chain_progress`、`GameController`、`Quest`/`UserDTO` 空壳 |

> **反面教材**：`priceExplanation` 后端算得比谁都细（稀缺度 / 时间桶 / 特产地折扣 / 连续交易衰减 / 事件倍率 / 快照版本），前端一个字段都没用。这种「只做了一半的用心」比不做更伤——它证明你思考过，却没走完。要么展示，要么删掉。

### 3.3 六个关键技术决策（需要你拍板）

| # | 决策点 | 建议 | 理由 |
|---|---|---|---|
| D1 | **认证方案** | **Spring Security + JWT（无状态）**，`Authorization: Bearer`，`OncePerRequestFilter`；登录返回 `{token, user}`，`user` 用 `UserDTO` | 比 Session+Cookie 更能体现「我懂现代前后端分离」；改动集中在 1 个 Filter + 1 个工具类。**若想省事，Session + HttpOnly Cookie 也完全可接受**，务必二选一，不要继续用 header |
| D2 | **建库方式** | **Flyway**：`V1__baseline.sql`（现有 23 张表的 `--no-data` 导出，已为你恢复在 `db-schema-recovered.sql`）+ `V2__seed_data.sql`（城市/商品/物价/路线/事件模板/任务模板） | 只要 `./mvnw spring-boot:run` 就自动建库，这是「clone 即跑」的核心。`schema.sql` 也行，但 Flyway 是简历加分项 |
| D3 | **状态管理** | **保留轻量 reactive store，但补 action 层**；**可选**迁 Pinia | 迁移成本约 0.5 天，收益是「行业标准」。如果时间紧，补 action + 单一数据源更划算 |
| D4 | **JS 还是 TS** | **保持 JS**，但给 `api.js` 和 store 加 JSDoc 类型注释 | 全量 TS 迁移 2 天以上，性价比低；JSDoc 能拿到 80% 的编辑器收益 |
| D5 | **部署** | **Docker Compose（mysql + backend + nginx）** 做「一条命令起全栈」；公网 demo 选一台轻量云主机或 Railify/Zeabur 类平台 | GitHub Pages 只能托管前端，Spring Boot 必须另找地方。**若短期无法公网部署，就录 60 秒 GIF + 3 分钟视频**，效果不亚于 demo |
| D6 | **是否引入 Spring Cloud / Spring AI**（原课程加分项） | **不在主线内**。若时间富裕，作为 P7 实验分支：用 LLM 生成事件文案，但**必须**有模板兜底 + 结果缓存 + 成本上限 + 可关闭开关 | 微服务会显著提高运行与讲解成本，且掩盖项目真正的亮点；AI 文案是「锦上添花」，不能替代「可信」 |

### 3.4 你的真实卖点（README 和面试都要围绕这三点）

1. **确定性定价系统**：不是 `Math.random()` 每次刷新都变，而是 `5 分钟时间桶 + (cityId, goodsId, bucket) 哈希种子 + 基点整数运算`。同一桶内价格恒定、可复现、可写确定性单测（`PriceServiceDeterministicTest` 已存在）。
   → 这是全项目最值得讲的一段：**它把「随机」变成了「可测试的确定性伪随机」，直接解决了情报玩法不可信的问题。**
2. **数据驱动的玩法引擎**：事件效果不是硬编码 `if/else`，而是存在 `event_template.effect_formula` 里的 SpEL 表达式，运行时注入 `dangerRate/luck/guardBonus/goodsQty` 等 10 余个变量求值。
   → 讲「为什么这么设计」+「它的代价是什么」（安全性需要沙箱：现在用的是 `StandardEvaluationContext`，公式若能由外部写入就等价于 RCE，这是个很好的自我批判点）。
3. **货币精度与服务端权威**：全链路 `BigDecimal` + 服务端定价 + 属性动态聚合（基础值 + 伙伴 + 道具实时计算，不存冗余字段）。
   → 讲「我如何避免浮点误差」和「为什么身份/数值必须来自服务端」。

---

## 4. 详细实施计划

> 任务卡格式：**目标 / 改动 / 做法 / 验收 / 工时 / 依赖**。
> 工时按「每天投入 2–3 小时」估算，标注 `d` 为工作日。

### 本轮完成情况（2026-12-13，v1.1）

| 任务 | 结果 | 验证方式 |
|---|---|---|
| T0.1 版本库基线 | ✅ 已建立 git 仓库；清理前已打包备份到仓库外的 `merchant-project-backup-20261213.zip` | `git log` / `git status` |
| T0.2 仓库卫生 | ✅ 删除 `.superpowers/`、`.claude/`、`findings.md`、`progress.md`、`task_plan.md`、`uploads/`、`.github/java-upgrade/`；`docs/superpowers` 与 `mainmember` 归档到 `docs/archive/` | 根目录只余 4 个目录 + 7 个文件 |
| T0.3 数据库脚本化 | ✅ Flyway V1（20 张表基线）/ V2（世界初始数据）/ V3（数据规整）/ V4（唯一键与索引） | **在全新空库上从零建库成功**，20 张表 + 种子数据（5 城 / 8 商品 / 40 物价 / 14 路线 / 20 事件 / 20 成就 / 16 委托） |
| T0.4 配置外置 | ✅ 口令改为 `${DB_PASSWORD:}` 环境变量；本地口令放 `application-local.yml`（已 gitignore） | `git grep -i 123456` 无结果 |
| T0.5 CI | ✅ `backend.yml`（MySQL service + `mvn verify`）、`frontend.yml`（`npm ci` + `npm test` + `npm run build`） | 待首次 push 后确认 |
| T1.4 参数校验与原子扣减 | ✅ 购/卖/道具三类请求改用 DTO + Bean Validation；Service 二次校验；`reduceQuantity` 增加 `quantity >= ?` 条件 | **负数量购买已从「凭空加钱」变为 HTTP 400 且数据零变化**；0 / 9999 / 缺字段 均被拒 |
| T2.1 `max_supply` 失效 | ✅ `findGoodsByCity` 补选 `max_supply`，实体去掉 `@TableField(exist=false)` | 实测：supply 153→10 时稀缺度 26→1871 基点，价格 13.43→15.86 |
| T2.2 背包丢货 | ✅ `JOIN city` 改 `LEFT JOIN` + `COALESCE` | 代码层修复，待补集成测试 |
| T2.6 统一异常出口 | 🟡 部分完成：新增 `GlobalExceptionHandler` 接管参数校验类异常（400 + 明确文案），业务异常仍由各 Controller 兜底 | 非法请求返回 `{"success":false,"msg":"购买数量必须大于 0"}` |
| 附带发现 C9/C10 | ✅ 成交价与展示价统一到同一实现，并补了锁定该不变量的单测 | 实测扣款 14.33 == 展示价 14.33；`PriceServiceDeterministicTest` 新增 1 个用例 |

> 备份包位于仓库上级目录（`E:\E\project\merchant-backup-20261213.zip`），
> 内容为清理前的全部过程文档与待删文件，确认无需后可直接删除。

### 本轮完成情况（2026-12-14，v1.2）

| 任务 | 结果 | 说明 |
|---|---|---|
| T6.2 截图与演示素材 | ✅ 完成 8 张真实运行界面截图（WebP，共 180 KB），已接入 README 首屏与「界面一览」 | 本地 MySQL + Flyway + `npm run dev` 实跑，注册新号走完「买货 → 旅行 → 触发事件 → 打探情报」流程后逐页截取；移动端视口 500×969 |
| README 完整化 | ✅ 首屏三图并排 + 9 个页面的分组展示 + 「截图来自实际运行版本」的说明 | 图片路径已校验 |
| 顺带发现 | C11（酒馆弹窗暴露内部批次 UUID）、C12（城市事件类型显示英文 `famine`） | 均为 1 行级小改，留待下一轮 |

> 未做动图：GIF/视频需要屏幕录制，当前环境只能逐帧截图，合成出来的效果反而廉价，
> 因此先用 8 张静态图；正式投递前建议用本地录屏补一段 30–60 秒 GIF（见 T6.2 原始要求）。

### 本轮完成情况（2026-12-14，v1.3）

| 任务 | 结果 | 验证方式 |
|---|---|---|
| T1.1 可信身份（JWT） | ✅ Spring Security + jjwt；`JwtAuthFilter` 解析 Bearer 后仍写入 request attribute，**45 个 Controller 方法零改动** | 无令牌/伪造令牌/`X-User-Id: 1` 均返回 **401**；带令牌正常 200 |
| T1.2 登录响应去密码 | ✅ 新增 `UserDTO` / `LoginResponse`；`User.password` 加 `@JsonIgnore`；前端只存 `auth_token` + 6 个字段的用户信息 | 登录响应体中无 `$2a$`；localStorage 只有 `auth_token`/`auth_user` |
| B5 错误语义 | ✅ 未认证 → 401 JSON；权限不足 → 403 JSON；密码错误 → 200 + `success:false` | curl 逐项验证 |
| 越权收口 | ✅ `PUT /api/users` 与 `POST /api/users/{id}/avatar` 改为以令牌里的 userId 为准 | 改他人密码/头像的路径已关闭 |
| C11 批次 UUID | ✅ 情报徽标不再显示内部批次号，只保留「免费打听 / 过期时间」 | 截图重拍 |
| C12 事件英文码 | ✅ 新增 `CityEventTypes` 字典，接口返回 `typeLabel`；前端补英文码 → 中文映射 | 实测 `bandit_raid → 山贼袭扰`、`famine → 欠收` |
| F7 稀缺度标签 | ✅ 前端改为按 `HIGH/MEDIUM/LOW` 映射（原来比较中文，永远不显示） | 新截图可见「充足 / 特产」标签 |
| 单元测试 | ✅ 新增 6 个 `JwtServiceTest`（往返、换密钥、篡改、过期、垃圾串、TTL）；前端新增 6 个映射用例 | 后端 24 个 / 前端 37 个全绿 |

> 未做：T1.3（`effectValue` 白名单，仍可从请求体传数值）、T1.5（`/api/report/settle` 仍对任意登录用户开放）。

### 本轮完成情况（2026-12-15，v1.4）

| 任务 | 结果 | 验证方式 |
|---|---|---|
| T1.3 关闭 `effectValue` 越权 | ✅ 删除 `POST /api/partner/hire`、`/api/partner/replace`、`/api/item/equip` 三个只接受客户端数值、且前端从未调用的接口及其 Service 方法；伙伴/道具数值现在只来自服务端的事件池与酒馆池 | 端点已不存在；全仓无 `effectValue` 入参 |
| T1.5 下线手动结算 | ✅ 删除 `POST /api/report/settle`（年度结算仍由 `ReportService.addDays` 在满 360 天时自动触发） | 端点 404 |
| T3.1 委托任务前端 | ✅ `api.js` 增加 4 个委托接口；酒馆新增「委托布告」面板（进行中 + 可接取，含赏金 / 货物×数量→目的城 / 难度 / 时限 / 声望）；商路页顶部显示进行中摘要条；`util/questView.js` 负责字段归一与倒计时 | 浏览器实测：接单 → 买货 → 启程 → 到达自动结算 |
| 委托数据修复（V5 迁移） | ✅ 16 条模板去重为 8 条；给长安补 2 条委托；每座城市至少一条 0 声望可接的入门委托（原先洛阳/敦煌/楼兰的起步单要求 5–20 声望，新手看不到任何委托） | `from_city_id` 覆盖 1–5 城，共 10 条 |
| 接单去重 | ✅ 已接过的模板不再出现在可接列表；`acceptQuest` 二次校验拒绝重复接取 | 重复接取返回「这份委托你已经接过了，先完成或放弃它」 |
| 顺带修复的 3 个隐性 Bug | ① `TravelService.bonusTriggers` 只写不读 → 委托完成 / 获得伙伴 / 护卫减免等提示全部丢失；② 委托赏金被行程后段的 `updateUser(整实体)` 覆盖；③ 完成委托只扣一行货物且不清理 ×0 行，货物分散在多行时扣不动 | 实测余额 1079.97 → 1366.97（+260 赏金 +64 首访 −37 路费），事件文案出现「✅ 委托完成：长安军需急递！奖励+260.00💰」 |
| 测试 | 新增 `questView.test.js` 7 例；前端 44 例、后端 24 例全绿 | `npm test`、`./mvnw test` |
| README | 新增「委托布告」截图与功能条目，移除「委托任务待开发」 | 截图 `docs/images/09-quests.webp` |

### 本轮完成情况（2026-12-15，v1.5）

| 任务 | 结果 | 验证方式 |
|---|---|---|
| T3.2 价格解释层 | ✅ 行情表每行新增 `?` 按钮，展开「基准买价 → 供给稀缺 → 时间桶波动 → 本地特产 → 连续买入/卖出衰减 → 城市事件 → 快照时间」；新增 `util/priceBreakdown.js`（基点→百分比、带符号、快照时间、明细行组装）与 7 个单测 | 实测面板：`为什么是 14.31？` 基准 17.56 ×(1+2.5%)×0.75×1.06，与成交价一致 |
| T3.3 城市声望 | ✅ 后端 `getReputations` 附带 `buyDiscount / sellBonus / nextLevelAt`（与买卖结算共用 `bonusFor`）；新增 `ReputationServiceTest`；前端行情页显示声望条（档位 / 数值 / 优惠 / 升级门槛），买入后自动刷新 | 实测：`熟客 · 声望 20 · 买入 -3% · 卖出 0% · 再 20 点升级` |
| T6.4 一键启动 | ✅ 新增 `docker-compose.yml`（MySQL 8 healthcheck + backend + nginx 前端 8080）、两个多阶段 `Dockerfile`、`nginx.conf`（SPA 回退 + `/api` 与 `/images` 反代 + 20MB 上传）、`.dockerignore`、`.env.example` | ⚠️ **本会话环境没有 Docker，未实际构建运行**；`docker-compose.yml` 已用 js-yaml 校验语法 |
| 顺带加固 | ✅ JWT 过滤器增加「用户仍存在」校验：重置数据库 / 删号后残留的旧令牌返回 401（此前会在业务层 NPE → 500） | 实测：删号后旧令牌 401，正常令牌 200 |
| 验证环境说明 | 本轮 `Start-Service MySQL80` 被拒（Access denied），改用**独立数据目录的临时 MySQL 实例（端口 3307）**完成验证 | 全新空库上 Flyway V1–V5 一次通过；后端 26 例、前端 51 例全绿；浏览器实测行情页 |
| README | 新增「价格构成」「城市声望」功能行与价格明细截图；快速开始改为 Docker Compose 优先、本地运行次之 | 截图 `docs/images/10-price-breakdown.webp` |

### P0 · 仓库可交付基线

#### T0.1 建立 git 仓库与首次提交
- **目标**：有清晰起点，后续每个任务一次 commit。
- **改动**：仓库根目录。
- **做法**：
  1. 先写根 `.gitignore`（见 T0.4），**再** `git init`，确保 `node_modules/`、`dist/`、`target/`、`uploads/`、`.claude/` 不会被提交；
  2. `git add -A && git commit -m "chore: baseline import of existing project"`；
  3. 之后每个任务卡一个 commit，消息用 `type(scope): subject`（`feat/fix/refactor/docs/chore`）。
- **验收**：`git log --oneline` 至少 1 条；`git status` 干净；`git ls-files | wc -l` 不含 `node_modules`。
- **工时**：0.2d
- **依赖**：无

#### T0.2 清理仓库卫生（一次性删干净）
- **目标**：根目录只留「作品」和「文档」，删掉「工作现场」。
- **删除**：`.superpowers/`、`.claude/`、`.github/java-upgrade/`、`.github/modernize/`、`findings.md`、`progress.md`、`task_plan.md`、`uploads/`（8 张测试头像）、`merchantSim-frontend/dist/`、`merchant-backend/HELP.md`、`mainmember/noteTemp.txt`。
- **归档**：把 `mainmember/{ARCHITECTURE,PROJECT-OVERVIEW,QUICK-REFERENCE}.md` 与 `docs/superpowers/specs/2026-06-20-market-trade-optimization-design.md` 提炼后放进 `docs/`；其余 12 篇搬去 `docs/archive/` 或直接删除（**不提交到公开仓库**）。
- **验收**：`Get-ChildItem -Force` 只剩 `merchant-backend/`、`merchantSim-frontend/`、`docs/`、`sql/`、`README.md`、`ROADMAP.md`、`LICENSE`、`.gitignore`、`.editorconfig`。
- **工时**：0.3d
- **依赖**：T0.1

#### T0.3 数据库脚本化（本项目最关键的一步）
- **目标**：任何人 clone 后一条命令就能建库。
- **改动**：新增 `merchant-backend/src/main/resources/db/migration/V1__baseline.sql`、`V2__seed_data.sql`；`pom.xml` 加 `flyway-core` + `flyway-mysql`；`application.yml` 开 `spring.flyway.enabled=true`。
- **做法**：
  1. **已有素材**：本次审计已把本机库结构导出到仓库根 `db-schema-recovered.sql`（`mysqldump --no-data`，23 张表）。以它为 `V1__baseline.sql` 的起点，**删掉** `city_goods_price_backup_20260620`、`player_chain_progress`、`event_chain` 三张表，补上 `UNIQUE KEY uk_user_year (user_id, year_number)` 到 `annual_report`、`KEY idx_user_create (user_id, create_time)` 到 `travel_log`。
  2. `V2__seed_data.sql` 用 `mysqldump --no-create-info` 导出 `city / goods / city_goods_price / route / event_template / achievement / quest_template` 七张**配置表**（不含用户数据），并把 `m_user` 的初始化逻辑留在代码里。
  3. 本机验证：新建空库 `merchant_sim_fresh` → `spring.flyway.url` 指向它 → 启动 → 表结构与 seed 数据齐全。
- **验收**：`DROP DATABASE merchant_sim; CREATE DATABASE merchant_sim;` 后执行 `.\mvnw spring-boot:run`，应用自动建表并写入种子数据，登录/购物/旅行全部可用。
- **工时**：0.5d
- **依赖**：无（可与 T0.1 并行）

#### T0.4 配置外置 + 根级 `.gitignore` / `.editorconfig` / `LICENSE`
- **目标**：仓库里不出现任何密钥；新环境一条命令配置。
- **改动**：`application.yml`（改为 `${DB_URL:...}` 占位）、新增 `application-local.yml.example`、`.env.example`、根 `.gitignore`、`.editorconfig`、`LICENSE`（MIT）。
- **做法**：`url: ${DB_URL:jdbc:mysql://localhost:3306/merchant_sim?...}`、`username: ${DB_USER:root}`、`password: ${DB_PASSWORD:}`；日志级别 `com.sim.merchant: info`，需要看 SQL 时用 `--debug` profile。
- **验收**：`git grep -i "123456"` 无结果；不建 `.env` 时用默认值也能连本机库。
- **工时**：0.2d
- **依赖**：无

#### T0.5 CI：GitHub Actions 跑通 build + test
- **目标**：README 顶部能挂绿色 CI 徽章（对招聘方的信任加成极高）。
- **改动**：`.github/workflows/backend.yml`、`.github/workflows/frontend.yml`。
- **做法**：
  - backend：`actions/setup-java@v4`（temurin 17）+ `services: mysql:8` + `./mvnw -B verify`；
  - frontend：`actions/setup-node@v4`（22）+ `npm ci` + `npm run build` + `npm test`（T5.1 加脚本后）。
- **验收**：push 后 Actions 全绿；README 徽章可点击。
- **工时**：0.3d
- **依赖**：T0.3（测试需要能自动建库）、T5.1

> **P0 完成标志**：别人 `git clone` → `docker compose up`（或 `mvnw spring-boot:run` + `npm run dev`）→ 能注册、能买东西、能旅行。**在这之前不要动任何玩法代码。**

---

### P1 · 安全与越权闭环

#### T1.1 引入可信身份（JWT）
- **目标**：身份不再由客户端声明。
- **改动**：`pom.xml`（`spring-boot-starter-security` + `jjwt`）、新增 `config/SecurityConfig.java`、`config/JwtAuthFilter.java`、`service/AuthService.java`、`controller/AuthController.java`（`POST /api/auth/login`、`POST /api/auth/register`、`GET /api/auth/me`）、`AuthInterceptor`（废弃或改为解析 JWT 后仍写 request attribute，**双轨期保持 Controller 签名不变**，降低改动量）。
- **做法**：
  1. 登录校验通过 → 签发 `sub=userId, exp=7d` 的 JWT（HS256，密钥从环境变量读）；
  2. `JwtAuthFilter` 解析 `Authorization: Bearer`，失败/缺失 → 返回 401 JSON（`Result.fail("未登录")`），**不要**再落到 400/500；
  3. **兼容期**：Filter 解析成功后仍 `request.setAttribute("userId", id)`，于是 **45 个** Controller 处理方法一行都不用改；
  4. 前端 `api.js` 去掉 `X-User-Id`，改为 axios 实例 + 请求拦截器注入 token。
- **验收**：
  - 不带 token 访问 `/api/game/status` → **401**；
  - 带别人的 token / 伪造 token → 401；
  - 改 localStorage 里的 userId 不再有任何作用。
- **工时**：1d
- **依赖**：T0.4

#### T1.2 登录/注册响应裁剪，清理本地凭据
- **目标**：密码哈希永不出服务端。
- **改动**：`domain/dto/UserDTO.java`（复用现有空壳）、`AchieveService`/`TravelController` 返回处、`Login.vue`、`playerStore.js`。
- **做法**：`User.password` 加 `@JsonIgnore`（一行止损）+ 登录/注册统一返回 `LoginResponse{token, user: UserDTO}`；前端只持久化 `{id, username, avatar, signature}`；启动时检测旧格式 `localStorage.user` 并删除重登。
- **验收**：登录响应体 `grep -i "\\$2a\\$"` 无结果；localStorage 里 `user` 只有 4 个字段。
- **工时**：0.3d
- **依赖**：T1.1

#### T1.3 参数白名单化（`effectValue` 不再来自客户端）
- **目标**：堵住「免费获得 999999 护卫」。
- **改动**：`PartnerController`、`ItemController`、`PartnerService.hire/replace`、`ItemService.equip`。
- **做法**：请求体只允许 `{partnerType}` / `{itemType, slotIndex}`；服务端按 `partnerType` 从**配置表**（`partner_template`，P4 阶段迁出）查 `effectType/effectValue`；查不到直接 400。若时间不够，退一步：在 Service 里用 `switch(partnerType)` 返回固定数值。
- **验收**：`POST /api/partner/hire {"effectValue":999999}` 无法影响结果（多余字段被忽略）。
- **工时**：0.3d
- **依赖**：T1.1

#### T1.4 数值校验 + 原子扣减
- **目标**：所有 `quantity/slotIndex/amount` 有上下界，扣减不允许为负。
- **改动**：`ShopController`、`ItemController`、`TravelController`、`PlayerGoodsMapper`、`PlayerItemMapper`、`ShopService`。
- **做法**：
  1. Controller 层加 `@Valid` + 自定义 DTO（`BuyRequest{@Min(1) @Max(999) Integer quantity, @NotNull Integer goodsId}`）；
  2. Service 层再校验一次（不信任 Controller）；
  3. Mapper 改条件更新：`UPDATE player_goods SET quantity = quantity - #{qty} WHERE id = #{id} AND quantity >= #{qty}`，检查返回影响行数，为 0 抛 `BusinessException("持有量不足")`。
- **验收**：
  - `quantity:-10` → 400 且**余额、库存、货物行均不变**（本次复现的那个漏洞）；
  - `quantity:0` → 400；
  - 并发两次「卖 1 件只剩 1 件」→ 只有一次成功。
- **工时**：0.5d
- **依赖**：无（**这一条可以在 P0 之前单独先做，因为它最危险**）

#### T1.5 移除/收口危险端点
- **目标**：调试后门下线。
- **改动**：`ReportController.manualSettle`、`ItemController.equip`、`WebConfig`（CORS、`/images/**`）。
- **做法**：`/report/settle` 加 `@PreAuthorize("hasRole('ADMIN')")` 或直接删除（年度结算本来由 `addDays` 自动触发）；`/item/equip` 整段删除；CORS 白名单化（dev 用 `http://localhost:5173`，prod 用环境变量）；`/images/**` 纳入鉴权或改为随机文件名 + 目录不可枚举。
- **验收**：普通用户调用 settle → 403/404；CORS 只放行配置的源。
- **工时**：0.3d
- **依赖**：T1.1

#### T1.6 明文密码迁移 + 上传校验
- **目标**：消除历史脏数据与上传风险。
- **改动**：新增一次性 `CommandLineRunner`（`PasswordMigrationRunner`）、`UserService.uploadFile`。
- **做法**：启动时把不满足 `^\$2[aby]\$` 的 `password` 全部 BCrypt 化（**注意先备份**）；上传限制 `image/jpeg|png|webp` + 5MB + 用真实扩展名而非固定 `.jpg`。
- **验收**：库内 `SELECT COUNT(*) FROM m_user WHERE password NOT LIKE '$2%'` = 0；上传 `.exe` 被拒。
- **工时**：0.3d
- **依赖**：T1.1

---

### P2 · 经济与数据正确性

#### T2.1 修复 `max_supply` 失效（稀缺度定价复活）
- **改动**：`CityGoodsPriceMapper.findGoodsByCity` 的 SELECT 补 `cgp.max_supply AS maxSupply`；`CityGoodsPrice.java` 去掉 `@TableField(exist=false)`；同时修 `regenAllSuppliesFallback` 的硬编码 100。
- **做法**：补列后 `PriceService` 现有逻辑即可生效（它已经写好 `maxSupplyObj instanceof Number` 分支，只是永远走不到）。
- **验收**：把某城某商品的 `supply` 改到 10（`max_supply=100`）→ 前端价格上浮约 18%（`scarcityBasisPoints ≈ 1800`）；改回后恢复。
- **附带**：库内存在 `supply(155) > max_supply(100)` 的脏数据，写一条 `UPDATE ... SET max_supply = GREATEST(max_supply, supply)` 或清洗 supply。
- **工时**：0.3d
- **依赖**：无

#### T2.2 背包丢货修复
- **改动**：`PlayerGoodsMapper.findPlayerGoodsWithDetail` 的 `JOIN city` → `LEFT JOIN city`，`bought_city_name` 用 `COALESCE(c.name,'未知')`。
- **验收**：手工插入一条 `bought_at_city_id IS NULL` 的 `player_goods` → 背包仍能看到该货物。
- **工时**：0.1d

#### T2.3 年度结算与排行榜修正
- **改动**：`AnnualRankingMapper` upsert（把 `rating_score` 赋值移到最后，或改用 MySQL 8 的 `AS new` row alias）、`ReportService.settleAnnualReport`（`year_best_goods_id` 置空改为显式 UPDATE）、`annual_report` 唯一键、`ReportService.getRanking`（去掉读接口里的写库）。
- **验收**：连续两次结算同一用户 → 只有一条 `annual_report`；`year_best_goods_id` 被真正清空；`GET /api/ranking` 不产生 UPDATE（开 SQL 日志确认）。
- **工时**：0.5d

#### T2.4 去掉金额链路上的 `double`
- **改动**：`PlayerStatService.aggregate`（负重合计改 `BigDecimal.add`）、`ReputationService.getReputationBonus` 返回 `BigDecimal[]`、`ReportService.calcRatingScore`。
- **做法**：把 `usedWeight += weight.doubleValue() * qty` 改成 `usedWeight = usedWeight.add(weight.multiply(BigDecimal.valueOf(qty)))`；百分比一律用基点整数（项目里 `PriceService` 已经是这个范式，**把它推广到全项目**）。
- **验收**：新增「金额守恒」单测（见 T4.5）通过，且 `git grep -n "doubleValue()" src/main/java` 只剩展示层。
- **工时**：0.5d

#### T2.5 并发原子化
- **改动**：`TavernService.inquirePrice`（免费次数）、`tryAcquirePartner/tryAcquireItem`（槽位）、`ReputationService.addReputation`（等级派生）。
- **做法**：
  - 免费次数：改为「对 `m_user` 行 `SELECT ... FOR UPDATE`」，或建 `tavern_inquiry_log(user_id, day, seq)` 带唯一键 `(user_id, day, seq)` 用插入冲突判断；
  - 槽位：用单条 `INSERT ... SELECT COALESCE(MIN(slot),1) ... WHERE NOT EXISTS(...)`，或捕获 `DuplicateKeyException` 重试一次（DB 已有 `uk_user_slot`）；
  - 声望 `level` 不再落库，改为由 `reputation` 派生（消除写竞态）。
- **验收**：写一个并发测试（`CountDownLatch` + 10 线程）证明免费次数不会被超发、槽位不会重复。
- **工时**：0.7d

#### T2.6 统一异常出口
- **改动**：新增 `exception/BusinessException`、`exception/GlobalExceptionHandler`（`@RestControllerAdvice`）、`Result` 加 `code` 字段、所有 `catch (RuntimeException e) { return Result.fail(e.getMessage()) }` 改为直接抛。
- **验收**：故意触发 NPE → 前端收到 `{code:50000, msg:"服务器开小差了"}` 而非 `/ by zero`；业务异常 → 400 + 可读文案；SQL 细节只进日志。
- **工时**：0.5d

---

### P3 · 玩法闭环（把「半成品」变成「完成品」）

> 只做**一条**能完整演示的闭环：**情报 → 采购 → 接单 → 运输 → 送达结算 → 声望/成就反馈**。这是面试演示的黄金路线。

#### T3.1 委托任务前端（性价比最高的补全）
- **改动**：`api.js` 加 4 个函数；新增 `views/Quests.vue`（或作为 `Tavern.vue` 的一个面板）；`Home.vue` 增加入口 + 顶部「进行中任务」角标。
- **做法**：列表（可接/已接/剩余时间）→ 接取（校验 3 个上限）→ 在「商路」页显示「本单需送 X 件 Y 到 Z」→ 到达自动完成 → 结算 toast + 声望/金钱变化。
- **验收**：一条完整可录屏的链路：接单 → 买货 → 出发 → 到达 → 「委托完成 + 200💰」→ 任务列表清空。
- **工时**：1d
- **依赖**：T1.1（需要稳定身份）

#### T3.2 展示价格解释层（把已经算好的东西用起来）
- **改动**：`MarketInfo.vue` 商品行展开/点击 → 一个「为什么是这个价」小卡片，展示 `scarcityLevel`（**先修 F7 的大小写映射**）、`specialtyDiscountBasisPoints`、`buyDecayBasisPoints`、`eventMultiplier`、`snapshotTime`。
- **验收**：切换城市/等待 5 分钟时间桶 → 卡片里的快照时间/版本号变化；特产城市显示「本地特产 −25%」。
- **工时**：0.5d

#### T3.3 城市声望展示
- **改动**：`api.js` 加 `getReputation`；`MarketInfo.vue` 或 `Profile.vue` 展示「本城声望 Lv.X：买入 −N% / 卖出 +M%」。
- **做法**：顺手修 `ReputationService` 里 `level` 中英混存（schema 默认值 `stranger` vs 代码写入中文）。
- **验收**：连续买卖 5 次 → 声望数字与折扣百分比同步变化。
- **工时**：0.3d

#### T3.4 城市事件显性化（最小可用）
- **改动**：`MarketInfo.vue` 在受影响的商品行打「事件」标记 + 倍率；事件横幅点开显示「影响哪些商品」。
- **做法**：后端 `MarketService` 已经在返回 `activeEvents`，只是 `findAllActive` 返回的是**全服**事件 —— 先按当前城市过滤（或用 `goodsId` 判断适用范围）。
- **验收**：人为插入一条 `city_event`（goods=丝绸，multiplier=1.3）→ 前端丝绸行显示 `+30% 事件`，价格确实上浮。
- **工时**：0.5d

#### T3.5 加成明细展示（顺手做，成本极低）
- **改动**：`Home.vue` 或 `Profile.vue` 渲染已在 store 里的 `cargoDetails/tradeDetails`（`guardDetails` 已经用了）。
- **验收**：雇佣一个 trade 伙伴 → 魅力旁出现「+2（老练商贾）」。
- **工时**：0.2d

#### T3.6 处置未完成项（删或藏）
- 删除 `/api/item/equip`、`getHallOfFame`（或补详情页）、`Quest`/`UserDTO` 空壳、`GameController`、`event_chain` 表、`player_chain_progress` 表、`city_goods_price_backup_*` 表。
- **验收**：`git grep -n "GameController\|@Deprecated"` 无命中性残留；数据库表数从 23 → 20。
- **工时**：0.3d

---

### P4 · 后端工程质量（面试前一周做）

#### T4.1 拆解上帝类
- `TravelService`（969 行）→ `TravelService`（流程编排）/ `EventResolver`（事件匹配 + 模板渲染）/ `EncounterSettlement`（损失与惩罚）/ `EventChainService`（事件链）/ `RewardService`（伙伴/道具获取）。
- `TavernService`（508 行）→ `PriceInquiryService` / `RouteInquiryService` / `TavernShopService`；把 `GUARD_POOL`/`ITEM_SHOP_POOL`/`GOSSIP_POOL` 迁到配置表。
- **验收**：单文件 ≤ 300 行；`TravelService.travel()` ≤ 100 行。
- **工时**：1.5d

#### T4.2 DTO 化（消灭 Map 汤）
- 为高频结构建 record：`ShopGoodsRow`、`TravelLogView`、`MarketIntelView`、`QuestView`、`PlayerStatsDTO` 补字段。
- 统一 JSON 命名策略（建议 **camelCase**），同步改前端字段（一次性大改，之后不再混用 `buy_price`/`buyPrice`）。
- **验收**：`git grep -c "Map<String, ?Object>"` 从实测 **137 处**降到 < 30（仅保留 `Result.data` 等泛用处）。
- **工时**：1.5d

#### T4.3 常量与配置表化
- 城市/商品/休息费用/事件链/伙伴池/道具池 → 数据库配置表 + 缓存（`@Cacheable` 或启动加载）。
- 删除 `CityUtils` 的硬编码介绍（`city.description_long` 列已存在但被 `@TableField(exist=false)` 屏蔽）。
- **验收**：新增一座城市只需插一行 SQL，不改 Java。
- **工时**：1d

#### T4.4 吞异常治理 + 可观测性
- 删除全部 8 处 `catch (Exception) { return List.of() }`，改为「记录 + 降级 + 明确语义」或 fail-fast。
- `EffectCalculator` 的 fallback 补齐所有消费键（现在缺 `loss_qty/money_loss/partner_chance/item_chance`，等于**静默取消负面事件**）。
- 加 `traceId`（MDC）、`spring-boot-starter-actuator`。
- **验收**：人为把一条 `effect_formula` 改成非法语法 → 日志有明确告警 + 该事件明确降级为「无事发生」而不是偷偷免罚。
- **工时**：0.7d

#### T4.5 测试金字塔（把「17 个测试」变成「可信的测试」）
- **单元**：`PriceService`（已有）、`TravelService`、`ShopService`、`AchieveService`、`QuestService`——前提是 T4.6 注入 `Clock`/`Random`。
- **集成**：Testcontainers MySQL 跑 Mapper（能抓住 `max_supply` 漏选、INNER JOIN 丢行这类 bug）。
- **契约**：`MockMvc` 覆盖 10 个 Controller 的成功 + 失败 + 401 路径。
- **不变量（重点）**：
  - 金额守恒：`money + Σ(库存成本) + 已花费用` 在一次买/卖后守恒；
  - 负数量永不产生负库存/负余额；
  - 同一时间桶内同一商品价格恒定。
- **把 `MerchantApplicationTests` 里的 `@SpringBootTest` 拆开**：纯函数测试不该启动整个 Spring 上下文。
- **验收**：`mvnw test` 可在**没有本地 MySQL** 的 CI 上跑通；覆盖率（JaCoCo）`service` 包 ≥ 60%。
- **工时**：1.5d

#### T4.6 消除时间与随机性耦合
- 注入 `Clock` bean 与 `RandomGenerator`（或 `Random` bean）；替换 `new Random()`（`TravelService`、`CityEventTask`、`PriceDriftTask`）、`Math.random()`（`SupplyRegenTask`）、`LocalDateTime.now()`（约 30 处）。
- **验收**：所有时间相关测试可注入固定 `Clock`；`git grep "new Random()\|Math.random()\|LocalDateTime.now()"` 仅在测试之外为 0。
- **工时**：0.7d

#### T4.7 SQL 治理
- 删除约 20 处 `SELECT *`；`findLogsByUserId` 加分页（`LIMIT`）；`EventTemplateMapper` 的 `ORDER BY RAND()` 改为带种子的 `ORDER BY CRC32(CONCAT(id, #{seed}))`；`findAllActive` 区分全服/本城；清理 6 个死方法。
- **验收**：`EXPLAIN` 关键查询走索引；日志页有分页。
- **工时**：0.5d

---

### P5 · 前端工程化与体验

#### T5.1 工具链补齐（当天完成，性价比最高）
- `package.json` 加 `"test": "node --test \"src/util/*.test.js\""`、`"lint": "eslint ."`、`"format": "prettier --write ."`；加 `eslint` + `eslint-plugin-vue` + `prettier` 依赖与配置。
- **验收**：`npm test` 31 个用例通过；`npm run lint` 无 error。
- **工时**：0.3d

#### T5.2 axios 实例 + 统一错误处理
- 新建 `src/api/client.js`：`axios.create({baseURL, timeout})` + 请求拦截（注入 token）+ 响应拦截（`res.data` 解包、`code !== 0` 抛错、401 → 清 state 跳登录）。
- 删除 `request.js` 的重复 `baseURL` 赋值。
- **验收**：后端返回 401 时自动回登录页；`api.js` 里 32 处 `{headers: headers()}` 全部消失。
- **工时**：0.5d

#### T5.3 store 加 action 层 + 单一数据源
- `playerStore` 增加 `actions: { loadStatus, buy, sell, travel, rest, useItem }`；`Inventory`/`Tavern` 不再各自存一份数据；`syncFromServer` 对 `null` 也做清空。
- **验收**：在 Tavern 雇佣伙伴后切到 Inventory，能立刻看到；`git grep "playerStore\.\w* ="` 只剩 store 内部。
- **工时**：0.8d

#### T5.4 加载/错误/空态三件套
- 抽 `useAsync`（`loading/data/error/retry`），所有 view 统一接入；删除全部空 catch。
- **验收**：断开后端后刷新每个页面，都有「加载失败 + 重试」而不是「暂无数据」。
- **工时**：0.6d

#### T5.5 修 4 个高收益前端 bug
- F7 稀缺度映射（`HIGH/MEDIUM/LOW`，并改测试 fixture）；F8 成就基线（首次静默初始化）；付费操作 in-flight 锁；`EventModal` 二选一禁止点遮罩关闭、失败不关闭。
- **验收**：每条都有对应的可复现步骤走一遍。
- **工时**：0.4d

#### T5.6 性能与体积
- 删除 17.9 MB 未引用图片；`bgday.png` → WebP（目标 < 200 KB）；Vant 改按需引入（`unplugin-vue-components` + `VantResolver`）；4 个 tab 改 `defineAsyncComponent`。
- **验收**：`dist` 总体积从约 4.0 MB（其中图片 3.3 MB、JS 452 KB、CSS 263 KB）降到 < 1 MB；首屏 CSS gzip < 40 KB。
- **工时**：0.5d

#### T5.7 路由与标题
- `index.html`：`lang="zh-CN"`、`<title>旅行商人 · 丝路贸易模拟器</title>`、`meta description`、OG 标签。
- 让 `market/inventory/tavern/profile/shop` 各自成为真实路由（tab 用嵌套路由或 `keep-alive`），加 404 catch-all。
- **验收**：直接访问 `/market` 可打开市场页；`/foo` 显示 404 页。
- **工时**：0.5d

---

### P6 · 作品化包装（决定「点开后的 60 秒」）

#### T6.1 README（最重要的一份文档）
建议结构与内容：

```
# 旅行商人 · 丝路贸易模拟器
[CI 徽章] [License 徽章] [Java 17] [Vue 3]

> 一句话：一个数据驱动事件 + 确定性定价的古代贸易模拟 Web 游戏（Spring Boot 3 + Vue 3）

[3 张截图 or 1 个 GIF，第一屏就要有]

## 功能
- 5 城 8 商品 40 组联动物价…
- 事件引擎：SpEL 公式驱动，20 个事件模板…
- 商路情报：酒馆打听 → 情报有效期 → 市场比价
- 委托任务 / 城市声望 / 成就与称号 / 年度报告 / 排行榜

## 技术亮点（重点写这 3 段）
1. 确定性定价：5 分钟时间桶 + 哈希种子，把"随机波动"变成可测试的确定性伪随机
2. 数据驱动事件：effect_formula 存 SpEL，20 个模板 0 行 if-else
3. 服务端权威 + BigDecimal 全链路

## 快速开始
git clone; cd merchant-backend; ./mvnw spring-boot:run（Flyway 自动建库）
cd merchantSim-frontend; npm i; npm run dev
或者：docker compose up

## 架构
[一张图] + 目录说明 + 数据流（旅行一次发生了什么）

## 数据库
[ER 图 or 表清单] + 为什么用 city_goods_price 中间表

## 测试与 CI
17→60+ 用例；覆盖什么；CI 状态

## Roadmap
（链接到本文件）

## 许可 / 作者
```

- **验收**：陌生人只看 README 就能知道「这是什么、怎么跑、好在哪」。
- **工时**：0.5d

#### T6.2 截图与演示素材
- 6 张关键页面截图（登录、商路地图、市场情报、酒馆、委托、年度报告）+ 1 个 30–60s GIF（旅行一次 + 一次买卖 + 一次委托）。
- 放在 `docs/images/`，用 **WebP/尺寸压缩**（每张 < 150 KB）。
- **工时**：0.4d

#### T6.3 架构图与数据流图
- 用 Mermaid 画两张（GitHub 原生渲染）：① 分层架构；② 「旅行一次」的时序（Controller → Service → PriceService/EventResolver → Mapper → DB）。
- **工时**：0.3d

#### T6.4 一键跑起来（Docker Compose）
- `docker-compose.yml`：`mysql:8`（挂 `db/init` 或依赖 Flyway）+ backend（多阶段 Dockerfile）+ frontend（nginx 静态托管）。
- **验收**：干净机器上 `docker compose up` 后 `http://localhost:8080` 可用。
- **工时**：0.5d

#### T6.5 面试讲解脚本（自己写给自己）
准备 5 个问题的 60 秒答案：
1. 这个项目解决什么问题？你做了哪些部分？
2. 定价系统为什么要用时间桶 + 哈希种子？（重点）
3. SpEL 公式引擎的代价是什么？（安全性、可测性、调试难度；**主动说出 `StandardEvaluationContext` 的 RCE 风险与改造方案**）
4. 你怎么保证金额不出错？
5. 如果用户量涨 100 倍，先改哪里？（价格缓存、`travel_log` 索引与分页、成就检查从「每次交易全量」改为「事件驱动」）

---

### P7 · 可选亮点（时间富裕再做，不进 MVP）

| 项 | 价值 | 风险 | 建议 |
|---|---|---|---|
| LLM 生成事件文案（Spring AI） | 简历关键词 + 玩法新鲜感 | 成本、延迟、内容安全、不可复现 | 作为**可关闭的特性分支**：模板兜底 + 结果落库缓存 + 单次 token 上限；在 README 里明确写「默认关闭」 |
| 事件公式沙箱（`SimpleEvaluationContext`） | 安全意识的加分点 | 改动小但需重测 20 个模板 | **推荐做**，成本 0.2d，讲解价值高 |
| WebSocket 实时排行 | 展示通信能力 | 与单机玩法关联弱 | 跳过 |
| 微服务拆分（Spring Cloud） | 课程加分 | 运行成本翻倍、掩盖核心亮点、讲解变难 | 跳过；改为在 README 的「架构演进」里写清楚怎么拆、为什么现在不拆 |

---

## 5. 排期

### 5.1 MVP 冲刺版（推荐先做，约 5–6 个工作日）

| 日 | 内容 | 产出 |
|---|---|---|
| D1 | T0.1–T0.5 | 有 git、有建库脚本、能 clone 就跑、CI 绿 |
| D2 | T1.1–T1.4 | 登录拿 token、越权堵死、刷钱洞堵死 |
| D3 | T1.5–T1.6 + T2.1 + T2.2 | 后门下线、定价复活、背包不丢货 |
| D4 | T2.6 + T3.1 | 异常统一出口、委托任务闭环可演示 |
| D5 | T3.2–T3.5 + T5.5 | 价格解释层、声望、事件、成就误报 |
| D6 | T6.1–T6.2 + T6.5 | README + 截图 + 讲解稿 → **可以投递了** |

### 5.2 完整版（再 +10 个工作日）

| 周 | 内容 |
|---|---|
| W2 | T4.1–T4.4（拆上帝类、DTO 化、配置表化、异常治理） |
| W3 | T4.5–T4.7 + T5.1–T5.4（测试金字塔、时间注入、前端工具链） |
| W4 | T5.6–T5.7 + T6.3–T6.4 + P7 可选（性能、路由、架构图、Docker） |

> **节奏建议**：每完成一张任务卡就 `git commit` 一次，**不要攒**。面试时 `git log` 本身就是「工程习惯」的证明。

---

## 6. 验收清单（Definition of Done）

### 6.1 必须全部打勾才能投递

- [ ] `git clone` 后在干净机器上，仅按 README 三步即可跑起来（不问你任何问题）
- [ ] `docker compose up` 一键起全栈
- [ ] 数据库由 Flyway 自动创建，仓库内无任何硬编码密钥
- [ ] 无凭证访问任意 `/api/**` 返回 401；伪造 token 无效
- [ ] 登录/任意接口响应中不含 `password` 字段
- [ ] 购买数量 `-10` / `0` / `99999` 均被拒绝且不改变任何数据
- [ ] 背包不会因 `bought_at_city_id` 为空而丢货
- [ ] 稀缺度定价在低库存时真实生效（可演示）
- [ ] 委托任务可完整走通并录屏
- [ ] `mvnw test` 与 `npm test` 在 CI 中通过（不依赖开发者本机 MySQL）
- [ ] 截图/GIF 存在且首屏可见
- [ ] 仓库根目录无 `.claude/`、`.superpowers/`、`findings.md`、`uploads/`、`dist/`、`node_modules/`
- [ ] `LICENSE` 存在

### 6.2 加分项

- [ ] 测试覆盖率报告（JaCoCo）+ README 徽章
- [ ] 架构图与「旅行一次」时序图（Mermaid，GitHub 直接渲染）
- [ ] 一个可访问的公网 demo（或 3 分钟讲解视频）
- [ ] `docs/architecture.md` 讲清 3 个关键设计决策及其代价

### 6.3 「招聘方 5 分钟」体验路径（照着走一遍）

| 时间 | 他做什么 | 你希望他看到的 |
|---|---|---|
| 0:00 | 打开仓库首页 | README 首屏有 GIF、一句话介绍、CI 徽章 |
| 0:30 | 看「技术亮点」 | 确定性定价那段让他想往下读 |
| 1:30 | `git clone` + `docker compose up` | 真的能跑 |
| 2:30 | 注册 → 买东西 → 旅行 | 动效与数据都对 |
| 3:30 | 打个委托、看市场情报 | 有完整闭环，不是 demo 玩具 |
| 4:00 | 打开 Network 面板 | 看到 `Authorization: Bearer`，而不是 `X-User-Id` |
| 4:30 | `src/test/` 与 `git log` | 有测试、有提交历史 |

---

## 7. 风险与对策

| 风险 | 影响 | 对策 |
|---|---|---|
| 范围蔓延（想补完所有玩法） | 永远投不出去 | 严格执行 3.2 的三选一处置；MVP 期内**冻结**任何新玩法 |
| Flyway 基线出错导致数据丢失 | 高 | 先导出全库备份再动手；在新库验证后再切 |
| JWT 改造波及 45+ 端点 | 中 | 采用「Filter 只写 request attribute」的兼容方案，Controller 零改动 |
| 前端字段命名统一（T4.2）引发大范围回归 | 中 | 前后端同一天改完 + 手工回归 6 条主路径；先加一条「冒烟清单」 |
| 时间不足 | — | **先只做 MVP**。P4/P5 可以留到拿到面试机会之后再补 |
| 公开漏洞细节 | 中 | 本文件在 P1 完成前不进公开仓库 |

---

## 8. 附录 A：本次审计发现索引（可复现）

### A.1 已实测复现（有数据证据）

| 编号 | 问题 | 复现方式 | 结果 |
|---|---|---|---|
| R1 | 无凭证冒充任意用户 | `curl -H "X-User-Id: 1" http://127.0.0.1:8081/api/game/status` | 200 + 用户 1 完整状态 |
| R2 | 无凭证 → 400；非法凭证 → 500 | 同上不带 header / `X-User-Id: abc` | 400 / 500 |
| R3 | 登录返回密码哈希 | `POST /api/users/login {"username":"...","password":"..."}` | 响应含 `"password":"$2a$10$..."` |
| R4 | 负数量刷钱 | `POST /api/shop/buy {"goodsId":1,"quantity":-10}` | 余额 2980→3090.90；supply 180→190；新增 `quantity=-10` 货物行 |
| R5 | 异常信息泄露 | `POST /api/shop/buy {"goodsId":1,"quantity":-1}`（已有同商品行时） | `{"success":false,"msg":"/ by zero"}` |
| R6 | `max_supply` 未被读取 | 查 schema 确认列存在；查 mapper 确认未 SELECT | `PriceService` 永远用常量 100 |
| R7 | 库内明文密码 | `SELECT password FROM m_user` | 2 个账号为明文 |

> 复现 R4 时已记录并**恢复**了原始数据（余额、库存、货物行均已还原）。**请勿在生产库上复现。**

### A.2 代码证据（关键位置速查）

| 主题 | 位置 |
|---|---|
| 认证 | `AuthInterceptor.java:14-18`、`WebConfig.java:18`、前端 `api.js:5-19`、`router/index.js:18-26` |
| 身份泄露 | `UserController.java:24-27`、`User.java:11`、`Login.vue:64-67` |
| 数值信任 | `PartnerController.java:22-32,34-45`、`ItemController.java:40-50`、`ShopController.java:26-53` |
| 刷钱洞 | `ShopService.java:61-141`、`PlayerGoodsMapper.java:31`、`PlayerItemMapper.java:24` |
| 定价 | `PriceService.java:105-183,302-343`、`CityGoodsPriceMapper.java:16-21` |
| 背包丢货 | `PlayerGoodsMapper.java:16-24` |
| 年度结算 | `ReportController.java:71-89`、`ReportService.java:62-141`、`AnnualRankingMapper.java:41-47` |
| 吞异常 | `AchieveService.java:35-39,171-178`、`ReputationService.java:39-42`、`EffectCalculator.java:46-52` |
| 上帝类 | `TravelService.java`（969 行）、`TavernService.java`（508 行） |
| 前端 store | `playerStore.js:3-122`、`Inventory.vue:119-121`、`Tavern.vue:235,250` |
| 前端 bug | `priceReasons.js:10-12`、`playerStore.js:93-109`、`Home.vue:457-482`、`EventModal.vue:2,64,70-72` |
| 前端冗余 | `api.js:19-129`（32 处重复 header）、`Home.vue:244-247`（4 个 view 静态引入） |

### A.3 数据/文档现状

- 建库脚本：已落地为 `merchant-backend/src/main/resources/db/migration/V1__baseline.sql`（20 张有效表）
  与 `V2__seed_data.sql`（世界初始数据）。整改前的那三张遗留表
  （`city_goods_price_backup_20260620`、`player_chain_progress`、`event_chain`）已不进入基线。
- 约束补强：`annual_report UNIQUE(user_id, year_number)`、`travel_log KEY(user_id, create_time)`、
  `city_event KEY(end_time)` 已在 `V4__constraints.sql` 中落地。
- 存量数据规整：`V3__normalize_supply.sql` 修复了 17 行 `supply > max_supply` 的不一致
  （抬高上限而不销毁库存）。

---

## 9. 附录 B：常用验证命令

```powershell
# 后端
cd merchant-backend
.\mvnw.cmd -B -DskipTests compile
.\mvnw.cmd -B test
.\mvnw.cmd spring-boot:run

# 前端
cd merchantSim-frontend
npm ci
npm run dev
npm run build
node --test "src/util/*.test.js"

# 数据库
"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p -e "SELECT TABLE_NAME, TABLE_ROWS FROM information_schema.TABLES WHERE TABLE_SCHEMA='merchant_sim';"
"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p -e "SELECT version, description, success FROM merchant_sim.flyway_schema_history ORDER BY installed_rank;"

# 从零建库验证（不污染开发库）
"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p -e "DROP DATABASE IF EXISTS merchant_sim_fresh; CREATE DATABASE merchant_sim_fresh;"
# 然后以 DB_URL 指向 merchant_sim_fresh 启动后端，应看到 4 个 migrations 全部成功

# 安全自测（P1 完成后应全部失败/401）
curl -i http://127.0.0.1:8081/api/game/status
curl -i -H "X-User-Id: 1" http://127.0.0.1:8081/api/game/status
curl -i -X POST http://127.0.0.1:8081/api/shop/buy -H "Content-Type: application/json" -d '{\"goodsId\":1,\"quantity\":-10}'
```

---

## 10. 附录 C：第一阶段「只做五件事」

如果你现在只有两天时间，按这个顺序做，收益最大：

1. **`git init` + 根 `.gitignore` + 删掉 `.superpowers/.claude/findings/progress/task_plan/uploads`**（0.2d）→ 仓库立刻像个正常项目；
2. **导出 schema + Flyway + README 最小版**（0.5d）→ 别人能看到「怎么跑」；
3. **数量校验 + 原子扣减**（0.3d）→ 堵住最丢人的刷钱洞；
4. **JWT 替换 `X-User-Id` + 登录响应去密码**（0.7d）→ 堵住最丢人的越权；
5. **一张 GIF + 3 张截图塞进 README**（0.3d）→ 让作品「看起来是活的」。

做完这五件，这个项目就从「未完成的学生作业」变成「一个能拿去面试的 Demo」。剩下的都是加分。

---

*本文档随整改进度更新。每完成一个 Phase，请回来把对应任务卡勾掉，并在文末追加一行变更记录。*

## 变更记录

| 日期 | 版本 | 变更 |
|---|---|---|
| 2026-12-13 | v1.0 | 初版：完成全量代码审计（前后端各一份）、实机运行验证、数据库结构导出，形成 P0–P7 整改计划 |
| 2026-12-13 | v1.1 | P0 全部落地（git 基线 / 仓库清理 / Flyway V1–V4 / 配置外置 / CI）；T1.4 参数校验与原子扣减；T2.1 max_supply、T2.2 背包 LEFT JOIN；新发现并修复 C9/C10「展示价 ≠ 成交价」；`.editorconfig`、`LICENSE`、`README.md`、`docs/architecture.md` 补齐 |
| 2026-12-14 | v1.2 | 补齐 8 张真机截图（WebP 180 KB）并接入 README；新增 C11/C12 两个界面缺陷记录 |
| 2026-12-14 | v1.3 | Spring Security + JWT 替换 `X-User-Id`；登录响应 DTO 化并去掉密码字段；越权写接口收口到令牌；修复 C11/C12/F7；新增 12 个测试；README 补充认证说明，重拍市场与情报截图 |
| 2026-12-15 | v1.4 | 删除 `partner/hire`、`partner/replace`、`item/equip`、`report/settle` 四个客户端可控数值/越权接口；实现委托任务前端（酒馆布告 + 商路摘要条）；V5 迁移修复委托模板重复、长安无委托、声望门槛过高；修复 `bonusTriggers` 丢失、赏金被覆盖、×0 货物行、重复接单四个隐性 bug；新增截图 `09-quests.webp` |
| 2026-12-15 | v1.5 | T3.2 行情页「为什么是这个价」明细面板 + 7 个单测；T3.3 城市声望条（后端附带买卖折扣与升级门槛、2 个单测）；T6.4 Docker Compose + 多阶段 Dockerfile + nginx 反代；JWT 过滤器校验用户仍存在（旧令牌 401）；新增截图 `10-price-breakdown.webp`；在独立临时 MySQL 实例上验证全新库 V1–V5 |
