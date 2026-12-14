package com.sim.merchant.service;

import com.sim.merchant.domain.*;
import com.sim.merchant.mapper.*;
import com.sim.merchant.util.TravelLogAmountUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class TravelService {

    private final UserMapper userMapper;
    private final RouteMapper routeMapper;
    private final EventTemplateMapper eventTemplateMapper;
    private final PlayerGoodsMapper playerGoodsMapper;
    private final PlayerPartnerMapper playerPartnerMapper;
    private final PlayerItemMapper playerItemMapper;
    private final TravelLogMapper travelLogMapper;
    private final EffectCalculator effectCalculator;
    private final PlayerStatService playerStatService;
    private final PlayerEventChainProgressMapper eventChainProgressMapper;
    private final QuestService questService;
    private final ReportService reportService;
    private final PriceService priceService;
    private final Random random = new Random();

    /**
     * 路线套利衰减追踪：key = "userId:routeId", value = 连续走该路线次数
     * 重复走同一路线利润递减，走其他路线时恢复
     */
    private final java.util.concurrent.ConcurrentHashMap<String, Integer> routeDecay = new java.util.concurrent.ConcurrentHashMap<>();

    /** 获取路线衰减倍率（1.0 = 无衰减, 0.7 = -30%） */
    private BigDecimal getRouteDecayMultiplier(Integer userId, Integer routeId) {
        int count = routeDecay.getOrDefault(userId + ":" + routeId, 0);
        if (count <= 2) return BigDecimal.ONE;
        if (count <= 5) return new BigDecimal("0.90");
        if (count <= 10) return new BigDecimal("0.80");
        return new BigDecimal("0.70");
    }

    /** 记录路线使用并应用衰减冷却 */
    private void recordRouteUse(Integer userId, Integer routeId) {
        String key = userId + ":" + routeId;
        routeDecay.merge(key, 1, Integer::sum);
        // 其他路线冷却：所有其他路线计数 -1
        String prefix = userId + ":";
        routeDecay.forEach((k, v) -> {
            if (k.startsWith(prefix) && !k.equals(key) && v > 0) {
                routeDecay.put(k, v - 1);
            }
        });
    }

    // 预定义事件链
    private static final List<Map<String, Object>> EVENT_CHAINS = List.of(
        Map.of("chainKey", "spice_festival", "name", "楼兰香料大会",
               "triggerCityId", 5, "stages", 3,
               "stage1Desc", "你在酒馆听说楼兰即将举办三年一度的香料大会，据说届时香料价格会翻倍！",
               "stage2Desc", "到达楼兰后，你发现各地商队已经聚集，香料价格已经上涨了30%！你需要赶快行动。",
               "stage3Desc", "香料大会圆满结束！你的商队因为及时赶到而大赚一笔，额外获得500💰奖励！",
               "stage3Reward", 500),
        Map.of("chainKey", "silk_road_legend", "name", "丝路传说",
               "triggerCityId", 4, "stages", 3,
               "stage1Desc", "在敦煌的集市上，一位老商人神秘地告诉你关于丝路宝藏的传说...",
               "stage2Desc", "循着线索来到楼兰，你发现了传说中提到的古老商队驿站。",
               "stage3Desc", "功夫不负有心人！你找到了传说中的宝藏——一批价值连城的古代丝绸，在敦煌卖出天价！",
               "stage3Reward", 800),
        Map.of("chainKey", "imperial_order", "name", "皇商订单",
               "triggerCityId", 1, "stages", 2,
               "stage1Desc", "洛阳皇宫传出消息，朝廷正在寻找可靠的商人供应军需物资。",
               "stage2Desc", "你的商队被选中！朝廷以高于市价50%的价格收购了你带来的铁器和药材，大赚一笔！",
               "stage2Reward", 300)
    );

    // 预定义伙伴池（事件中可随机获得）
    private static final List<Map<String, Object>> PARTNER_POOL = List.of(
        Map.of("partnerType", "mercenary", "partnerName", "流浪佣兵",
               "effectType", "guard", "effectValue", new BigDecimal("0.15"),
               "acquireDesc", "在旅途中遇到并雇佣"),
        Map.of("partnerType", "village_girl", "partnerName", "村中少女",
               "effectType", "heal", "effectValue", new BigDecimal("2.0"),
               "acquireDesc", "在旅途中救助并同行"),
        Map.of("partnerType", "old_merchant", "partnerName", "老练商贾",
               "effectType", "trade", "effectValue", new BigDecimal("2.0"),
               "acquireDesc", "在旅途中结识并结伴")
    );

    // 预定义道具池（事件中可随机获得）
    private static final List<Map<String, Object>> ITEM_POOL = List.of(
        Map.of("itemType", "cart", "itemName", "货运马车",
               "effectType", "cargo", "effectValue", new BigDecimal("20.0"),
               "isConsumable", 0),
        Map.of("itemType", "storage_box", "itemName", "储物箱",
               "effectType", "quality", "effectValue", new BigDecimal("0.10"),
               "isConsumable", 0),
        Map.of("itemType", "lucky_charm", "itemName", "幸运挂坠",
               "effectType", "luck", "effectValue", new BigDecimal("2"),
               "isConsumable", 0),
        Map.of("itemType", "medicine", "itemName", "疗伤药膏",
               "effectType", "heal", "effectValue", BigDecimal.ZERO,
               "isConsumable", 1)
    );

    // 城市画像数据
    private static final Map<Integer, String[]> CITY_CHEAP_GOODS = Map.of(
        1, new String[]{"大米", "铁器"},
        2, new String[]{"丝绸", "茶叶"},
        3, new String[]{"大米", "铁器"},
        4, new String[]{"玉石", "香料"},
        5, new String[]{"香料", "药材"}
    );
    private static final Map<Integer, String[]> CITY_VALUABLE_GOODS = Map.of(
        1, new String[]{"玉石"},
        2, new String[]{"丝绸"},
        3, new String[]{"铁器"},
        4, new String[]{"玉石", "香料"},
        5, new String[]{"玉石", "香料"}
    );

    public List<Map<String, Object>> getRoutes(Integer userId) {
        User user = userMapper.findUserById(userId);
        List<Map<String, Object>> routes = routeMapper.findRoutesFromCity(user.getCurrentCityId());

        return routes;
    }

    public List<TravelLog> getLogs(Integer userId) {
        List<TravelLog> logs = travelLogMapper.findLogsByUserId(userId);
        logs.forEach(TravelLogAmountUtils::hydrateDisplayedProfit);
        return logs;
    }

    @Transactional
    public TravelLog travel(Integer userId, Integer routeId) {
        User user = userMapper.findUserById(userId);
        Route route = routeMapper.findById(routeId);
        if (route == null) throw new RuntimeException("路线不存在");

        var stats = playerStatService.aggregate(userId);

        // 校验体力 (v2: distance/300 降低单次消耗)
        int staminaCost = 1 + route.getDistance() / 300;
        if (user.getStamina() < staminaCost) {
            throw new RuntimeException("体力不足！当前: " + user.getStamina() + "，需要: " + staminaCost);
        }

        // 扣体力 + 路费（按负重动态计算：空车=基础路费，满载=基础路费×1.5）
        user.setStamina(user.getStamina() - staminaCost);
        BigDecimal baseToll = route.getTollFee() != null ? route.getTollFee() : BigDecimal.ZERO;
        double loadRatio = 0;
        if (stats.getEffectiveCarryingCapacity() != null &&
            stats.getEffectiveCarryingCapacity().compareTo(BigDecimal.ZERO) > 0) {
            loadRatio = stats.getUsedCapacity().doubleValue() /
                        stats.getEffectiveCarryingCapacity().doubleValue();
        }
        BigDecimal tollFee = baseToll.multiply(
            BigDecimal.valueOf(1.0 + loadRatio * 0.5)
        ).setScale(2, RoundingMode.HALF_UP);

        // 匹配事件 — 运气加权随机选取
        List<EventTemplate> candidates = eventTemplateMapper.findAllMatchingEvents(
            route.getDangerLevel(), stats.getPerception());
        EventTemplate event = selectEventByLuck(candidates, stats.getEffectiveLuck());

        // 事件处理
        String eventDesc = "";
        BigDecimal eventMoney = BigDecimal.ZERO;
        // 基础体力消耗: ceil(distance/150) + danger*0.3（2026-06-20: 引入距离线性消耗）
        int baseStaminaCost = (int) Math.ceil(route.getDistance() / 150.0)
            + (int) Math.round(route.getDangerLevel() * 0.3);
        int eventStamina = -baseStaminaCost;
        Integer eventId = null;

        // === 首次到达城市发现 ===
        String arrivalPrefix = "";
        boolean firstVisit = false;
        BigDecimal firstVisitBonusAmount = BigDecimal.ZERO;
        String visitedCities = user.getVisitedCities();
        if (visitedCities == null || !visitedCities.contains(String.valueOf(route.getToCityId()))) {
            firstVisit = true;
            user.setVisitedCities(
                (visitedCities == null ? "" : visitedCities + ",") + route.getToCityId()
            );
            // 首次到达奖励：50-100💰
            int firstVisitBonus = 50 + random.nextInt(51);
            firstVisitBonusAmount = BigDecimal.valueOf(firstVisitBonus);
            user.setMoney(user.getMoney().add(firstVisitBonusAmount));
            arrivalPrefix = "🔍 首次抵达" + getCityName(route.getToCityId()) + "！\n" +
                getCityIntro(route.getToCityId()) + "\n" +
                "🎁 探索奖励: +" + firstVisitBonus + "💰\n";
        }

        List<String> bonusTriggers = new ArrayList<>();

        if (event != null) {
            eventId = event.getId();
            Map<String, Object> vars = buildContextVars(userId, route, stats);
            Map<String, Object> results = effectCalculator.calculate(event.getEffectFormula(), vars);

            // 货物损失
            Object lossQtyObj = results.get("loss_qty");
            if (lossQtyObj != null) {
                int lossQty = toInt(lossQtyObj);
                var goodsList = playerGoodsMapper.findPlayerGoodsForEvent(userId);
                if (!goodsList.isEmpty() && lossQty > 0) {
                    // 按 fragility 权重随机选中商品
                    Map<String, Object> targetGoods = selectGoodsByFragility(goodsList);

                    // 护卫减免：guardBonus 百分比减免损失数量
                    int baseLoss = lossQty;
                    BigDecimal guardReduction = stats.getGuardBonus();
                    int reducedByGuard = 0;
                    if (guardReduction.compareTo(BigDecimal.ZERO) > 0) {
                        reducedByGuard = (int) Math.round(lossQty * guardReduction.doubleValue());
                    }
                    int afterGuard = Math.max(0, lossQty - reducedByGuard);

                    // 品质保护：qualityBonus 百分比再减免
                    BigDecimal qualityReduction = stats.getQualityBonus();
                    int reducedByQuality = 0;
                    if (qualityReduction.compareTo(BigDecimal.ZERO) > 0) {
                        reducedByQuality = (int) Math.round(afterGuard * qualityReduction.doubleValue());
                    }
                    int actualLoss = Math.max(0, Math.min(afterGuard - reducedByQuality, (Integer) targetGoods.get("quantity")));

                    // === 感知预警：感知≥7时损失减半 ===
                    if (stats.getPerception() >= 7 && actualLoss > 0) {
                        int warningReduction = actualLoss / 2;
                        if (warningReduction > 0) {
                            actualLoss -= warningReduction;
                            bonusTriggers.add("🔮 敏锐的感知让你提前预警，减少了" + warningReduction + "件损失！");
                        }
                    }

                    // === 易腐商品额外损失（长途运输食品有变质风险） ===
                    Object perishableObj = targetGoods.get("perishable");
                    int perishable = perishableObj instanceof Number ? ((Number) perishableObj).intValue() : 0;
                    if (perishable == 1 && route.getDistance() > 400 && actualLoss > 0) {
                        int spoilExtra = Math.max(1, actualLoss / 2);
                        actualLoss += spoilExtra;
                        bonusTriggers.add("🍂 长途运输导致食物部分变质，额外损失" + spoilExtra + "件！");
                    }

                    Integer targetGoodsId = (Integer) targetGoods.get("id");
                    playerGoodsMapper.reduceQuantity(targetGoodsId, actualLoss);

                    // 清理数量归零的商品
                    var afterGoods = playerGoodsMapper.selectById(targetGoodsId);
                    if (afterGoods != null && afterGoods.getQuantity() <= 0) {
                        playerGoodsMapper.deleteById(targetGoodsId);
                    }

                    // 护卫/品质减免反馈
                    if (reducedByGuard > 0) {
                        bonusTriggers.add("🛡️ 护卫阻挡了" + reducedByGuard + "件损失！");
                    }
                    if (reducedByQuality > 0) {
                        bonusTriggers.add("📦 储物箱保护了" + reducedByQuality + "件货物！");
                    }

                    vars.put("goods_name", targetGoods.get("goods_name"));
                    vars.put("loss_qty", actualLoss);
                    vars.put("goodsQty", actualLoss);
                } else {
                    // 无货物时用城市特产作为默认 goods_name，避免模板出现 "无货物" 怪文本
                    String[] specialties = CITY_VALUABLE_GOODS.getOrDefault(route.getToCityId(), new String[]{"货物"});
                    vars.put("goods_name", specialties[random.nextInt(specialties.length)]);
                    vars.put("loss_qty", 0);
                    // 友好提示：本次事件本会造成损失，但无货物在手
                    bonusTriggers.add("🍀 得亏车上无贵重货物，逃过一劫！");
                }
            }

            // === 为模板变量设置默认值（渲染前） ===
            // {goods_name}: 非损失事件中随机选一种玩家持有的商品名，没有则用目的城市特产
            if (!vars.containsKey("goods_name")) {
                var goodsList = playerGoodsMapper.findPlayerGoodsForEvent(userId);
                if (goodsList != null && !goodsList.isEmpty()) {
                    vars.put("goods_name", goodsList.get(random.nextInt(goodsList.size())).get("goods_name"));
                } else {
                    // 用目的城市特产作为默认 goods_name
                    String[] specialties = CITY_VALUABLE_GOODS.getOrDefault(route.getToCityId(), new String[]{"货物"});
                    vars.put("goods_name", specialties[random.nextInt(specialties.length)]);
                }
            }
            // {item_name}: 默认值，道具获取成功后由后续逻辑覆盖
            vars.putIfAbsent("item_name", "一些小礼物");
            // {bonus_qty}: 默认值
            vars.putIfAbsent("bonus_qty", 1);

            // 金钱变动 — 必须在 renderTemplate 之前注入 vars，否则模板占位符会被替换为默认 "0"
            Object moneyGain = results.get("money_gain");
            if (moneyGain != null) {
                vars.put("money_gain", moneyGain.toString());
                eventMoney = toBigDecimal(moneyGain);
            }
            Object moneyLoss = results.get("money_loss");
            if (moneyLoss != null) {
                vars.put("money_loss", moneyLoss.toString());
                eventMoney = eventMoney.subtract(toBigDecimal(moneyLoss));
            }

            // 渲染描述（随机选择模板变体，不再替换 partner_desc，留给后续逻辑处理）
            String pickedTpl = pickTemplate(event);
            eventDesc = arrivalPrefix + renderTemplate(pickedTpl, vars, route, user);

            // 风险收益倍率（2026-06-20 P2: 高风险路线 = 高回报）
            // danger >= 6: 金钱收益 x1.5, 道具/伙伴概率 x2
            // danger 4-5: 金钱收益 x1.2
            // danger <= 2: 金钱收益 x0.7, 道具/伙伴概率 x0.5
            double riskMult = 1.0;
            double riskChanceMult = 1.0;
            int danger = route.getDangerLevel();
            if (danger >= 6) { riskMult = 1.5; riskChanceMult = 2.0; }
            else if (danger >= 4) { riskMult = 1.2; }
            else if (danger <= 2) { riskMult = 0.7; riskChanceMult = 0.5; }
            if (eventMoney.compareTo(BigDecimal.ZERO) > 0) {
                eventMoney = eventMoney.multiply(BigDecimal.valueOf(riskMult)).setScale(0, RoundingMode.HALF_UP);
            }

            // 体力变动
            Object staminaCostObj = results.get("stamina_cost");
            if (staminaCostObj != null) eventStamina = -toInt(staminaCostObj);
            Object staminaSave = results.get("stamina_save");
            if (staminaSave != null) eventStamina += toInt(staminaSave);

            // === 伙伴/道具获取逻辑（在 renderTemplate 之后，确保 placeholder 存在） ===
            // 1. 先设置默认 partner_desc（来自已有护卫伙伴描述）
            String partnerDesc = vars.getOrDefault("partner_desc", "你独自一人，").toString();
            boolean partnerAttempted = false;

            // 2. 伙伴获取
            Object partnerChance = results.get("partner_chance");
            if (partnerChance != null) {
                partnerAttempted = true;
                double chance = toDouble(partnerChance) * riskChanceMult;
                if (random.nextDouble() < chance) {
                    String acquiredPartner = tryAcquirePartner(userId);
                    if (acquiredPartner != null) {
                        partnerDesc = "幸运的是，" + acquiredPartner + "加入了你的商队！";
                        bonusTriggers.add("🤝 获得伙伴: " + acquiredPartner + "!");
                    } else {
                        // 随机成功但槽位已满
                        partnerDesc = "可惜你的商队已满，未能收留对方。";
                    }
                } else {
                    // 随机失败 — 对方拒绝了
                    partnerDesc = "但对方最终婉拒了你的邀请。";
                }
            }

            // 3. 道具获取
            Object itemChance = results.get("item_chance");
            if (itemChance != null) {
                double chance = toDouble(itemChance) * riskChanceMult;
                if (random.nextDouble() < chance) {
                    String acquiredItem = tryAcquireItem(userId);
                    if (acquiredItem != null) {
                        vars.put("item_name", acquiredItem);
                        bonusTriggers.add("🎁 获得道具: " + acquiredItem + "!");
                        // 替换默认 item_name 为实际道具名
                        eventDesc = eventDesc.replace("一些小礼物", acquiredItem);
                    }
                }
            }

            // 4. 最终替换 partner_desc 和 item_name
            // 如果 partnerAttempted 但 partnerDesc 仍是初始默认值（理论上已在上方覆盖，安全兜底）
            if (partnerAttempted && partnerDesc.equals(vars.getOrDefault("partner_desc", "").toString())) {
                partnerDesc = "";
            }
            eventDesc = eventDesc.replace("{partner_desc}", partnerDesc);
            // 确保 {item_name} 被替换（兜底：如果 renderTemplate 未替换或 item 获取成功）
            eventDesc = eventDesc.replace("{item_name}", vars.getOrDefault("item_name", "一些小礼物").toString());

            // ====== price_boost 处理 ======
            if (event.getEffectFormula() != null && event.getEffectFormula().contains("price_boost")) {
                Object boost = results.get("price_boost");
                if (boost != null) {
                    eventDesc += " (卖出价临时提升" +
                        toBigDecimal(boost).multiply(BigDecimal.valueOf(100)).intValue() + "%)";
                }
            }
        } else {
            eventDesc = arrivalPrefix + "一路平安，顺利抵达" + getCityName(route.getToCityId()) + "。";
        }

        // 切换城市
        Integer oldCityId = user.getCurrentCityId();
        user.setCurrentCityId(route.getToCityId());

        // 离开城市时清除该城市的连续交易衰减记录（2026-06-20 P2）
        if (oldCityId != null) {
            priceService.resetCityDecay(userId, oldCityId);
        }

        // 检查委托任务完成（到达目标城市时自动检测）
        List<Map<String, Object>> questCompletions = questService.checkAndCompleteQuests(userId, route.getToCityId());
        for (var qc : questCompletions) {
            bonusTriggers.add("✅ 委托完成：" + qc.get("title") + "！奖励+" + qc.get("reward") + "💰");
        }
        // checkAndCompleteQuests 内部会另读一份 user 再发赏金，而本方法稍后会用内存里的
        // user 整实体写回（updateUser）。如果不把赏金同步到内存对象，刚发的奖励就会被覆盖。
        if (!questCompletions.isEmpty()) {
            BigDecimal questReward = BigDecimal.ZERO;
            for (var qc : questCompletions) {
                Object reward = qc.get("reward");
                if (reward instanceof BigDecimal bd) {
                    questReward = questReward.add(bd);
                } else if (reward != null) {
                    questReward = questReward.add(new BigDecimal(reward.toString()));
                }
            }
            user.setMoney(user.getMoney().add(questReward));
            user.setYearQuestCount((user.getYearQuestCount() != null ? user.getYearQuestCount() : 0)
                + questCompletions.size());
        }

        // 路线套利衰减（2026-06-20 P2: 重复走同路线利润递减）
        BigDecimal routeDecayMult = getRouteDecayMultiplier(userId, routeId);
        recordRouteUse(userId, routeId);
        if (routeDecayMult.compareTo(BigDecimal.ONE) < 0 && eventMoney.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal decayedMoney = eventMoney.multiply(routeDecayMult).setScale(0, RoundingMode.HALF_UP);
            BigDecimal decayLoss = eventMoney.subtract(decayedMoney);
            if (decayLoss.compareTo(BigDecimal.ZERO) > 0) {
                eventDesc += "（路线热度衰减 -" + decayLoss + "💰）";
            }
            eventMoney = decayedMoney;
        }

        // 结算总变动
        BigDecimal totalChange = eventMoney.subtract(tollFee);
        BigDecimal logProfit = totalChange.add(firstVisitBonusAmount).setScale(2, RoundingMode.HALF_UP);
        // 过路费透明化：在事件描述末尾追加结算明细
        if (tollFee.compareTo(BigDecimal.ZERO) > 0) {
            eventDesc += "（过路费 -" + tollFee.setScale(0, RoundingMode.HALF_UP) + "💰）";
        }
        user.setMoney(user.getMoney().add(totalChange));
        if (user.getMoney().compareTo(BigDecimal.ZERO) < 0) user.setMoney(BigDecimal.ZERO);

        // 体力结算（体力降至负数有惩罚）
        int finalStamina = user.getStamina() + eventStamina;
        if (finalStamina < 0) {
            // 体力耗尽惩罚：损失5%金钱 + 随机丢失1件道具
            BigDecimal penalty = user.getMoney().multiply(new BigDecimal("0.05"))
                .setScale(0, RoundingMode.HALF_UP);
            String penaltyMsg = "💀 体力耗尽！被路过商人救起";
            if (penalty.compareTo(BigDecimal.ZERO) > 0) {
                user.setMoney(user.getMoney().subtract(penalty));
                penaltyMsg += "，支付了" + penalty + "💰救助费";
            }
            String lostItem = tryLoseRandomItem(userId);
            if (lostItem != null) {
                penaltyMsg += "，丢失了" + lostItem;
            }
            penaltyMsg += "。";
            bonusTriggers.add(penaltyMsg);
            user.setStamina(1); // 最低1点
        } else {
            user.setStamina(finalStamina);
            if (user.getStamina() > user.getMaxStamina())
                user.setStamina(user.getMaxStamina());
        }

        // 体力升级机制：每旅行3次，体力上限+2（上限+10封顶）
        int travelCount = user.getTravelCount() != null ? user.getTravelCount() + 1 : 1;
        user.setTravelCount(travelCount);
        int maxStaminaBonus = user.getMaxStaminaBonus() != null ? user.getMaxStaminaBonus() : 0;
        if (travelCount % 3 == 0 && maxStaminaBonus < 10) {
            maxStaminaBonus += 2;
            user.setMaxStaminaBonus(maxStaminaBonus);
            user.setMaxStamina(20 + maxStaminaBonus);
            bonusTriggers.add("🎉 商队经验提升！体力上限 +2（当前" + user.getMaxStamina() + "）！");
        }

        // === 年度统计 ===
        int ytc = user.getYearTravelCount() != null ? user.getYearTravelCount() : 0;
        user.setYearTravelCount(ytc + 1);
        if (event != null && "negative".equals(event.getType())) {
            int ybc = user.getYearBanditCount() != null ? user.getYearBanditCount() : 0;
            user.setYearBanditCount(ybc + 1);
        }

        // === 事件链推进 ===
        String chainResult = checkAndAdvanceChain(userId, route.getToCityId(), eventDesc);
        if (chainResult != null) {
            eventDesc = chainResult;
            bonusTriggers.add("📜 事件链推进！");
        }

        userMapper.updateUser(user);

        // 把各种奖励/惩罚提示并入事件描述。整改前 bonusTriggers 只被填充、从未被使用，
        // 导致「委托完成 +N 金」「获得伙伴」「护卫减免损失」等反馈全部静默丢失。
        if (!bonusTriggers.isEmpty()) {
            eventDesc += "\n" + String.join("\n", bonusTriggers);
        }

        // 旅行消耗天数: 4 + distance/100 + danger/20（2026-06-21 调整：增加基础耗时和距离权重，不同路线更有区分）
        int travelDays = 4 + route.getDistance() / 100 + route.getDangerLevel() / 20;
        reportService.addDays(userId, travelDays);

        // 写入日志
        TravelLog log = new TravelLog();
        log.setUserId(userId);
        log.setFromCityId(route.getFromCityId());
        log.setToCityId(route.getToCityId());
        log.setRouteId(routeId);
        log.setEventId(eventId);
        log.setEventDesc(eventDesc);
        log.setProfit(logProfit);
        log.setBalanceSnapshot(user.getMoney());
        log.setDisplayProfit(logProfit);
        log.setImgUrl("https://picsum.photos/400/300?random=" + System.currentTimeMillis());

        // === 事件二选一信息 ===
        if (event != null && event.getHasChoice() != null && event.getHasChoice() == 1) {
            log.setHasChoice(true);
            log.setChoiceALabel(event.getChoiceALabel());
            log.setChoiceBLabel(event.getChoiceBLabel());
            log.setChoiceAFormula(event.getChoiceAFormula());
            log.setChoiceBFormula(event.getChoiceBFormula());
            log.setChoicePending(true);
        }

        travelLogMapper.insert(log);

        return log;
    }

    private Map<String, Object> buildContextVars(Integer userId, Route route,
                                                  com.sim.merchant.domain.dto.PlayerStatsDTO stats) {
        Map<String, Object> vars = new HashMap<>();
        vars.put("dangerRate", route.getDangerLevel() / 100.0);
        vars.put("dangerLevel", route.getDangerLevel());
        vars.put("distance", route.getDistance());
        vars.put("tollFee", route.getTollFee() != null ? route.getTollFee().doubleValue() : 0.0);
        vars.put("guardBonus", stats.getGuardBonus() != null ? stats.getGuardBonus().doubleValue() : 0.0);
        vars.put("qualityBonus", stats.getQualityBonus() != null ? stats.getQualityBonus().doubleValue() : 0.0);
        vars.put("luck", stats.getEffectiveLuck());
        vars.put("perception", stats.getPerception());

        // 平均易碎度
        var goodsList = playerGoodsMapper.findPlayerGoodsForEvent(userId);
        double totalFrag = 0;
        int totalQty = 0;
        for (var g : goodsList) {
            int qty = (Integer) g.get("quantity");
            int frag = ((Number) g.get("fragility")).intValue();
            totalFrag += frag * qty;
            totalQty += qty;
        }
        vars.put("fragRate", totalQty > 0 ? (totalFrag / (double) totalQty) / 100.0 : 0.5);
        vars.put("goodsQty", totalQty);
        vars.put("perception_bonus", stats.getPerception() * 0.02); // 每感知+2%道具发现

        // 合法性从商品数据动态取值（平均值），影响官卡盘查等事件
        double avgLegality = 100;
        if (goodsList != null && !goodsList.isEmpty()) {
            double sumLegality = 0;
            for (var g : goodsList) {
                Object legalityObj = g.get("legality");
                if (legalityObj instanceof Number n) {
                    sumLegality += n.doubleValue();
                }
            }
            avgLegality = sumLegality / goodsList.size();
        }
        vars.put("legality", avgLegality);

        // 伙伴描述 — 用于事件模板中 {partner_desc} 占位符
        var partners = playerPartnerMapper.findByUserId(userId);
        var guards = partners.stream()
            .filter(p -> "guard".equals(p.getEffectType()))
            .toList();
        if (!guards.isEmpty()) {
            String names = guards.stream()
                .map(PlayerPartner::getPartnerName)
                .collect(java.util.stream.Collectors.joining("、"));
            vars.put("partner_desc", "幸好" + names + "挺身而出，");
        } else {
            vars.put("partner_desc", "你独自一人，");
        }

        return vars;
    }

    private Map<String, Object> selectGoodsByFragility(List<Map<String, Object>> goodsList) {
        // 按 fragility 权重随机选中
        int totalWeight = goodsList.stream()
            .mapToInt(g -> ((Number) g.get("fragility")).intValue() + 1).sum();
        int roll = random.nextInt(totalWeight);
        int cumulative = 0;
        for (var g : goodsList) {
            cumulative += ((Number) g.get("fragility")).intValue() + 1;
            if (roll < cumulative) return g;
        }
        return goodsList.get(0);
    }

    private String renderTemplate(String tpl, Map<String, Object> vars, Route route, User user) {
        // 注：{partner_desc} 和 {item_name} 不在 renderTemplate 中替换，
        // 由 travel() 后续逻辑（道具/伙伴获取后）统一处理
        String result = tpl
            .replace("{to_city}", getCityName(route.getToCityId()))
            .replace("{from_city}", getCityName(route.getFromCityId()))
            .replace("{road_desc}", route.getDangerLevel() > 30 ? "险峻山路" : "平坦大道")
            .replace("{goods_name}", vars.getOrDefault("goods_name", "货物").toString())
            .replace("{loss_qty}", vars.getOrDefault("loss_qty", 0).toString())
            .replace("{money_gain}", vars.getOrDefault("money_gain", "0").toString())
            .replace("{money_loss}", vars.getOrDefault("money_loss", "0").toString())
            .replace("{bonus_qty}", vars.getOrDefault("bonus_qty", 1).toString())
            .replace("{item_name}", vars.getOrDefault("item_name", "一些小礼物").toString())
            .replace("{result_desc}", "")
            .replace("{bonus_qty}", vars.getOrDefault("bonus_qty", "0").toString())
            .replace("{item_name}", vars.getOrDefault("item_name", "神秘物品").toString());
        return result;
    }

    // 事件链进度 — 已迁移至 player_event_chain_progress 表持久化
    // 旧内存 Map 已移除，服务器重启不再丢失进度

    /**
     * 检查并推进事件链（数据库持久化，服务器重启不丢失）
     */
    private String checkAndAdvanceChain(Integer userId, Integer toCityId, String currentDesc) {
        for (Map<String, Object> chain : EVENT_CHAINS) {
            String chainKey = (String) chain.get("chainKey");
            int stages = (Integer) chain.get("stages");
            Integer triggerCityId = (Integer) chain.get("triggerCityId");

            // 从数据库查询进度
            PlayerEventChainProgress progress = eventChainProgressMapper.findByUserAndChain(userId, chainKey);
            int currentStage = progress != null ? progress.getCurrentStage() : 0;

            if (currentStage == 0) {
                if (toCityId.equals(triggerCityId) && random.nextDouble() < 0.15) {
                    // 新触发 — 持久化
                    PlayerEventChainProgress newProgress = new PlayerEventChainProgress();
                    newProgress.setUserId(userId);
                    newProgress.setChainKey(chainKey);
                    newProgress.setCurrentStage(1);
                    newProgress.setCreatedAt(java.time.LocalDateTime.now());
                    newProgress.setUpdatedAt(java.time.LocalDateTime.now());
                    eventChainProgressMapper.insert(newProgress);

                    return currentDesc + "\n\n📜 **" + chain.get("name") + "** 已触发！\n"
                        + chain.get("stage1Desc");
                }
            } else if (currentStage < stages) {
                int nextStage = currentStage + 1;
                String stageDesc = (String) chain.get("stage" + nextStage + "Desc");
                String result = currentDesc + "\n\n📜 **" + chain.get("name") + "** (" + nextStage + "/" + stages + ")\n" + stageDesc;

                if (nextStage == stages) {
                    // 完成 — 发放奖励后删除进度
                    Object reward = chain.get("stage" + stages + "Reward");
                    if (reward instanceof Number) {
                        User user = userMapper.findUserById(userId);
                        user.setMoney(user.getMoney().add(BigDecimal.valueOf(((Number) reward).intValue())));
                        userMapper.updateUser(user);
                        result += "\n💰 获得奖励: " + reward + "金币！";
                    }
                    eventChainProgressMapper.deleteById(progress.getId());
                } else {
                    // 推进阶段 — 更新持久化
                    progress.setCurrentStage(nextStage);
                    progress.setUpdatedAt(java.time.LocalDateTime.now());
                    eventChainProgressMapper.updateById(progress);
                }
                return result;
            }
        }
        return null;
    }

    /**
     * 随机选择一个描述模板（支持多变体）
     */
    private String pickTemplate(EventTemplate event) {
        List<String> tpList = new ArrayList<>();
        tpList.add(event.getDescriptionTpl());
        if (event.getDescriptionTpl2() != null && !event.getDescriptionTpl2().isEmpty())
            tpList.add(event.getDescriptionTpl2());
        if (event.getDescriptionTpl3() != null && !event.getDescriptionTpl3().isEmpty())
            tpList.add(event.getDescriptionTpl3());
        return tpList.get(random.nextInt(tpList.size()));
    }

    /**
     * 执行事件二选一
     */
    @Transactional
    public TravelLog executeChoice(Integer userId, Integer logId, String choice) {
        TravelLog log = travelLogMapper.selectById(logId);
        if (log == null || !log.getUserId().equals(userId))
            throw new RuntimeException("日志不存在");
        if (log.getChoicePending() == null || !log.getChoicePending())
            throw new RuntimeException("该事件无需选择或已选择");

        EventTemplate event = eventTemplateMapper.selectById(log.getEventId());
        if (event == null) throw new RuntimeException("事件不存在");

        User user = userMapper.findUserById(userId);
        Route route = routeMapper.findById(log.getRouteId());
        if (route == null) route = new Route();

        // 构建上下文变量（精简版，用于选择公式计算）
        var stats = playerStatService.aggregate(userId);
        Map<String, Object> vars = buildContextVars(userId, route, stats);

        // 执行对应选择的公式
        String formula = "A".equals(choice) ? log.getChoiceAFormula() : log.getChoiceBFormula();
        Map<String, Object> results = effectCalculator.calculate(formula, vars);

        BigDecimal eventMoney = BigDecimal.ZERO;
        int eventStamina = 0;

        // 金钱变动
        Object moneyGain = results.get("money_gain");
        if (moneyGain != null) eventMoney = toBigDecimal(moneyGain);
        Object moneyLoss = results.get("money_loss");
        if (moneyLoss != null) eventMoney = eventMoney.subtract(toBigDecimal(moneyLoss));

        // 体力变动
        Object staminaCostObj = results.get("stamina_cost");
        if (staminaCostObj != null) eventStamina = -toInt(staminaCostObj);

        // 货物损失
        Object lossQtyObj = results.get("loss_qty");
        if (lossQtyObj != null) {
            int lossQty = toInt(lossQtyObj);
            var goodsList = playerGoodsMapper.findPlayerGoodsForEvent(userId);
            if (!goodsList.isEmpty() && lossQty > 0) {
                Map<String, Object> targetGoods = selectGoodsByFragility(goodsList);
                int actualLoss = Math.min(lossQty, (Integer) targetGoods.get("quantity"));
                if (actualLoss > 0) {
                    Integer targetGoodsId = (Integer) targetGoods.get("id");
                    playerGoodsMapper.reduceQuantity(targetGoodsId, actualLoss);
                    var afterGoods = playerGoodsMapper.selectById(targetGoodsId);
                    if (afterGoods != null && afterGoods.getQuantity() <= 0)
                        playerGoodsMapper.deleteById(targetGoodsId);
                }
            }
        }

        // 结算
        user.setMoney(user.getMoney().add(eventMoney));
        if (user.getMoney().compareTo(BigDecimal.ZERO) < 0) user.setMoney(BigDecimal.ZERO);
        user.setStamina(user.getStamina() + eventStamina);
        if (user.getStamina() < 0) user.setStamina(0);
        if (user.getStamina() > user.getMaxStamina()) user.setStamina(user.getMaxStamina());
        userMapper.updateUser(user);

        // 更新日志
        String choiceLabel = "A".equals(choice) ? log.getChoiceALabel() : log.getChoiceBLabel();
        log.setEventDesc(log.getEventDesc() + "\n你选择了【" + choiceLabel + "】");
        log.setProfit(log.getProfit().add(eventMoney));
        log.setBalanceSnapshot(user.getMoney());
        log.setChoicePending(false);
        TravelLogAmountUtils.hydrateDisplayedProfit(log);
        travelLogMapper.updateById(log);

        return log;
    }

    // 2026-06-20 P3: 移至 CityUtils
    private String getCityName(Integer cityId) { return com.sim.merchant.util.CityUtils.getName(cityId); }
    private String getCityIntro(Integer cityId) { return com.sim.merchant.util.CityUtils.getIntro(cityId); }

    private int toInt(Object obj) {
        if (obj instanceof Number n) return n.intValue();
        if (obj instanceof Boolean b) return b ? 1 : 0;
        if (obj == null) return 0;
        return Integer.parseInt(obj.toString());
    }

    private BigDecimal toBigDecimal(Object obj) {
        if (obj instanceof BigDecimal bd) return bd;
        if (obj instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        if (obj == null) return BigDecimal.ZERO;
        return new BigDecimal(obj.toString());
    }

    private double toDouble(Object obj) {
        if (obj instanceof Number n) return n.doubleValue();
        if (obj instanceof Boolean b) return b ? 1.0 : 0.0;
        if (obj == null) return 0.0;
        return Double.parseDouble(obj.toString());
    }

    /**
     * 运气加权随机选取事件
     * 运气越高 → 正面事件概率越大、负面事件概率越小
     */
    private EventTemplate selectEventByLuck(List<EventTemplate> candidates, int luck) {
        if (candidates == null || candidates.isEmpty()) return null;

        List<EventTemplate> positives = candidates.stream()
            .filter(e -> "positive".equals(e.getType())).collect(Collectors.toList());
        List<EventTemplate> negatives = candidates.stream()
            .filter(e -> "negative".equals(e.getType())).collect(Collectors.toList());
        List<EventTemplate> neutrals = candidates.stream()
            .filter(e -> "neutral".equals(e.getType())).collect(Collectors.toList());

        // 基础概率: 正面25%, 负面40%, 中性35%
        // 每点运气(相对5) 从负面转移5%到正面
        double posWeight = 25 + (luck - 5) * 5;
        double negWeight = 40 - (luck - 5) * 5;
        double neuWeight = 35;

        posWeight = Math.max(5, Math.min(55, posWeight));
        negWeight = Math.max(5, Math.min(60, negWeight));

        double total = posWeight + negWeight + neuWeight;
        double roll = random.nextDouble() * total;

        List<EventTemplate> pool;
        if (roll < posWeight && !positives.isEmpty()) {
            pool = positives;
        } else if (roll < posWeight + negWeight && !negatives.isEmpty()) {
            pool = negatives;
        } else if (!neutrals.isEmpty()) {
            pool = neutrals;
        } else {
            pool = candidates;
        }

        return pool.get(random.nextInt(pool.size()));
    }

    /**
     * 尝试获得一个随机伙伴，返回伙伴名称（null 表示槽位满或获取失败）
     */
    private String tryAcquirePartner(Integer userId) {
        // 找空槽位
        Integer emptySlot = null;
        for (int i = 1; i <= 3; i++) {
            if (playerPartnerMapper.findBySlot(userId, i) == null) {
                emptySlot = i;
                break;
            }
        }
        if (emptySlot == null) return null; // 3槽位已满

        // 随机选一个伙伴
        @SuppressWarnings("unchecked")
        Map<String, Object> p = PARTNER_POOL.get(random.nextInt(PARTNER_POOL.size()));

        PlayerPartner partner = new PlayerPartner();
        partner.setUserId(userId);
        partner.setSlotIndex(emptySlot);
        partner.setPartnerType((String) p.get("partnerType"));
        partner.setPartnerName((String) p.get("partnerName"));
        partner.setEffectType((String) p.get("effectType"));
        partner.setEffectValue((BigDecimal) p.get("effectValue"));
        partner.setAcquireDesc((String) p.get("acquireDesc"));
        playerPartnerMapper.insert(partner);

        return (String) p.get("partnerName");
    }

    /**
     * 体力耗尽时随机丢失1件道具，返回道具名称（null 表示无道具可丢）
     */
    private String tryLoseRandomItem(Integer userId) {
        List<PlayerItem> items = playerItemMapper.findByUserId(userId);
        if (items == null || items.isEmpty()) return null;

        PlayerItem target = items.get(random.nextInt(items.size()));
        String name = target.getItemName();

        if (target.getQuantity() != null && target.getQuantity() > 1) {
            target.setQuantity(target.getQuantity() - 1);
            playerItemMapper.updateById(target);
        } else {
            playerItemMapper.deleteById(target.getId());
        }
        return name;
    }

    /**
     * 尝试获得一个随机道具，返回道具名称（null 表示背包满或获取失败）
     */
    private String tryAcquireItem(Integer userId) {
        // 找空槽位
        List<PlayerItem> items = playerItemMapper.findByUserId(userId);
        Integer emptySlot = null;
        for (int i = 1; i <= 10; i++) {
            final int slot = i;
            if (items.stream().noneMatch(it -> it.getSlotIndex() == slot)) {
                emptySlot = i;
                break;
            }
        }
        if (emptySlot == null) return null; // 10格已满

        // 随机选一个道具
        @SuppressWarnings("unchecked")
        Map<String, Object> t = ITEM_POOL.get(random.nextInt(ITEM_POOL.size()));

        PlayerItem item = new PlayerItem();
        item.setUserId(userId);
        item.setSlotIndex(emptySlot);
        item.setItemType((String) t.get("itemType"));
        item.setItemName((String) t.get("itemName"));
        item.setEffectType((String) t.get("effectType"));
        item.setEffectValue((BigDecimal) t.get("effectValue"));
        item.setQuantity(1);
        item.setIsConsumable((Integer) t.get("isConsumable"));
        playerItemMapper.insert(item);

        return (String) t.get("itemName");
    }

    /**
     * 露营风险判定（露宿时调用）
     * @return 露营事件描述文本，无事则返回空字符串
     */
    @Transactional
    public String handleCampingRisk(Integer userId) {
        // 计算 guard 减免
        var partners = playerPartnerMapper.findByUserId(userId);
        long guardCount = partners.stream()
            .filter(p -> "guard".equals(p.getEffectType()))
            .count();
        // 聚合 guard 效果值
        BigDecimal guardBonus = BigDecimal.ZERO;
        for (var p : partners) {
            if ("guard".equals(p.getEffectType()) && p.getEffectValue() != null) {
                guardBonus = guardBonus.add(p.getEffectValue());
            }
        }

        // 触发概率：40% 基础，每个 guard 减 5%（2026-06-20: 从30%→40%）
        double triggerChance = 0.40 - (guardCount * 0.05);
        triggerChance = Math.max(0.10, triggerChance); // 最低 10%

        if (random.nextDouble() >= triggerChance) {
            return ""; // 无事发生
        }

        // 选货物：按 fragility 权重
        var goodsList = playerGoodsMapper.findPlayerGoodsForEvent(userId);
        if (goodsList.isEmpty()) {
            return "半夜听到动静，好在背包空空，没什么可丢的。";
        }

        Map<String, Object> target = selectGoodsByFragility(goodsList);
        String goodsName = (String) target.get("goods_name");
        int available = ((Number) target.get("quantity")).intValue();

        // 基础损失 1~3 件
        int lossQty = 1 + random.nextInt(3);

        // guard 减免：损失减半（向下取整，最少 1 件）
        if (guardBonus.compareTo(BigDecimal.ZERO) > 0) {
            lossQty = Math.max(1, lossQty / 2);
        }

        // 不超过持有量
        lossQty = Math.min(lossQty, available);

        Integer targetGoodsId = (Integer) target.get("id");
        playerGoodsMapper.reduceQuantity(targetGoodsId, lossQty);

        // 清理数量归零的商品
        var afterGoods = playerGoodsMapper.selectById(targetGoodsId);
        if (afterGoods != null && afterGoods.getQuantity() <= 0) {
            playerGoodsMapper.deleteById(targetGoodsId);
        }

        // 构建描述
        String guardText = guardCount > 0
            ? "幸好护卫及时驱赶，仅损失" + lossQty + "件" + goodsName + "。"
            : "损失了" + lossQty + "件" + goodsName + "！考虑雇佣护卫保护货物。";
        String eventType = random.nextBoolean() ? "野兽" : "盗贼";
        return "半夜遭遇" + eventType + "！" + guardText;
    }
}
