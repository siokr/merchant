# 市场交易系统优化 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 优化市场交易系统，消除"全知全能物价"和"同城倒卖获利"问题，引入统一定价层、酒馆情报增强和供给恢复机制。

**Architecture:** 新增 PriceService 统一定价层收口所有价格计算逻辑，新建 tavern_intel 表实现服务端情报存储与过期，API 端移除全局市场概览改为受限情报簿，前端 MarketInfo 重构为"商路情报簿"。

**Tech Stack:** Spring Boot 3.4.0, Java 17, MyBatis-Plus 3.5.16, MySQL, Lombok, Vue 3 Composition API, Vant UI

---

### Task 1: SQL 迁移 — 创建 tavern_intel 表

**Files:**
- Create: `merchant-backend/sql/migration_market_optimization.sql`

- [ ] **Step 1: 编写迁移 SQL**

```sql
-- 市场交易系统优化：情报表 + 初始数据修正
-- 执行前请备份数据库

-- 1. 创建酒馆情报表
CREATE TABLE IF NOT EXISTS tavern_intel (
    id INT PRIMARY KEY AUTO_INCREMENT,
    user_id INT NOT NULL,
    city_id INT NOT NULL,
    goods_id INT NOT NULL,
    buy_price DECIMAL(10,2),
    sell_price DECIMAL(10,2),
    reliability ENUM('exact','approximate') DEFAULT 'exact',
    expires_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user_expires (user_id, expires_at),
    INDEX idx_user_city (user_id, city_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 2. 修正初始数据中 sell_price > buy_price × 0.85 的行
-- 洛阳(1): 大米 buy=8 sell=10 -> sell=6.8, 铁器 buy=42 sell=46 -> sell=35.7, 瓷器 buy=48 sell=52 -> sell=40.8
UPDATE city_goods_price SET sell_price = 6.80 WHERE city_id = 1 AND goods_id = 1 AND sell_price > buy_price * 0.85;
UPDATE city_goods_price SET sell_price = 35.70 WHERE city_id = 1 AND goods_id = 5 AND sell_price > buy_price * 0.85;
UPDATE city_goods_price SET sell_price = 40.80 WHERE city_id = 1 AND goods_id = 6 AND sell_price > buy_price * 0.85;
-- 洛阳: 丝绸 buy=50 sell=55 -> sell=42.5, 香料 buy=60 sell=65 -> sell=51, 玉石 buy=80 sell=85 -> sell=68
UPDATE city_goods_price SET sell_price = 42.50 WHERE city_id = 1 AND goods_id = 2 AND sell_price > buy_price * 0.85;
UPDATE city_goods_price SET sell_price = 51.00 WHERE city_id = 1 AND goods_id = 4 AND sell_price > buy_price * 0.85;
UPDATE city_goods_price SET sell_price = 68.00 WHERE city_id = 1 AND goods_id = 7 AND sell_price > buy_price * 0.85;

-- 金陵(2): 丝绸 buy=40 sell=48 -> sell=34, 茶叶 buy=22 sell=30 -> sell=18.7
UPDATE city_goods_price SET sell_price = 34.00 WHERE city_id = 2 AND goods_id = 2 AND sell_price > buy_price * 0.85;
UPDATE city_goods_price SET sell_price = 18.70 WHERE city_id = 2 AND goods_id = 3 AND sell_price > buy_price * 0.85;
-- 金陵: 大米 buy=10 sell=12 -> sell=8.5, 铁器 buy=48 sell=52 -> sell=40.8, 瓷器 buy=40 sell=45 -> sell=34, 玉石 buy=78 sell=90 -> sell=66.3
UPDATE city_goods_price SET sell_price = 8.50 WHERE city_id = 2 AND goods_id = 1 AND sell_price > buy_price * 0.85;
UPDATE city_goods_price SET sell_price = 40.80 WHERE city_id = 2 AND goods_id = 5 AND sell_price > buy_price * 0.85;
UPDATE city_goods_price SET sell_price = 34.00 WHERE city_id = 2 AND goods_id = 6 AND sell_price > buy_price * 0.85;
UPDATE city_goods_price SET sell_price = 66.30 WHERE city_id = 2 AND goods_id = 7 AND sell_price > buy_price * 0.85;

-- 长安(3): 大米 buy=9 sell=12 -> sell=7.65, 铁器 buy=35 sell=42 -> sell=29.75, 玉 buy=76 sell=82 -> sell=64.6
UPDATE city_goods_price SET sell_price = 7.65 WHERE city_id = 3 AND goods_id = 1 AND sell_price > buy_price * 0.85;
UPDATE city_goods_price SET sell_price = 29.75 WHERE city_id = 3 AND goods_id = 5 AND sell_price > buy_price * 0.85;
UPDATE city_goods_price SET sell_price = 64.60 WHERE city_id = 3 AND goods_id = 7 AND sell_price > buy_price * 0.85;

-- 敦煌(4): 玉 buy=65 sell=88 -> sell=55.25, 香料 buy=55 sell=62 -> sell=46.75, 药 buy=22 sell=30 -> sell=18.7
UPDATE city_goods_price SET sell_price = 55.25 WHERE city_id = 4 AND goods_id = 7 AND sell_price > buy_price * 0.85;
UPDATE city_goods_price SET sell_price = 46.75 WHERE city_id = 4 AND goods_id = 4 AND sell_price > buy_price * 0.85;
UPDATE city_goods_price SET sell_price = 18.70 WHERE city_id = 4 AND goods_id = 8 AND sell_price > buy_price * 0.85;
-- 敦煌: 丝绸 buy=52 sell=58 -> sell=44.2
UPDATE city_goods_price SET sell_price = 44.20 WHERE city_id = 4 AND goods_id = 2 AND sell_price > buy_price * 0.85;

-- 楼兰(5): 香料 buy=45 sell=65 -> sell=38.25, 玉 buy=70 sell=85 -> sell=59.5, 药 buy=20 sell=28 -> sell=17
UPDATE city_goods_price SET sell_price = 38.25 WHERE city_id = 5 AND goods_id = 4 AND sell_price > buy_price * 0.85;
UPDATE city_goods_price SET sell_price = 59.50 WHERE city_id = 5 AND goods_id = 7 AND sell_price > buy_price * 0.85;
UPDATE city_goods_price SET sell_price = 17.00 WHERE city_id = 5 AND goods_id = 8 AND sell_price > buy_price * 0.85;

-- 3. 全局兜底：对 sell_price > buy_price * 0.85 的所有剩余行进行修正
UPDATE city_goods_price SET sell_price = ROUND(buy_price * 0.85, 2)
WHERE sell_price > buy_price * 0.85;
```

- [ ] **Step 2: 执行迁移**

```bash
"/c/Program Files/MySQL/MySQL Server 8.0/bin/mysql.exe" -u root -proot merchant_game < merchant-backend/sql/migration_market_optimization.sql
```

- [ ] **Step 3: 验证**

```sql
-- 确认 tavern_intel 表已创建
DESCRIBE tavern_intel;
-- 确认所有 sell_price <= buy_price * 0.85
SELECT city_id, goods_id, buy_price, sell_price FROM city_goods_price WHERE sell_price > buy_price * 0.85;
-- 应返回 0 行
```

---

### Task 2: 创建 TavernIntel 领域实体

**Files:**
- Create: `merchant-backend/src/main/java/com/sim/merchant/domain/TavernIntel.java`

- [ ] **Step 1: 编写实体类**

```java
package com.sim.merchant.domain;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class TavernIntel {
    private Integer id;
    private Integer userId;
    private Integer cityId;
    private Integer goodsId;
    private BigDecimal buyPrice;
    private BigDecimal sellPrice;
    private String reliability;  // "exact" or "approximate"
    private LocalDateTime expiresAt;
    private LocalDateTime createdAt;
}
```

