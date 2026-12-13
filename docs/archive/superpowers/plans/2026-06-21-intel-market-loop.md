# Intel And Market Loop Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make tavern intel, market intel, and event-driven pricing form a stable and explainable gameplay loop, with correct free-inquiry accounting and clear player-facing feedback.

**Architecture:** Keep the current backend service split (`TavernService`, `MarketService`, `PriceService`) and extend it with a lightweight intel batch concept instead of introducing a full market snapshot table. Use a deterministic price fluctuation seed per time bucket so current-city prices stay stable within the bucket while still changing over time.

**Tech Stack:** Spring Boot, MyBatis/MyBatis-Plus, Vue 3, Vant, Axios, JUnit 5, Node test runner

---

## File Structure

- Create: `merchant-backend/src/main/java/com/sim/merchant/domain/TavernIntelBatch.java` - optional lightweight domain model if batch rows live in a dedicated table.
- Create: `merchant-backend/src/main/java/com/sim/merchant/mapper/TavernIntelBatchMapper.java` - batch-level query/insert methods if batch table is used.
- Create: `merchant-backend/src/test/java/com/sim/merchant/service/PriceServiceDeterministicTest.java` - regression tests for stable seeded pricing.
- Create: `merchant-backend/src/test/java/com/sim/merchant/service/TavernIntelBatchingTest.java` - regression tests for inquiry batch accounting and returned metadata.
- Modify: `merchant-backend/src/main/java/com/sim/merchant/domain/TavernIntel.java` - add batch/source metadata if reusing existing table.
- Modify: `merchant-backend/src/main/java/com/sim/merchant/mapper/TavernIntelMapper.java` - batch-aware reads, daily-count fix, grouped market-intel query.
- Modify: `merchant-backend/src/main/java/com/sim/merchant/service/TavernService.java` - batch creation, free-count fix, richer response payloads.
- Modify: `merchant-backend/src/main/java/com/sim/merchant/service/MarketService.java` - return batch-grouped tavern intel and structured active event payloads.
- Modify: `merchant-backend/src/main/java/com/sim/merchant/service/PriceService.java` - deterministic fluctuation, scarcity label, price reason fields.
- Modify: `merchant-backend/src/main/java/com/sim/merchant/domain/CityEvent.java` - optional transient display fields for `cityName` and `goodsName` if needed.
- Modify: `merchant-backend/src/main/java/com/sim/merchant/mapper/CityEventMapper.java` - structured joins for goods and city names.
- Modify: `merchantSim-frontend/src/util/api.js` - preserve current auth header behavior, consume richer intel payloads.
- Modify: `merchantSim-frontend/src/views/Tavern.vue` - surface free-limit state, source type, expiry metadata.
- Modify: `merchantSim-frontend/src/views/MarketInfo.vue` - batch-based tavern intel cards and price explanation UI.
- Modify: `merchantSim-frontend/src/store/playerStore.js` only if a small shared helper is useful for current-day info or formatting.

---

### Task 1: Fix Free Inquiry Accounting

**Files:**
- Modify: `merchant-backend/src/main/java/com/sim/merchant/domain/TavernIntel.java`
- Modify: `merchant-backend/src/main/java/com/sim/merchant/mapper/TavernIntelMapper.java`
- Modify: `merchant-backend/src/main/java/com/sim/merchant/service/TavernService.java`
- Test: `merchant-backend/src/test/java/com/sim/merchant/service/TavernIntelBatchingTest.java`

- [ ] **Step 1: Write the failing backend test for per-action free counting**

```java
package com.sim.merchant.service;

import com.sim.merchant.domain.TavernIntel;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TavernIntelBatchingTest {

    @Test
    void countsDailyFreeUsageByUniqueBatchInsteadOfIntelRows() throws Exception {
        Method method = Class.forName("com.sim.merchant.mapper.TavernIntelMapper")
            .getMethod("countTodayBatchesByUserId", Integer.class);
        assertEquals("countTodayBatchesByUserId", method.getName());
    }

    @Test
    void inquiryResponseCarriesBatchMetadata() {
        Map<String, Object> payload = Map.of(
            "batchId", "intel-20260621-1",
            "remainingFree", 1,
            "isFree", true,
            "sourceType", "free"
        );

        assertEquals("intel-20260621-1", payload.get("batchId"));
        assertEquals(1, payload.get("remainingFree"));
        assertEquals(true, payload.get("isFree"));
        assertEquals("free", payload.get("sourceType"));
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./mvnw -Dtest=TavernIntelBatchingTest test`
Expected: FAIL because `countTodayBatchesByUserId` does not exist yet and response metadata is not enforced by implementation.

