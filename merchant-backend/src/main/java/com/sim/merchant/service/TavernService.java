package com.sim.merchant.service;

import com.sim.merchant.domain.PlayerItem;
import com.sim.merchant.domain.PlayerPartner;
import com.sim.merchant.domain.TavernIntel;
import com.sim.merchant.domain.User;
import com.sim.merchant.mapper.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class TavernService {

    private static final BigDecimal PRICE_INQUIRY_COST = BigDecimal.valueOf(10);
    private static final BigDecimal DEEP_PRICE_INQUIRY_COST = BigDecimal.valueOf(20);
    private static final String SOURCE_TYPE_FREE = "free";
    private static final String SOURCE_TYPE_PAID = "paid";
    private static final String SOURCE_TYPE_DEEP = "deep";

    private final UserMapper userMapper;
    private final CityGoodsPriceMapper cityGoodsPriceMapper;
    private final RouteMapper routeMapper;
    private final PlayerPartnerMapper playerPartnerMapper;
    private final PlayerItemMapper playerItemMapper;
    private final ReportService reportService;
    private final TavernIntelMapper tavernIntelMapper;
    private final Random random = new Random();

    // 酒馆可雇佣的护卫伙伴池
    private static final List<Map<String, Object>> GUARD_POOL = List.of(
        Map.of("partnerType", "mercenary", "partnerName", "流浪佣兵",
               "effectType", "guard", "effectValue", new BigDecimal("0.15"),
               "cost", 50),
        Map.of("partnerType", "village_guard", "partnerName", "村中护卫",
               "effectType", "guard", "effectValue", new BigDecimal("0.10"),
               "cost", 30),
        Map.of("partnerType", "caravan_guard", "partnerName", "商队护卫",
               "effectType", "guard", "effectValue", new BigDecimal("0.20"),
               "cost", 80)
    );

    // 酒馆可购买的杂货道具池
    private static final List<Map<String, Object>> ITEM_SHOP_POOL = List.of(
        Map.of("itemType", "medicine", "itemName", "疗伤药膏",
               "effectType", "heal", "effectValue", BigDecimal.ZERO,
               "isConsumable", 1, "cost", 20),
        Map.of("itemType", "lucky_charm", "itemName", "幸运挂坠",
               "effectType", "luck", "effectValue", new BigDecimal("2"),
               "isConsumable", 0, "cost", 40),
        Map.of("itemType", "storage_box", "itemName", "储物箱",
               "effectType", "quality", "effectValue", new BigDecimal("0.10"),
               "isConsumable", 0, "cost", 50),
        Map.of("itemType", "cart", "itemName", "货运马车",
               "effectType", "cargo", "effectValue", new BigDecimal("20.0"),
               "isConsumable", 0, "cost", 60)
    );

    private static final List<String> GOSSIP_POOL = List.of(
        "听说敦煌的玉石最近很抢手！",
        "楼兰的香料价格最近可能会跌...",
        "长安的铁器质量最好，但西域很难买到。",
        "洛阳的粮食今年大丰收，价格应该很低。",
        "金陵的丝绸在长安能卖出好价钱。",
        "有商队在敦煌到楼兰的路上被山贼袭击了，小心！",
        "据说金陵来了个新茶商，茶叶品质极好。",
        "楼兰的药材最近短缺，急需补货。",
        "长安到敦煌的路最近修缮过，比以前好走。",
        "洛阳贵族最近热衷瓷器收藏，需求大涨！"
    );

    /**
     * 打探物价 - 花费10💰，揭露2-3个城市的价格，写入情报表（30分钟过期）
     * 感知影响揭示数量与精确率
     */
    @Transactional
    public Map<String, Object> inquirePrice(Integer userId) {
        User user = userMapper.findUserById(userId);

        int perception = user.getPerception() != null ? user.getPerception() : 5;
        int freeLimit = getFreeInquiryLimit(perception);
        int freeUsedBefore = countTodayFreeInquiryBatches(userId);
        boolean isFree = freeUsedBefore < freeLimit;
        String batchId = createBatchId();

        if (!isFree && user.getMoney().compareTo(PRICE_INQUIRY_COST) < 0) {
            throw new RuntimeException("资金不足，打探物价需要10💰（今日已用" + freeUsedBefore + "/" + freeLimit + "次免费）");
        }

        // 非免费时扣钱
        if (!isFree) {
            user.setMoney(user.getMoney().subtract(PRICE_INQUIRY_COST));
            userMapper.updateUser(user);
        }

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
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(30);

        for (int i = 0; i < Math.min(cityCount, allCities.size()); i++) {
            Integer cityId = allCities.get(i);
            List<Map<String, Object>> goods = cityGoodsPriceMapper.findGoodsByCity(cityId);
            if (goods.isEmpty()) continue;

            // 选择 4-6 种商品（感知≥8时固定6种）
            Collections.shuffle(goods);
            int goodsCount = perception >= 8 ? Math.min(6, goods.size()) : Math.min(random.nextInt(3) + 4, goods.size());
            List<Map<String, Object>> picked = goods.subList(0, goodsCount);

            boolean isExact = random.nextDouble() < accuracy;

            // 套利计算 + 写入 tavern_intel
            List<Map<String, Object>> arbitrages = new ArrayList<>();
            for (var g : picked) {
                Integer goodsId = ((Number) g.get("goodsId")).intValue();
                BigDecimal buyPrice = currentBuyPrices.get(goodsId);
                BigDecimal dbBuyPrice = (BigDecimal) g.get("buy_price");
                BigDecimal dbSellPrice = (BigDecimal) g.get("sell_price");

                // 写入 tavern_intel
                TavernIntel intel = new TavernIntel();
                intel.setUserId(userId);
                intel.setBatchId(batchId);
                intel.setSourceType(isFree ? SOURCE_TYPE_FREE : SOURCE_TYPE_PAID);
                intel.setCityId(cityId);
                intel.setGoodsId(goodsId);
                intel.setBuyPrice(dbBuyPrice);
                intel.setSellPrice(dbSellPrice);
                intel.setReliability(isExact ? "exact" : "approximate");
                intel.setExpiresAt(expiresAt);

                // approximate 情报价格偏离 ±15%
                if (!isExact) {
                    double drift = 1.0 + (random.nextDouble() - 0.5) * 0.30;
                    intel.setBuyPrice(dbBuyPrice.multiply(BigDecimal.valueOf(drift)).setScale(2, RoundingMode.HALF_UP));
                    intel.setSellPrice(dbSellPrice.multiply(BigDecimal.valueOf(drift)).setScale(2, RoundingMode.HALF_UP));
                }
                tavernIntelMapper.insert(intel);

                g.put("reliability", isExact ? "exact" : "approximate");

                // 套利计算（用真实价格计算）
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

        // 打听消耗2天（2026-06-20: 从1天→2天）
        reportService.addDays(userId, 2);

        int freeUsed = Math.min(freeLimit, freeUsedBefore + (isFree ? 1 : 0));
        int remainingFree = Math.max(0, freeLimit - freeUsed);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("reports", reports);
        result.put("balance", user.getMoney());
        result.put("batchId", batchId);
        result.put("sourceType", isFree ? SOURCE_TYPE_FREE : SOURCE_TYPE_PAID);
        result.put("freeUsed", freeUsed);             // 本次之后已使用免费次数
        result.put("freeLimit", freeLimit);           // 每日免费上限
        result.put("remainingFree", remainingFree);   // 本次之后剩余免费次数
        result.put("isFree", isFree);                 // 本次是否免费
        return result;
    }

    /**
     * 深度打听 - 花费20💰 + 2天，指定一个目标城市，获取全部商品精确价格（100%精确率）
     */
    @Transactional
    public Map<String, Object> inquirePriceDeep(Integer userId, Integer targetCityId) {
        User user = userMapper.findUserById(userId);
        int perception = user.getPerception() != null ? user.getPerception() : 5;
        int freeLimit = getFreeInquiryLimit(perception);
        int freeUsed = countTodayFreeInquiryBatches(userId);
        int remainingFree = Math.max(0, freeLimit - freeUsed);
        String batchId = createBatchId();

        if (user.getMoney().compareTo(DEEP_PRICE_INQUIRY_COST) < 0) {
            throw new RuntimeException("资金不足，深度打听需要20💰");
        }

        // 不能打听自己所在城市
        if (targetCityId.equals(user.getCurrentCityId())) {
            throw new RuntimeException("你已经在" + getCityName(targetCityId) + "了，不需要打听");
        }

        // 扣钱
        user.setMoney(user.getMoney().subtract(DEEP_PRICE_INQUIRY_COST));
        userMapper.updateUser(user);

        List<Map<String, Object>> goods = cityGoodsPriceMapper.findGoodsByCity(targetCityId);
        if (goods.isEmpty()) {
            throw new RuntimeException("目标城市暂无商品数据");
        }

        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(30);
        List<Map<String, Object>> intelGoods = new ArrayList<>();

        for (var g : goods) {
            Integer goodsId = ((Number) g.get("goodsId")).intValue();
            BigDecimal dbBuyPrice = (BigDecimal) g.get("buy_price");
            BigDecimal dbSellPrice = (BigDecimal) g.get("sell_price");

            // 写入 tavern_intel，100% 精确
            TavernIntel intel = new TavernIntel();
            intel.setUserId(userId);
            intel.setBatchId(batchId);
            intel.setSourceType(SOURCE_TYPE_DEEP);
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

        // 深度打听消耗3天（2026-06-20: 从2天→3天）
        reportService.addDays(userId, 3);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("batchId", batchId);
        result.put("sourceType", SOURCE_TYPE_DEEP);
        result.put("cityId", targetCityId);
        result.put("cityName", getCityName(targetCityId));
        result.put("goods", intelGoods);
        result.put("balance", user.getMoney());
        result.put("freeUsed", freeUsed);
        result.put("freeLimit", freeLimit);
        result.put("remainingFree", remainingFree);
        result.put("expiresInMinutes", 30);
        return result;
    }

    /**
     * 打听路线安全 - 花费5💰
     */
    @Transactional
    public Map<String, Object> inquireRoute(Integer userId) {
        User user = userMapper.findUserById(userId);
        if (user.getMoney().compareTo(BigDecimal.valueOf(5)) < 0) {
            throw new RuntimeException("资金不足，打听路线需要5💰");
        }

        user.setMoney(user.getMoney().subtract(BigDecimal.valueOf(5)));
        userMapper.updateUser(user);

        // 获取当前城市出发的所有路线
        List<Map<String, Object>> routes = routeMapper.findRoutesFromCity(user.getCurrentCityId());
        if (routes.isEmpty()) {
            return Map.of("message", "当前城市没有可出发的路线。");
        }

        // 随机选一条路线
        Map<String, Object> route = routes.get(random.nextInt(routes.size()));
        Integer dangerLevel = ((Number) route.get("danger_level")).intValue();
        String toCityName = getCityName(((Number) route.get("to_city_id")).intValue());

        String safetyDesc;
        if (dangerLevel <= 15) {
            safetyDesc = "路况良好，商队往来频繁，非常安全。";
        } else if (dangerLevel <= 30) {
            safetyDesc = "道路尚可，偶有旅人遇险，多加小心即可。";
        } else if (dangerLevel <= 50) {
            safetyDesc = "最近这条路上山贼猖獗，建议结伴而行。";
        } else {
            safetyDesc = "极其危险！最近已有多支商队失踪，千万别走！";
        }

        // 打听路线消耗2天（2026-06-20: 从1天→2天）
        reportService.addDays(userId, 2);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("routeId", route.get("id"));
        result.put("toCityName", toCityName);
        result.put("dangerLevel", dangerLevel);
        result.put("safetyDesc", safetyDesc);
        result.put("balance", user.getMoney());
        return result;
    }

    /**
     * 听商人闲聊 - 免费
     * 20%概率返回跨城模糊价格趋势提示，30%本地真实价格，50%流言池
     */
    public Map<String, Object> gossip(Integer userId) {
        User user = userMapper.findUserById(userId);
        Integer currentCityId = user.getCurrentCityId();

        // 20%概率：生成跨城模糊趋势提示
        if (random.nextDouble() < 0.20) {
            List<Integer> allCities = new ArrayList<>(List.of(1, 2, 3, 4, 5));
            allCities.remove(currentCityId);
            int targetCityId = allCities.get(random.nextInt(allCities.size()));

            List<Map<String, Object>> targetGoods = cityGoodsPriceMapper.findGoodsByCity(targetCityId);
            if (targetGoods != null && !targetGoods.isEmpty()) {
                Map<String, Object> g = targetGoods.get(random.nextInt(targetGoods.size()));
                String goodsName = (String) g.get("goodsName");
                String targetCityName = getCityName(targetCityId);

                String trendTip = switch (random.nextInt(3)) {
                    case 0 -> "听说" + targetCityName + "的" + goodsName + "最近行情不错。";
                    case 1 -> "有商人说" + targetCityName + "的" + goodsName + "价格有变，值得去看看。";
                    default -> targetCityName + "那边" + goodsName + "的买卖差价挺大的，商队常跑。";
                };
                return Map.of("tip", trendTip, "source", "cross_city_trend");
            }
        }

        // 30%概率使用真实本地价格情报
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

        // 预置流言池（fallback）
        String tip = GOSSIP_POOL.get(random.nextInt(GOSSIP_POOL.size()));
        return Map.of("tip", tip, "source", "gossip");
    }

    /**
     * 雇佣护卫 - 花费随机金币，获得一个 guard 型伙伴
     */
    @Transactional
    public Map<String, Object> hireGuard(Integer userId) {
        User user = userMapper.findUserById(userId);

        // 检查槽位
        Integer emptySlot = null;
        for (int i = 1; i <= 3; i++) {
            if (playerPartnerMapper.findBySlot(userId, i) == null) {
                emptySlot = i;
                break;
            }
        }
        if (emptySlot == null) {
            throw new RuntimeException("伙伴槽位已满(3个)，请先解雇一位再雇佣");
        }

        // 随机选一个护卫
        @SuppressWarnings("unchecked")
        Map<String, Object> guard = GUARD_POOL.get(random.nextInt(GUARD_POOL.size()));
        int cost = (Integer) guard.get("cost");

        if (user.getMoney().compareTo(BigDecimal.valueOf(cost)) < 0) {
            throw new RuntimeException("资金不足，雇佣护卫需要" + cost + "💰");
        }

        // 扣钱
        user.setMoney(user.getMoney().subtract(BigDecimal.valueOf(cost)));
        userMapper.updateUser(user);

        // 雇佣
        PlayerPartner partner = new PlayerPartner();
        partner.setUserId(userId);
        partner.setSlotIndex(emptySlot);
        partner.setPartnerType((String) guard.get("partnerType"));
        partner.setPartnerName((String) guard.get("partnerName"));
        partner.setEffectType((String) guard.get("effectType"));
        partner.setEffectValue((BigDecimal) guard.get("effectValue"));
        partner.setAcquireDesc("在酒馆雇佣");
        playerPartnerMapper.insert(partner);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("partner", partner);
        result.put("cost", cost);
        result.put("balance", user.getMoney());
        return result;
    }

    /**
     * 购买杂货道具 - 花费随机金币，获得一个道具
     */
    @Transactional
    public Map<String, Object> buyItem(Integer userId) {
        User user = userMapper.findUserById(userId);

        // 检查槽位
        List<PlayerItem> items = playerItemMapper.findByUserId(userId);
        Integer emptySlot = null;
        for (int i = 1; i <= 10; i++) {
            final int slot = i;
            if (items.stream().noneMatch(it -> it.getSlotIndex() == slot)) {
                emptySlot = i;
                break;
            }
        }
        if (emptySlot == null) {
            throw new RuntimeException("道具背包已满(10格)，请先丢弃一些");
        }

        // 随机选一个道具
        @SuppressWarnings("unchecked")
        Map<String, Object> shopItem = ITEM_SHOP_POOL.get(random.nextInt(ITEM_SHOP_POOL.size()));
        int cost = (Integer) shopItem.get("cost");

        if (user.getMoney().compareTo(BigDecimal.valueOf(cost)) < 0) {
            throw new RuntimeException("资金不足，购买道具需要" + cost + "💰");
        }

        // 扣钱
        user.setMoney(user.getMoney().subtract(BigDecimal.valueOf(cost)));
        userMapper.updateUser(user);

        // 添加道具
        PlayerItem item = new PlayerItem();
        item.setUserId(userId);
        item.setSlotIndex(emptySlot);
        item.setItemType((String) shopItem.get("itemType"));
        item.setItemName((String) shopItem.get("itemName"));
        item.setEffectType((String) shopItem.get("effectType"));
        item.setEffectValue((BigDecimal) shopItem.get("effectValue"));
        item.setQuantity(1);
        item.setIsConsumable((Integer) shopItem.get("isConsumable"));
        playerItemMapper.insert(item);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("item", item);
        result.put("cost", cost);
        result.put("balance", user.getMoney());
        return result;
    }

    // 2026-06-20 P3: 移至 CityUtils
    private String getCityName(Integer cityId) { return com.sim.merchant.util.CityUtils.getName(cityId); }

    private int getFreeInquiryLimit(int perception) {
        return perception >= 8 ? 3 : 2;
    }

    private String createBatchId() {
        return UUID.randomUUID().toString();
    }

    private int countTodayFreeInquiryBatches(Integer userId) {
        LocalDate today = LocalDate.now();
        LocalDateTime todayStart = today.atStartOfDay();
        LocalDateTime tomorrowStart = today.plusDays(1).atStartOfDay();
        return tavernIntelMapper.countTodayFreeInquiryBatchesByUserId(userId, todayStart, tomorrowStart);
    }
}