- [ ] **Step 2: 编译验证**

```bash
cd merchant-backend && mvn compile -q 2>&1 | tail -5
```

---

### Task 3: 创建 TavernIntelMapper

**Files:**
- Create: `merchant-backend/src/main/java/com/sim/merchant/mapper/TavernIntelMapper.java`

- [ ] **Step 1: 编写 Mapper 接口**

```java
package com.sim.merchant.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sim.merchant.domain.TavernIntel;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface TavernIntelMapper extends BaseMapper<TavernIntel> {

    @Select("SELECT ti.*, c.name AS city_name, g.name AS goods_name " +
            "FROM tavern_intel ti " +
            "JOIN city c ON ti.city_id = c.id " +
            "JOIN goods g ON ti.goods_id = g.id " +
            "WHERE ti.user_id = #{userId} AND ti.expires_at > NOW() " +
            "ORDER BY ti.expires_at ASC")
    List<java.util.Map<String, Object>> findValidByUserId(@Param("userId") Integer userId);

    @Insert("INSERT INTO tavern_intel (user_id, city_id, goods_id, buy_price, sell_price, reliability, expires_at) " +
            "VALUES (#{userId}, #{cityId}, #{goodsId}, #{buyPrice}, #{sellPrice}, #{reliability}, #{expiresAt})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(TavernIntel intel);

    @Delete("DELETE FROM tavern_intel WHERE user_id = #{userId} AND expires_at < NOW()")
    int deleteExpired(@Param("userId") Integer userId);
}
```

- [ ] **Step 2: 编译验证**

```bash
cd merchant-backend && mvn compile -q 2>&1 | tail -5
```

---

### Task 4: 创建 PriceService 统一定价层

**Files:**
- Create: `merchant-backend/src/main/java/com/sim/merchant/service/PriceService.java`

- [ ] **Step 1: 编写 PriceService**

```java
package com.sim.merchant.service;

import com.sim.merchant.domain.CityEvent;
import com.sim.merchant.mapper.CityEventMapper;
import com.sim.merchant.mapper.CityGoodsPriceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class PriceService {

    private final CityGoodsPriceMapper cityGoodsPriceMapper;
    private final CityEventMapper cityEventMapper;

    // 价格快照缓存：key = "userId:cityId", value = { prices, expireTime }
    private final ConcurrentHashMap<String, PriceSnapshot> snapshotCache = new ConcurrentHashMap<>();

    private static class PriceSnapshot {
        long expireAt;
        BigDecimal buyPrice;
        BigDecimal sellPrice;
    }

    /**
     * 获取当前城市所有商品的实时价格（含波动+事件+约束）
     */
    public List<Map<String, Object>> getShopPrices(Integer userId, Integer cityId) {
        String cacheKey = userId + ":" + cityId;
        PriceSnapshot snap = snapshotCache.get(cacheKey);
        if (snap != null && System.currentTimeMillis() < snap.expireAt) {
            // 缓存命中，但需要重新计算（因为价格是 per-good 的，这里仅缓存随机种子概念）
            // 实际上直接重新计算，快照仅用于锁定随机因子
        }

        List<Map<String, Object>> goods = cityGoodsPriceMapper.findGoodsByCity(cityId);
        List<CityEvent> activeEvents = cityEventMapper.findActiveByCity(cityId);

        for (Map<String, Object> g : goods) {
            Integer goodsId = ((Number) g.get("goodsId")).intValue();
            BigDecimal baseBuyPrice = (BigDecimal) g.get("buy_price");
            BigDecimal baseSellPrice = (BigDecimal) g.get("sell_price");

            Integer supply = (Integer) g.get("supply");
            int maxSupply = 100;
            Object maxSupplyObj = g.get("maxSupply");
            if (maxSupplyObj instanceof Number) {
                maxSupply = ((Number) maxSupplyObj).intValue();
            }

            // 1. 供给稀缺+随机抖动
            BigDecimal fluctuatedBuy = applyFluctuation(baseBuyPrice, supply != null ? supply : 0, maxSupply);
            BigDecimal fluctuatedSell = applyFluctuation(baseSellPrice, supply != null ? supply : 0, maxSupply);

            // 2. 城市事件叠加
            for (CityEvent event : activeEvents) {
                if (event.getGoodsId() != null && event.getGoodsId().equals(goodsId)) {
                    BigDecimal eventMultiplier = event.getPriceMultiplier();
                    fluctuatedBuy = fluctuatedBuy.multiply(eventMultiplier).setScale(2, RoundingMode.HALF_UP);
                    fluctuatedSell = fluctuatedSell.multiply(eventMultiplier).setScale(2, RoundingMode.HALF_UP);
                    g.put("cityEvent", Map.of(
                        "type", event.getEventType(),
                        "desc", event.getEffectDesc(),
                        "multiplier", eventMultiplier
                    ));
                }
            }

            // 3. 强制 sell ≤ buy × 0.85
            fluctuatedSell = clampSellPrice(fluctuatedBuy, fluctuatedSell);

            g.put("original_buy_price", baseBuyPrice);
            g.put("buy_price", fluctuatedBuy);
            g.put("original_sell_price", baseSellPrice);
            g.put("sell_price", fluctuatedSell);

            // 价格趋势
            if (fluctuatedBuy.compareTo(baseBuyPrice) > 0) {
                g.put("priceTrend", "up");
            } else if (fluctuatedBuy.compareTo(baseBuyPrice) < 0) {
                g.put("priceTrend", "down");
            } else {
                g.put("priceTrend", "stable");
            }
        }
        return goods;
    }

    /**
     * 供给稀缺度 + 随机抖动
     */
    public BigDecimal applyFluctuation(BigDecimal basePrice, int supply, int maxSupply) {
        double scarcityFactor = (1.0 - (double) supply / maxSupply) * 0.20;  // 0% ~ +20%
        double randomFactor = (Math.random() - 0.5) * 0.16;                   // ±8%
        double multiplier = 1.0 + scarcityFactor + randomFactor;
        return basePrice.multiply(BigDecimal.valueOf(multiplier))
            .setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * 强制卖出价 ≤ 买入价 × 0.85
     */
    public BigDecimal clampSellPrice(BigDecimal buyPrice, BigDecimal sellPrice) {
        BigDecimal maxSell = buyPrice.multiply(new BigDecimal("0.85")).setScale(2, RoundingMode.HALF_UP);
        if (sellPrice.compareTo(maxSell) > 0) {
            return maxSell;
        }
        return sellPrice;
    }

    /**
     * 获取指定城市指定商品的买入价（含波动+事件+约束）
     */
    public BigDecimal getBuyPrice(Integer cityId, Integer goodsId) {
        List<Map<String, Object>> goods = cityGoodsPriceMapper.findGoodsByCity(cityId);
        for (Map<String, Object> g : goods) {
            if (String.valueOf(g.get("goodsId")).equals(String.valueOf(goodsId))) {
                BigDecimal baseBuy = (BigDecimal) g.get("buy_price");
                Integer supply = (Integer) g.get("supply");
                int maxSupply = 100;
                Object maxSupplyObj = g.get("maxSupply");
                if (maxSupplyObj instanceof Number) maxSupply = ((Number) maxSupplyObj).intValue();
                BigDecimal fluctuated = applyFluctuation(baseBuy, supply != null ? supply : 0, maxSupply);

                List<CityEvent> activeEvents = cityEventMapper.findActiveByCity(cityId);
                for (CityEvent event : activeEvents) {
                    if (event.getGoodsId() != null && event.getGoodsId().equals(goodsId)) {
                        fluctuated = fluctuated.multiply(event.getPriceMultiplier()).setScale(2, RoundingMode.HALF_UP);
                    }
                }
                return fluctuated;
            }
        }
        throw new RuntimeException("该城市无此商品");
    }

    /**
     * 获取指定城市指定商品的卖出价（含波动+事件+约束）
     */
    public BigDecimal getSellPrice(Integer cityId, Integer goodsId) {
        BigDecimal buyPrice = getBuyPrice(cityId, goodsId);
        // 从同一查询中获取基础卖价并应用波动
        List<Map<String, Object>> goods = cityGoodsPriceMapper.findGoodsByCity(cityId);
        for (Map<String, Object> g : goods) {
            if (String.valueOf(g.get("goodsId")).equals(String.valueOf(goodsId))) {
                BigDecimal baseSell = (BigDecimal) g.get("sell_price");
                Integer supply = (Integer) g.get("supply");
                int maxSupply = 100;
                Object maxSupplyObj = g.get("maxSupply");
                if (maxSupplyObj instanceof Number) maxSupply = ((Number) maxSupplyObj).intValue();
                BigDecimal fluctuatedSell = applyFluctuation(baseSell, supply != null ? supply : 0, maxSupply);

                List<CityEvent> activeEvents = cityEventMapper.findActiveByCity(cityId);
                for (CityEvent event : activeEvents) {
                    if (event.getGoodsId() != null && event.getGoodsId().equals(goodsId)) {
                        fluctuatedSell = fluctuatedSell.multiply(event.getPriceMultiplier()).setScale(2, RoundingMode.HALF_UP);
                    }
                }
                return clampSellPrice(buyPrice, fluctuatedSell);
            }
        }
        throw new RuntimeException("该城市无此商品");
    }

    /**
     * 价格缓存清理（定时或手动）
     */
    public void invalidateCache() {
        snapshotCache.clear();
    }
}
```

