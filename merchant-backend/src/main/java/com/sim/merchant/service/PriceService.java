package com.sim.merchant.service;

import com.sim.merchant.domain.CityEvent;
import com.sim.merchant.mapper.CityEventMapper;
import com.sim.merchant.mapper.CityGoodsPriceMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

@Slf4j
@Service
@RequiredArgsConstructor
public class PriceService {

    private static final int BASIS_POINTS_SCALE = 10_000;
    private static final BigDecimal BASIS_POINTS_SCALE_DECIMAL = BigDecimal.valueOf(BASIS_POINTS_SCALE);
    private static final long PRICE_BUCKET_MILLIS = 5 * 60 * 1000L;
    private static final int MAX_SCARCITY_BASIS_POINTS = 2_000;
    private static final int MAX_BUCKET_OFFSET_BASIS_POINTS = 800;
    private static final int BUCKET_OFFSET_SPAN_BASIS_POINTS = MAX_BUCKET_OFFSET_BASIS_POINTS * 2 + 1;
    private static final int SPECIALTY_DISCOUNT_BASIS_POINTS = 2_500;
    private static final int BUY_DECAY_STEP_BASIS_POINTS = 200;
    private static final int SELL_DECAY_STEP_BASIS_POINTS = 300;
    private static final int MAX_DECAY_ADJUSTMENT_BASIS_POINTS = 5_000;
    private static final BigDecimal SELL_PRICE_CAP_MULTIPLIER = new BigDecimal("0.85");

    private final CityGoodsPriceMapper cityGoodsPriceMapper;
    private final CityEventMapper cityEventMapper;
    private LongSupplier currentTimeMillisSupplier = System::currentTimeMillis;

    /**
     * 城市特产映射（2026-06-20 P2: 特产城市买入价天然低 20-30%）
     * key=城市ID, value=特产商品名称列表
     */
    private static final Map<Integer, String[]> CITY_SPECIALTIES = Map.of(
        1, new String[]{"大米", "铁器"},       // 洛阳: 粮仓+冶铁
        2, new String[]{"丝绸", "茶叶"},       // 金陵: 丝绸之乡
        3, new String[]{"铁器", "瓷器"},       // 长安: 军工重镇
        4, new String[]{"玉石"},               // 敦煌: 玉石产地
        5, new String[]{"香料", "药材"}        // 楼兰: 香料之都
    );

    /** 商品名→ID 快速查找缓存 */
    private static final Map<String, Integer> GOODS_NAME_TO_ID = Map.of(
        "大米", 1, "丝绸", 2, "茶叶", 3, "香料", 4,
        "铁器", 5, "瓷器", 6, "玉石", 7, "药材", 8
    );

    /** 判断商品是否为某城市特产 */
    private boolean isSpecialty(Integer cityId, Integer goodsId) {
        String[] specialties = CITY_SPECIALTIES.get(cityId);
        if (specialties == null) return false;
        for (String name : specialties) {
            if (GOODS_NAME_TO_ID.getOrDefault(name, -1).equals(goodsId)) return true;
        }
        return false;
    }

    /**
     * 连续交易衰减追踪：key = "userId:cityId:goodsId:buy" 或 "userId:cityId:goodsId:sell"
     * value = 连续交易次数（每次同城同商品买卖递增，旅途中转时清除）
     */
    private final ConcurrentHashMap<String, Integer> tradeDecay = new ConcurrentHashMap<>();

    /** 记录一次买入，返回买入次数（用于计算衰减） */
    public int recordBuy(Integer userId, Integer cityId, Integer goodsId) {
        String key = userId + ":" + cityId + ":" + goodsId + ":buy";
        return tradeDecay.merge(key, 1, Integer::sum);
    }

    /** 记录一次卖出，返回卖出次数 */
    public int recordSell(Integer userId, Integer cityId, Integer goodsId) {
        String key = userId + ":" + cityId + ":" + goodsId + ":sell";
        return tradeDecay.merge(key, 1, Integer::sum);
    }

    /** 玩家离开城市时清除该城市所有衰减记录 */
    public void resetCityDecay(Integer userId, Integer cityId) {
        String prefix = userId + ":" + cityId + ":";
        tradeDecay.keySet().removeIf(k -> k.startsWith(prefix));
    }

    /** 获取买入衰减倍率：连续买入同一商品每次+2%，上限 1.50 */
    private BigDecimal getBuyDecayMultiplier(Integer userId, Integer cityId, Integer goodsId) {
        return multiplierFromBasisPoints(BASIS_POINTS_SCALE + getBuyDecayAdjustmentBasisPoints(userId, cityId, goodsId));
    }