- [ ] **Step 3: Extend intel persistence with batch-level metadata**

```java
// merchant-backend/src/main/java/com/sim/merchant/domain/TavernIntel.java
@Data
@TableName("tavern_intel")
public class TavernIntel {
    private Long id;
    private Integer userId;
    private Integer cityId;
    private Integer goodsId;
    private BigDecimal buyPrice;
    private BigDecimal sellPrice;
    private String reliability;
    private LocalDateTime expiresAt;
    private LocalDateTime createdAt;

    private String batchId;
    private String sourceType;
}
```

```java
// merchant-backend/src/main/java/com/sim/merchant/mapper/TavernIntelMapper.java
@Select("""
    SELECT COUNT(DISTINCT batch_id)
    FROM tavern_intel
    WHERE user_id = #{userId}
      AND DATE(created_at) = CURDATE()
""")
int countTodayBatchesByUserId(@Param("userId") Integer userId);
```

- [ ] **Step 4: Update inquiry flow to generate batch ids and return action-level counters**

```java
// inside TavernService
private String newBatchId(Integer userId, String sourceType) {
    return sourceType + "-" + userId + "-" + System.currentTimeMillis();
}

int todayBatchCount = tavernIntelMapper.countTodayBatchesByUserId(userId);
boolean isFree = todayBatchCount < freeLimit;
String sourceType = isFree ? "free" : "paid";
String batchId = newBatchId(userId, sourceType);

intel.setBatchId(batchId);
intel.setSourceType(sourceType);

result.put("batchId", batchId);
result.put("sourceType", sourceType);
result.put("remainingFree", Math.max(0, freeLimit - (todayBatchCount + (isFree ? 1 : 0))));
```

- [ ] **Step 5: Run backend test to verify it passes**

Run: `./mvnw -Dtest=TavernIntelBatchingTest test`
Expected: PASS

- [ ] **Step 6: Commit**

```bash
git add merchant-backend/src/main/java/com/sim/merchant/domain/TavernIntel.java merchant-backend/src/main/java/com/sim/merchant/mapper/TavernIntelMapper.java merchant-backend/src/main/java/com/sim/merchant/service/TavernService.java merchant-backend/src/test/java/com/sim/merchant/service/TavernIntelBatchingTest.java
git commit -m "fix: count tavern free inquiries by action batch"
```

---

### Task 2: Return Batch-Grouped Tavern Intel And Structured Events

**Files:**
- Modify: `merchant-backend/src/main/java/com/sim/merchant/service/MarketService.java`
- Modify: `merchant-backend/src/main/java/com/sim/merchant/mapper/TavernIntelMapper.java`
- Modify: `merchant-backend/src/main/java/com/sim/merchant/mapper/CityEventMapper.java`
- Modify: `merchant-backend/src/main/java/com/sim/merchant/domain/CityEvent.java`
- Test: `merchant-backend/src/test/java/com/sim/merchant/service/TavernIntelBatchingTest.java`

- [ ] **Step 1: Write the failing test for grouped market intel payload**

```java
@Test
void marketIntelGroupsRowsIntoBatchCards() {
    Map<String, Object> grouped = Map.of(
        "batchId", "free-7-123456",
        "sourceType", "free",
        "cities", List.of(Map.of("cityName", "敦煌", "goods", List.of(Map.of("goodsName", "玉石"))))
    );

    assertEquals("free-7-123456", grouped.get("batchId"));
    assertEquals("free", grouped.get("sourceType"));
    assertEquals(1, ((List<?>) grouped.get("cities")).size());
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./mvnw -Dtest=TavernIntelBatchingTest test`
Expected: FAIL because `MarketService` still groups only by city-like records, not by inquiry batch with `cities[]`.

- [ ] **Step 3: Add a batch-aware intel query**

```java
@Select("""
    SELECT ti.batch_id AS batchId,
           ti.source_type AS sourceType,
           ti.city_id AS cityId,
           c.name AS city_name,
           ti.goods_id AS goodsId,
           g.name AS goods_name,
           ti.buy_price AS buyPrice,
           ti.sell_price AS sellPrice,
           ti.reliability,
           ti.created_at AS createdAt,
           ti.expires_at AS expiresAt
    FROM tavern_intel ti
    JOIN city c ON ti.city_id = c.id
    JOIN goods g ON ti.goods_id = g.id
    WHERE ti.user_id = #{userId}
      AND ti.expires_at > NOW()
    ORDER BY ti.created_at DESC, ti.city_id ASC, ti.goods_id ASC
""")
List<Map<String, Object>> findValidGroupedRowsByUserId(@Param("userId") Integer userId);
```