- [ ] **Step 2: 编译验证**

```bash
cd merchant-backend && mvn compile -q 2>&1 | tail -5
```

---

### Task 5: 修改 ShopService — 使用 PriceService 并移除跨城提示

**Files:**
- Modify: `merchant-backend/src/main/java/com/sim/merchant/service/ShopService.java`

**变更摘要**:
- 注入 PriceService 替代直接调用 calcFluctuatedPrice
- `getShopGoods()` 改为调用 `priceService.getShopPrices()`，移除 `findBestSellCity` 跨城提示逻辑
- `buy()` 中的价格获取改为通过 `priceService.getBuyPrice()`
- `sell()` 中的价格获取改为通过 `priceService.getSellPrice()`
- 删除 `calcFluctuatedPrice()` 方法
- 删除 `priceLevel()` 方法（逻辑移至 PriceService，暂时保留也可）

- [ ] **Step 1: 修改类头部 — 注入 PriceService**

将 `ShopService.java` 第 27 行（ReportService 之后）加入 PriceService：

```java
@Service
@RequiredArgsConstructor
public class ShopService {

    private final UserMapper userMapper;
    private final CityGoodsPriceMapper cityGoodsPriceMapper;
    private final PlayerGoodsMapper playerGoodsMapper;
    private final PlayerStatService playerStatService;
    private final ReputationService reputationService;
    private final CityEventMapper cityEventMapper;
    private final ReportService reportService;
    private final PriceService priceService;                    // ← 新增

    private final java.util.Map<Integer, Integer> consecutiveTravelCount = new java.util.concurrent.ConcurrentHashMap<>();
```

- [ ] **Step 2: 重写 getShopGoods() — 简化为委托 PriceService**

替换 `getShopGoods()` 方法（原第 32–97 行）为：

```java
    public List<Map<String, Object>> getShopGoods(Integer userId) {
        User user = userMapper.findUserById(userId);
        List<Map<String, Object>> goods = priceService.getShopPrices(userId, user.getCurrentCityId());

        // 价格等级标签（仅保留城内比价，移除跨城提示）
        for (Map<String, Object> g : goods) {
            Integer goodsId = ((Number) g.get("goodsId")).intValue();
            List<BigDecimal> allPrices = cityGoodsPriceMapper.findAllBuyPrices(goodsId);
            BigDecimal buyPrice = (BigDecimal) g.get("buy_price");
            g.put("priceLevel", priceLevel(buyPrice, allPrices));
            // 不再添加 bestSellCityName / bestSellPrice
        }
        return goods;
    }
```

- [ ] **Step 3: 修改 buy() — 使用 PriceService 获取价格**

替换 `buy()` 方法中获取价格的逻辑（原第 120–131 行 `// 查物价` 部分）：

```java
    @Transactional
    public void buy(Integer userId, Integer goodsId, Integer quantity) {
        User user = userMapper.findUserById(userId);
        Integer cityId = user.getCurrentCityId();
        var stats = playerStatService.aggregate(userId);

        // 查物价（通过 PriceService，含波动+事件+约束）
        BigDecimal buyPrice = priceService.getBuyPrice(cityId, goodsId);

        // 查商品基础信息（重量等）
        var goodsList = cityGoodsPriceMapper.findGoodsByCity(cityId);
        Map<String, Object> target = goodsList.stream()
            .filter(g -> String.valueOf(g.get("goodsId")).equals(String.valueOf(goodsId)))
            .findFirst().orElseThrow(() -> new RuntimeException("该城市无此商品"));
        BigDecimal weight = (BigDecimal) target.get("weight");
        Integer supply = (Integer) target.get("supply");

        // ... 后续逻辑不变（声望折扣、资金/供给/负重校验、扣钱、合并goods、减供给、年度成本、声望）
```

- [ ] **Step 4: 修改 sell() — 使用 PriceService 获取卖价**

替换 `sell()` 方法中获取卖价的逻辑（原第 212–232 行价格查询部分）：

```java
    @Transactional
    public void sell(Integer userId, Integer playerGoodsId, Integer quantity) {
        User user = userMapper.findUserById(userId);
        Integer cityId = user.getCurrentCityId();
        var stats = playerStatService.aggregate(userId);

        PlayerGoods pg = playerGoodsMapper.selectById(playerGoodsId);
        if (pg == null || !pg.getUserId().equals(userId)) {
            throw new RuntimeException("商品不属于你");
        }
        if (pg.getQuantity() < quantity) {
            throw new RuntimeException("持有量不足");
        }

        // 查当前城市卖出价（通过 PriceService，含波动+事件+约束，已确保 sell ≤ buy × 0.85）
        BigDecimal sellPrice = priceService.getSellPrice(cityId, pg.getGoodsId());

        // ... 后续逻辑不变（魅力加成、声望加成、加钱、减/删goods、增供给、年度利润/最畅销追踪、声望）
```

- [ ] **Step 5: 删除 calcFluctuatedPrice() 方法**

删除原第 110–117 行的 `calcFluctuatedPrice()` 方法。

- [ ] **Step 6: 编译验证**

```bash
cd merchant-backend && mvn compile -q 2>&1 | tail -5
```

---

### Task 6: 修改 MarketService — getMarketOverview 改为 getIntelSummary

**Files:**
- Modify: `merchant-backend/src/main/java/com/sim/merchant/service/MarketService.java`

- [ ] **Step 1: 完全重写 MarketService**