    /** 获取卖出衰减倍率：连续卖出同一商品每次-3%，下限 0.50 */
    private BigDecimal getSellDecayMultiplier(Integer userId, Integer cityId, Integer goodsId) {
        return multiplierFromBasisPoints(BASIS_POINTS_SCALE + getSellDecayAdjustmentBasisPoints(userId, cityId, goodsId));
    }

    /**
     * 获取当前城市所有商品的实时价格（含波动+事件+约束）
     */
    public List<Map<String, Object>> getShopPrices(Integer userId, Integer cityId) {
        List<Map<String, Object>> goods = cityGoodsPriceMapper.findGoodsByCity(cityId);
        List<CityEvent> activeEvents = cityEventMapper.findActiveByCity(cityId);
        long bucket = currentPriceBucket();
        String snapshotTime = snapshotTime(bucket);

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

            int resolvedSupply = supply != null ? supply : 0;
            String priceVersion = buildPriceVersion(cityId, goodsId, bucket);
            int scarcityBasisPoints = scarcityBasisPoints(resolvedSupply, maxSupply);
            int bucketOffsetBasisPoints = deterministicBucketOffsetBasisPoints(cityId, goodsId, bucket);
            int buyDecayBasisPoints = getBuyDecayAdjustmentBasisPoints(userId, cityId, goodsId);
            int sellDecayBasisPoints = getSellDecayAdjustmentBasisPoints(userId, cityId, goodsId);
            int specialtyDiscountBasisPoints = 0;
            BigDecimal eventMultiplier = BigDecimal.ONE;

            // 1. 供给稀缺+时间桶内稳定波动 + 城市特产折扣（2026-06-20 P2）
            BigDecimal fluctuatedBuy = applyFluctuationWithBasisPoints(baseBuyPrice, scarcityBasisPoints, bucketOffsetBasisPoints);
            BigDecimal fluctuatedSell = applyFluctuationWithBasisPoints(baseSellPrice, scarcityBasisPoints, bucketOffsetBasisPoints);
            // 特产城市买入价折扣 25%
            if (isSpecialty(cityId, goodsId)) {
                specialtyDiscountBasisPoints = SPECIALTY_DISCOUNT_BASIS_POINTS;
                fluctuatedBuy = applyMultiplierBasisPoints(fluctuatedBuy, BASIS_POINTS_SCALE - SPECIALTY_DISCOUNT_BASIS_POINTS);
                g.put("isSpecialty", true);
            }

            // 2. 城市事件叠加
            for (CityEvent event : activeEvents) {
                if (event.getGoodsId() != null && event.getGoodsId().equals(goodsId)) {
                    eventMultiplier = event.getPriceMultiplier();
                    fluctuatedBuy = fluctuatedBuy.multiply(eventMultiplier).setScale(2, RoundingMode.HALF_UP);
                    fluctuatedSell = fluctuatedSell.multiply(eventMultiplier).setScale(2, RoundingMode.HALF_UP);
                    g.put("cityEvent", Map.of(
                        "type", event.getEventType(),
                        "desc", event.getEffectDesc(),
                        "multiplier", eventMultiplier
                    ));
                }
            }

            // 3. 连续交易衰减（2026-06-20: 动态供需 P2）
            BigDecimal buyDecay = getBuyDecayMultiplier(userId, cityId, goodsId);
            BigDecimal sellDecay = getSellDecayMultiplier(userId, cityId, goodsId);
            fluctuatedBuy = fluctuatedBuy.multiply(buyDecay).setScale(2, RoundingMode.HALF_UP);
            fluctuatedSell = fluctuatedSell.multiply(sellDecay).setScale(2, RoundingMode.HALF_UP);

            // 4. 强制 sell ≤ buy × 0.85
            fluctuatedSell = clampSellPrice(fluctuatedBuy, fluctuatedSell);

            g.put("original_buy_price", baseBuyPrice);
            g.put("buy_price", fluctuatedBuy);
            g.put("original_sell_price", baseSellPrice);
            g.put("sell_price", fluctuatedSell);
            g.put("priceExplanation", buildPriceExplanation(cityId, goodsId, resolvedSupply, maxSupply,
                snapshotTime, priceVersion, scarcityBasisPoints, bucketOffsetBasisPoints,
                specialtyDiscountBasisPoints, buyDecayBasisPoints, sellDecayBasisPoints, eventMultiplier));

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
     * 供给稀缺度 + 时间桶稳定波动：供给越少价格越贵（0～+20%），桶内波动 ±8%
     */
    public BigDecimal applyFluctuation(BigDecimal basePrice, int supply, int maxSupply) {
        return applyFluctuationWithBasisPoints(basePrice, scarcityBasisPoints(supply, maxSupply), 0);
    }

    private BigDecimal applyFluctuationWithBasisPoints(BigDecimal basePrice, int scarcityBasisPoints, int bucketOffsetBasisPoints) {
        return applyMultiplierBasisPoints(basePrice,
            BASIS_POINTS_SCALE + scarcityBasisPoints + bucketOffsetBasisPoints);
    }

    /**
     * 强制卖出价 ≤ 买入价 × 0.85
     */
    public BigDecimal clampSellPrice(BigDecimal buyPrice, BigDecimal sellPrice) {
        BigDecimal maxSell = buyPrice.multiply(SELL_PRICE_CAP_MULTIPLIER).setScale(2, RoundingMode.HALF_UP);
        if (sellPrice.compareTo(maxSell) > 0) {
            return maxSell;
        }
        return sellPrice;
    }

    /**
     * 获取指定城市指定商品的买入价（成交价）。
     *
     * <p>必须与 {@link #getShopPrices} 使用同一套计算，否则会出现
     * 「货架显示 A 价、实际扣 B 价」——整改前本方法遗漏了特产折扣与连续交易衰减，
     * 实测洛阳大米展示 13.43 却扣 17.86（相差 +33%）。</p>
     */
    public BigDecimal getBuyPrice(Integer cityId, Integer goodsId) {
        return getBuyPrice(null, cityId, goodsId);
    }

    public BigDecimal getBuyPrice(Integer userId, Integer cityId, Integer goodsId) {
        return requirePrice(userId, cityId, goodsId, "buy_price");
    }

    /**
     * 获取指定城市指定商品的卖出价，已确保 sell ≤ buy × 0.85（与货架展示一致）。
     */
    public BigDecimal getSellPrice(Integer cityId, Integer goodsId) {
        return getSellPrice(null, cityId, goodsId);
    }

    public BigDecimal getSellPrice(Integer userId, Integer cityId, Integer goodsId) {
        return requirePrice(userId, cityId, goodsId, "sell_price");
    }

    /** 从统一的定价结果中取某一列，保证「展示价」与「成交价」由同一段代码产生。 */
    private BigDecimal requirePrice(Integer userId, Integer cityId, Integer goodsId, String column) {
        for (Map<String, Object> g : getShopPrices(userId, cityId)) {
            if (String.valueOf(g.get("goodsId")).equals(String.valueOf(goodsId))) {
                Object value = g.get(column);
                if (value instanceof BigDecimal price) {
                    return price;
                }
            }
        }
        throw new RuntimeException("该城市无此商品");
    }

    private Map<String, Object> buildPriceExplanation(Integer cityId, Integer goodsId, int supply, int maxSupply,
                                                      String snapshotTime, String priceVersion,
                                                      int scarcityBasisPoints, int bucketOffsetBasisPoints,
                                                      int specialtyDiscountBasisPoints, int buyDecayBasisPoints,
                                                      int sellDecayBasisPoints, BigDecimal eventMultiplier) {
        Map<String, Object> explanation = new LinkedHashMap<>();
        explanation.put("snapshotTime", snapshotTime);
        explanation.put("priceVersion", priceVersion);
        explanation.put("scarcityLevel", scarcityLevel(supply, maxSupply));
        explanation.put("scarcityBasisPoints", scarcityBasisPoints);
        explanation.put("bucketOffsetBasisPoints", bucketOffsetBasisPoints);
        explanation.put("specialtyDiscountBasisPoints", specialtyDiscountBasisPoints);
        explanation.put("buyDecayBasisPoints", buyDecayBasisPoints);
        explanation.put("sellDecayBasisPoints", sellDecayBasisPoints);
        explanation.put("eventMultiplier", eventMultiplier.setScale(2, RoundingMode.HALF_UP));
        explanation.put("bucketMinutes", PRICE_BUCKET_MILLIS / 60000);
        explanation.put("supply", supply);
        explanation.put("maxSupply", Math.max(maxSupply, 1));
        explanation.put("cityId", cityId);
        explanation.put("goodsId", goodsId);
        return explanation;
    }

    private long currentPriceBucket() {
        return currentTimeMillisSupplier.getAsLong() / PRICE_BUCKET_MILLIS;
    }

    private String snapshotTime(long bucket) {
        return Instant.ofEpochMilli(bucket * PRICE_BUCKET_MILLIS).toString();
    }

    private String buildPriceVersion(Integer cityId, Integer goodsId, long bucket) {
        return "city-" + cityId + "-goods-" + goodsId + "-bucket-" + bucket;
    }

    private int scarcityBasisPoints(int supply, int maxSupply) {
        int safeMaxSupply = Math.max(maxSupply, 1);
        int normalizedSupply = Math.max(0, Math.min(supply, safeMaxSupply));
        return BigDecimal.valueOf(safeMaxSupply - normalizedSupply)
            .multiply(BigDecimal.valueOf(MAX_SCARCITY_BASIS_POINTS))
            .divide(BigDecimal.valueOf(safeMaxSupply), 0, RoundingMode.HALF_UP)
            .intValueExact();
    }

    private int deterministicBucketOffsetBasisPoints(Integer cityId, Integer goodsId, long bucket) {
        long mixed = mixBucketSeed(cityId, goodsId, bucket);
        return (int) Long.remainderUnsigned(mixed, BUCKET_OFFSET_SPAN_BASIS_POINTS) - MAX_BUCKET_OFFSET_BASIS_POINTS;
    }

    private long mixBucketSeed(Integer cityId, Integer goodsId, long bucket) {
        long seed = 0x9E3779B97F4A7C15L;
        seed ^= Integer.toUnsignedLong(cityId != null ? cityId : 0);
        seed = Long.rotateLeft(seed, 13) ^ Integer.toUnsignedLong(goodsId != null ? goodsId : 0);
        seed = Long.rotateLeft(seed, 17) ^ bucket;
        seed ^= (seed >>> 33);
        seed *= 0xff51afd7ed558ccdl;
        seed ^= (seed >>> 33);
        seed *= 0xc4ceb9fe1a85ec53L;
        seed ^= (seed >>> 33);
        return seed;
    }

    private int getBuyDecayAdjustmentBasisPoints(Integer userId, Integer cityId, Integer goodsId) {
        int count = tradeDecay.getOrDefault(userId + ":" + cityId + ":" + goodsId + ":buy", 0);
        if (count <= 1) {
            return 0;
        }
        return Math.min((count - 1) * BUY_DECAY_STEP_BASIS_POINTS, MAX_DECAY_ADJUSTMENT_BASIS_POINTS);
    }

    private int getSellDecayAdjustmentBasisPoints(Integer userId, Integer cityId, Integer goodsId) {
        int count = tradeDecay.getOrDefault(userId + ":" + cityId + ":" + goodsId + ":sell", 0);
        if (count <= 1) {
            return 0;
        }
        return -Math.min((count - 1) * SELL_DECAY_STEP_BASIS_POINTS, MAX_DECAY_ADJUSTMENT_BASIS_POINTS);
    }

    private BigDecimal applyMultiplierBasisPoints(BigDecimal amount, int multiplierBasisPoints) {
        return amount.multiply(BigDecimal.valueOf(multiplierBasisPoints))
            .divide(BASIS_POINTS_SCALE_DECIMAL, 2, RoundingMode.HALF_UP);
    }

    private BigDecimal multiplierFromBasisPoints(int multiplierBasisPoints) {
        return BigDecimal.valueOf(multiplierBasisPoints)
            .divide(BASIS_POINTS_SCALE_DECIMAL, 4, RoundingMode.HALF_UP);
    }

    private String scarcityLevel(int supply, int maxSupply) {
        int supplyRatioBasisPoints = supplyRatioBasisPoints(supply, maxSupply);
        if (supplyRatioBasisPoints <= 2_500) {
            return "HIGH";
        }
        if (supplyRatioBasisPoints <= 6_000) {
            return "MEDIUM";
        }
        return "LOW";
    }

    private int supplyRatioBasisPoints(int supply, int maxSupply) {
        int safeMaxSupply = Math.max(maxSupply, 1);
        int normalizedSupply = Math.max(0, Math.min(supply, safeMaxSupply));
        return BigDecimal.valueOf(normalizedSupply)
            .multiply(BigDecimal.valueOf(BASIS_POINTS_SCALE))
            .divide(BigDecimal.valueOf(safeMaxSupply), 0, RoundingMode.HALF_UP)
            .intValueExact();
    }
}