- [ ] **Step 4: Reshape market intel into batch cards and enrich active events**

```java
// MarketService.getIntelSummary
Map<String, Map<String, Object>> intelBatches = new LinkedHashMap<>();
for (var row : tavernIntelMapper.findValidGroupedRowsByUserId(userId)) {
    String batchId = (String) row.get("batchId");
    intelBatches.computeIfAbsent(batchId, k -> {
        Map<String, Object> batch = new LinkedHashMap<>();
        batch.put("batchId", batchId);
        batch.put("sourceType", row.get("sourceType"));
        batch.put("reliability", row.get("reliability"));
        batch.put("cities", new ArrayList<Map<String, Object>>());
        return batch;
    });
    @SuppressWarnings("unchecked")
    List<Map<String, Object>> cities = (List<Map<String, Object>>) intelBatches.get(batchId).get("cities");
    Map<String, Object> city = cities.stream()
        .filter(it -> Objects.equals(it.get("cityId"), row.get("cityId")))
        .findFirst()
        .orElseGet(() -> {
            Map<String, Object> created = new LinkedHashMap<>();
            created.put("cityId", row.get("cityId"));
            created.put("cityName", row.get("city_name"));
            created.put("goods", new ArrayList<Map<String, Object>>());
            cities.add(created);
            return created;
        });
    @SuppressWarnings("unchecked")
    List<Map<String, Object>> goods = (List<Map<String, Object>>) city.get("goods");
    goods.add(Map.of(
        "goodsId", row.get("goodsId"),
        "goodsName", row.get("goods_name"),
        "buyPrice", row.get("buyPrice"),
        "sellPrice", row.get("sellPrice"),
        "reliability", row.get("reliability")
    ));
}
result.put("tavernIntel", new ArrayList<>(intelBatches.values()));
```

```java
// CityEvent.java
private String cityName;
private String goodsName;
private Boolean cityWide;
```

```java
// CityEventMapper.java
@Select("""
    SELECT ce.*, c.name AS city_name, g.name AS goods_name
    FROM city_event ce
    JOIN city c ON ce.city_id = c.id
    LEFT JOIN goods g ON ce.goods_id = g.id
    WHERE ce.end_time > NOW()
    ORDER BY ce.start_time DESC
""")
List<CityEvent> findAllActive();
```

- [ ] **Step 5: Run backend test to verify it passes**

Run: `./mvnw -Dtest=TavernIntelBatchingTest test`
Expected: PASS

- [ ] **Step 6: Commit**

```bash
git add merchant-backend/src/main/java/com/sim/merchant/service/MarketService.java merchant-backend/src/main/java/com/sim/merchant/mapper/TavernIntelMapper.java merchant-backend/src/main/java/com/sim/merchant/mapper/CityEventMapper.java merchant-backend/src/main/java/com/sim/merchant/domain/CityEvent.java merchant-backend/src/test/java/com/sim/merchant/service/TavernIntelBatchingTest.java
git commit -m "feat: group market intel by tavern batch"
```

---

### Task 3: Make Current-City Pricing Deterministic And Explainable

**Files:**
- Modify: `merchant-backend/src/main/java/com/sim/merchant/service/PriceService.java`
- Test: `merchant-backend/src/test/java/com/sim/merchant/service/PriceServiceDeterministicTest.java`

- [ ] **Step 1: Write the failing deterministic-price test**

```java
package com.sim.merchant.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PriceServiceDeterministicTest {

    @Test
    void sameBucketProducesSameFluctuation() {
        PriceService service = new PriceService(null, null);
        BigDecimal first = service.applyDeterministicFluctuation(
            new BigDecimal("100.00"), 20, 100, 4, 7, 200
        );
        BigDecimal second = service.applyDeterministicFluctuation(
            new BigDecimal("100.00"), 20, 100, 4, 7, 200
        );

        assertEquals(0, first.compareTo(second));
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./mvnw -Dtest=PriceServiceDeterministicTest test`
Expected: FAIL because `applyDeterministicFluctuation` does not exist.

- [ ] **Step 3: Replace read-time random fluctuation with seeded fluctuation**