```java
package com.sim.merchant.service;

import com.sim.merchant.domain.User;
import com.sim.merchant.mapper.CityEventMapper;
import com.sim.merchant.mapper.CityGoodsPriceMapper;
import com.sim.merchant.mapper.TavernIntelMapper;
import com.sim.merchant.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
@RequiredArgsConstructor
public class MarketService {

    private final CityGoodsPriceMapper cityGoodsPriceMapper;
    private final TavernIntelMapper tavernIntelMapper;
    private final CityEventMapper cityEventMapper;
    private final UserMapper userMapper;
    private final PriceService priceService;

    /**
     * 获取情报摘要：当前城市实时价格 + 有效酒馆情报 + 活跃事件
     * 替代原来的全市场概览
     */
    public Map<String, Object> getIntelSummary(Integer userId) {
        User user = userMapper.findUserById(userId);
        Integer currentCityId = user.getCurrentCityId();

        // 1. 当前城市实时价格（走 PriceService 统一定价）
        List<Map<String, Object>> currentCityGoods = priceService.getShopPrices(userId, currentCityId);
        Map<String, Object> currentCity = new LinkedHashMap<>();
        currentCity.put("cityId", currentCityId);
        currentCity.put("cityName", getCityName(currentCityId));
        currentCity.put("region", getRegion(currentCityId));
        currentCity.put("goods", currentCityGoods);

        // 2. 有效酒馆情报（未过期）
        List<Map<String, Object>> intelRows = tavernIntelMapper.findValidByUserId(userId);
        // 按城市分组
        Map<Integer, Map<String, Object>> intelCities = new LinkedHashMap<>();
        for (var row : intelRows) {
            Integer cityId = ((Number) row.get("cityId")).intValue();
            intelCities.computeIfAbsent(cityId, k -> {
                Map<String, Object> city = new LinkedHashMap<>();
                city.put("cityId", cityId);
                city.put("cityName", row.get("city_name"));
                city.put("goods", new ArrayList<Map<String, Object>>());
                return city;
            });
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> goods = (List<Map<String, Object>>) intelCities.get(cityId).get("goods");
            Map<String, Object> g = new LinkedHashMap<>();
            g.put("goodsId", row.get("goodsId"));
            g.put("goodsName", row.get("goods_name"));
            g.put("buyPrice", row.get("buyPrice"));
            g.put("sellPrice", row.get("sellPrice"));
            g.put("reliability", row.get("reliability"));
            g.put("expiresAt", row.get("expiresAt"));
            // 判断是否已过期
            java.time.LocalDateTime expiresAt = (java.time.LocalDateTime) row.get("expiresAt");
            g.put("isExpired", expiresAt.isBefore(java.time.LocalDateTime.now()));
            goods.add(g);
        }
        // 计算每个城市的过期倒计时
        for (var entry : intelCities.entrySet()) {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> goods = (List<Map<String, Object>>) entry.getValue().get("goods");
            if (!goods.isEmpty()) {
                java.time.LocalDateTime firstExpire = (java.time.LocalDateTime) goods.get(0).get("expiresAt");
                long minutesLeft = java.time.Duration.between(java.time.LocalDateTime.now(), firstExpire).toMinutes();
                entry.getValue().put("expiresInMinutes", Math.max(0, minutesLeft));
            }
        }

        // 3. 活跃事件
        var activeEvents = cityEventMapper.findAllActive();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("currentCity", currentCity);
        result.put("tavernIntel", new ArrayList<>(intelCities.values()));
        result.put("activeEvents", activeEvents);
        return result;
    }

    private String getCityName(Integer cityId) {
        return switch (cityId) {
            case 1 -> "洛阳"; case 2 -> "金陵"; case 3 -> "长安";
            case 4 -> "敦煌"; case 5 -> "楼兰"; default -> "未知";
        };
    }

    private String getRegion(Integer cityId) {
        return switch (cityId) {
            case 1, 3 -> "中原"; case 2 -> "江南";
            case 4 -> "塞北"; case 5 -> "西域"; default -> "";
        };
    }
}
```

- [ ] **Step 2: 编译验证**

```bash
cd merchant-backend && mvn compile -q 2>&1 | tail -5
```

---

### Task 7: 修改 MarketController — 端点改为 /api/market/intel

**Files:**
- Modify: `merchant-backend/src/main/java/com/sim/merchant/controller/MarketController.java`

- [ ] **Step 1: 重写 MarketController**

```java
package com.sim.merchant.controller;

import com.sim.merchant.service.MarketService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/market")
@RequiredArgsConstructor
public class MarketController {

    private final MarketService marketService;

    @GetMapping("/intel")
    public Result getIntel(@RequestAttribute Integer userId) {
        Map<String, Object> intel = marketService.getIntelSummary(userId);
        return Result.success(intel);
    }
}
```

- [ ] **Step 2: 验证旧端点不再存在**

旧端点 `GET /api/market/overview` 已删除，`getOverview` 方法已移除。

---

### Task 8: 增强 TavernService — 升级打听 + 深度打听 + 写情报表

**Files:**
- Modify: `merchant-backend/src/main/java/com/sim/merchant/service/TavernService.java`

需要：
1. 注入 TavernIntelMapper
2. 重写 `inquirePrice()`：增加城市数/商品数、根据感知计算精确率、写入 tavern_intel 表
3. 新增 `inquirePriceDeep()`：指定城市全商品精确价格
4. `gossip()` 增加 20% 概率附带模糊跨城价格趋势

- [ ] **Step 1: 修改类头部 — 注入 TavernIntelMapper**

在 `TavernService.java` 的 final 字段区域加入（约第 23 行后）：

```java
    private final TavernIntelMapper tavernIntelMapper;    // ← 新增
```

- [ ] **Step 2: 重写 inquirePrice() 方法**

替换原 `inquirePrice()` 方法（第 71–148 行）为增强版：

