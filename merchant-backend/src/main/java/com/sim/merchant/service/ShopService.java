package com.sim.merchant.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sim.merchant.domain.CityGoodsPrice;
import com.sim.merchant.domain.PlayerGoods;
import com.sim.merchant.domain.User;
import com.sim.merchant.mapper.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class ShopService {

    /** 单次交易数量上限（与 Controller 的 @Max 保持一致） */
    private static final int MAX_TRADE_QUANTITY = 999;

    private final UserMapper userMapper;
    private final CityGoodsPriceMapper cityGoodsPriceMapper;
    private final PlayerGoodsMapper playerGoodsMapper;
    private final PlayerStatService playerStatService;
    private final ReputationService reputationService;
    private final CityEventMapper cityEventMapper;
    private final ReportService reportService;
    private final PriceService priceService;

    // 连续旅行计数（用于体力消耗递增）— key: userId, value: 连续旅行次数
    private final java.util.Map<Integer, Integer> consecutiveTravelCount = new java.util.concurrent.ConcurrentHashMap<>();

    public List<Map<String, Object>> getShopGoods(Integer userId) {
        User user = userMapper.findUserById(userId);
        List<Map<String, Object>> goods = priceService.getShopPrices(userId, user.getCurrentCityId());

        // 仅保留价格等级标签（城内比价，不含跨城提示）
        for (Map<String, Object> g : goods) {
            Integer goodsId = ((Number) g.get("goodsId")).intValue();
            List<BigDecimal> allPrices = cityGoodsPriceMapper.findAllBuyPrices(goodsId);
            BigDecimal buyPrice = (BigDecimal) g.get("buy_price");
            g.put("priceLevel", priceLevel(buyPrice, allPrices));
        }
        return goods;
    }

    // 计算价格等级
    private String priceLevel(BigDecimal buyPrice, List<BigDecimal> allPrices) {
        if (allPrices.isEmpty() || buyPrice == null) return "normal";
        BigDecimal sum = BigDecimal.ZERO;
        for (BigDecimal p : allPrices) sum = sum.add(p);
        BigDecimal avg = sum.divide(BigDecimal.valueOf(allPrices.size()), 2, RoundingMode.HALF_UP);
        if (buyPrice.compareTo(avg.multiply(new BigDecimal("0.9"))) < 0) return "cheap";
        if (buyPrice.compareTo(avg.multiply(new BigDecimal("1.1"))) > 0) return "expensive";
        return "normal";
    }

    @Transactional
    public void buy(Integer userId, Integer goodsId, Integer quantity) {
        validateQuantity(quantity, "购买数量");
        if (goodsId == null) {
            throw new RuntimeException("商品 ID 不能为空");
        }
        User user = userMapper.findUserById(userId);
        Integer cityId = user.getCurrentCityId();
        var stats = playerStatService.aggregate(userId);

        // 查物价（与货架展示同一套计算，含波动/事件/特产折扣/连续交易衰减）
        BigDecimal buyPrice = priceService.getBuyPrice(userId, cityId, goodsId);

        // 查商品基础信息（重量、库存等）
        var goodsList = cityGoodsPriceMapper.findGoodsByCity(cityId);
        Map<String, Object> target = goodsList.stream()
            .filter(g -> String.valueOf(g.get("goodsId")).equals(String.valueOf(goodsId)))
            .findFirst().orElseThrow(() -> new RuntimeException("该城市无此商品"));
        BigDecimal weight = (BigDecimal) target.get("weight");

        // 声望折扣
        double[] repBonus = reputationService.getReputationBonus(userId, cityId);
        BigDecimal repDiscount = BigDecimal.valueOf(repBonus[0]); // 负数=折扣
        BigDecimal totalCost = buyPrice.multiply(BigDecimal.valueOf(quantity))
            .multiply(BigDecimal.ONE.add(repDiscount))
            .setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalWeight = weight.multiply(BigDecimal.valueOf(quantity));

        // 校验资金
        if (user.getMoney().compareTo(totalCost) < 0) {
            throw new RuntimeException("资金不足");
        }
        // 校验供给
        Integer supply = (Integer) target.get("supply");
        if (supply < quantity) {
            throw new RuntimeException("供给不足，当前库存: " + supply);
        }
        // 校验负重
        BigDecimal newUsed = stats.getUsedCapacity().add(totalWeight);
        if (newUsed.compareTo(stats.getEffectiveCarryingCapacity()) > 0) {
            throw new RuntimeException("负重不足，当前负重: " + stats.getUsedCapacity() +
                "，上限: " + stats.getEffectiveCarryingCapacity());
        }

        // 扣钱
        user.setMoney(user.getMoney().subtract(totalCost));
        userMapper.updateUser(user);

        // 同城市同商品合并（加权平均买入价）
        var existingList = playerGoodsMapper.selectList(
            new LambdaQueryWrapper<PlayerGoods>()
                .eq(PlayerGoods::getUserId, userId)
                .eq(PlayerGoods::getGoodsId, goodsId)
                .eq(PlayerGoods::getBoughtAtCityId, cityId)
        );
        if (!existingList.isEmpty()) {
            PlayerGoods existing = existingList.get(0);
            int oldQty = existing.getQuantity();
            existing.setQuantity(oldQty + quantity);
            existing.setBoughtPrice(
                existing.getBoughtPrice().multiply(BigDecimal.valueOf(oldQty))
                    .add(buyPrice.multiply(BigDecimal.valueOf(quantity)))
                    .divide(BigDecimal.valueOf(oldQty + quantity), 2, RoundingMode.HALF_UP)
            );
            playerGoodsMapper.updateById(existing);
        } else {
            PlayerGoods pg = new PlayerGoods();
            pg.setUserId(userId);
            pg.setGoodsId(goodsId);
            pg.setQuantity(quantity);
            pg.setBoughtAtCityId(cityId);
            pg.setBoughtPrice(buyPrice);
            playerGoodsMapper.insert(pg);
        }

        // 减供给
        var cgpList = cityGoodsPriceMapper.selectList(
            new LambdaQueryWrapper<CityGoodsPrice>()
                .eq(CityGoodsPrice::getCityId, cityId)
                .eq(CityGoodsPrice::getGoodsId, goodsId)
        );
        if (!cgpList.isEmpty()) {
            CityGoodsPrice cgp = cgpList.get(0);
            cgp.setSupply(cgp.getSupply() - quantity);
            cityGoodsPriceMapper.updateById(cgp);
        }

        // 连续交易衰减：记录买入（2026-06-20 P2）
        priceService.recordBuy(userId, cityId, goodsId);

        // 年度采购成本追踪
        User yearUpdate = new User();
        yearUpdate.setId(userId);
        BigDecimal currentYearCost = user.getYearCost() != null ? user.getYearCost() : BigDecimal.ZERO;
        yearUpdate.setYearCost(currentYearCost.add(totalCost));
        userMapper.updateUser(yearUpdate);

        // 城市声望：买入+2
        reputationService.addReputation(userId, cityId, 2);
    }

    @Transactional
    public void sell(Integer userId, Integer playerGoodsId, Integer quantity) {
        validateQuantity(quantity, "卖出数量");
        if (playerGoodsId == null) {
            throw new RuntimeException("持有记录 ID 不能为空");
        }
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

        // 查当前城市卖出价（通过 PriceService，已确保 sell ≤ buy × 0.85）
        BigDecimal sellPrice = priceService.getSellPrice(userId, cityId, pg.getGoodsId());
        // 魅力加成: sellPrice × quantity × (1 + charm × 0.02)
        BigDecimal charmMultiplier = BigDecimal.ONE.add(
            stats.getEffectiveCharm().multiply(new BigDecimal("0.02"))
        );
        // 声望卖出加成
        double[] repBonus = reputationService.getReputationBonus(userId, cityId);
        BigDecimal repSellBonus = BigDecimal.valueOf(repBonus[1]);
        BigDecimal totalRevenue = sellPrice.multiply(BigDecimal.valueOf(quantity))
            .multiply(charmMultiplier)
            .multiply(BigDecimal.ONE.add(repSellBonus))
            .setScale(2, RoundingMode.HALF_UP);

        // 加钱
        user.setMoney(user.getMoney().add(totalRevenue));
        userMapper.updateUser(user);

        // 减少或删除 player_goods
        if (pg.getQuantity().equals(quantity)) {
            playerGoodsMapper.deleteById(playerGoodsId);
        } else if (playerGoodsMapper.reduceQuantity(playerGoodsId, quantity) == 0) {
            // 并发场景下持有量已被其他请求改变：抛异常让事务回滚，避免「货没减、钱到账」
            throw new RuntimeException("持有量不足");
        }

        // 增供给
        var cgpList = cityGoodsPriceMapper.selectList(
            new LambdaQueryWrapper<CityGoodsPrice>()
                .eq(CityGoodsPrice::getCityId, cityId)
                .eq(CityGoodsPrice::getGoodsId, pg.getGoodsId())
        );
        if (!cgpList.isEmpty()) {
            CityGoodsPrice cgp = cgpList.get(0);
            cgp.setSupply(cgp.getSupply() + quantity);
            cityGoodsPriceMapper.updateById(cgp);
        }

        // 连续交易衰减：记录卖出（2026-06-20 P2）
        priceService.recordSell(userId, cityId, pg.getGoodsId());

        // 年度利润/收入追踪
        BigDecimal costBasis = pg.getBoughtPrice().multiply(BigDecimal.valueOf(quantity));
        BigDecimal profit = totalRevenue.subtract(costBasis);
        User yearUpdate = new User();
        yearUpdate.setId(userId);
        BigDecimal currentProfit = user.getYearProfit() != null ? user.getYearProfit() : BigDecimal.ZERO;
        BigDecimal currentRevenue = user.getYearRevenue() != null ? user.getYearRevenue() : BigDecimal.ZERO;
        yearUpdate.setYearProfit(currentProfit.add(profit));
        yearUpdate.setYearRevenue(currentRevenue.add(totalRevenue));

        // 最畅销商品追踪
        Integer currentBestGoodsId = user.getYearBestGoodsId();
        BigDecimal currentBestProfit = user.getYearBestGoodsProfit() != null ? user.getYearBestGoodsProfit() : BigDecimal.ZERO;
        if (currentBestGoodsId == null || profit.compareTo(currentBestProfit) > 0) {
            yearUpdate.setYearBestGoodsId(pg.getGoodsId());
            yearUpdate.setYearBestGoodsQty(quantity);
            yearUpdate.setYearBestGoodsProfit(profit);
        } else if (currentBestGoodsId != null && currentBestGoodsId.equals(pg.getGoodsId())) {
            // 同一种商品，累加数量
            int currentQty = user.getYearBestGoodsQty() != null ? user.getYearBestGoodsQty() : 0;
            yearUpdate.setYearBestGoodsQty(currentQty + quantity);
            yearUpdate.setYearBestGoodsProfit(currentBestProfit.add(profit));
        }
        userMapper.updateUser(yearUpdate);

        // 城市声望：卖出+3
        reputationService.addReputation(userId, cityId, 3);

    }

    public List<Map<String, Object>> getMyGoods(Integer userId) {
        User user = userMapper.findUserById(userId);
        return playerGoodsMapper.findPlayerGoodsWithDetail(userId, user.getCurrentCityId());
    }

    /**
     * 纵深防御：Controller 已有 Bean Validation，Service 再校验一次。
     * 负数会让「资金是否足够」与「供给是否足够」两项校验全部通过，
     * 最终 money 增加、supply 增加、并写入负数量的持有记录（可无限刷钱）。
     */
    private void validateQuantity(Integer quantity, String fieldName) {
        if (quantity == null || quantity <= 0) {
            throw new RuntimeException(fieldName + "必须大于 0");
        }
        if (quantity > MAX_TRADE_QUANTITY) {
            throw new RuntimeException(fieldName + "不能超过 " + MAX_TRADE_QUANTITY);
        }
    }
}