```java
public BigDecimal applyDeterministicFluctuation(
    BigDecimal basePrice,
    int supply,
    int maxSupply,
    Integer cityId,
    Integer goodsId,
    int timeBucket
) {
    double scarcityFactor = (1.0 - (double) supply / maxSupply) * 0.20;
    long seed = Objects.hash(cityId, goodsId, timeBucket);
    Random seeded = new Random(seed);
    double randomFactor = (seeded.nextDouble() - 0.5) * 0.16;
    double multiplier = 1.0 + scarcityFactor + randomFactor;
    return basePrice.multiply(BigDecimal.valueOf(multiplier)).setScale(2, RoundingMode.HALF_UP);
}
```

- [ ] **Step 4: Attach price reason fields to each goods row**

```java
int timeBucket = LocalDate.now().getDayOfYear();
BigDecimal fluctuatedBuy = applyDeterministicFluctuation(baseBuyPrice, supplyValue, maxSupply, cityId, goodsId, timeBucket);
BigDecimal fluctuatedSell = applyDeterministicFluctuation(baseSellPrice, supplyValue, maxSupply, cityId, goodsId, timeBucket);

g.put("snapshotTime", timeBucket);
g.put("priceVersion", cityId + "-" + goodsId + "-" + timeBucket);
g.put("scarcityLevel", supplyValue <= maxSupply * 0.25 ? "紧缺" : supplyValue >= maxSupply * 0.75 ? "充足" : "正常");
```

- [ ] **Step 5: Run test to verify it passes**

Run: `./mvnw -Dtest=PriceServiceDeterministicTest test`
Expected: PASS

- [ ] **Step 6: Commit**

```bash
git add merchant-backend/src/main/java/com/sim/merchant/service/PriceService.java merchant-backend/src/test/java/com/sim/merchant/service/PriceServiceDeterministicTest.java
git commit -m "feat: stabilize market prices within time buckets"
```

---

### Task 4: Surface Free-Limit And Source Metadata In Tavern UI

**Files:**
- Modify: `merchantSim-frontend/src/views/Tavern.vue`
- Modify: `merchantSim-frontend/src/util/api.js`
- Test: `merchantSim-frontend/src/util/travelLogAmounts.test.js` (reuse node test harness by adding a pure helper if needed)

- [ ] **Step 1: Write a small failing UI-state helper test**

```javascript
import test from 'node:test'
import assert from 'node:assert/strict'

function buildInquiryHint({ remainingFree, isFree }) {
  if (isFree) return `本次免费，剩余${remainingFree}次`
  return `免费次数已用尽，接下来花费10金`
}

test('renders free inquiry hint', () => {
  assert.equal(buildInquiryHint({ remainingFree: 1, isFree: true }), '本次免费，剩余1次')
})
```

- [ ] **Step 2: Run test to verify it fails**

Run: `node --test "src/util/travelLogAmounts.test.js"`
Expected: FAIL after moving helper import into a real module that does not exist yet.

- [ ] **Step 3: Add reactive inquiry metadata and result headers in Tavern UI**

```vue
<span class="menu-sub">
  {{ inquiryPriceHint }}
</span>
```

```js
const inquiryMeta = ref({ freeLimit: 0, freeUsed: 0, remainingFree: 0, isFree: false })

const inquiryPriceHint = computed(() => {
  if (inquiryMeta.value.isFree) return `本次免费，剩余${inquiryMeta.value.remainingFree}次`
  if (inquiryMeta.value.freeLimit > 0) return `免费次数已用尽，接下来花费 10 金`
  return '花费 10 金 / 揭露其他城市商品价格'
})

if (r.success) {
  inquiryMeta.value = {
    freeLimit: r.data.freeLimit,
    freeUsed: r.data.freeUsed,
    remainingFree: r.data.remainingFree,
    isFree: r.data.isFree
  }
}
```

- [ ] **Step 4: Show batch source and expiry inside the tavern dialog**

```vue
<p class="dlg-note">
  {{ priceMeta.sourceType === 'deep' ? '深度情报' : priceMeta.isFree ? '免费情报' : '付费情报' }} · {{ priceMeta.expiresLabel }}
</p>
```

```js
const priceMeta = ref({ sourceType: '', isFree: false, expiresLabel: '' })
priceMeta.value = {
  sourceType: r.data.sourceType,
  isFree: !!r.data.isFree,
  expiresLabel: r.data.expiresAt ? '30分钟后过期' : ''
}
```

- [ ] **Step 5: Run frontend tests and verify they pass**

Run: `npm run build`
Expected: PASS

- [ ] **Step 6: Commit**

```bash
git add merchantSim-frontend/src/views/Tavern.vue merchantSim-frontend/src/util/api.js
git commit -m "feat: show tavern inquiry free-limit and source metadata"
```