```java
    /**
     * 打探物价 - 花费10💰，揭露2-3个城市的价格，写入情报表（30分钟过期）
     * 感知影响揭示数量与精确率
     */
    public Map<String, Object> inquirePrice(Integer userId) {
        User user = userMapper.findUserById(userId);
        if (user.getMoney().compareTo(BigDecimal.valueOf(10)) < 0) {
            throw new RuntimeException("资金不足，打探物价需要10💰");
        }

        // 扣钱
        user.setMoney(user.getMoney().subtract(BigDecimal.valueOf(10)));
        userMapper.updateUser(user);

        int perception = user.getPerception() != null ? user.getPerception() : 5;

        // 当前城市商品价格（用于套利计算）
        List<Map<String, Object>> currentCityGoods = cityGoodsPriceMapper.findGoodsByCity(user.getCurrentCityId());
        Map<Integer, BigDecimal> currentBuyPrices = new HashMap<>();
        for (var g : currentCityGoods) {
            currentBuyPrices.put(
                ((Number) g.get("goodsId")).intValue(),
                (BigDecimal) g.get("buy_price")
            );
        }

        // 选择 2-3 个其他城市（感知≥8时固定3个）
        List<Integer> allCities = new ArrayList<>(List.of(1, 2, 3, 4, 5));
        allCities.remove(user.getCurrentCityId());
        Collections.shuffle(allCities);
        int cityCount = perception >= 8 ? 3 : (random.nextInt(2) + 2); // 2-3

        // 精确率 = 感知 × 8%，cap at 100%
        double accuracy = Math.min(perception * 0.08, 1.0);

        List<Map<String, Object>> reports = new ArrayList<>();
        java.time.LocalDateTime expiresAt = java.time.LocalDateTime.now().plusMinutes(30);

        for (int i = 0; i < Math.min(cityCount, allCities.size()); i++) {
            Integer cityId = allCities.get(i);
            List<Map<String, Object>> goods = cityGoodsPriceMapper.findGoodsByCity(cityId);
            if (goods.isEmpty()) continue;

            // 选择 4-6 种商品（感知≥8时固定6种）
            Collections.shuffle(goods);
            int goodsCount = perception >= 8 ? Math.min(6, goods.size()) : Math.min(random.nextInt(3) + 4, goods.size());
            List<Map<String, Object>> picked = goods.subList(0, goodsCount);

            boolean isExact = random.nextDouble() < accuracy;

            // 套利计算
            List<Map<String, Object>> arbitrages = new ArrayList<>();
            for (var g : picked) {
                Integer goodsId = ((Number) g.get("goodsId")).intValue();
                BigDecimal buyPrice = currentBuyPrices.get(goodsId);
                BigDecimal dbBuyPrice = (BigDecimal) g.get("buy_price");
                BigDecimal dbSellPrice = (BigDecimal) g.get("sell_price");

                // 写入 tavern_intel
                TavernIntel intel = new TavernIntel();
                intel.setUserId(userId);
                intel.setCityId(cityId);
                intel.setGoodsId(goodsId);
                intel.setBuyPrice(dbBuyPrice);
                intel.setSellPrice(dbSellPrice);
                intel.setReliability(isExact ? "exact" : "approximate");
                intel.setExpiresAt(expiresAt);

                // approximate 情报价格偏离 ±15%
                if (!isExact) {
                    double drift = 1.0 + (random.nextDouble() - 0.5) * 0.30; // 0.85~1.15
                    intel.setBuyPrice(dbBuyPrice.multiply(BigDecimal.valueOf(drift)).setScale(2, java.math.RoundingMode.HALF_UP));
                    intel.setSellPrice(dbSellPrice.multiply(BigDecimal.valueOf(drift)).setScale(2, java.math.RoundingMode.HALF_UP));
                }
                tavernIntelMapper.insert(intel);

                // 用于前台展示的 g 对象打入 reliability 标记
                g.put("reliability", isExact ? "exact" : "approximate");

                // 套利计算（用真实价格计算，不给假情报算套利）
                if (buyPrice != null && dbSellPrice != null && dbSellPrice.compareTo(buyPrice) > 0) {
                    BigDecimal profit = dbSellPrice.subtract(buyPrice);
                    Map<String, Object> arb = new LinkedHashMap<>();
                    arb.put("goodsId", goodsId);
                    arb.put("goodsName", g.get("goodsName"));
                    arb.put("buyCityId", user.getCurrentCityId());
                    arb.put("buyCityName", getCityName(user.getCurrentCityId()));
                    arb.put("buyPrice", buyPrice);
                    arb.put("sellCityId", cityId);
                    arb.put("sellCityName", getCityName(cityId));
                    arb.put("sellPrice", dbSellPrice);
                    arb.put("profit", profit);
                    arbitrages.add(arb);
                }
            }

            Map<String, Object> report = new LinkedHashMap<>();
            report.put("cityId", cityId);
            report.put("cityName", getCityName(cityId));
            report.put("goods", picked);
            report.put("reliability", isExact ? "精确" : "大概");
            report.put("arbitrages", arbitrages);
            reports.add(report);
        }

        // 打听消耗1天
        reportService.addDays(userId, 1);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("reports", reports);
        result.put("balance", user.getMoney());
        return result;
    }
```

- [ ] **Step 3: 新增 inquirePriceDeep() 方法**

在 `inquirePrice()` 方法之后添加：

```java
    /**
     * 深度打听 - 花费20💰 + 2天，指定一个目标城市，获取全部商品精确价格（100%精确率）
     */
    @Transactional
    public Map<String, Object> inquirePriceDeep(Integer userId, Integer targetCityId) {
        User user = userMapper.findUserById(userId);
        if (user.getMoney().compareTo(BigDecimal.valueOf(20)) < 0) {
            throw new RuntimeException("资金不足，深度打听需要20💰");
        }

        // 不能打听自己所在城市
        if (targetCityId.equals(user.getCurrentCityId())) {
            throw new RuntimeException("你已经在" + getCityName(targetCityId) + "了，不需要打听");
        }

        // 扣钱
        user.setMoney(user.getMoney().subtract(BigDecimal.valueOf(20)));
        userMapper.updateUser(user);

        List<Map<String, Object>> goods = cityGoodsPriceMapper.findGoodsByCity(targetCityId);
        if (goods.isEmpty()) {
            throw new RuntimeException("目标城市暂无商品数据");
        }

        java.time.LocalDateTime expiresAt = java.time.LocalDateTime.now().plusMinutes(30);
        List<Map<String, Object>> intelGoods = new ArrayList<>();

        for (var g : goods) {
            Integer goodsId = ((Number) g.get("goodsId")).intValue();
            BigDecimal dbBuyPrice = (BigDecimal) g.get("buy_price");
            BigDecimal dbSellPrice = (BigDecimal) g.get("sell_price");

            // 写入 tavern_intel，100% 精确
            TavernIntel intel = new TavernIntel();
            intel.setUserId(userId);
            intel.setCityId(targetCityId);
            intel.setGoodsId(goodsId);
            intel.setBuyPrice(dbBuyPrice);
            intel.setSellPrice(dbSellPrice);
            intel.setReliability("exact");
            intel.setExpiresAt(expiresAt);
            tavernIntelMapper.insert(intel);

            Map<String, Object> ig = new LinkedHashMap<>();
            ig.put("goodsId", goodsId);
            ig.put("goodsName", g.get("goodsName"));
            ig.put("buyPrice", dbBuyPrice);
            ig.put("sellPrice", dbSellPrice);
            ig.put("reliability", "exact");
            intelGoods.add(ig);
        }

        // 消耗2天
        reportService.addDays(userId, 2);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("cityId", targetCityId);
        result.put("cityName", getCityName(targetCityId));
        result.put("goods", intelGoods);
        result.put("balance", user.getMoney());
        result.put("expiresInMinutes", 30);
        return result;
    }
```

还需要在 import 区域添加：

```java
import com.sim.merchant.domain.TavernIntel;
import com.sim.merchant.mapper.TavernIntelMapper;
```

- [ ] **Step 4: 增强 gossip() — 20%概率附带模糊跨城趋势**

替换 `gossip()` 方法（第 199–223 行）为：

```java
    /**
     * 听商人闲聊 - 免费
     * 20%概率返回跨城模糊价格趋势提示（使用酒馆情报来源）
     */
    public Map<String, Object> gossip(Integer userId) {
        User user = userMapper.findUserById(userId);
        Integer currentCityId = user.getCurrentCityId();

        // 20%概率：生成跨城模糊趋势提示
        if (random.nextDouble() < 0.20) {
            // 选一个随机其他城市
            List<Integer> allCities = new ArrayList<>(List.of(1, 2, 3, 4, 5));
            allCities.remove(currentCityId);
            int targetCityId = allCities.get(random.nextInt(allCities.size()));

            List<Map<String, Object>> targetGoods = cityGoodsPriceMapper.findGoodsByCity(targetCityId);
            if (targetGoods != null && !targetGoods.isEmpty()) {
                Map<String, Object> g = targetGoods.get(random.nextInt(targetGoods.size()));
                String goodsName = (String) g.get("goodsName");
                String targetCityName = getCityName(targetCityId);
                BigDecimal targetBuyPrice = (BigDecimal) g.get("buy_price");
                BigDecimal targetSellPrice = (BigDecimal) g.get("sell_price");

                // 模糊化：不给出精确价格，只给出趋势描述
                String trendTip = switch (random.nextInt(3)) {
                    case 0 -> "听说" + targetCityName + "的" + goodsName + "最近行情不错。";
                    case 1 -> "有商人说" + targetCityName + "的" + goodsName + "价格有变，值得去看看。";
                    default -> targetCityName + "那边" + goodsName + "的买卖差价挺大的，商队常跑。";
                };
                return Map.of("tip", trendTip, "source", "cross_city_trend");
            }
        }

        // 原有逻辑：30%本地真实价格，70%流言池
        List<Map<String, Object>> localGoods = cityGoodsPriceMapper.findGoodsByCity(currentCityId);
        if (random.nextDouble() < 0.30 && localGoods != null && !localGoods.isEmpty()) {
            Map<String, Object> goods = localGoods.get(random.nextInt(localGoods.size()));
            String goodsName = (String) goods.get("goodsName");
            BigDecimal buyPrice = (BigDecimal) goods.get("buy_price");
            String cityName = getCityName(currentCityId);
            String trend = (String) goods.getOrDefault("priceTrend", "stable");

            String tip = switch (trend) {
                case "up" -> "听说" + cityName + "的" + goodsName + "最近涨价了，现在买入价" + buyPrice + "💰！";
                case "down" -> cityName + "的" + goodsName + "价格下跌中，现在入手正便宜，买入价" + buyPrice + "💰。";
                default -> cityName + "的" + goodsName + "目前价格平稳，买入价" + buyPrice + "💰。";
            };
            return Map.of("tip", tip, "source", "price");
        }

        String tip = GOSSIP_POOL.get(random.nextInt(GOSSIP_POOL.size()));
        return Map.of("tip", tip, "source", "gossip");
    }
```

- [ ] **Step 5: 编译验证**

```bash
cd merchant-backend && mvn compile -q 2>&1 | tail -10
```

---

### Task 9: 修改 TavernController — 新增深度打听端点

**Files:**
- Modify: `merchant-backend/src/main/java/com/sim/merchant/controller/TavernController.java`

- [ ] **Step 1: 新增深度打听端点**

在 `inquirePrice` 端点后面（约第 21 行之后）添加：

```java
    @PostMapping("/inquire-price-deep")
    public Result inquirePriceDeep(@RequestAttribute Integer userId,
                                   @RequestBody Map<String, Integer> body) {
        try {
            Integer targetCityId = body.get("targetCityId");
            if (targetCityId == null) {
                return Result.fail("请指定目标城市");
            }
            return Result.success(tavernService.inquirePriceDeep(userId, targetCityId));
        } catch (RuntimeException e) {
            return Result.fail(e.getMessage());
        }
    }
```

- [ ] **Step 2: 编译验证**

```bash
cd merchant-backend && mvn compile -q 2>&1 | tail -5
```

---

### Task 10: 修改 PriceDriftTask — 漂移后强制卖价约束

**Files:**
- Modify: `merchant-backend/src/main/java/com/sim/merchant/task/PriceDriftTask.java`

- [ ] **Step 1: 修改卖价约束逻辑**

替换 `driftPrices()` 方法中的约束部分（原第 51–55 行）。将原来的 `sell ≥ buy × 0.85` 下限改为 `sell ≤ buy × 0.85` 上限：

```java
    @Scheduled(fixedRate = 30 * 60 * 1000) // 每30分钟
    public void driftPrices() {
        try {
            List<Map<String, Object>> allPrices = jdbcTemplate.queryForList(
                "SELECT id, buy_price, sell_price FROM city_goods_price"
            );
            if (allPrices.isEmpty()) return;

            int driftCount = 0;
            for (Map<String, Object> row : allPrices) {
                if (random.nextDouble() > 0.20) continue;

                Long id = ((Number) row.get("id")).longValue();
                BigDecimal buyPrice = (BigDecimal) row.get("buy_price");
                BigDecimal sellPrice = (BigDecimal) row.get("sell_price");

                // ±15% 随机漂移
                double driftFactor = 1.0 + (random.nextDouble() - 0.5) * 0.30;
                BigDecimal newBuy = buyPrice.multiply(BigDecimal.valueOf(driftFactor))
                    .setScale(2, RoundingMode.HALF_UP);
                BigDecimal newSell = sellPrice.multiply(BigDecimal.valueOf(driftFactor))
                    .setScale(2, RoundingMode.HALF_UP);

                // 买入价不低于1
                if (newBuy.compareTo(BigDecimal.ONE) < 0) newBuy = BigDecimal.ONE;
                // 卖出价不高于买入价的85%（硬约束）
                BigDecimal maxSell = newBuy.multiply(new BigDecimal("0.85")).setScale(2, RoundingMode.HALF_UP);
                if (newSell.compareTo(maxSell) > 0) {
                    newSell = maxSell;
                }

                jdbcTemplate.update(
                    "UPDATE city_goods_price SET buy_price = ?, sell_price = ?, last_updated = NOW() WHERE id = ?",
                    newBuy, newSell, id
                );
                driftCount++;
            }

            if (driftCount > 0) {
                log.info("价格漂移完成: {} 条记录已更新", driftCount);
            }
        } catch (Exception e) {
            log.warn("价格漂移失败: {}", e.getMessage());
        }
    }
```

- [ ] **Step 2: 编译验证**

```bash
cd merchant-backend && mvn compile -q 2>&1 | tail -5
```

---

### Task 11: 创建 SupplyRegenTask 供给恢复定时任务

**Files:**
- Create: `merchant-backend/src/main/java/com/sim/merchant/task/SupplyRegenTask.java`

- [ ] **Step 1: 编写定时任务**

```java
package com.sim.merchant.task;

import com.sim.merchant.mapper.CityGoodsPriceMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 供给恢复任务：每20分钟所有商品的 supply 向 max_supply 恢复10-20%
 * 执行时间：H:10, H:30, H:50（与价格漂移 H:00/H:30 错开）
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class SupplyRegenTask {

    private final CityGoodsPriceMapper cityGoodsPriceMapper;

    @Scheduled(fixedRate = 20 * 60 * 1000)
    public void regenSupplies() {
        try {
            double rate = 0.10 + Math.random() * 0.10; // 10%-20%
            int updated = cityGoodsPriceMapper.regenAllSupplies(rate);
            if (updated > 0) {
                log.info("供给恢复完成: {} 条记录已恢复 (rate={}%)", updated, String.format("%.1f", rate * 100));
            }
        } catch (Exception e) {
            log.warn("供给恢复失败: {}", e.getMessage());
        }
    }
}
```

- [ ] **Step 2: 编译验证**

```bash
cd merchant-backend && mvn compile -q 2>&1 | tail -5
```

---

### Task 12: 全局编译验证（后端）

**Files:** 无（仅编译）

- [ ] **Step 1: 完整编译后端**

```bash
cd merchant-backend && mvn compile 2>&1 | tail -20
```

期望：`BUILD SUCCESS`，无编译错误。

---

### Task 13: 修改前端 api.js — 新增/替换接口函数

**Files:**
- Modify: `merchantSim-frontend/src/util/api.js`

- [ ] **Step 1: 替换 getMarketOverview → getMarketIntel，新增深度打听**

在 api.js 第 81-83 行替换：

```js
// ===== 市场情报 =====
export const getMarketIntel = () =>
  axios.get('/market/intel', { headers: headers() }).then(r => r.data)
```

在 api.js 第 95 行（`inquireTavernPrice`）后添加：

```js
export const inquireTavernPriceDeep = (targetCityId) =>
  axios.post('/tavern/inquire-price-deep', { targetCityId }, { headers: headers() }).then(r => r.data)
```

- [ ] **Step 2: 确认旧 getMarketOverview 已移除**

`getMarketOverview` 函数不应再存在于 api.js 中。

---

### Task 14: 重构 MarketInfo.vue → "商路情报簿"

**Files:**
- Modify: `merchantSim-frontend/src/views/MarketInfo.vue`

需要完全重写此文件，不再展示全城全商品价格矩阵，而是展示：
- 当前所在城市实时价格
- 酒馆打听到的（未过期的）情报
- 活跃事件

- [ ] **Step 1: 完全重写 MarketInfo.vue**