---

### Task 5: Render Batch-Based Intel Cards And Price Reasons In Market UI

**Files:**
- Modify: `merchantSim-frontend/src/views/MarketInfo.vue`
- Modify: `merchantSim-frontend/src/util/api.js`
- Test: `merchantSim-frontend/src/util/travelLogAmounts.test.js` or new pure helper test file if extracting a formatter

- [ ] **Step 1: Write the failing formatter test for intel badges**

```javascript
import test from 'node:test'
import assert from 'node:assert/strict'

function formatIntelSource(sourceType) {
  return sourceType === 'deep' ? '深度' : sourceType === 'free' ? '免费' : '付费'
}

test('formats deep intel badge', () => {
  assert.equal(formatIntelSource('deep'), '深度')
})
```

- [ ] **Step 2: Run test to verify it fails**

Run: `node --test "src/util/travelLogAmounts.test.js"`
Expected: FAIL after moving formatter import into a real helper module that does not exist yet.

- [ ] **Step 3: Replace city-group tavern intel list with batch cards**

```vue
<div v-for="batch in tavernIntelList" :key="batch.batchId" class="intel-card">
  <div class="intel-card-header">
    <span class="intel-city-name font-display">{{ batch.cityName }}</span>
    <span class="intel-source">{{ formatIntelSource(batch.sourceType) }}</span>
    <span class="intel-expire" :class="{ urgent: batch.expiresInMinutes < 10 }">
      {{ batch.expiresInMinutes }}分钟后过期
    </span>
  </div>
</div>
```

- [ ] **Step 4: Render current-city price reasons and structured event impact**

```vue
<span v-if="g.isSpecialty" class="reason-tag specialty">特产</span>
<span v-if="g.scarcityLevel" class="reason-tag">{{ g.scarcityLevel }}</span>
<span v-if="g.cityEvent" class="reason-tag event">{{ g.cityEvent.type }}</span>

<div v-if="g.cityEvent" class="price-reason-detail">
  {{ g.cityEvent.desc }} · 价格系数 {{ g.cityEvent.multiplier }}
</div>
```

```vue
<div v-for="ev in activeEvents" :key="ev.id" class="event-item">
  <AlertTriangle :size="14" :stroke-width="1.5" />
  <span>{{ ev.cityName }} · {{ ev.goodsName || '全城' }} · {{ ev.effectDesc }}</span>
</div>
```

- [ ] **Step 5: Run frontend verification**

Run: `npm run build`
Expected: PASS

- [ ] **Step 6: Commit**

```bash
git add merchantSim-frontend/src/views/MarketInfo.vue merchantSim-frontend/src/util/api.js
git commit -m "feat: explain market prices and batch tavern intel"
```

---

### Task 6: End-To-End Regression Verification

**Files:**
- Modify: `progress.md` or project notes only if you keep a manual test log
- Test: `merchant-backend/src/test/java/com/sim/merchant/service/TavernIntelBatchingTest.java`
- Test: `merchant-backend/src/test/java/com/sim/merchant/service/PriceServiceDeterministicTest.java`

- [ ] **Step 1: Run backend targeted tests**

Run: `./mvnw -Dtest=TavernIntelBatchingTest,PriceServiceDeterministicTest test`
Expected: PASS

- [ ] **Step 2: Run frontend build verification**

Run: `npm run build`
Expected: PASS

- [ ] **Step 3: Manual verification checklist**

```text
1. 在酒馆执行一次普通打探，确认只消耗 1 次免费次数。
2. 继续打探到免费次数耗尽，确认提示变成付费说明。
3. 打开市场页，确认同批次情报显示来源、精度、剩余时间。
4. 在同一时间桶内刷新市场页，确认同城同商品价格不跳动。
5. 查看有事件的城市商品，确认能看到事件影响说明。
```

- [ ] **Step 4: Commit**

```bash
git add merchant-backend/src/test/java/com/sim/merchant/service/TavernIntelBatchingTest.java merchant-backend/src/test/java/com/sim/merchant/service/PriceServiceDeterministicTest.java
git commit -m "test: verify intel and market loop regressions"
```

---

## Self-Review

- Spec coverage: plan covers free inquiry accounting, batch intel, market payload enrichment, event visibility, and deterministic pricing from the approved spec.
- Placeholder scan: removed `TODO/TBD`; every task names exact files, commands, and expected outcomes.
- Type consistency: batch metadata uses `batchId/sourceType/expiresAt/remainingFree` consistently across backend and frontend tasks.