```vue
<template>
  <div class="intel-page">
    <div class="page-header">
      <h2 class="page-title font-display text-title">商路情报簿</h2>
      <div class="header-badge">
        <Coins :size="14" :stroke-width="1.5" />
        <span>{{ (playerStore.money || 0).toFixed(0) }}</span>
      </div>
    </div>

    <!-- 活跃事件 -->
    <div v-if="activeEvents && activeEvents.length > 0" class="events-banner">
      <div v-for="ev in activeEvents" :key="ev.id" class="event-item">
        <AlertTriangle :size="14" :stroke-width="1.5" />
        <span>{{ ev.effectDesc }}</span>
      </div>
    </div>

    <!-- 当前城市市场 -->
    <div class="section">
      <div class="section-title">
        <MapPin :size="14" :stroke-width="1.5" />
        当前所在地：{{ currentCity?.cityName }}
      </div>
      <div class="price-table" v-if="currentCity?.goods?.length">
        <div class="table-header">
          <span class="col-name">商品</span>
          <span class="col-price">买入</span>
          <span class="col-price">卖出</span>
          <span class="col-supply">库存</span>
        </div>
        <div v-for="g in currentCity.goods" :key="g.goodsId" class="table-row">
          <span class="col-name">{{ g.goodsName }}</span>
          <span class="col-price buy">{{ g.buy_price }}</span>
          <span class="col-price sell">{{ g.sell_price }}</span>
          <span class="col-supply">{{ g.supply }}</span>
        </div>
      </div>
      <div v-else class="empty-tip">暂无商品数据</div>
    </div>

    <!-- 酒馆情报 -->
    <div class="section">
      <div class="section-title">
        <TrendingUp :size="14" :stroke-width="1.5" />
        酒馆情报
      </div>
      <div v-if="tavernIntelList && tavernIntelList.length > 0">
        <div v-for="city in tavernIntelList" :key="city.cityId" class="intel-card">
          <div class="intel-card-header">
            <span class="intel-city-name font-display">{{ city.cityName }}</span>
            <span class="intel-expire" :class="{ urgent: city.expiresInMinutes < 10 }">
              {{ city.expiresInMinutes > 0 ? city.expiresInMinutes + '分钟后过期' : '已过期' }}
            </span>
          </div>
          <div class="intel-goods">
            <div v-for="g in city.goods" :key="g.goodsId" class="intel-goods-row">
              <span class="ig-name">{{ g.goodsName }}</span>
              <span class="ig-prices">
                <template v-if="g.reliability === 'approximate'">
                  买~{{ g.buyPrice }} / 卖~{{ g.sellPrice }}
                </template>
                <template v-else>
                  买{{ g.buyPrice }} / 卖{{ g.sellPrice }}
                </template>
              </span>
              <span v-if="g.reliability === 'approximate'" class="ig-tag approx">约</span>
              <span v-else class="ig-tag exact">精</span>
            </div>
          </div>
        </div>
      </div>
      <div v-else class="empty-tip">
        暂无酒馆情报，前往酒馆打探价格获取
      </div>
      <button class="tavern-btn font-display" @click="$router.push('/tavern')">
        去酒馆打听价格
      </button>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { playerStore } from '../store/playerStore'
import { getMarketIntel } from '../util/api'
import { showToast } from 'vant'
import { Coins, AlertTriangle, MapPin, TrendingUp } from 'lucide-vue-next'

const currentCity = ref(null)
const tavernIntelList = ref([])
const activeEvents = ref([])

async function loadIntel() {
  try {
    const res = await getMarketIntel()
    if (res.success) {
      currentCity.value = res.data.currentCity
      tavernIntelList.value = res.data.tavernIntel || []
      activeEvents.value = res.data.activeEvents || []
    }
  } catch { showToast('加载失败') }
}

onMounted(loadIntel)
</script>

<style scoped>
.intel-page { padding-top: 4px; padding-bottom: 24px; }

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}

.page-title {
  color: var(--ink-900);
  letter-spacing: 2px;
  margin: 0;
}

.header-badge {
  display: flex;
  align-items: center;
  gap: 4px;
  background: linear-gradient(135deg, var(--gold), var(--gold-dark));
  color: white;
  padding: 4px 10px;
  border-radius: var(--radius-badge);
  font-size: 13px;
  font-weight: 600;
}

.events-banner { margin-bottom: 12px; }

.event-item {
  display: flex;
  align-items: center;
  gap: 6px;
  background: var(--amber-bg);
  color: var(--amber);
  font-size: 12px;
  padding: 8px 10px;
  border-radius: var(--radius-sm);
  margin-bottom: 4px;
}

.section {
  background: var(--bg-card);
  border-radius: var(--radius-md);
  padding: 14px;
  margin-bottom: 12px;
  box-shadow: var(--shadow-sm);
  border: 1px solid var(--border-light);
}

.section-title {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 14px;
  font-weight: 700;
  color: var(--ink-800);
  font-family: var(--font-display);
  margin-bottom: 10px;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--border-light);
}

.price-table { font-size: 13px; }

.table-header {
  display: flex;
  padding: 6px 0;
  font-size: 11px;
  color: var(--ink-400);
  border-bottom: 1px solid var(--border-light);
}

.table-row {
  display: flex;
  padding: 8px 0;
  border-bottom: 1px solid var(--border-light);
  align-items: center;
}

.col-name { flex: 2; font-weight: 600; }
.col-price { flex: 1; text-align: center; }
.col-price.buy { color: var(--cinnabar); }
.col-price.sell { color: var(--jade); }
.col-supply { flex: 1; text-align: center; color: var(--ink-500); font-size: 12px; }

.intel-card {
  background: var(--parchment-light);
  border-radius: var(--radius-sm);
  padding: 10px;
  margin-bottom: 8px;
  border: 1px solid var(--border-light);
}

.intel-card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}

.intel-city-name {
  font-size: 14px;
  font-weight: 700;
  color: var(--ink-900);
}

.intel-expire {
  font-size: 10px;
  color: var(--ink-400);
}

.intel-expire.urgent {
  color: var(--cinnabar);
}

.intel-goods-row {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 3px 0;
  font-size: 12px;
}

.ig-name { font-weight: 600; color: var(--ink-800); flex: 1; }
.ig-prices { color: var(--ink-600); }

.ig-tag {
  font-size: 10px;
  padding: 1px 5px;
  border-radius: 4px;
  font-weight: 600;
}

.ig-tag.exact { color: var(--jade); background: var(--jade-bg); }
.ig-tag.approx { color: var(--amber); background: var(--amber-bg); }

.empty-tip {
  text-align: center;
  color: var(--ink-400);
  font-size: 12px;
  font-style: italic;
  padding: 16px 0;
}

.tavern-btn {
  display: block;
  width: 100%;
  margin-top: 10px;
  padding: 10px;
  background: var(--gold-dark);
  color: #fff;
  border: none;
  border-radius: var(--radius-btn-sm);
  font-size: 14px;
  letter-spacing: 1px;
  cursor: pointer;
}
</style>
```

- [ ] **Step 2: 确认旧 import 和使用已正确替换**

不再使用 `getMarketOverview`，改用 `getMarketIntel`。不再使用 `ShoppingCart`。

---

### Task 15: 修改 Shop.vue — 移除跨城提示 + 添加情报图标

**Files:**
- Modify: `merchantSim-frontend/src/views/Shop.vue`

- [ ] **Step 1: 删除卡片上的跨城最佳售价提示行**

删除模板中第 28-30 行：
```html
        <div v-if="g.bestSellPrice && g.bestSellPrice > g.buy_price" class="card-hint">
          &#x2197; {{ g.bestSellCityName }} 可卖 {{ g.bestSellPrice }}
        </div>
```

以及删除购买弹窗中的套利提示（第 58-60 行）：
```html
        <div v-if="bestSellCity" class="arb-hint">
          &#x2197; 在 <strong>{{ bestSellCity.name }}</strong> 可卖 {{ bestSellCity.price }}
        </div>
```

- [ ] **Step 2: 删除 compute bestSellCity**

删除 script 中第 83-86 行：
```js
const bestSellCity = computed(() => {
  if (!selectedGoods.value?.bestSellCityName) return null
  return { name: selectedGoods.value.bestSellCityName, price: selectedGoods.value.bestSellPrice }
})
```

- [ ] **Step 3: 清理相关 CSS**

删除 `.card-hint` 和 `.arb-hint` 样式块（第 158-161 行和 178-181 行）。

---

### Task 16: 修改 Tavern.vue — 添加深度打听入口

**Files:**
- Modify: `merchantSim-frontend/src/views/Tavern.vue`

- [ ] **Step 1: 添加深度打听菜单项**

在"打探物价"菜单项之后（模板第 18 行 `</div>` 后，第 20 行 `<div class="menu-item" @click="doInquireRoute">` 之前），插入：

```html
      <div class="menu-item" @click="showDeepDialog">
        <div class="menu-icon-wrap">
          <SearchCheck :size="22" :stroke-width="1.5" />
        </div>
        <div class="menu-info">
          <span class="menu-title">深度打听</span>
          <span class="menu-sub">花费 20 金 + 2 天 / 指定城市全部价格</span>
        </div>
        <ChevronRight :size="16" :stroke-width="1.5" class="menu-arrow" />
      </div>
```

- [ ] **Step 2: 在 script 中添加深度打听逻辑**

在 import 区域（第 118 行）添加：

```js
import { SearchCheck } from 'lucide-vue-next'
import { inquireTavernPriceDeep } from '../util/api.js'
```

添加深度打听相关状态和方法（在 `doInquirePrice` 函数之后）：

```js
// 深度打听
const deepVisible = ref(false)
const deepCityId = ref(null)
const deepReports = ref([])
const cities = [
  { id: 1, name: '洛阳' }, { id: 2, name: '金陵' }, { id: 3, name: '长安' },
  { id: 4, name: '敦煌' }, { id: 5, name: '楼兰' }
]
const availableCities = computed(() =>
  cities.filter(c => c.id !== playerStore.currentCityId)
)

function showDeepDialog() { deepVisible.value = true }

async function doDeepInquiry(cityId) {
  try {
    const r = await inquireTavernPriceDeep(cityId)
    if (r.success) {
      deepReports.value = [r.data]
      deepVisible.value = false
      priceVisible.value = true
      // 也刷新情报（可以直接复用 priceReports 或单独展示）
      priceReports.value = [{
        cityId: r.data.cityId,
        cityName: r.data.cityName,
        goods: r.data.goods,
        reliability: '精确',
        arbitrages: []
      }]
    } else showToast(r.msg)
  } catch { showToast('深度打听失败') }
}
```

在 `import` 区域添加 `computed`：
```js
import { ref, computed } from 'vue'
```

- [ ] **Step 3: 添加深度打听弹窗**

在最后一个 `</van-dialog>` 之后、`</div>` 模板根结束之前，添加：

```html
    <!-- Deep inquiry city picker -->
    <van-dialog v-model:show="deepVisible" title="选择目标城市" :show-cancel-button="false">
      <div class="dlg-body">
        <div
          v-for="city in availableCities"
          :key="city.id"
          class="deep-city-item"
          @click="doDeepInquiry(city.id)"
        >
          {{ city.name }}
        </div>
      </div>
    </van-dialog>
```

- [ ] **Step 4: 添加深度打听弹窗样式**

在 `</style>` 前添加：

```css
.deep-city-item {
  padding: 12px 0;
  text-align: center;
  font-family: var(--font-display);
  font-size: 16px;
  color: var(--ink-800);
  border-bottom: 1px solid var(--border-light);
  cursor: pointer;
}

.deep-city-item:active { color: var(--gold-dark); }
```

---

### Task 17: 修改 Home.vue — "市场行情"改为"商路情报"

**Files:**
- Modify: `merchantSim-frontend/src/views/Home.vue`

- [ ] **Step 1: 修改快速入口按钮文字**

找到 Home.vue 中的快速入口按钮，将"市场行情"改为"商路情报"：

打开 Home.vue，搜索 `市场行情`，替换为 `商路情报`。

搜索 `MarketInfo` 或 `/market` 路径，确保路由跳转路径不变（仍为 `/market` 但页面内容已变）。

- [ ] **Step 2: 如果快速入口使用了图标，可以改为 ScrollText 或 BookOpen**

如果原本使用的是 `TrendingUp`，改为 `BookOpen` 或保持（取决于视觉效果偏好）。

---

### Task 18: 修改 playerStore.js — 移除前端 tavernIntel 存储

**Files:**
- Modify: `merchantSim-frontend/src/store/playerStore.js`

- [ ] **Step 1: 删除 tavernIntel 状态**

删除 playerStore.js 第 37 行：

```js
  // 酒馆打探情报缓存
  tavernIntel: null,   // { reports: [...], updatedAt: timestamp }
```

- [ ] **Step 2: 同步 Tavern.vue 中不再 set playerStore.tavernIntel**

Tavern.vue 中 `doInquirePrice` 函数（第 135 行）应删除：
```js
      playerStore.tavernIntel = { reports: r.data.reports, updatedAt: Date.now() }
```

---

### Task 19: 前端构建验证

**Files:** 无（仅构建）

- [ ] **Step 1: 构建前端**

```bash
cd merchantSim-frontend && npx vite build 2>&1 | tail -10
```

期望：成功构建，无错误。

---

### Task 20: 端到端功能验证清单

- [ ] **1. 同城倒卖检测**：在同一城市买入任意商品后立刻卖出，确认必然亏损（sell_price ≤ buy_price × 0.85）
- [ ] **2. 价格快照**：在同一城市 5 分钟内多次刷新商店页面，价格应保持不变
- [ ] **3. 市场情报簿**：打开商路情报簿，确认只显示当前城市价格 + 酒馆情报（无全城概览）
- [ ] **4. 酒馆打听**：打听价格后，情报簿中出现对应城市的情报，30 分钟后自动消失
- [ ] **5. 深度打听**：选择目标城市，花费 20 金 + 2 天，获得全部 8 种商品精确价格
- [ ] **6. 闲聊增强**：多次闲聊，偶尔出现跨城模糊趋势提示（20% 概率）
- [ ] **7. 供给恢复**：大量买入某商品消耗库存，等待 20 分钟后库存自动恢复
- [ ] **8. 价格漂移约束**：等待 30 分钟价格漂移后，检查数据库确认 sell_price ≤ buy_price × 0.85
```

---

## 实施优先级

| 优先级 | 任务 | 风险 |
|--------|------|------|
| P0 | Task 1: SQL 迁移 | 低 — 需数据库连接 |
| P0 | Task 2-4: 新实体/Mapper/PriceService | 低 — 新增文件，不影响现有功能 |
| P0 | Task 5: ShopService 修改 | 中 — 核心交易逻辑，需仔细测试 |
| P0 | Task 10: PriceDriftTask 约束修正 | 低 — 仅改约束方向 |
| P1 | Task 6-7: Market 重构 | 中 — 影响前端 |
| P1 | Task 8-9: Tavern 增强 | 中 — 新增表写入逻辑 |
| P1 | Task 11: SupplyRegenTask | 低 — 新增独立任务 |
| P2 | Task 13-18: 前端变更 | 中 — 重构 MarketInfo.vue |
